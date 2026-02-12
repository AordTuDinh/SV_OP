package monster.config.penum;

import monster.config.lang.Lang;

public enum ClanPosition {
    NOT_MEMBER(-1, "", ""),
    MEMBER(0, "Thuyền Viên", "Crew"),
    ELDER(1, "Đội trưởng", "Crew Elder"),
    CO_LEADER(2, "Thuyền phó", "First Mate"),
    LEADER(3, "Thuyền trưởng", "Captain");

    public int value;
    public String nameVi, nameEn;

    ClanPosition(int value, String nameVi, String nameEn) {
        this.value = value;
        this.nameEn = nameEn;
        this.nameVi = nameVi;
    }

    public static String getName(int position) {
        for (ClanPosition clanPosition : values()) {
            if (clanPosition.value == position) {
                if (Lang.instance().isVi()) return clanPosition.nameVi;
                return clanPosition.nameEn;
            }
        }
        return "";
    }

    public static boolean isLeader(int position) {
        return LEADER.value == position;
    }
}
