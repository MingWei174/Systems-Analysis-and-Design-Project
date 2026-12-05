package model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** 群組：一起出遊、要分帳的一群成員。 */
public class Group {
    private final String groupId;
    private final String groupName;
    private final List<Member> members;
    // Group 1 —— 0..* Expense；費用只存在記憶體，關閉程式後不保留
    private final List<Expense> expenses = new ArrayList<>();

    public Group(String groupId, String groupName, List<Member> members) {
        this.groupId = groupId;
        this.groupName = groupName;
        this.members = List.copyOf(members);
    }

    public List<Member> getMembers() { return members; }

    /** UC-01 step 11：把新費用（含欠款）加入群組的費用清單。 */
    public void addExpense(Expense expense) {
        expenses.add(expense);
    }

    public String getGroupId() { return groupId; }
    public String getGroupName() { return groupName; }
    public List<Expense> getExpenses() { return Collections.unmodifiableList(expenses); }
}
