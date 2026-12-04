package ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Window;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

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
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import model.Debt;
import model.Expense;
import model.Member;
import model.SplitType;
import service.ExpenseService;

/** 新增費用畫面（boundary）：成員新增分帳費用的畫面。 */
public class AddExpensePage extends JDialog {
    private static final String CHOOSE = "請選擇";

    private final ExpenseService expenseService;
    private final String groupId;

    private final JTextField titleField = new JTextField(16);
    private final JTextField totalAmountField = new JTextField(8);
    private final JComboBox<Object> payerBox = new JComboBox<>();
    private final Map<Member, JCheckBox> participantBoxes = new LinkedHashMap<>();
    private final Map<Member, JTextField> exactAmountFields = new LinkedHashMap<>();
    private final JRadioButton equalButton = new JRadioButton("平分");
    private final JRadioButton exactButton = new JRadioButton("指定金額");
    private final JLabel previewLabel = new JLabel(" ");
    private final JLabel allocationLabel = new JLabel(" ");
    private final JLabel messageLabel = new JLabel(" ");
    private final JButton saveButton = new JButton("儲存");

    public AddExpensePage(Window owner, ExpenseService expenseService, String groupId) {
        super(owner, "新增費用", ModalityType.APPLICATION_MODAL);
        this.expenseService = expenseService;
        this.groupId = groupId;
    }

    /** UC-01 step 3：顯示新增費用畫面；分攤成員預設全選，付款人預設「請選擇」，分攤方式預設不選。 */
    public void showExpenseForm(List<Member> members) {
        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        // step 4
        form.add(row(new JLabel("費用名稱"), named(titleField, "title"),
                new JLabel("總金額"), named(totalAmountField, "totalAmount")));

        // step 5
        payerBox.addItem(CHOOSE);
        members.forEach(payerBox::addItem);
        form.add(row(new JLabel("付款人"), named(payerBox, "payer")));

        // step 6 與 7B-2：每位成員一列，勾選框旁邊是指定金額輸入欄
        JButton toggleAll = named(new JButton("全選／取消全選"), "toggleAll");
        form.add(row(new JLabel("分攤成員"), toggleAll));
        for (Member member : members) {
            JCheckBox box = named(new JCheckBox(member.getName(), true), "participant." + member.getName());
            JTextField amount = named(new JTextField(6), "amount." + member.getName());
            participantBoxes.put(member, box);
            exactAmountFields.put(member, amount);
            box.addActionListener(e -> refresh());
            onChange(amount);
            form.add(row(Box.createHorizontalStrut(20), box, amount));
        }
        toggleAll.addActionListener(e -> {
            boolean allChecked = participantBoxes.values().stream().allMatch(JCheckBox::isSelected);
            participantBoxes.values().forEach(b -> b.setSelected(!allChecked));
            refresh();
        });

        // step 7
        ButtonGroup splitGroup = new ButtonGroup();
        splitGroup.add(equalButton);
        splitGroup.add(exactButton);
        named(equalButton, "equal");
        named(exactButton, "exact");
        equalButton.addActionListener(e -> refresh());
        exactButton.addActionListener(e -> refresh());
        form.add(row(new JLabel("分攤方式"), equalButton, exactButton));
        messageLabel.setForeground(Color.RED);
        for (JLabel label : List.of(named(previewLabel, "preview"), named(allocationLabel, "allocation"),
                named(messageLabel, "message"))) {
            label.setAlignmentX(Component.LEFT_ALIGNMENT);
            label.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
            form.add(label);
        }

        // step 8
        JButton closeButton = named(new JButton("關閉"), "close");
        closeButton.addActionListener(e -> dispose());
        named(saveButton, "save").addActionListener(e -> save());
        form.add(row(saveButton, closeButton));

        payerBox.addActionListener(e -> refresh());
        onChange(totalAmountField);

        getContentPane().add(form, BorderLayout.CENTER);
        refresh();
        pack();
        setLocationRelativeTo(getOwner());
    }

    /** UC-01 step 7A-2：顯示每人應分攤金額預覽；map 為空時不顯示。 */
    public void showSharePreview(Map<Member, Integer> shareAmounts) {
        previewLabel.setText(shareAmounts.isEmpty() ? " " : "預覽：" + formatShares(shareAmounts));
    }

