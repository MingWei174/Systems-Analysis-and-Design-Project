import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import model.Group;
import model.Member;
import service.ExpenseService;
import ui.AddExpensePage;
import ui.Theme;

/** 程式進入點：載入範例資料，直接顯示群組畫面（UC-01 step 1）。 */
public class Main {
    static final String GROUP_ID = "G1";
    static final String GROUP_NAME = "Taiwan Trip";

    public static void main(String[] args) {
        // 範例資料：啟動時直接載入群組與成員，不需登入（本次不實作 UC-02 Login）
        List<Member> members = List.of(
                new Member("M1", "Alice"),
                new Member("M2", "Bob"),
                new Member("M3", "Carol"),
                new Member("M4", "David"),
                new Member("M5", "Eve"),
                new Member("M6", "Frank"));
        ExpenseService expenseService = new ExpenseService(List.of(new Group(GROUP_ID, GROUP_NAME, members)));
        SwingUtilities.invokeLater(() -> {
            Theme.install();
            createGroupWindow(expenseService).setVisible(true);
        });
    }

    // 群組畫面只有一個「新增費用」按鈕（step 2），命名清單沒有這個類別，所以寫在 Main、不畫進 UML
    static JFrame createGroupWindow(ExpenseService expenseService) {
        JFrame frame = new JFrame("團體分帳系統 Group Expense Splitting System");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JPanel card = Theme.card();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.add(left(Theme.muted("團體分帳系統")));
        card.add(left(Theme.title(GROUP_NAME)));
        card.add(Box.createVerticalStrut(16));

        List<Member> members = expenseService.getGroupMembers(GROUP_ID);
        card.add(left(Theme.fieldLabel("群組成員（" + members.size() + " 位）")));
        JPanel chips = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
        chips.setBackground(Theme.CARD);
        for (Member member : members) {
            JLabel chip = new JLabel(member.getName());
            Theme.paintBox(chip, Theme.TEXT, Theme.BACKGROUND);
            chip.setBorder(BorderFactory.createEmptyBorder(4, 12, 4, 12));
            chips.add(chip);
        }
        card.add(left(chips));
        card.add(Box.createVerticalStrut(16));

        // UC-01 step 2：在群組畫面按「新增費用」
        JButton addButton = Theme.primaryButton("＋ 新增費用");
        addButton.setName("addExpense");
        addButton.addActionListener(e -> {
            AddExpensePage page = new AddExpensePage(frame, expenseService);
            page.showExpenseForm(GROUP_ID); // step 3
            page.setVisible(true);
        });
        card.add(left(addButton));

        JPanel root = new JPanel(new BorderLayout());
        root.setBorder(BorderFactory.createEmptyBorder(32, 32, 32, 32));
        root.add(card, BorderLayout.CENTER);
        frame.setContentPane(root);
        frame.pack();
        frame.setLocationRelativeTo(null);
        return frame;
    }

    private static <T extends JComponent> T left(T component) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        return component;
    }
}
