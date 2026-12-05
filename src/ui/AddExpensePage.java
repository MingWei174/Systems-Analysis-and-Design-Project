package ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTextField;

import model.Debt;
import model.Expense;
import model.Member;
import service.ExpenseService;

/** 新增費用畫面（boundary）：成員新增分帳費用的畫面。 */
public class AddExpensePage extends JDialog {
    private static final String CHOOSE = "請選擇";

    // AddExpensePage → ExpenseService
    private final ExpenseService expenseService;
    private String groupId;

    private final JTextField titleField = new JTextField(18);
    private final JTextField totalAmountField = new JTextField(10);
    private final JComboBox<Object> payerBox = new JComboBox<>();
    private final Map<Member, JCheckBox> participantBoxes = new LinkedHashMap<>();
    private final Map<Member, JTextField> exactAmountFields = new LinkedHashMap<>();
    private final JRadioButton equalButton = new JRadioButton("平分");
    private final JRadioButton exactButton = new JRadioButton("指定金額");
    private final JLabel messageLabel = new JLabel();
    private final JButton saveButton = Theme.primaryButton("儲存");

    public AddExpensePage(Window owner, ExpenseService expenseService) {
        super(owner, "新增費用", ModalityType.APPLICATION_MODAL);
        this.expenseService = expenseService;
    }

    /** UC-01 step 3：顯示新增費用畫面；分攤成員預設全選，付款人預設「請選擇」，分攤方式預設不選。 */
    public void showExpenseForm(String groupId) {
        this.groupId = groupId;
        List<Member> members = expenseService.getGroupMembers(groupId);

        JPanel card = Theme.card();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.add(left(Theme.title("新增費用")));
        card.add(left(Theme.muted("記下一筆代墊的費用，系統會算出每個人要付給付款人多少錢")));
        card.add(Box.createVerticalStrut(16));

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Theme.CARD);
        form.setAlignmentX(Component.LEFT_ALIGNMENT);
        int row = 0;

        // step 4
        addRow(form, row++, "費用名稱", named(titleField, "title"));
        addRow(form, row++, "總金額", flow(named(totalAmountField, "totalAmount"), Theme.muted("元")));

        // step 5
        payerBox.setBackground(Theme.CARD);
        payerBox.addItem(CHOOSE);
        members.forEach(payerBox::addItem);
        payerBox.addActionListener(e -> refresh());
        addRow(form, row++, "付款人", named(payerBox, "payer"));

