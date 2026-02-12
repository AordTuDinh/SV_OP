package monster.service.battle.common.config;

import java.util.*;

public enum TriggerType {
    SKILL(1),
    NORMAL_ATTACK(2),
    TAKE_DAMAGE(3),
    SELF_CRIT(4),
    TAKE_CRIT_DAMAGE(5),
    TAKE_SKILL_DAMAGE(6),
    SELF_BLOCK_DODGE(7),
    SELF_ATTACK_BLOCK_DODGE(8),
    ENEMY_BLOCK_DODGE(10),
    ALLY_CRIT(11),
    SELF_DIE(13),
    ENEMY_DIE(14),
    ALLY_DIE(15),
    HP_BELOW_30(16),
    HP_BELOW_50(17),
    HP_BELOW_80(18),
    IMMEDIATELY(23),
    ROUND_4(29),
    ROUND_6(33),
    ALLY_SKILL_ATTACK(34),
    ANY_SKILL_ATTACK(35),
    START_BATTLE(36),
    END_ROUND(37),
    START_ROUND(38),
    SELF_SKILL_ATTACK(39),
    ALLY_ATTACK_NORMAL_OR_SKILL(40),
    ;

    public int value;

    TriggerType(int value) {
        this.value = value;
    }

    static Map<Integer, TriggerType> lookup = new HashMap<>();

    static {
        for (TriggerType target : TriggerType.values()) lookup.put(target.value, target);
    }

    public static TriggerType get(Integer value) {
        return lookup.get(value);
    }

}

