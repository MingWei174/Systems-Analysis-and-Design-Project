package service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import model.Expense;
import model.Group;
import model.Member;

/**
 * 費用服務（control）：控制 UC-01 Add Shared Expense 的流程。
 * 畫面先呼叫 validateExpense()，回傳錯誤訊息時以 showErrorMessage() 顯示；沒有錯誤才呼叫 addSharedExpense()。
 */
public class ExpenseService {
    // ExpenseService 1 —— 0..* Group：保存系統中所有群組，依 groupId 找到群組
    private final List<Group> groups;
    // 下一筆費用的流水號，用來產生 expenseId（E001、E002……）
    private int nextExpenseNo = 1;

    public ExpenseService(List<Group> groups) {
        this.groups = new ArrayList<>(groups);
    }

    /** UC-01 step 3：依群組 ID 取得成員清單。 */
    public List<Member> getGroupMembers(String groupId) {
        return findGroup(groupId).getMembers();
    }

    /**
     * UC-01 step 9：依付款人 → 費用名稱 → 總金額 → 分攤成員（9a1）→ 金額太小（9a2）的順序檢查，
     * 回傳第一個錯誤的訊息；全部正確時回傳 null。
     * 總金額以使用者輸入的原始文字傳入，才能分辨「空白」與「不是整數」。
     */
    public String validateExpense(String title, String totalAmountInput, Member payer, List<Member> participants) {
        if (payer == null) return "請選擇付款人";                                   // 9a1
        if (isBlank(title)) return "費用名稱不能空白";                              // 9a1
        if (isBlank(totalAmountInput)) return "請輸入總金額";                       // 9a1
        Integer totalAmount = parseInteger(totalAmountInput);
        if (totalAmount == null) return "總金額只能輸入整數";                       // 9a1
        if (totalAmount <= 0) return "總金額必須大於 0";                            // 9a1
        if (participants.stream().noneMatch(p -> p != payer)) {
            return "請至少勾選一位付款人以外的分攤成員";                              // 9a1
        }
        // 每人分到的金額無條件捨去後是 0 元
        if (totalAmount < participants.size()) return "金額太小，無法平分，請調高總金額"; // 9a2
        return null;
    }

    /**
     * 平分的尾數規則：每人分攤總金額除以人數、無條件捨去，尾數由付款人吸收。
     * 付款人一定在 participants 裡（畫面強制勾選），負擔「總金額減掉其他人」。
     */
    public Map<Member, Integer> calculateEqualShares(int totalAmount, Member payer, List<Member> participants) {
        int share = totalAmount / participants.size();
        Map<Member, Integer> shares = new LinkedHashMap<>();
        for (Member participant : participants) {
            shares.put(participant, share);
        }
        shares.put(payer, totalAmount - share * (participants.size() - 1));
        return shares;
    }

    /**
     * UC-01 steps 9–11：平分計算每人應分攤金額、建立費用與欠款，並由 Group 收錄。
     * 呼叫前必須先通過 validateExpense()（step 9）。
     */
    public Expense addSharedExpense(String groupId, String title, String totalAmountInput, Member payer,
                                    List<Member> participants) {
        int totalAmount = parseInteger(totalAmountInput);
        Map<Member, Integer> shares = calculateEqualShares(totalAmount, payer, participants);

        Group group = findGroup(groupId);
        Expense expense = new Expense(String.format("E%03d", nextExpenseNo), title.trim(), totalAmount,
                payer, participants); // «create»
        expense.createDebts(shares);   // step 10
        group.addExpense(expense);     // step 11
        nextExpenseNo++;
        return expense;
    }

    private Group findGroup(String groupId) {
        for (Group group : groups) {
            if (group.getGroupId().equals(groupId)) return group;
        }
        throw new IllegalArgumentException("Unknown group: " + groupId); // 程式錯誤，不是使用者輸入錯誤
    }

    /** 回傳整數；空白、小數或非數字回傳 null。 */
    private static Integer parseInteger(String text) {
        if (text == null) return null;
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }
}
