package service;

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
    // ExpenseService 1 —— * Group：Service 保存所有群組，依 groupId 取得
    private final Map<String, Group> groups = new LinkedHashMap<>();
    private int nextExpenseNumber = 1;

    public ExpenseService(List<Group> groups) {
        for (Group group : groups) {
            this.groups.put(group.getGroupId(), group);
        }
    }

    /** UC-01 step 3：依群組 ID 取得成員清單。 */
    public List<Member> getGroupMembers(String groupId) {
        return findGroup(groupId).getMembers();
    }

    /**
     * UC-01 step 9：依 9a1 → 9a2 → 9a3 → 9a9 → 9a7 → 9a5 → 9a4 → 9a11（平分）或 9a6 → 9a10 → 9a8（指定金額）
     * 的順序檢查，回傳第一個錯誤的訊息；全部正確時回傳 null。
     * 金額以使用者輸入的原始文字傳入，才能分辨「空白」與「不是整數」。
     */
    public String validateExpense(String title, String totalAmountInput, Member payer, List<Member> participants,
                                  String splitType, Map<Member, String> exactAmountInputs) {
        if (isBlank(title)) return "費用名稱不能空白";                              // 9a1
        if (payer == null) return "請選擇付款人";                                   // 9a2
        if (isBlank(totalAmountInput)) return "請輸入總金額";                       // 9a3
        Integer totalAmount = parseInteger(totalAmountInput);
        if (totalAmount == null) return "總金額只能輸入整數";                       // 9a9
        if (totalAmount <= 0) return "總金額必須大於 0";                            // 9a7
        if (participants.stream().noneMatch(p -> p != payer)) {
            return "請至少勾選一位付款人以外的分攤成員";                              // 9a5
        }
        if (splitType == null) return "請選擇分攤方式";                             // 9a4

        if (splitType.equals(Expense.EQUAL)) {
            // 每人分到的金額無條件捨去後是 0 元
            if (totalAmount < participants.size()) return "金額太小，無法平分，請改用指定金額"; // 9a11
            return null;
        }

        for (Member participant : participants) {
            if (isBlank(exactAmountInputs.get(participant))) return "請輸入每位分攤成員的金額"; // 9a6
        }
        int sum = 0;
        for (Member participant : participants) {
            Integer amount = parseInteger(exactAmountInputs.get(participant));
            if (amount == null || amount <= 0) return "每位分攤成員的金額都必須是大於 0的整數"; // 9a10
            sum += amount;
        }
        if (sum != totalAmount) return "每人金額加總需等於總金額";                   // 9a8
        return null;
    }

    /**
     * 平分的尾數規則：每人分攤總金額除以人數、無條件捨去，尾數由付款人吸收。
     * 付款人有參與時，付款人自己負擔「總金額減掉其他人」；沒參與時，少收的尾數就是付款人吸收的部分。
     */
    public Map<Member, Integer> calculateEqualShares(int totalAmount, Member payer, List<Member> participants) {
        int share = totalAmount / participants.size();
        Map<Member, Integer> shares = new LinkedHashMap<>();
        for (Member participant : participants) {
            shares.put(participant, share);
        }
        if (shares.containsKey(payer)) {
            shares.put(payer, totalAmount - share * (participants.size() - 1));
        }
        return shares;
    }

    /**
     * UC-01 steps 10–11：計算每人應分攤金額、建立費用與欠款，並由 Group 收錄。
     * 呼叫前必須先通過 validateExpense()（step 9）。
     */
    public Expense addSharedExpense(String groupId, String title, String totalAmountInput, Member payer,
                                    List<Member> participants, String splitType,
                                    Map<Member, String> exactAmountInputs) {
        int totalAmount = parseInteger(totalAmountInput);

        Map<Member, Integer> shares;
        if (splitType.equals(Expense.EQUAL)) {
            shares = calculateEqualShares(totalAmount, payer, participants);
        } else {
            shares = new LinkedHashMap<>();
            for (Member participant : participants) {
                shares.put(participant, parseInteger(exactAmountInputs.get(participant)));
            }
        }

        Group group = findGroup(groupId);
        Expense expense = new Expense(String.format("E%03d", nextExpenseNumber), title.trim(), totalAmount,
                payer, participants, splitType); // «create»
        expense.createDebts(shares);   // step 10
        group.addExpense(expense);     // step 11
        nextExpenseNumber++;
        return expense;
    }

    private Group findGroup(String groupId) {
        Group group = groups.get(groupId);
        if (group == null) throw new IllegalArgumentException("Unknown group: " + groupId); // 程式錯誤，不是使用者輸入錯誤
        return group;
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
