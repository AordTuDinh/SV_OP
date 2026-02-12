package monster.config.penum;

import java.util.HashMap;
import java.util.Map;

public enum BattleType {
    NONE(0, "battlelogs"),
    WAR_CLAN(1, "/home/DB/data/battlelogs/warclan", true),
    CORRIDA(2, "/home/DB/data/battlelogs/corrida", true),

    BOSS_SERVER(50),
    CLAN_RAID(51),
    CLAN_FIRE(52),
    BROKEN_SPACE(53),

    PVP(101, true),
    ;

    public int value;
    public String logPath;
    public boolean pvp = false;

    BattleType(int value) {
        this.value = value;
        this.logPath = "battlelogs";
    }

    BattleType(int value, String logPath) {
        this.value = value;
        this.logPath = logPath;
    }

    BattleType(int value, String logPath, boolean isPvp) {
        this.value = value;
        this.logPath = logPath;
        this.pvp = isPvp;
    }

    BattleType(int value, boolean isPvp) {
        this.value = value;
        this.pvp = isPvp;
    }

    public boolean isPvp() {
        return pvp;
    }

    public boolean isEnergySilenceFear() {
        return value != BOSS_SERVER.value && value != CLAN_RAID.value
                && value != CLAN_FIRE.value && value != BROKEN_SPACE.value;
    }

    // lookup
    static Map<Integer, BattleType> lookup = new HashMap<>();

    static {
        for (BattleType battleType : values()) {
            lookup.put(battleType.value, battleType);
        }
    }

    public static BattleType get(int value) {
        return lookup.get(value);
    }

}
