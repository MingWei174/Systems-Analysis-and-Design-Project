package model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** 費用：一筆由某位成員代墊、要分攤的支出。 */
public class Expense {
    // 分攤方式（splitType 的值）
    public static final String EQUAL = "EQUAL";
    public static final String EXACT_AMOUNT = "EXACT_AMOUNT";

    private final String expenseId;
    private final String title;
    private final int totalAmount;
    private final Member payer;
    private final List<Member> participants;
    private final String splitType; // EQUAL 或 EXACT_AMOUNT
    private final LocalDateTime createdAt;
    // Expense 1 —— 1..* Debt（組合）
    private final List<Debt> debts = new ArrayList<>();

    public Expense(String expenseId, String title, int totalAmount, Member payer,
                   List<Member> participants, String splitType) {
        this.expenseId = expenseId;
        this.title = title;
        this.totalAmount = totalAmount;
        this.payer = payer;
        this.participants = List.copyOf(participants);
        this.splitType = splitType;
        this.createdAt = LocalDateTime.now();
    }

    /** UC-01 step 10：依每人應分攤金額，為付款人以外的每位分攤成員建立一筆 UNPAID 欠款（跳過付款人）。 */
    public void createDebts(Map<Member, Integer> shares) {
        for (Member participant : participants) {
            if (participant != payer) {
                debts.add(new Debt(this, participant, payer, shares.get(participant)));
            }
        }
    }

    public String getExpenseId() { return expenseId; }
    public String getTitle() { return title; }
    public int getTotalAmount() { return totalAmount; }
    public Member getPayer() { return payer; }
    public List<Member> getParticipants() { return participants; }
    public String getSplitType() { return splitType; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public List<Debt> getDebts() { return Collections.unmodifiableList(debts); }
}
