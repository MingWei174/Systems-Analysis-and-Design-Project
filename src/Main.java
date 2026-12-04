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
import ui.LoginPage;
import ui.Theme;

/** 程式進入點：載入範例資料（底稿第六節），顯示群組畫面。 */
public class Main {
    static final String GROUP_ID = "G1";
    static final String GROUP_NAME = "Taiwan Trip";

    // 目前登入的成員；依底稿，登入狀態放在程式中，不畫進 UML
    static Member loggedInMember;

    public static void main(String[] args) {
        // 範例資料（底稿第六節）；測試帳號 alice～frank，密碼皆為 1234，要寫進安裝說明 13.4
        List<Member> members = List.of(
                new Member("M1", "Alice", "alice", "1234"),
                new Member("M2", "Bob", "bob", "1234"),
                new Member("M3", "Carol", "carol", "1234"),
                new Member("M4", "David", "david", "1234"),
                new Member("M5", "Eve", "eve", "1234"),
                new Member("M6", "Frank", "frank", "1234"));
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

        JLabel loginStatus = Theme.muted("尚未登入");
        loginStatus.setName("loginStatus");

        // UC-01 step 2：在群組畫面按「新增費用」
        JButton addButton = Theme.primaryButton("＋ 新增費用");
        addButton.setName("addExpense");
        addButton.addActionListener(e -> {
            // step 1：確認使用者已登入；1a1 未登入時導到登入頁面，登入成功後回到步驟 2（停在群組畫面）
            if (loggedInMember == null) {
                LoginPage loginPage = new LoginPage(frame, members);
                loginPage.setVisible(true);
                loggedInMember = loginPage.getLoggedInMember();
                if (loggedInMember != null) loginStatus.setText("已登入：" + loggedInMember.getName());
                return;
            }
            AddExpensePage page = new AddExpensePage(frame, expenseService);
            page.showExpenseForm(GROUP_ID); // step 3
            page.setVisible(true);
        });
        card.add(left(addButton));
        card.add(Box.createVerticalStrut(8));
        card.add(left(loginStatus));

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
