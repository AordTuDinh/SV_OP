package monster.config.penum;

import java.util.HashMap;
import java.util.Map;

public enum Quest2Type {
    TOWER1(1),
    HERO_LEVEL(2),
    CAMPAIGN(3),
    USER_LEVEL(4),
    UPGRADE_TREASURE(5),
    UPGRADE_CLAN_SKILL(6),
    CELESTIAL_ATTACK(7),
    HERO_SUMMON(8),
    HERO_ALTAR(9),
    BUY_EVENT_RAID_TURN(10),
    ;

    public int value;

    Quest2Type(int value) {
        this.value = value;
    }

    // lookup
    static Map<Integer, Quest2Type> lookup = new HashMap<>();

    static {
        for (Quest2Type quest2 : values()) {
            lookup.put(quest2.value, quest2);
        }
    }

    public static Quest2Type get(int value) {
        return lookup.get(value);
    }

    public static void main(String[] args) {
        System.out.println(get(3));
    }

}
