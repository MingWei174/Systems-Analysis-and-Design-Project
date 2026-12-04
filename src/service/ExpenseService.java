package service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import model.Expense;
import model.Group;
import model.Member;
import model.SplitType;

/**
 * 費用服務（control）：控制 UC-01 Add Shared Expense 的流程。
 * 驗證失敗一律丟出 IllegalArgumentException，訊息即底稿例外表的畫面訊息，由畫面直接顯示。
 */
public class ExpenseService {
    private final Map<String, Group> groups = new LinkedHashMap<>();
    private int nextExpenseNumber = 1;

    // 待組內決定（第 4 項）：群組與成員的範例資料由誰建立、存在哪裡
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
     * UC-01 step 7A-2：總金額為正整數且至少勾選一位成員時，試算平分金額供預覽；否則回傳空 Map（不顯示預覽）。
     * 金額太小時丟出 7A-2a1 的例外。
     */
    public Map<Member, Integer> previewEqualSplit(String totalAmountText, List<Member> participants, Member payer) {
        Integer total = parseInteger(totalAmountText);
        if (total == null || total <= 0 || participants.isEmpty()) {
            return Map.of();
        }
        return calculateEqualShares(total, participants, payer);
    }

    /**
     * 尾數規則：其他人無條件進位到個位數，付款人負擔剩下的金額；
     * 付款人沒參與分攤時，改由 participants 中排在最前面的成員負擔。
     * participants 必須依分攤成員清單的順序傳入。
     */
    public Map<Member, Integer> calculateEqualShares(int totalAmount, List<Member> participants, Member payer) {
        int count = participants.size();
        int roundedUpShare = (totalAmount + count - 1) / count;
        Member remainderPayer = participants.contains(payer) ? payer : participants.get(0);
        int remainder = totalAmount - roundedUpShare * (count - 1);
        if (remainder <= 0) {
            throw new IllegalArgumentException("金額太小，無法平分，請改用指定金額"); // 7A-2a1
        }
        Map<Member, Integer> shares = new LinkedHashMap<>();
        for (Member participant : participants) {
            shares.put(participant, participant == remainderPayer ? remainder : roundedUpShare);
        }
        return shares;
    }

    /**
     * UC-01 step 9：依 9a1 → 9a2 → 9a3 → 9a9 → 9a7 → 9a5 → 9a4 → 9a6 → 9a10 → 9a8 的順序檢查，
     * 遇到第一個錯誤就丟出例外。金額以使用者輸入的原始文字傳入，才能分辨「空白」與「不是整數」。
     */
    public void validateExpense(String title, Member payer, String totalAmountText, List<Member> participants,
                                SplitType splitType, Map<Member, String> exactAmountTexts) {
        if (isBlank(title)) fail("名稱不能空白");                                  // 9a1
        if (payer == null) fail("請選擇付款人");                                   // 9a2
        if (isBlank(totalAmountText)) fail("請輸入總金額");                        // 9a3
        Integer total = parseInteger(totalAmountText);
        if (total == null) fail("總金額只能輸入整數");                             // 9a9
        if (total <= 0) fail("總金額必須大於 0");                                  // 9a7
        if (participants.stream().noneMatch(p -> p != payer)) {
            fail("請至少勾選一位付款人以外的分攤成員");                              // 9a5
        }
        if (splitType == null) fail("請選擇分攤方式");                             // 9a4
        if (splitType != SplitType.EXACT_AMOUNT) return;

        for (Member participant : participants) {
            if (isBlank(exactAmountTexts.get(participant))) fail("請輸入每位分攤成員的金額"); // 9a6
        }
        int sum = 0;
        for (Member participant : participants) {
            Integer amount = parseInteger(exactAmountTexts.get(participant));
            if (amount == null || amount <= 0) fail("每位分攤成員的金額都必須是大於 0的整數"); // 9a10
            sum += amount;
        }
        if (sum != total) fail("每人金額加總需等於總金額");                         // 9a8
    }

    /**
     * UC-01 steps 9–11：驗證、計算每人應分攤金額、建立費用與欠款，並由 Group 收錄。
     * 平分時以儲存前重算的結果檢查 7A-2a1。
     */
    public Expense addSharedExpense(String groupId, String title, Member payer, String totalAmountText,
                                    List<Member> participants, SplitType splitType,
                                    Map<Member, String> exactAmountTexts) {
        validateExpense(title, payer, totalAmountText, participants, splitType, exactAmountTexts);
        int total = parseInteger(totalAmountText);

        Map<Member, Integer> shareAmounts;
        if (splitType == SplitType.EQUAL) {
            shareAmounts = calculateEqualShares(total, participants, payer);
        } else {
            shareAmounts = new LinkedHashMap<>();
            for (Member participant : participants) {
                shareAmounts.put(participant, parseInteger(exactAmountTexts.get(participant)));
            }
        }

        Group group = findGroup(groupId);
        Expense expense = new Expense(String.format("E%03d", nextExpenseNumber), title.trim(), total,
                payer, participants, splitType);
        expense.createDebts(shareAmounts);   // step 10
        group.addExpense(expense);           // step 11
        nextExpenseNumber++;
        return expense;
    }

    private Group findGroup(String groupId) {
        Group group = groups.get(groupId);
        if (group == null) throw new IllegalArgumentException("Unknown group: " + groupId);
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

    private static void fail(String message) {
        throw new IllegalArgumentException(message);
    }
}
