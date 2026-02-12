package monster.config.penum;

import java.util.HashMap;
import java.util.Map;

public enum TeamType {
    CAMPAIGN(0, true),
    FRIEND(1, false),
    CELESTIAL(2, false),
    BOSS_CLAN(3, true),
    ARENA_CRYSTAL_DEF(4, true),
    ARENA_TRIAL_DEF(5, true),
    ARENA_SWAP_DEF(6, true),
    ARENA_CRYSTAL_ATK(7, true),
    ;

    public int value;
    public boolean save;

    TeamType(int value, boolean save) {
        this.value = value;
        this.save = save;
    }

    //region Lookup
    static Map<Integer, TeamType> lookUp = new HashMap<>();

    static {
        for (TeamType type : values()) lookUp.put(type.value, type);
    }

    public static TeamType get(int value) {
        return lookUp.get(value);
    }
    //endregion
}