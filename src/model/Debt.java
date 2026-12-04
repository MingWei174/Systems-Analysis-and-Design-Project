package model;

/** 欠款：一位債務人應還給一位債權人的一筆金額。狀態轉換對應 State-chart Diagram。 */
public class Debt {
    private final Expense expense;
    private final Member debtor;
    private final Member creditor;
    private final int amount;
    private DebtStatus status;

    /** State-chart T1：由 Expense.createDebts() 建立，初始狀態 UNPAID。 */
    public Debt(Expense expense, Member debtor, Member creditor, int amount) {
        this.expense = expense;
        this.debtor = debtor;
        this.creditor = creditor;
        this.amount = amount;
        this.status = DebtStatus.UNPAID;
    }

    /** State-chart T2：債務人按「已還款」，UNPAID → PENDING_CONFIRMATION。 */
    public void submitPayment() {
        changeStatus(DebtStatus.UNPAID, DebtStatus.PENDING_CONFIRMATION);
    }

    /** State-chart T3：債權人按「確認收款」，PENDING_CONFIRMATION → SETTLED。 */
    public void confirmReceipt() {
        changeStatus(DebtStatus.PENDING_CONFIRMATION, DebtStatus.SETTLED);
    }

    /** State-chart T4：債權人按「未收到」，PENDING_CONFIRMATION → UNPAID。 */
    public void rejectPayment() {
        changeStatus(DebtStatus.PENDING_CONFIRMATION, DebtStatus.UNPAID);
    }

    private void changeStatus(DebtStatus from, DebtStatus to) {
        if (status != from) {
            throw new IllegalStateException("Debt is " + status + ", expected " + from);
        }
        status = to;
    }

    public Expense getExpense() { return expense; }
    public Member getDebtor() { return debtor; }
    public Member getCreditor() { return creditor; }
    public int getAmount() { return amount; }
    public DebtStatus getStatus() { return status; }
}
