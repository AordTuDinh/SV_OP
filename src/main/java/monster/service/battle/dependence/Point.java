package monster.service.battle.dependence;

import com.google.gson.Gson;
import lombok.Getter;
import lombok.Setter;
import monster.config.CfgBattle;
import monster.service.battle.common.config.BattleEffectType;
import monster.service.battle.common.config.HeroType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Point {

    // Point int
    public static final int ATTACK = 0;
    public static final int ARMOR = 1;
    public static final int HP = 2;
    public static final int SPEED = 3;
    public static final int ANGER = 4;

    // Point percent
    public static final int SKILL_DAMAGE = 5;
    public static final int PRECISION = 6;
    public static final int BLOCK = 7;
    public static final int CRIT = 8;
    public static final int CRIT_DAMAGE = 9;
    public static final int ARMOR_BREAK = 10;
    public static final int CONTROL_IMMUNE = 11;
    public static final int REDUCE_DAMAGE = 12;
    public static final int HOLY_DAMAGE = 13;

    // More
    public static final int BASE_ATTACK = 14;
    public static final int BASE_ARMOR = 15;
    public static final int BASE_HP = 16;
    public static final int BASE_SPEED = 17;
    public static final int BASE_ANGER = 18;
    public static final int BASE_SKILL_DAMAGE = 19;
    public static final int BASE_PRECISION = 20;
    public static final int BASE_BLOCK = 21;
    public static final int BASE_CRIT = 22;
    public static final int BASE_CRIT_DAMAGE = 23;
    public static final int BASE_ARMOR_BREAK = 24;
    public static final int BASE_CONTROL_IMMUNE = 25;
    public static final int BASE_REDUCE_DAMAGE = 26;
    public static final int BASE_HOLY_DAMAGE = 27;
    //
    public static final int FIX_ATTACK = 30;
    public static final int FIX_HP = 31;
    public static final int FIX_SPEED = 32;
    //
    public static final int REVIVED = 33;
    public static final int IS_BOSS = 34;
    public static final int SPEC_ADD_DAMAGE_AGAINST_ASSASIN = 35;
    public static final int SPEC_ADD_DAMAGE_AGAINST_MAGE = 36;
    public static final int SPEC_ADD_DAMAGE_AGAINST_PRIEST = 37;
    public static final int SPEC_ADD_DAMAGE_AGAINST_RANGER = 38;
    public static final int SPEC_ADD_DAMAGE_AGAINST_WARRIOR = 39;
    public static final int SPEC_IMMUNE_SILENCE = 40;
    public static final int SPEC_IMMUNE_STONE = 41;
    public static final int SPEC_IMMUNE_STUN = 42;
    public static final int SPEC_IMMUNE_FREEZE = 43;
    public static final int SPEC_ADD_DAMAGE_AGAINST_BURN_FOE = 44;
    public static final int SPEC_ADD_DAMAGE_AGAINST_POISON_FOE = 45;
    public static final int SPEC_ADD_DAMAGE_AGAINST_BLOOD_FOE = 46;
    public static final int SPEC_ADD_DAMAGE_AGAINST_FREEZE_FOE = 47;
    public static final int SPEC_ADD_DAMAGE_AGAINST_STONE_FOE = 48;
    public static final int SPEC_ADD_DAMAGE_AGAINST_STUN_FOE = 49;
    //
    public static final int SPEC_CRIT_TIME_REDUCE = 50;
    public static final int SPEC_ATTACK_MORE_DAMAGE_IF_HIGH_HP = 51;
    /**
     * > 0 : tăng khả năng hồi máu
     * < 0 : giảm khả năng hồi máu
     */
    public static final int SPEC_MORE_HEAL = 52;
    public static final int SPEC_HEAL_LOST_HP_PER_ROUND = 53;
    public static final int SPEC_BUFF_ATK_PER_ROUND_ALIVE_HERO = 54;
    public static final int SPEC_REMOVE_BAD_EFFECT_PER_ROUND = 55;
    public static final int SPEC_HEAL_BY_CRIT_ATTACK = 56;
    public static final int SPEC_MORE_DAMAGE_NOT_CRIT = 57;
    public static final int SPEC_REDUCE_DAMAGE_A = 58; // giảm sát thương đốt, độc, chảy máu
    public static final int SPEC_IMMUNE_FEAR = 59;
    public static final int SPEC_ADD_DAMAGE_AGAINST_DEATH_MARK = 60; // tăng sát thương với đổi thủ bị tử ấn
    public static final int SPEC_CONTROL_IMMUNE_STUN = 61;
    public static final int SPEC_CONTROL_IMMUNE_FREEZE = 62;
    public static final int SPEC_CONTROL_IMMUNE_STONE = 63;
    public static final int SPEC_CONTROL_IMMUNE_FEAR = 64;

    public static final int SPEC_REDUCE_DAMAGE_WARRIOR = 65;
    public static final int SPEC_REDUCE_DAMAGE_MAGE = 66;
    public static final int SPEC_REDUCE_DAMAGE_RANGER = 67;
    public static final int SPEC_REDUCE_DAMAGE_ASSASSIN = 68;
    public static final int SPEC_REDUCE_DAMAGE_PRIEST = 69;

    public static final int SPEC_CHANCE_MORE_TURN_AFTER_ACTIVE_SKILL = 70;
    public static final int SPEC_HEAL_MAX_HP_BY_KILL = 71;
    public static final int SPEC_HUT_MAU = 72;
    public static final int SPEC_ATTACK_MORE_DAMAGE_IF_BELOW_HP = 73;
    public static final int SPEC_MORE_DAMAGE_KHAC_HE = 74;
    public static final int SPEC_REDUCE_DAMAGE_BACK_LINE_IF_FRONT_LINE_ALIVE = 75;
    public static final int SPEC_REDUCE_DAMAGE_FROM_DARK_LIGHT = 76;
    public static final int SPEC_REDUCE_DAMAGE_FROM_OTHER_FACTION = 77;
    public static final int SPEC_REDUCE_DAMAGE_BY_BELOW_LEVEL = 78;
    public static final int SPEC_IMMORTAL_FOREVER = 79;
    // Hồi nộ khi sử dụng kỹ năng -> round*1000 + số nộ thêm
    // 3025 -> hồi 25 nộ trong 3 lượt
    public static final int SPEC_ADD_ENERGY_WHEN_ACTIVE_SKILL = 80;
    public static final int SPEC_BASE_MORE_HEAL = 81;
    public static final int SPEC_CRIT_TIME_REDUCE2 = 82;
    public static final int SPEC_ADD_DAMAGE_AGAINST_DEATH_MARK_2 = 83; // tăng sát thương với đổi thủ bị tử ấn 2

    public static final int TOTAL_STEAL_ATTACK = 85;
    public static final int TOTAL_COPY_ATTACK = 86;
    public static final int TOTAL_COPY_ATTACK2 = 87;
    public static final int SPEC_MORE_DAMAGE = 88;

    public static final int SPEC_ADD_DAMAGE_AGAINST_FACTION_SHADOW = 89;
    public static final int SPEC_ADD_DAMAGE_AGAINST_FACTION_ABYSS = 90;
    public static final int SPEC_ADD_DAMAGE_AGAINST_FACTION_FORTRESS = 91;
    public static final int SPEC_ADD_DAMAGE_AGAINST_FACTION_FOREST = 92;
    public static final int SPEC_ADD_DAMAGE_AGAINST_FACTION_DARK = 93;
    public static final int SPEC_ADD_DAMAGE_AGAINST_FACTION_LIGHT = 94;

    public static final int ANTI_ARMOR_BREAK = 95;
    public static final int BASE_ANTI_ARMOR_BREAK = 96;

    public static final int LUC_THUC = 97;
    public static final int DODGE = 98; // né tránh sát thương (trừ các sát thương cuối lượt)

    static Map<String, Integer> mDamageAgainstClass = new HashMap<String, Integer>() {{
        put(HeroType.CLASS_ASSASSIN.name, SPEC_ADD_DAMAGE_AGAINST_ASSASIN);
        put(HeroType.CLASS_MAGE.name, SPEC_ADD_DAMAGE_AGAINST_MAGE);
        put(HeroType.CLASS_PRIEST.name, SPEC_ADD_DAMAGE_AGAINST_PRIEST);
        put(HeroType.CLASS_RANGER.name, SPEC_ADD_DAMAGE_AGAINST_RANGER);
        put(HeroType.CLASS_WARRIOR.name, SPEC_ADD_DAMAGE_AGAINST_WARRIOR);
    }};
    static Map<String, Integer> mDamageAgainstFaction = new HashMap<String, Integer>() {{
        put(HeroType.FACTION_SHADOW.name, SPEC_ADD_DAMAGE_AGAINST_FACTION_SHADOW);
        put(HeroType.FACTION_ABYSS.name, SPEC_ADD_DAMAGE_AGAINST_FACTION_ABYSS);
        put(HeroType.FACTION_FORTRESS.name, SPEC_ADD_DAMAGE_AGAINST_FACTION_FORTRESS);
        put(HeroType.FACTION_FOREST.name, SPEC_ADD_DAMAGE_AGAINST_FACTION_FOREST);
        put(HeroType.FACTION_DARK.name, SPEC_ADD_DAMAGE_AGAINST_FACTION_DARK);
        put(HeroType.FACTION_LIGHT.name, SPEC_ADD_DAMAGE_AGAINST_FACTION_LIGHT);
    }};

    static Map<BattleEffectType, Integer> mDamageAgainstEffect = new HashMap<BattleEffectType, Integer>() {{
        put(BattleEffectType.EFFECT_DOT_FIRE, SPEC_ADD_DAMAGE_AGAINST_BURN_FOE);
        put(BattleEffectType.EFFECT_DOT_POISON, SPEC_ADD_DAMAGE_AGAINST_POISON_FOE);
        put(BattleEffectType.EFFECT_DOT_BLOOD, SPEC_ADD_DAMAGE_AGAINST_BLOOD_FOE);
        put(BattleEffectType.EFFECT_FREEZE, SPEC_ADD_DAMAGE_AGAINST_FREEZE_FOE);
        put(BattleEffectType.EFFECT_STONE, SPEC_ADD_DAMAGE_AGAINST_STONE_FOE);
        put(BattleEffectType.EFFECT_STUN, SPEC_ADD_DAMAGE_AGAINST_STUN_FOE);
        put(BattleEffectType.EFFECT_DEATH_MARK, SPEC_ADD_DAMAGE_AGAINST_DEATH_MARK);
        put(BattleEffectType.EFFECT_DEATH_MARK_2, SPEC_ADD_DAMAGE_AGAINST_DEATH_MARK_2);
    }};

    @Setter
    @Getter
    private long startHp = -1, percentHp = -1, maxHp = -1;
    @Setter
    @Getter
    private float startHpPercent = -1; // 0 - 10000
    private int number = 100;
    long[] values = new long[number];

    public Point() {
//        values[ATTACK] = 1000;
//        values[ARMOR] = 300;
//        values[HP] = 0;
//        values[BASE_HP] = 0;
//        values[SPEED] = new Random().nextInt(200);
    }

    private void validateValues() {
        if (values.length < number) {
            long[] newValues = new long[number];
            for (int i = 0; i < values.length; i++) {
                newValues[i] = values[i];
            }
            values = newValues;
        }
    }

    public long getRealHp() {
        return startHp == -1 ? values[HP] : startHp;
    }

    public long getMaxHp() {
        return values[BASE_HP] < maxHp ? maxHp : values[BASE_HP];
    }

    public void setMaxHp(long maxHp) {
        if (this.maxHp < maxHp) this.maxHp = maxHp;
    }

    public long getPercentHp() {
        if (percentHp == -1) return 100;
        return percentHp;
    }

    public float getStartHpPercent() {
        if (startHpPercent == -1) return 100;
        return startHpPercent;
    }

    public long getRealPercentHp() {
        return percentHp;
    }

    public boolean isAlive() {
        if (startHp >= 0) return startHp > 0;
        if (startHpPercent >= 0) return startHpPercent > 0;
        return values[HP] > 0;
    }

    public void clear() {
        for (int i = 0; i < values.length; i++) values[i] = 0;
    }

    public void setBase() {
        for (int i = 0; i <= 13; i++) values[i + 14] = values[i];
        values[SPEC_BASE_MORE_HEAL] = values[SPEC_MORE_HEAL];
        values[BASE_ANTI_ARMOR_BREAK] = values[ANTI_ARMOR_BREAK];
    }

    public long get(int index) {
        if (index >= values.length) return 0;
        return values[index];
    }

    public void add(int index, long value) {
        values[index] += value;
        if (values[index] < 0) values[index] = 0;
    }

    public void set(int index, long value) {
        values[index] = value;
    }

    public long getMoreDamageAgainstClassAndFaction(String clazz, String faction) {
        return values[mDamageAgainstClass.get(clazz)] + values[mDamageAgainstFaction.get(faction)];
    }

    public long getMoreDamageAgainstEffect(BattleEffectType effect) {
        return values[mDamageAgainstEffect.get(effect)];
    }

    public long getAttack() {
        validateValues();
        long attack = values[ATTACK];
        attack -= CfgBattle.getOverCapStealAtk(values[BASE_ATTACK], values[TOTAL_STEAL_ATTACK]);
        attack -= CfgBattle.getOverCapCopyEnemyAtk(values[BASE_ATTACK], values[TOTAL_COPY_ATTACK]);
        attack -= CfgBattle.getOverCapCopyEnemyAtk2(values[BASE_ATTACK], values[TOTAL_COPY_ATTACK2]);

        if (attack < values[BASE_ATTACK] * BattleConfig.MAX_REDUCE_ATTACK)
            return (long) (values[BASE_ATTACK] * BattleConfig.MAX_REDUCE_ATTACK);
        return attack;
    }

    public long getArmor() {
        return values[ARMOR] < 0 ? 0 : values[ARMOR];
    }

    public long getHP() {
        return values[HP];
    }

    public long getSpeed() {
        return values[SPEED];
    }

    public long getAnger() {
        return values[ANGER];
    }

    public long getSkillDamage() {
        return values[SKILL_DAMAGE];
    }

    public long getPrecision() {
        return values[PRECISION];
    }

    public long getBlock() {
        return values[BLOCK];
    }

    public long getCrit() {
        return values[CRIT];
    }

    public long getCritDamage() {
        return values[CRIT_DAMAGE];
    }

    public long getArmorBreak() {
        return values[ARMOR_BREAK];
    }

    public long getAntiArmorBreak() {
        return values[ANTI_ARMOR_BREAK];
    }

    public long getControlImmune() {
        return values[CONTROL_IMMUNE];
    }

    public long getReduceDamage() {
        if (values[REDUCE_DAMAGE] > BattleConfig.MAX_REDUCE_DAMAGE) return BattleConfig.MAX_REDUCE_DAMAGE;
        return values[REDUCE_DAMAGE];
    }

    public long getReduceDamage(long addReduceDamage, boolean hasEffectPhaCam) {
        int maxReduceDamage = hasEffectPhaCam ? BattleConfig.MAX_REDUCE_DAMAGE + (int) (CfgBattle.config.skill.phacam * 1000) : BattleConfig.MAX_REDUCE_DAMAGE;
        if (values[REDUCE_DAMAGE] + addReduceDamage > maxReduceDamage)
            return maxReduceDamage;
        return values[REDUCE_DAMAGE] + addReduceDamage;
    }

    public long getHolyDamage() {
        return values[HOLY_DAMAGE];
    }

    public long addAttack(long attack) {
        values[ATTACK] += attack;
        return attack;
    }

    public long getMoreHeal() {
        return values[SPEC_MORE_HEAL];
    }

    public long addAttack(float addPercent) {
        long addValue = (int) (addPercent * values[BASE_ATTACK]);
        values[ATTACK] += addValue;
        return addValue;
    }

    public long addSpeed(int addValue) {
        values[SPEED] += addValue;
        return addValue;
    }

    public long addMoreHeal(int addValue) {
        values[SPEC_MORE_HEAL] += addValue;
        return addValue;
    }

    public long addSkillDamage(int addValue) {
        values[SKILL_DAMAGE] += addValue;
        return addValue;
    }

    public long addLongArmor(long addValue) {
        values[ARMOR] += addValue;
        return addValue;
    }

    public long addArmor(float addPercent) {
        long addValue = (int) (addPercent * values[BASE_ARMOR]);
        values[ARMOR] += addValue;
        return addValue;
    }

    public long addBlock(float value) {
//        long addValue = (int) (addPercent * values[BLOCK]);
        values[BLOCK] += value;
        if (values[BLOCK] < 0) values[BLOCK] = 0;
        return (long) value;
    }

    public long addPrecision(float addValue) {
//        int addValue = (int) (addPercent * values[PRECISION]);
        values[PRECISION] += addValue;
        if (values[PRECISION] < 0) values[PRECISION] = 0;
        return (long) addValue;
    }

    public void addArmorBreak(int addValue) {
        values[ARMOR_BREAK] += addValue;
    }

    public void addAntiArmorBreak(int addValue) {
        values[ANTI_ARMOR_BREAK] += addValue;
    }

    public void addCrit(int addValue) {
        values[CRIT] += addValue;
    }

    public void addCritDamage(int addValue) {
        values[CRIT_DAMAGE] += addValue;
    }

    public void addControlImmune(int addValue) {
        values[CONTROL_IMMUNE] += addValue;
    }

    public void reduceControlImmune(int addValue) {
        values[CONTROL_IMMUNE] -= addValue;
    }

    public void addReduceDamage(int addValue) {
        values[REDUCE_DAMAGE] += addValue;
    }

    public void addHolyDamage(int addValue) {
        values[HOLY_DAMAGE] += addValue;
    }

    public long addAnger(long addValue) {
        values[ANGER] += addValue;
        if (values[ANGER] < 0) values[ANGER] = 0;
        return addValue;
    }

    public long addHp(long addValue) {
        if (addValue > 0) {
            addValue += addValue * values[SPEC_MORE_HEAL] / 1000;
            if (addValue < 0) addValue = 0;
        }
        if (addValue < 0 && values[SPEC_IMMORTAL_FOREVER] > 0) return -1;

        values[HP] += addValue;
        if (values[HP] > values[BASE_HP]) values[HP] = values[BASE_HP];
        else if (values[HP] < 0) values[HP] = 0;
        return addValue;
    }

    public List<Float> getListValue() {
        List<Float> aFloat = new ArrayList<>();
        for (int i = 0; i < values.length; i++) aFloat.add((float) values[i]);
        return aFloat;
    }

    public boolean isHpBelow80Percent() {
        return values[HP] < values[BASE_HP] * 0.8;
    }

    public boolean isHpBelow50Percent() {
        return values[HP] < values[BASE_HP] * 0.5;
    }

    public boolean isHpBelow30Percent() {
        return values[HP] < values[BASE_HP] * 0.3;
    }

    public Point cloneInstance() {
        Point point = new Point();
        point.startHp = startHp;
        point.percentHp = percentHp;
        point.startHpPercent = startHpPercent;
        for (int i = 0; i < this.values.length; i++) {
            point.values[i] = values[i];
        }
        return point;
    }

    public long[] getValues() {
        return values;
    }

    public List<Long> getListValues() {
        List<Long> aLong = new ArrayList<>();
        for (long value : values) aLong.add(value);
        return aLong;
    }

    public String toStringBasic() {
        return String.format("atk=%s, armor=%s, hp=%s, armor=%s, armorbrk=%s, reduceDmg=%s, holy=%s",
                getAttack(), getArmor(), getHP(), getArmor(), getArmorBreak(), getReduceDamage(), getHolyDamage());
    }

    public String toString() {
        return new Gson().toJson(values);
    }

    public float percentHp() {
        if (values[HP] > values[BASE_HP]) return 100;
        if (values[BASE_HP] > 0)
            return (float) values[HP] * 100 / (float) values[BASE_HP];
        return 0;
    }

    public long percentHpLong() {
        if (values[HP] > values[BASE_HP]) return 100;
        if (values[BASE_HP] > 0) {
            long percent = (long) ((float) values[HP] * 100 / (float) values[BASE_HP]);
            if (percent == 0 && values[HP] > 0) percent = 1;
            return percent;
        }
        return 0;
    }

    public float percentHpFloat() {
        if (values[HP] > values[BASE_HP]) return 100;
        if (values[BASE_HP] > 0) {
            return ((float) values[HP] * 100 / (float) values[BASE_HP]);
        }
        return 0;
    }

    public boolean isRevived() {
        return values[REVIVED] != 0;
    }

    public int getRevived() {
        return (int) values[REVIVED];
    }

    public void copySpecialValue(Point point) {
        long[] newValues = point.getValues();
        int size = Math.min(newValues.length, values.length);
        for (int i = 0; i < size; i++) {
            if (values[i] < newValues[i]) values[i] = newValues[i];
        }
    }

}