    /** UC-01 step 12：顯示新增成功與分攤結果，列出每位成員應付給付款人的金額。 */
    public void showSplitResult(Expense expense) {
        Member payer = expense.getPayer();
        StringBuilder html = new StringBuilder("<html>新增成功：")
                .append(expense.getTitle()).append(" ").append(expense.getTotalAmount())
                .append(" 元，付款人 ").append(payer.getName());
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
        messageLabel.setForeground(new Color(0, 128, 0));
        messageLabel.setText(html.append("</html>").toString());
        saveButton.setEnabled(false); // 費用儲存後不能編輯，避免重複儲存
        pack();
    }

    /** 7A-2 預覽與 7B-4 即時更新已分配／剩餘金額。 */
    private void refresh() {
        List<Member> participants = checkedParticipants();
        exactAmountFields.forEach((member, field) -> {
            field.setVisible(exactButton.isSelected());
            field.setEnabled(participantBoxes.get(member).isSelected());
        });

        previewLabel.setVisible(equalButton.isSelected());
        if (equalButton.isSelected()) {
            try {
                showSharePreview(expenseService.previewEqualSplit(totalAmountField.getText(), participants, selectedPayer()));
                clearMessageIf("金額太小，無法平分，請改用指定金額");
            } catch (IllegalArgumentException e) {
                showSharePreview(Map.of());
                showMessage(e.getMessage()); // 7A-2a1
            }
        }

        allocationLabel.setVisible(exactButton.isSelected());
        if (exactButton.isSelected()) {
            int allocated = 0;
            for (Member member : participants) {
                allocated += parseOrZero(exactAmountFields.get(member).getText());
            }
            Integer total = parseOrNull(totalAmountField.getText());
            allocationLabel.setText("已分配 " + allocated + " 元"
                    + (total == null ? "" : "，剩餘 " + (total - allocated) + " 元"));
        }
        pack();
    }

    /** UC-01 steps 8–12：交給 ExpenseService 驗證並儲存；失敗時顯示訊息，已填的資料保留。 */
    private void save() {
        Map<Member, String> exactAmountTexts = new LinkedHashMap<>();
        exactAmountFields.forEach((member, field) -> exactAmountTexts.put(member, field.getText()));
        SplitType splitType = equalButton.isSelected() ? SplitType.EQUAL
                : exactButton.isSelected() ? SplitType.EXACT_AMOUNT : null;
        try {
            Expense expense = expenseService.addSharedExpense(groupId, titleField.getText(), selectedPayer(),
                    totalAmountField.getText(), checkedParticipants(), splitType, exactAmountTexts);
            showSplitResult(expense);
        } catch (IllegalArgumentException e) {
            showMessage(e.getMessage());
        }
    }

    private List<Member> checkedParticipants() {
        List<Member> checked = new ArrayList<>();
        participantBoxes.forEach((member, box) -> { if (box.isSelected()) checked.add(member); });
        return checked; // 依分攤成員清單順序，7A-2 的尾數規則需要
    }

    private Member selectedPayer() {
        Object selected = payerBox.getSelectedItem();
        return selected instanceof Member ? (Member) selected : null;
    }

    private void showMessage(String message) {
        messageLabel.setForeground(Color.RED);
        messageLabel.setText(message);
        pack();
    }

    private void clearMessageIf(String message) {
        if (message.equals(messageLabel.getText())) messageLabel.setText(" ");
    }

    private static String formatShares(Map<Member, Integer> shareAmounts) {
        StringJoiner joiner = new StringJoiner("、");
        shareAmounts.forEach((member, amount) -> joiner.add(member.getName() + " " + amount));
        return joiner.toString();
    }

    private static Integer parseOrNull(String text) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static int parseOrZero(String text) {
        Integer value = parseOrNull(text);
        return value == null ? 0 : value; // 7B-4 只是即時顯示，非整數先不算，儲存時由 9a10 擋下
    }

    private void onChange(JTextField field) {
        field.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { refresh(); }
            public void removeUpdate(DocumentEvent e) { refresh(); }
            public void changedUpdate(DocumentEvent e) { refresh(); }
        });
    }

    private static JPanel row(Component... components) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        for (Component c : components) row.add(c);
        return row;
    }

    /** 元件名稱供自動化操作與測試使用。 */
    private static <T extends JComponent> T named(T component, String name) {
        component.setName(name);
        return component;
    }
}
