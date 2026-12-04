package model;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** 群組：一起出遊、要分帳的一群成員。 */
public class Group {
    private final String groupId;
    private final String groupName;
    private final List<Member> members;
    // 待 D 確認角色名：Group 1 —— 0..* Expense
    private final List<Expense> expenses = new ArrayList<>();

    public Group(String groupId, String groupName, List<Member> members) {
        this.groupId = groupId;
        this.groupName = groupName;
        this.members = List.copyOf(members);
    }

    public List<Member> getMembers() { return members; }

    /**
     * UC-01 step 11：收錄費用，並把費用與欠款寫入檔案。
     * 先寫檔再加入清單，寫檔失敗時記憶體與檔案不會不一致。
     * shortcut: 只寫不讀的 CSV（每筆欠款一列），組內決定要讀回時再改。
     */
    public void addExpense(Expense expense) {
        StringBuilder lines = new StringBuilder();
        for (Debt debt : expense.getDebts()) {
            lines.append(String.join(",",
                    expense.getExpenseId(), expense.getCreatedAt().toString(), groupId,
                    csv(expense.getTitle()), String.valueOf(expense.getTotalAmount()),
                    csv(expense.getPayer().getName()), expense.getSplitType().name(),
                    csv(debt.getDebtor().getName()), csv(debt.getCreditor().getName()),
                    String.valueOf(debt.getAmount()), debt.getStatus().name()))
                 .append(System.lineSeparator());
        }
        Path file = Path.of(System.getProperty("expense.file", "data/expenses.csv"));
        try {
            if (file.getParent() != null) Files.createDirectories(file.getParent());
            Files.writeString(file, lines, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new UncheckedIOException("無法寫入 " + file, e);
        }
        expenses.add(expense);
    }

    private static String csv(String value) {
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    public String getGroupId() { return groupId; }
    public String getGroupName() { return groupName; }
    public List<Expense> getExpenses() { return Collections.unmodifiableList(expenses); }
}
