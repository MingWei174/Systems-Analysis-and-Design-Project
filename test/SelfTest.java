import java.util.List;

import model.Debt;
import model.Expense;
import model.Group;
import model.Member;
import service.ExpenseService;

/** 依底稿測試：平分（無條件捨去、付款人吸收尾數）、例外 9a1／9a11、Debt 狀態轉換。 */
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
        Expense n1 = add("Dinner", ALICE, "1000", List.of(ALICE, BOB, CAROL));
        checkDebts(n1, "Bob->Alice 333", "Carol->Alice 333");
        check(service.calculateEqualShares(1000, ALICE, List.of(ALICE, BOB, CAROL)).get(ALICE) == 334, "N1 Alice 334");

        // 6 人平分 1000，每人 166，付款人 Alice 吸收尾數負擔 170
        Expense all = add("Hotel", ALICE, "1000", ALL);
        check(all.getDebts().size() == 5 && all.getDebts().get(0).getAmount() == 166, "6 人平分其他人各 166");
        check(service.calculateEqualShares(1000, ALICE, ALL).get(ALICE) == 170, "6 人平分 Alice 170");

        // 整除：Taxi 900，Bob 付款，Bob、David、Eve 各 300
        Expense taxi = add("Taxi", BOB, "900", List.of(BOB, DAVID, EVE));
        checkDebts(taxi, "David->Bob 300", "Eve->Bob 300");
        check(n1.getExpenseId().equals("E001") && taxi.getExpenseId().equals("E003"), "expenseId 依序編號");
        check(group.getExpenses().size() == 3, "Group 記憶體清單收錄 3 筆費用");

        // 9a1：一般欄位檢查（其餘欄位同 N1），依步驟 9 的順序：付款人 → 名稱 → 總金額 → 分攤成員
        List<Member> n1People = List.of(ALICE, BOB, CAROL);
        expectError("請選擇付款人", "Dinner", null, "1000", n1People);
        expectError("費用名稱不能空白", "  ", ALICE, "1000", n1People);
        expectError("請輸入總金額", "Dinner", ALICE, "", n1People);
        expectError("總金額只能輸入整數", "Dinner", ALICE, "100.5", n1People);
        expectError("總金額必須大於 0", "Dinner", ALICE, "0", n1People);
        expectError("請至少勾選一位付款人以外的分攤成員", "Dinner", ALICE, "1000", List.of(ALICE));

        // 9a11：總金額小於分攤人數（含付款人）
        expectError("金額太小，無法平分，請調高總金額", "Snack", ALICE, "5", ALL);
        check(service.validateExpense("Snack", "6", ALICE, ALL) == null, "9a11 邊界：6 元 6 人可以平分");
        check(group.getExpenses().size() == 3, "例外不會產生費用");

        // 檢查順序：同時有多個錯誤時只報第一個（付款人先於名稱）
        expectError("請選擇付款人", "", null, "", List.of());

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
    static Expense add(String title, Member payer, String total, List<Member> participants) {
        String error = service.validateExpense(title, total, payer, participants);
        check(error == null, title + " 應通過驗證，實際「" + error + "」");
        return service.addSharedExpense("G1", title, total, payer, participants);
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

    static void expectError(String message, String title, Member payer, String total, List<Member> participants) {
        String actual = service.validateExpense(title, total, payer, participants);
        check(message.equals(actual), "預期「" + message + "」，實際「" + actual + "」");
    }

    static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError("FAILED: " + what);
        passed++;
    }
}
