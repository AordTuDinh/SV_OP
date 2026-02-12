package monster.service.battle.common.config;

import java.util.HashMap;
import java.util.Map;

public enum TargetType {
    SELF(1),
    ALLY_ALL(3),
    ALLY_LOWEST_HP(4),
    ALLY_FRONT_LINE(9),
    ALLY_BACK_LINE(10),
    ENEMY_NEAREST(11),
    ENEMY_ALL(12),
    ENEMY_LOWEST_HP(13),
    ENEMY_FRONT_LINE(18),
    ENEMY_BACK_LINE(19),
    ALLY_ANY(20),
    ALLY_ANY_FRONT_LINE(22),
    ALLY_ANY_BACK_LINE(23),
    ENEMY_ANY(24),
    ENEMY_ANY_BACK_LINE(26),
    ENEMY_WHO_ATTACK(27),
    ENEMY_WAS_ATTACKED(28),
    ENEMY_WHO_CRIT_ME(29),
    ENEMY_WAS_CRIT(30),
    ALLY_SAME_ROW(31),
    ENEMY_HIGHEST_HP(32),
    ALLY_NLOWEST_HP(33),
    ENEMY_NLOWEST_HP(34),
    KILL_ENEMY(35),
    ENEMY_NHIGHEST_ANGER(36),
    ENEMY_NHIGHEST_ATTACK(37),
    ENEMY_A_HIGHEST_ATTACK_AND_RANDOM(38),
    ENEMY_ANY_FRONT_LINE(39),
    ANY_ALLIES_NOT_SEFT(40),
    ALLY_NHIGHEST_ATTACK(41),
    ;

    public int value;

    TargetType(int value) {
        this.value = value;
    }

    static Map<Integer, TargetType> lookup = new HashMap<>();

    static {
        for (TargetType target : TargetType.values()) lookup.put(target.value, target);
    }

    public static TargetType get(int value) {
        return lookup.get(value);
    }
}

