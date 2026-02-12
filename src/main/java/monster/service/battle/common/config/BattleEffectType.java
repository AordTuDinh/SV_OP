package monster.service.battle.common.config;

import monster.service.battle.dependence.Point;

import java.util.*;

public enum BattleEffectType {
    BUFF_ATTACK(1, Point.ATTACK),
    BUFF_ARMOR(2, Point.ARMOR),
    BUFF_HP(3),
    BUFF_SPEED(4, Point.SPEED),
    BUFF_ANGER(5),
    BUFF_SKILL_DAMAGE(6, Point.SKILL_DAMAGE),
    BUFF_PRECISION(7, Point.PRECISION),
    BUFF_BLOCK(8, Point.BLOCK),
    BUFF_CRIT(9, Point.CRIT),
    BUFF_CRIT_DAMAGE(10, Point.CRIT_DAMAGE),
    BUFF_ARMOR_BREAK(11, Point.ARMOR_BREAK),
    BUFF_CONTROL_IMMUNE(12, Point.CONTROL_IMMUNE),
    BUFF_REDUCE_DAMAGE(13, Point.REDUCE_DAMAGE),
    BUFF_HOLY_DAMAGE(14, Point.HOLY_DAMAGE),
    BUFF_MORE_HEAL(15, Point.SPEC_MORE_HEAL),
    BUFF_ANTI_ARMOR_BREAK(16, Point.ANTI_ARMOR_BREAK),

    EFFECT_STUN(50),
    EFFECT_SILENCE(51),
    EFFECT_DOT_FIRE(52),
    EFFECT_DOT_BLOOD(53),
    EFFECT_DOT_POISON(54),
    EFFECT_EXTRA_BURNING(55), // Gây thêm sát thương nếu địch bị thiêu đốt
    EFFECT_EXTRA_BLEED(56), // Gây thêm sát thương nếu địch bị chảy máu
    EFFECT_EXTRA_POISON(67), // Gây thêm sát thương nếu địch bị trúng độc
    EFFECT_ROUND_MARK(58),
    EFFECT_LIGHTNING_MARK_SKEREI(59),
    EFFECT_STONE(60),
    EFFECT_REVIVE(61),
    EFFECT_FREEZE(62),
    EFFECT_CRITICAL_STRIKE_MARK(63),
    EFFECT_WATCHER_MARK_MORE_DAMAGE_TAKEN(64),
    EFFECT_CONTINUE_HEAL(65),
    EFFECT_WEAKEN(66),
    EFFECT_EXACT_DOT_FIRE(67),
    EFFECT_EXACT_DOT_BLOOD(68),
    EFFECT_EXACT_DOT_POISON(69),
    EFFECT_IMMORTAL(70),
    EFFECT_DEATH_MARK(71),
    EFFECT_ANGER_END_ROUND(72),
    EFFECT_FEAR(73),
    EFFECT_SKILL_END_ROUND(74),
    EFFECT_ENERGY_SEAL(75),
    EFFECT_TRUY_SAT(76),
    EFFECT_SUY_NHUOC(77),
    EFFECT_COUNTER_SHIELD(78),
    EFFECT_IMMORTAL_BY_OPP_TURN(79),
    EFFECT_ENERGY_SEAL_2(83),
    EFFECT_KILLER(84),
    EFFECT_ATTACK_FRONT_LINE_ALLY(85),
    EFFECT_CRIT_TIME_REDUCE2(86, Point.SPEC_CRIT_TIME_REDUCE2),
    EFFECT_HOANG_LOAN(87),
    EFFECT_MAX_DAMAGE_SUFFER(88),
    ATTACK_BLOCK(100),
    EFFECT_EXTRA_STONE(101), // Gây thêm sát thương nếu địch bị hóa đá
    EFFECT_CAM_LO(102),
    EFFECT_LOAN_KHONG(103),
    EFFECT_ROUND_MARK2(104),
    EFFECT_PHA_CAM(105),
    EFFECT_REDUCE_DAMAGE_NORMAL_ATTACK(106),
    EFFECT_REDUCE_DAMAGE_ACTIVE_SKILL(107),
    EFFECT_MARK_THEO_DOI(108),
    EFFECT_ATTACK_FRONT_LINE_ALLY2(109),
    EFFECT_ENERGY_SEAL_3(110),
    EFFECT_DEATH_MARK_2(111),
    EFFECT_COUNTER_MARK(112),
    EFFECT_DICH_BENH(113),
    EFFECT_IMMORTAL2(114),
    ;

    public int value, pointIndex = -1;
    public int baseIndex = -1;

