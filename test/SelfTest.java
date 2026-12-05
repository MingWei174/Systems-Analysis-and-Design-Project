import java.util.HashMap;
import java.util.List;
import java.util.Map;

import model.Debt;
import model.Expense;
import model.Group;
import model.Member;
import service.ExpenseService;

/** 依底稿「範例資料」測試：正常範例 N1–N3、每個例外、Debt 狀態轉換。尾數由付款人吸收。 */
public class SelfTest {
    static final Member ALICE = new Member("M1", "Alice", "alice", "1234");
    static final Member BOB = new Member("M2", "Bob", "bob", "1234");
    static final Member CAROL = new Member("M3", "Carol", "carol", "1234");
    static final Member DAVID = new Member("M4", "David", "david", "1234");
    static final Member EVE = new Member("M5", "Eve", "eve", "1234");
    static final Member FRANK = new Member("M6", "Frank", "frank", "1234");
    static final List<Member> ALL = List.of(ALICE, BOB, CAROL, DAVID, EVE, FRANK);

    static Group group;
    static ExpenseService service;
    static int passed;

    public static void main(String[] args) {
        group = new Group("G1", "Taiwan Trip", ALL);
        service = new ExpenseService(List.of(group));

        // N1：Dinner 1000，Alice 付款，Alice、Bob、Carol 平分 → 各 333，Alice 吸收尾數負擔 334
        Expense n1 = add("Dinner", ALICE, "1000", List.of(ALICE, BOB, CAROL), Expense.EQUAL, Map.of());
        checkDebts(n1, "Bob->Alice 333", "Carol->Alice 333");
        check(service.calculateEqualShares(1000, ALICE, List.of(ALICE, BOB, CAROL)).get(ALICE) == 334, "N1 Alice 334");

        // N2：Hotel 1000，Alice 付款但不參與，Bob、Carol、David 各 333，少收的 1 元由 Alice 吸收
        Expense n2 = add("Hotel", ALICE, "1000", List.of(BOB, CAROL, DAVID), Expense.EQUAL, Map.of());
        checkDebts(n2, "Bob->Alice 333", "Carol->Alice 333", "David->Alice 333");

        // N3：Taxi 900，Bob 付款，指定金額 Bob 300、David 350、Eve 250
        Expense n3 = add("Taxi", BOB, "900", List.of(BOB, DAVID, EVE), Expense.EXACT_AMOUNT,
                exact("300", "350", "250"));
        checkDebts(n3, "David->Bob 350", "Eve->Bob 250");
        check(n1.getExpenseId().equals("E001") && n3.getExpenseId().equals("E003"), "expenseId 依序編號");
        check(group.getExpenses().size() == 3, "Group 記憶體清單收錄 3 筆費用");

        // 例外（其餘欄位同 N1）
        List<Member> n1People = List.of(ALICE, BOB, CAROL);
        expectError("費用名稱不能空白", "  ", ALICE, "1000", n1People, Expense.EQUAL, Map.of());        // 9a1
        expectError("請選擇付款人", "Dinner", null, "1000", n1People, Expense.EQUAL, Map.of());      // 9a2
        expectError("請輸入總金額", "Dinner", ALICE, "", n1People, Expense.EQUAL, Map.of());         // 9a3
        expectError("請選擇分攤方式", "Dinner", ALICE, "1000", n1People, null, Map.of());            // 9a4
        expectError("請至少勾選一位付款人以外的分攤成員", "Dinner", ALICE, "1000", List.of(ALICE),
                Expense.EQUAL, Map.of());                                                           // 9a5
        expectError("請輸入每位分攤成員的金額", "Taxi", BOB, "900", List.of(BOB, DAVID, EVE),
                Expense.EXACT_AMOUNT, exact("300", "350", ""));                                     // 9a6
        expectError("總金額必須大於 0", "Dinner", ALICE, "0", n1People, Expense.EQUAL, Map.of());     // 9a7
        expectError("每人金額加總需等於總金額", "Taxi", BOB, "900", List.of(BOB, DAVID, EVE),
                Expense.EXACT_AMOUNT, exact("300", "350", "200"));                                  // 9a8
        expectError("總金額只能輸入整數", "Dinner", ALICE, "100.5", n1People, Expense.EQUAL, Map.of()); // 9a9
        expectError("每位分攤成員的金額都必須是大於 0的整數", "Taxi", BOB, "900", List.of(BOB, DAVID, EVE),
                Expense.EXACT_AMOUNT, exact("300", "350", "0"));                                    // 9a10
        expectError("金額太小，無法平分，請改用指定金額", "Dinner", ALICE, "5", ALL,
                Expense.EQUAL, Map.of());                                                           // 9a11：5 < 6 人
        check(service.validateExpense("Dinner", "6", ALICE, ALL, Expense.EQUAL, Map.of()) == null,
                "9a11 邊界：6 元 6 人可以平分");

        // 檢查順序：同時有多個錯誤時只報第一個（9a1 先於 9a2）
        expectError("費用名稱不能空白", "", null, "", List.of(), null, Map.of());

        // Debt 狀態轉換（State-chart T2–T4）
        Debt debt = n1.getDebts().get(0);
        check(debt.getStatus().equals(Debt.UNPAID), "T1 初始 UNPAID");
        debt.submitPayment();
        check(debt.getStatus().equals(Debt.PENDING_CONFIRMATION), "T2");
        debt.rejectPayment();
        check(debt.getStatus().equals(Debt.UNPAID), "T4");
        debt.submitPayment();
        debt.confirmReceipt();
        check(debt.getStatus().equals(Debt.SETTLED), "T3");
        try {
            debt.submitPayment();
            check(false, "SETTLED 後不可再轉換");
        } catch (IllegalStateException expected) {
            passed++;
        }

        System.out.println("All " + passed + " checks passed.");
    }

    /** 和畫面一樣：先驗證，通過才新增。 */
    static Expense add(String title, Member payer, String total, List<Member> participants,
                       String type, Map<Member, String> exact) {
        String error = service.validateExpense(title, total, payer, participants, type, exact);
        check(error == null, title + " 應通過驗證，實際「" + error + "」");
        return service.addSharedExpense("G1", title, total, payer, participants, type, exact);
    }

    static Map<Member, String> exact(String bob, String david, String eve) {
        Map<Member, String> amounts = new HashMap<>();
        amounts.put(BOB, bob);
        amounts.put(DAVID, david);
        amounts.put(EVE, eve);
        return amounts;
    }

    static void checkDebts(Expense expense, String... expected) {
        List<Debt> debts = expense.getDebts();
        check(debts.size() == expected.length, expense.getTitle() + " 欠款筆數");
        for (int i = 0; i < expected.length; i++) {
            Debt d = debts.get(i);
            String actual = d.getDebtor().getName() + "->" + d.getCreditor().getName() + " " + d.getAmount();
            check(actual.equals(expected[i]) && d.getStatus().equals(Debt.UNPAID),
                    expense.getTitle() + "：預期 " + expected[i] + "，實際 " + actual);
        }
    }

    static void expectError(String message, String title, Member payer, String total,
                            List<Member> participants, String type, Map<Member, String> exact) {
        String actual = service.validateExpense(title, total, payer, participants, type, exact);
        check(message.equals(actual), "預期「" + message + "」，實際「" + actual + "」");
    }

    static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError("FAILED: " + what);
        passed++;
    }
}
