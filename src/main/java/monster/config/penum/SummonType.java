package monster.config.penum;

import java.util.HashMap;
import java.util.Map;

public enum SummonType {
    HEROIC_SUMMON(1), // done
    BASIC_SUMMON(2), // done
    FRIEND_SUMMON(3), // done
    HERO_STAR5(4),
    HERO_STAR5_FOREST(5),
    HERO_STAR5_SHADOW(6),
    HERO_STAR5_FORTRESS(7),
    HERO_STAR5_ABYSS(8),
    HERO_STAR5_LIGHT(9),
    HERO_STAR5_DARK(10),
    HERO_STAR4(11),
    HERO_STAR3(12),
    HERO_STAR4_FOREST(13),
    HERO_STAR4_SHADOW(14),
    HERO_STAR4_FORTRESS(15),
    HERO_STAR4_ABYSS(16),
    HERO_STAR4_LIGHT(17),
    HERO_STAR4_DARK(18),

    FRAGMENT_ORANGE(19),
    FRAGMENT_RED(20),
    FRAGMENT_RED_EXCLUSIVE(21),
    FRAGMENT_GREEN(22),
    FRAGMENT_PURPLE(23),

    PROPHET_ORB_FORTRESS(24), // done
    PROPHET_ORB_FOREST(25), // done
    PROPHET_ORB_DARK_LIGHT(26), // done
    PROPHET_ORB_ABYSS(27), // done
    PROPHET_ORB_SHADOW(28), // done
    REPLACE_4STAR_SHADOW(29), // done
    REPLACE_4STAR_FORTRESS(30), // done
    REPLACE_4STAR_ABYSS(31), // done
    REPLACE_4STAR_FOREST(32), // done
    REPLACE_5STAR_SHADOW(33), // done
    REPLACE_5STAR_FORTRESS(34), // done
    REPLACE_5STAR_ABYSS(35), // done
    REPLACE_5STAR_FOREST(36), // done
    EVENT_HEROIC_SUMMON(37), // done
    HERO_GOD(38), // done
    FRAGMENT_ORANGE_EXCLUSIVE(39),
    HERO_GOD_DARK(40),
    HERO_GOD_LIGHT(41),

    HERO_NEW_42(42),
    HERO_NEW_43(43),
    HERO_NEW_44(44),
    HERO_NEW_45(45),
    HERO_NEW_46(46),
    HERO_NEW_47(47),
    HERO_NEW_48(48),
    HERO_NEW_49(49),
    HERO_NEW_50(50),
    HERO_NEW_51(51),
    HERO_NEW_52(52),
    HERO_NEW_53(53),
    HERO_NEW_54(54),
    HERO_SS_L1(55), // Mảnh tướng SS - Ngẫu nhiên L1
    HERO_SS_L2(56), // Mảnh tướng SS - Ngẫu nhiên L2

    NO_SS_100_FORTRESS(64), // Mảnh tướng SS - khi quay 100 lần ko ra FORTRESS
    NO_SS_100_FOREST(65), // Mảnh tướng SS - khi quay 100 lần ko ra FOREST
    NO_SS_100_ABYSS(66), // Mảnh tướng SS - khi quay 100 lần ko ra ABYSS
    NO_SS_100_SHADOW(67); // Mảnh tướng SS - khi quay 100 lần ko ra SHADOW

    public int value;

    SummonType(int value) {
        this.value = value;
    }

    //region Lookup
    static Map<Integer, SummonType> lookUp = new HashMap<>();

    static {
        for (SummonType summon : values())
            lookUp.put(summon.value, summon);
    }

    public static SummonType get(int value) {
        return lookUp.get(value);
    }
    //endregion
}