        // step 6；每位成員右邊的金額欄，選「指定金額」時才能輸入（7B）
        JButton toggleAll = named(Theme.secondaryButton("全選／取消全選"), "toggleAll");
        JPanel memberList = new JPanel(new GridBagLayout());
        memberList.setBackground(Theme.CARD);
        memberList.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER), BorderFactory.createEmptyBorder(4, 8, 4, 8)));
        int memberRow = 0;
        for (Member member : members) {
            JCheckBox box = named(new JCheckBox(member.getName(), true), "participant." + member.getName());
            JTextField amount = named(new JTextField(7), "amount." + member.getName());
            participantBoxes.put(member, box);
            exactAmountFields.put(member, amount);
            box.addActionListener(e -> refresh());
            memberList.add(box, cell(0, memberRow, 0));
            memberList.add(amount, cell(1, memberRow++, 1));
        }
        toggleAll.addActionListener(e -> {
            boolean allChecked = participantBoxes.values().stream().allMatch(JCheckBox::isSelected);
            participantBoxes.values().forEach(b -> b.setSelected(!allChecked));
            refresh();
        });
        JPanel participants = new JPanel(new BorderLayout(0, 6));
        participants.setBackground(Theme.CARD);
        participants.add(flow(toggleAll), BorderLayout.NORTH);
        participants.add(memberList, BorderLayout.CENTER);
        addRow(form, row++, "分攤成員", participants);

        // step 7
        ButtonGroup splitGroup = new ButtonGroup();
        splitGroup.add(equalButton);
        splitGroup.add(exactButton);
        equalButton.addActionListener(e -> refresh());
        exactButton.addActionListener(e -> refresh());
        addRow(form, row, "分攤方式", flow(named(equalButton, "equal"), named(exactButton, "exact")));
        card.add(form);

        card.add(Box.createVerticalStrut(10));
        card.add(left(named(messageLabel, "message")));

        // step 8
        JButton closeButton = named(Theme.secondaryButton("關閉"), "close");
        closeButton.addActionListener(e -> dispose());
        named(saveButton, "save").addActionListener(e -> save());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setBackground(Theme.CARD);
        buttons.add(closeButton);
        buttons.add(saveButton);
        card.add(Box.createVerticalStrut(16));
        card.add(left(buttons));

        JPanel root = new JPanel(new BorderLayout());
        root.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        root.add(card, BorderLayout.CENTER);
        setContentPane(root);
        hideMessage();
        refresh();
        setLocationRelativeTo(getOwner());
    }

    /** 顯示 validateExpense() 回傳的錯誤訊息，已填的資料保留。 */
    public void showErrorMessage(String message) {
        showMessage(message, Theme.ERROR, Theme.ERROR_BG);
    }

    /** UC-01 step 12：顯示新增成功與分攤結果，列出每位成員應付給付款人的金額。 */
    public void showSplitResult(Expense expense) {
        Member payer = expense.getPayer();
        StringBuilder html = new StringBuilder("<html><b>新增成功：")
                .append(escape(expense.getTitle())).append(" ").append(expense.getTotalAmount())
                .append(" 元，付款人 ").append(payer.getName()).append("</b>");
        int debtTotal = 0;
        for (Debt debt : expense.getDebts()) {
            debtTotal += debt.getAmount();
            html.append("<br>").append(debt.getDebtor().getName()).append(" 應付給 ")
                .append(payer.getName()).append(" ").append(debt.getAmount()).append(" 元");
        }
        if (expense.getParticipants().contains(payer)) {
            // 付款人自己的分攤金額不會產生欠款，用總金額減掉欠款算出
            html.append("<br>").append(payer.getName()).append(" 自行負擔 ")
                .append(expense.getTotalAmount() - debtTotal).append(" 元");
        }
        showMessage(html.append("</html>").toString(), Theme.SUCCESS, Theme.SUCCESS_BG);
        saveButton.setEnabled(false); // 儲存成功後才停用，避免同一筆費用存兩次（費用儲存後不能編輯）
        saveButton.setBackground(Theme.MUTED);
        pack();
    }

    /**
     * 付款人、分攤方式或分攤成員改變時：付款人強制加入分攤（勾選且不能取消）；
     * 只有選「指定金額」且有勾選的成員，金額欄才能輸入。
     */
    private void refresh() {
        Member payer = selectedPayer();
        participantBoxes.forEach((member, box) -> {
            if (member == payer) box.setSelected(true);
            box.setEnabled(member != payer);
            exactAmountFields.get(member).setEnabled(exactButton.isSelected() && box.isSelected());
        });
        pack();
    }

    /** UC-01 steps 8–12：先驗證（step 9），有錯誤就顯示訊息、已填的資料保留；沒有錯誤才儲存。 */
    private void save() {
        Map<Member, String> exactAmountInputs = new LinkedHashMap<>();
        exactAmountFields.forEach((member, field) -> exactAmountInputs.put(member, field.getText()));
        String splitType = equalButton.isSelected() ? Expense.EQUAL
                : exactButton.isSelected() ? Expense.EXACT_AMOUNT : null;
        String title = titleField.getText();
        String totalAmount = totalAmountField.getText();
        Member payer = selectedPayer();
        List<Member> participants = checkedParticipants();

        String errorMessage = expenseService.validateExpense(title, totalAmount, payer, participants,
                splitType, exactAmountInputs);
        if (errorMessage != null) {
            showErrorMessage(errorMessage); // 9a1–9a11
            pack();
            return;
        }
        Expense expense = expenseService.addSharedExpense(groupId, title, totalAmount, payer, participants,
                splitType, exactAmountInputs);
        showSplitResult(expense);
    }

    private List<Member> checkedParticipants() {
        List<Member> checked = new ArrayList<>();
        participantBoxes.forEach((member, box) -> { if (box.isSelected()) checked.add(member); });
        return checked; // 順序與群組成員清單相同
    }

    private Member selectedPayer() {
        Object selected = payerBox.getSelectedItem();
        return selected instanceof Member ? (Member) selected : null;
    }

    private void showMessage(String text, Color foreground, Color background) {
        messageLabel.setText(text);
        Theme.paintBox(messageLabel, foreground, background);
        messageLabel.setVisible(true);
    }

    private void hideMessage() {
        messageLabel.setText("");
        messageLabel.setVisible(false);
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static void addRow(JPanel form, int row, String label, JComponent field) {
        GridBagConstraints labelCell = cell(0, row, 0);
        labelCell.anchor = GridBagConstraints.NORTHWEST;
        labelCell.insets = new Insets(10, 0, 6, 16);
        form.add(Theme.fieldLabel(label), labelCell);
        form.add(field, cell(1, row, 1));
    }

    private static GridBagConstraints cell(int x, int y, double weightX) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = x;
        c.gridy = y;
        c.weightx = weightX;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(4, 0, 4, 8);
        return c;
    }

    /** 橫向排列且左緣對齊（FlowLayout 會在最左邊多留空隙）。 */
    private static JPanel flow(JComponent... components) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.X_AXIS));
        panel.setBackground(Theme.CARD);
        for (int i = 0; i < components.length; i++) {
            if (i > 0) panel.add(Box.createHorizontalStrut(10));
            panel.add(components[i]);
        }
        return panel;
    }

    private static <T extends JComponent> T left(T component) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        return component;
    }

    /** 元件名稱供自動化操作與測試使用。 */
    private static <T extends JComponent> T named(T component, String name) {
        component.setName(name);
        return component;
    }
}
