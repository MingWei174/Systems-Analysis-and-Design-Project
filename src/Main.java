import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import java.util.stream.Collectors;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import model.Group;
import model.Member;
import service.ExpenseService;
import ui.AddExpensePage;

/** 程式進入點：載入範例資料（底稿第六節），顯示群組畫面。 */
public class Main {
    static final String GROUP_ID = "G1";

    public static void main(String[] args) {
        // 待組內決定（第 4 項）：範例資料目前寫死在這裡；測試帳號密碼也要寫進安裝說明 13.4
        List<Member> members = List.of(
                new Member("M1", "Alice", "alice", "1234"),
                new Member("M2", "Bob", "bob", "1234"),
                new Member("M3", "Carol", "carol", "1234"),
                new Member("M4", "David", "david", "1234"),
                new Member("M5", "Eve", "eve", "1234"),
                new Member("M6", "Frank", "frank", "1234"));
        ExpenseService expenseService = new ExpenseService(List.of(new Group(GROUP_ID, "Taiwan Trip", members)));
        SwingUtilities.invokeLater(() -> createGroupWindow(expenseService).setVisible(true));
    }

    // shortcut: 群組畫面先寫在 Main，命名清單沒有這個類別；若 D 要畫進 Class Diagram 再抽成 GroupPage
    static JFrame createGroupWindow(ExpenseService expenseService) {
        JFrame frame = new JFrame("團體分帳系統 - Taiwan Trip");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        String names = expenseService.getGroupMembers(GROUP_ID).stream()
                .map(Member::getName).collect(Collectors.joining("、"));
        JLabel membersLabel = new JLabel("成員：" + names);
        membersLabel.setBorder(BorderFactory.createEmptyBorder(12, 12, 0, 12));

        // UC-01 step 2：在群組畫面按「新增費用」
        // 待組內決定（登入）：之後在這裡加 step 1 的登入檢查，未登入時導到登入頁（1a1）
        JButton addButton = new JButton("新增費用");
        addButton.setName("addExpense");
        addButton.addActionListener(e -> {
            AddExpensePage page = new AddExpensePage(frame, expenseService, GROUP_ID);
            page.showExpenseForm(expenseService.getGroupMembers(GROUP_ID)); // step 3
            page.setVisible(true);
        });

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 12));
        buttons.add(addButton);
        frame.add(membersLabel, BorderLayout.NORTH);
        frame.add(buttons, BorderLayout.CENTER);
        frame.pack();
        frame.setLocationRelativeTo(null);
        return frame;
    }
}
