package model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** 費用：一筆由某位成員代墊、要分攤的支出。 */
public class Expense {
    private final String expenseId;
    private final String title;
    private final int totalAmount;
    private final Member payer;
    private final List<Member> participants;
    private final SplitType splitType;
    private final LocalDateTime createdAt;
    // 待 D 確認角色名：Expense 1 —— 1..* Debt
    private final List<Debt> debts = new ArrayList<>();

    public Expense(String expenseId, String title, int totalAmount, Member payer,
                   List<Member> participants, SplitType splitType) {
        this.expenseId = expenseId;
        this.title = title;
        this.totalAmount = totalAmount;
        this.payer = payer;
        this.participants = List.copyOf(participants);
        this.splitType = splitType;
        this.createdAt = LocalDateTime.now();
    }

    /** UC-01 step 10：為付款人以外的每位分攤成員建立一筆 UNPAID 欠款。 */
    public void createDebts(Map<Member, Integer> shareAmounts) {
        for (Member participant : participants) {
            if (participant != payer) {
                debts.add(new Debt(this, participant, payer, shareAmounts.get(participant)));
            }
        }
    }

    public String getExpenseId() { return expenseId; }
    public String getTitle() { return title; }
    public int getTotalAmount() { return totalAmount; }
    public Member getPayer() { return payer; }
    public List<Member> getParticipants() { return participants; }
    public SplitType getSplitType() { return splitType; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public List<Debt> getDebts() { return Collections.unmodifiableList(debts); }
}
