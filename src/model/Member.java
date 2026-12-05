package model;

/** 群組成員：加入群組、參與分帳的使用者。 */
public class Member {
    private final String memberId;
    private final String name;

    public Member(String memberId, String name) {
        this.memberId = memberId;
        this.name = name;
    }

    public String getMemberId() { return memberId; }
    public String getName() { return name; }

    /** Swing 下拉選單直接顯示成員姓名。 */
    @Override
    public String toString() { return name; }
}
