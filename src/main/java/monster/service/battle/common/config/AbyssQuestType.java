package monster.service.battle.common.config;

public enum AbyssQuestType {
    WIN(1),
    WIN_WITH_NUM_FACTION(2),
    WIN_ALL_IN_1_FACTION(3),
    KILL_FRONT_NUM(4),
    KILL_BACK_NUM(5),
    WIN_WITHOUT_FACTION_X2(6),
    WIN_WITH_HERO_KEY_X2(7),
    WIN_WITH_HERO_NUM_FACTION_X2(8),
    WIN_WITH_ALL_DIFF_FACTION(9),
    WIN_WITH_ROUND_NUM(10),
    WIN_WITHOUT_CLASS_X2(11),
    WIN_WITHOUT_DEAD_HERO_NUM(12);

    public static final int STYLE_NUMBER = 1;
    public static final int STYLE_FACTION = 2;
    public static final int STYLE_CLASS = 3;
    public static final int STYLE_HERO_KEY = 4;

    public int typeId;

    AbyssQuestType(int typeId) {
        this.typeId = typeId;
    }
}
