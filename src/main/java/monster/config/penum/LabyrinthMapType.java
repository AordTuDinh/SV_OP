package monster.config.penum;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public enum LabyrinthMapType {

    PLAYER(0),
    BOSS(1),
    WAGON(2), // mượn tướng
    FOUNTAIN(3), // hồi 50%s máu
    SHOP(4),
    BROWN_FLAG(5), // monster, drop rare & epic relics
    RED_FLAG(6), // monster, drop epic & leg relics
    HERO_RES(7),
    MINI_BOSS(8);

    public int id;

    LabyrinthMapType(int id) {
        this.id = id;
    }

    public static List<LabyrinthMapType> atkMap = Arrays.asList(BOSS, RED_FLAG, BROWN_FLAG, MINI_BOSS);

    public static boolean isAtkType(int type) {
        return atkMap.contains(get(type));
    }

    //region lookup
    static Map<Integer, LabyrinthMapType> lookup = new HashMap<>();

    static {
        for (LabyrinthMapType type : values()) {
            lookup.put(type.id, type);
        }
    }

    public static LabyrinthMapType get(int value) {
        return lookup.get(value);
    }
    //endregion
}
