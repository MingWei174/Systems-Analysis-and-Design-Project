package model;

/** 群組成員：加入群組、參與分帳的使用者。 */
public class Member {
    private final String memberId;
    private final String name;
    private final String username;
    private final String password;

    public Member(String memberId, String name, String username, String password) {
        this.memberId = memberId;
        this.name = name;
        this.username = username;
        this.password = password;
    }

    public String getMemberId() { return memberId; }
    public String getName() { return name; }
    public String getUsername() { return username; }
    public String getPassword() { return password; }

    /** Swing 下拉選單直接顯示成員姓名。 */
    @Override
    public String toString() { return name; }
}