    BattleEffectType(int value) {
        this.value = value;
    }

    BattleEffectType(int value, int pointIndex) {
        this.value = value;
        this.pointIndex = pointIndex;
        this.baseIndex = pointIndex + 14;
    }

    //region lookup
    public static List<Integer> aIndexEffect = new ArrayList<>();
    public static List<BattleEffectType> aCCEffect = Arrays.asList(EFFECT_STUN, EFFECT_SILENCE, EFFECT_STONE, EFFECT_FREEZE, EFFECT_FEAR);
    public static List<BattleEffectType> aEffectDamageByRound = Arrays.asList(EFFECT_DOT_FIRE, EFFECT_DOT_POISON, EFFECT_DOT_BLOOD);
    public static List<BattleEffectType> aEffectExactDamageByRound = Arrays.asList(EFFECT_EXACT_DOT_FIRE, EFFECT_EXACT_DOT_BLOOD, EFFECT_EXACT_DOT_POISON);
    public static List<BattleEffectType> aEffectExtra = Arrays.asList(EFFECT_DOT_FIRE, EFFECT_DOT_POISON, EFFECT_DOT_BLOOD, EFFECT_STUN, EFFECT_STONE, EFFECT_FREEZE, EFFECT_DEATH_MARK, EFFECT_DEATH_MARK_2);
    public static List<BattleEffectType> aBadEffect = Arrays.asList(
            EFFECT_STUN, EFFECT_SILENCE, EFFECT_DOT_FIRE, EFFECT_DOT_BLOOD, EFFECT_DOT_POISON,
            EFFECT_STONE, EFFECT_FREEZE,
            EFFECT_EXACT_DOT_FIRE, EFFECT_EXACT_DOT_BLOOD, EFFECT_EXACT_DOT_POISON, EFFECT_LOAN_KHONG
    );
    public static List<BattleEffectType> aDebuffEffect = Arrays.asList(
            BUFF_ATTACK, BUFF_ARMOR, BUFF_SPEED, BUFF_ANGER, BUFF_SKILL_DAMAGE, BUFF_PRECISION,
            BUFF_BLOCK, BUFF_CRIT, BUFF_CRIT_DAMAGE, BUFF_ARMOR_BREAK, BUFF_CONTROL_IMMUNE,
            BUFF_REDUCE_DAMAGE, BUFF_HOLY_DAMAGE, BUFF_MORE_HEAL, BUFF_ANTI_ARMOR_BREAK);
    public static List<BattleEffectType> aBadMark = Arrays.asList(
            EFFECT_ROUND_MARK, EFFECT_DEATH_MARK, EFFECT_DEATH_MARK_2, EFFECT_WATCHER_MARK_MORE_DAMAGE_TAKEN, EFFECT_LOAN_KHONG, EFFECT_SUY_NHUOC, EFFECT_TRUY_SAT,
            EFFECT_FEAR, EFFECT_WEAKEN, EFFECT_ANGER_END_ROUND, EFFECT_CRITICAL_STRIKE_MARK, EFFECT_LIGHTNING_MARK_SKEREI, EFFECT_HOANG_LOAN,
            EFFECT_MARK_THEO_DOI
    );

    public static List<BattleEffectType> aGoodEffect = Arrays.asList(
            BUFF_ATTACK, BUFF_ARMOR, BUFF_SPEED, BUFF_SKILL_DAMAGE, BUFF_PRECISION, BUFF_BLOCK,
            BUFF_CRIT, BUFF_CRIT_DAMAGE, BUFF_ARMOR_BREAK, BUFF_CONTROL_IMMUNE, BUFF_REDUCE_DAMAGE, BUFF_HOLY_DAMAGE, BUFF_MORE_HEAL,
            EFFECT_EXTRA_BURNING, EFFECT_EXTRA_BLEED, EFFECT_EXTRA_POISON,
            EFFECT_ENERGY_SEAL, EFFECT_ENERGY_SEAL_2, EFFECT_COUNTER_SHIELD
    );

    static Map<Integer, BattleEffectType> lookup = new HashMap<>();

    static {
        for (BattleEffectType target : BattleEffectType.values()) {
            lookup.put(target.value, target);
            if (target.pointIndex >= 0) aIndexEffect.add(target.value);
        }
        aIndexEffect.remove(new Integer(BUFF_HP.value));
        aIndexEffect.remove(new Integer(BUFF_ANGER.value));
    }

    public static BattleEffectType get(int value) {
        return lookup.get(value);
    }

    public static boolean isBuffIndex(int value) {
        return aIndexEffect.contains(value);
    }
    //endregion
}

