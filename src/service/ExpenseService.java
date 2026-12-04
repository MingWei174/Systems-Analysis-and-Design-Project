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
 * 驗證失敗一律丟出 ValidationException，訊息即底稿例外表的畫面訊息，由畫面以 showErrorMessage() 顯示。
 */
public class ExpenseService {
    private static final String TOO_SMALL = "金額太小，無法平分，請改用指定金額";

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
     * UC-01 step 7A-2：總金額為正整數且至少勾選一位成員時，試算平分金額供預覽；否則回傳空 Map（不顯示預覽）。
     * 總金額、付款人或分攤成員改變時由畫面再呼叫一次。金額太小時丟出 7A-2a1。
     */
    public Map<Member, Integer> previewEqualSplit(String totalAmountInput, Member payer, List<Member> participants)
            throws ValidationException {
        Integer totalAmount = parseInteger(totalAmountInput);
        if (totalAmount == null || totalAmount <= 0 || participants.isEmpty()) {
            return Map.of();
        }
        return calculateEqualShares(totalAmount, payer, participants);
    }

    /**
     * 尾數規則：其他人無條件進位到個位數，付款人負擔剩下的金額；
     * 付款人沒參與分攤時，改由 participants 中排在最前面的成員負擔。
     * participants 依群組成員清單的順序傳入。負擔尾數的人分到 0 元以下時丟出 7A-2a1／9a11。
     */
    public Map<Member, Integer> calculateEqualShares(int totalAmount, Member payer, List<Member> participants)
            throws ValidationException {
        int count = participants.size();
        int roundedUpShare = (totalAmount + count - 1) / count;
        Member remainderPayer = participants.contains(payer) ? payer : participants.get(0);
        int remainder = totalAmount - roundedUpShare * (count - 1);
        if (remainder <= 0) {
            throw new ValidationException(TOO_SMALL);
        }
        Map<Member, Integer> shares = new LinkedHashMap<>();
        for (Member participant : participants) {
            shares.put(participant, participant == remainderPayer ? remainder : roundedUpShare);
        }
        return shares;
    }

    /**
     * UC-01 steps 9–11：驗證、計算每人應分攤金額、建立費用與欠款，並由 Group 收錄。
     * 平分時以 calculateEqualShares() 重算，金額太小即 9a11。
     */
    public Expense addSharedExpense(String groupId, String title, String totalAmountInput, Member payer,
                                    List<Member> participants, SplitType splitType,
                                    Map<Member, String> exactAmountInputs) throws ValidationException {
        validateExpense(title, totalAmountInput, payer, participants, splitType, exactAmountInputs); // step 9
        int totalAmount = parseInteger(totalAmountInput);

        Map<Member, Integer> shares;
        if (splitType == SplitType.EQUAL) {
            shares = calculateEqualShares(totalAmount, payer, participants); // 9a11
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

    /**
     * UC-01 step 9：依 9a1 → 9a2 → 9a3 → 9a9 → 9a7 → 9a5 → 9a4 → 9a6 → 9a10 → 9a8 的順序檢查，
     * 遇到第一個錯誤就丟出例外（平分的 9a11 由 addSharedExpense() 重算時檢查）。
     * 金額以使用者輸入的原始文字傳入，才能分辨「空白」與「不是整數」。
     */
    private void validateExpense(String title, String totalAmountInput, Member payer, List<Member> participants,
                                 SplitType splitType, Map<Member, String> exactAmountInputs)
            throws ValidationException {
        if (isBlank(title)) fail("費用名稱不能空白");                              // 9a1
        if (payer == null) fail("請選擇付款人");                                   // 9a2
        if (isBlank(totalAmountInput)) fail("請輸入總金額");                       // 9a3
        Integer totalAmount = parseInteger(totalAmountInput);
        if (totalAmount == null) fail("總金額只能輸入整數");                       // 9a9
        if (totalAmount <= 0) fail("總金額必須大於 0");                            // 9a7
        if (participants.stream().noneMatch(p -> p != payer)) {
            fail("請至少勾選一位付款人以外的分攤成員");                              // 9a5
        }
        if (splitType == null) fail("請選擇分攤方式");                             // 9a4
        if (splitType != SplitType.EXACT_AMOUNT) return;

        for (Member participant : participants) {
            if (isBlank(exactAmountInputs.get(participant))) fail("請輸入每位分攤成員的金額"); // 9a6
        }
        int sum = 0;
        for (Member participant : participants) {
            Integer amount = parseInteger(exactAmountInputs.get(participant));
            if (amount == null || amount <= 0) fail("每位分攤成員的金額都必須是大於 0的整數"); // 9a10
            sum += amount;
        }
        if (sum != totalAmount) fail("每人金額加總需等於總金額");                   // 9a8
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

    private static void fail(String message) throws ValidationException {
        throw new ValidationException(message);
    }
}
