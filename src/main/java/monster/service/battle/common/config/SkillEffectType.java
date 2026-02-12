package monster.service.battle.common.config;

import monster.service.battle.dependence.Point;

import java.util.*;

public enum SkillEffectType {
    COUNTER_ATTACK("addHurt"), // phản đòn
    ATTACK_ENEMY_POINT("enemyHurt"), // đánh theo chỉ số công của đối thủ
    COUNTER_ATTACK_2("addHurt2"), // phản đòn gây phản đòn
    COUNTER_ATTACK_BELOW_ARMOR("addHurtd"),
    ARMOR_BY_NUMBER("armNumber"),
    ARMOR_PER_LEVEL("armP"),
    ARMOR_PER_LEVEL_POS("armPos"),
    ATTACK_PER_LEVEL_NUMBER_BURN_ENEMY("atkPBurnEnemy"),
    ATTACK_PER_LEVEL("atkP"),
    ATTACK_PER_LEVEL2("atkP2"), // buff công của mục tiêu - max theo công của mình
    ATTACK_PER_LEVEL_POS("atkPos"),
    ARMOR_BREAK("brk"),
    ANTI_ARMOR_BREAK("antibrk"),
    CRITICAL_STRIKE_MARK("cImpress"),
    //    COUNTER_ATTACK("changeCombat"),
    ASSASSIN("ck"),
    ASSASSIN_POISON("ckDotPoison"),
    ASSASSIN_SILENCE("ckForbid"),
    ASSASSIN_ATTACK("ckHurt"),
    ASSASSIN_STONE("ckStone"),
    ASSASSIN_STUN("ckStun"),
    CRIT("crit"),
    CRIT_POS("critPos"),
    CRIT_TIME("critTime"),
    REDUCE_DAMAGE("decDmg"),
    DOT_BLOOD("dotBlood"),
    DOT_BLOOD_EXTRA_DAMAGE("dotBloodB"),
    DOT_FIRE("dotFire"),
    DOT_FIRE_EXTRA_DAMAGE("dotFireB"),
    DOT_POISON("dotPoison"),
    DOT_POISON_EXTRA_DAMAGE("dotPoisonB"),
    ANGER("energy"),
    ANGER_ENDROUND("energyEndRound"),
    LIGHTNING_MARK_SKEREI("fImpress"),
    SILENCE("forbid"), // câm lặng
    FEAR("fear"), // tàn phế
    IMMUNE_FEAR("fearless"),
    IMMUNE_SILENCE("forbidless"),
    GAIN_IMMUNE_CONTROL("free"),
    MAGE("fs"),
    MAGE_DOT_BLOOD("fsDotBlood"),
    MAGE_SILENCE("fsForbid"),
    MAGE_STUN("fsStun"),
    HEAL_BY_ATTACK("heal"),
    HEAL_BY_MAX_HP("healP"),
    PRECISION("hit"),
    PRECISION_POS("hitPos"),
    CONTINUE_HEAL("hot"), // hồi màu cuối lượt theo chỉ số công
    CONTINUE_HEAL_2("hot2"), // hồi máu cuối lượt theo chỉ số máu tối đa
    HP_PER_LEVEL("hpP"),
    HP_PER_LEVEL_POS("hpPos"),
    ATTACK("hurt"),
    ATTACK_BY_PERCENT_HP("hurtPercentHp"),
    ATTACK_NORMAL("danhthuong"),
    MORE_DAMAGE_IF_HIGHER_HP("hurtH"),
    FREEZE("ice"),
    EXTRA_DAMAGE_IF_FREEZE("iceB"),
    IMMUNE_FREEZE("iceless"),
    DOT_BLOOD_EXACT_DAMAGE("mdotBlood"), // TODO PET gây đốt không tính giáp
    DOT_POISON_EXACT_DAMAGE("mdotPoison"), // TODO PET gây đốt không tính giáp
    EXACT_DAMAGE("mhurt"), // TODO PET gây dam không tính giáp
    EXACT_DAMAGE_BY_HERO("trueHpHurt"), // TODO HERO gây dam không tính giáp
    DODGE_BLOCK("miss"),
    DODGE_BLOCK_POS("missPos"),
    PRIEST("ms"),
    PRIEST_SILENCE("msForbid"),
    PRIEST_ATTACK("msHurt"), // extra damage to priest
    PRIEST_STUN("msStun"), // stun if priest
    WATCHER_MARK_MORE_DAMAGE_TAKEN("oImpress"),
    DAMAGE_PERCENT_MAX_HP_ABOVE_CONDITION("phurt"),
    DAMAGE_PERCENT_MAX_HP_BELOW_CONDITION("phurtH"),
    ROUND_MARK_DAMAGE("rImpress"),
    ROUND_MARK_DAMAGE2("rImpress2"),
    REVIVE("revive"),
    STEAL_ARMOR("siphonArm"),
    STEAL_ATTACK("siphonAtk"),
    HEAL_HP_FROM_DAMAGE("siphonHp"),
    SKILL_DAMAGE_NUMBER_BURN_ENEMY("sklPBurnEnemy"),
    SKILL_DAMAGE("sklP"),
    SPEED("spd"),
    STONE("stone"),
    EXTRA_DAMAGE_IF_STONE("stoneB"),
    IMMUNE_STONE("stoneless"),
    STUN("stun"),
    EXTRA_DAMAGE_IF_STUN("stunB"),
    STUN_IF_BELOW_HP("stunH"),
    IMMUNE_STUN("stunless"),
    HOLY_DAMAGE("trueAtk"),
    WEAKEN("weak"),
    RANGER("yx"),
    RANGER_ATKP("yxAtkP"),
    RANGER_DOT_BLOOD("yxDotBlood"), // extra bleed damage to ranger
    RANGER_ATTACK("yxHurt"),
    RANGER_STUN("yxStun"),

    WARRIOR("zs"),
    WARRIOR_ARMP("zsArmP"),
    WARRIOR_FIRE("zsDotFire"), // extra burning damage to warrior
    WARRIOR_SILENCE("zsForbid"),
    WARRIOR_ATTACK("zsHurt"),
    WARRIOR_ICE("zsIce"),
    WARRIOR_STUN("zsStun"), //  stun if warrior

    FRONT_DOT_BLOOD("frontDotBlood"), // chảy máu nếu hàng trước
    BACK_CRIT_TIME("backCritTime"), // sát thương chí mạng nếu hàng sau
    HEAL_BY_BLOCK_DAMAGE("healBlock"), // hồi máu theo damage block
    DEATH_MARK("deathMark"), // khắc dấu tử ấn
    DEATH_MARK_2("deathMark2"), // khắc dấu tử ấn 2
    DEATH_MARK_B("deathMarkB"), // đánh vào tử ấn đau hơn
    DEATH_MARK_B2("deathMarkB2"), // đánh vào tử ấn đau hơn 2

    POINT_CRIT_TIME_REDUCE("critTimeReduce"),
    POINT_CRIT_TIME_REDUCE2("critTimeReduce2"),
    POINT_ATTACK_MORE_DAMAGE_IF_HIGH_HP("atkMoreDamageIfHighHp"),
    POINT_MORE_HEAL("moreHeal"),
    POINT_HEAL_LOST_HP_PER_ROUND("healLostHpPerRound"),
    POINT_BUFF_ATK_PER_ROUND_ALIVE_HERO("buffAtkPerRoundAliveHero"),
    POINT_REMOVE_BAD_EFFECT_PER_ROUND("removeBadEffectPerRound"),
    POINT_HEAL_BY_CRIT_ATTACK("healByCritAtk"),
    POINT_MORE_DAMAGE_NOT_CRIT("moreDamageNotCrit"),
    POINT_REDUCE_DAMAGE_A("reduceDamageA"), // giảm sát thương đốt, độc, chảy máu
    IMMORTAL("immortal"), // bất tử
    IMMORTAL2("immortal2"), // bất tử 2
    IMMORTAL_BY_OPP_TURN("immortalByOppTurn"), // bất tử
    END_ROUND_SKILL("endRoundSkill"), // sub skill at end round
    ENERGY_SEAL("energySeal"), // khiên năng lượng
    ENERGY_SEAL_2("energySeal2"), // khiên năng lượng 2
    ENERGY_SEAL_3("energySeal3"), // khiên năng lượng 3
    COPY_ENEMY_ATTACK("copyEnemyAtk"), // copy công đối thủ
    REMOVE_BAD_EFFECT("removeBadEffect"), // xóa tất cả hiệu ứng bất lượi
    REMOVE_BAD_EFFECT2("removeBadEffect2"), // xóa tất cả hiệu ứng bất lượi + các hiệu ứng debuff
    MORE_TURN_AFTER_ACTIVE_SKILL("moreTurnAfterActiveSkill"), // thêm lượt sau khi sử dụng kỹ năng
    TRUY_SAT("truysat"), // thêm lượt sau khi sử dụng kỹ năng
    SUY_NHUOC("suynhuoc"), // thêm lượt sau khi sử dụng kỹ năng
    DIVIDE_DEC_DAME("divideDecDame"),// chia đều giảm sát thương cùng hàng
    COUNTER_SHEILD("counterShield"),// hiệu ứng khiên
    COPY_ENEMY_ATTACK2("copyEnemyAtk2"), // copy công đối thủ
    IMMORTAL_ENEMY_DARK_LIGHT_FACTION("immortalWithDarkLight"), // Bất tử trong đội hình có hệ hiếm
    IMMORTAL_ENEMY_NORMAL_FACTION("immortalWithNormalFaction"), // Bất từ trong đội hình có hệ thường

    BRK_PER_LEVEL_NUMBER_STONE_ENEMY("brkStoneEnemy"), //buff phá giáp theo số tướng bị hóa đá
    ANGER_PER_STONE_ENEMY("energyPStoneEnemy"), // buff nộ theo số tướng bị hóa đá
    SPD_PER_STONE_ENEMY("spdPStoneEnemy"), // buff tốc theo số tướng bị hóa đá
    STONE_ATK_EXACT_DAMAGE("stoneAtk"),//thêm sát thương lên địch bị hóa đá
    ATTACK_PER_LEVEL_NUMBER_STONE_ENEMY("atkPStoneEnemy"), // buff atk theo số tướng bị hóa đá
    HP_PER_LEVEL_NUMBER_STONE_ENEMY("hpStoneEnemy"), // buff hp theo số tướng bị hóa đá
    REDUCE_CONTROL_IMMUNE("freeReduce"),// giảm chỉ số miễn chống
    ATTACK_FRONT_LINE_ALLY("atkFrontLineAlly"), // tấn công 1 đồng đội hàng trước
    ATTACK_FRONT_LINE_ALLY2("atkFrontLineAlly2"), // tấn công 1 đồng đội hàng trước
    STEAL_HP_3_ROUND("stealHp3Round"), // tấn công 1 đồng đội hàng trước
    CAM_LO("camlo"), //có 70% cơ hội hồi sinh cho người có dấu ấn với 80% máu. Cam Lộ không cộng dồn và không tương tác với các tướng có nội tại hồi sinh)
    HURT_DEC_ENEMY_LIVE("hurtDivideEnemyLive"),// chia đều sát thương cho số tướng còn sống
    LOAN_KHONG("loankhong"),// loạn không -> khá loạn
    HOANG_LOAN("hoangloan"), // giảm % nhận hồi nộ từ mọi nguồn
    // Something new skills
    BUFF_POINT("buffpoint"),// buff chỉ số -> pointIndex
    BUFF_POINT_X_FACTION("buffpointXFaction"), //  buff chỉ số x theo số tướng hệ -> pointIndex, num1 là hệ gì
    ATTACK_PER_LEVEL_NUMBER_CONTROL_ENEMY("atkPControlEnemy"),//tăng dame theo số tướng bi khống chế
    SKILL_PER_LEVEL_NUMBER_CONTROL_ENEMY("sklPControlEnemy"),//tăng sát thương kĩ năng khi địch bị khống chế
    MAX_DAMAGE_SUFFER_BY_HP("maxDamageSufferByHp"), // damage tối đa chịu đựng theo máu tối đa
    REMOVE_1BAD_EFFECT("remove1BadEffect"), // Xóa 1 hiệu ứng bất lợi
    REMOVE_1GOOD_EFFECT("remove1GoodEffect"), // Xóa 1 hiệu ứng có lợi
    REMOVE_1BAD_MARK("remove1BadMark"), // Xóa 1 hiệu ứng bất lợi
    PHA_CAM("phacam"), //  tăng % giới hạn giảm sát thương tối đa
    REDUCE_DAMAGE_FROM_NORMAL_ATTACK("reduceDamageNormalAttack"), // giảm % damage từ đòn đánh thường
    REDUCE_DAMAGE_FROM_ACTIVE_SKILL("reduceDamageActiveSkill"), // giảm % damage từ đòn đánh nộ
    DOT_MAX_HP("dotmaxHP"), // đốt theo máu tối đa của địch
    DOT_ENERGY("dotEnergy"), // đốt theo điểm nộ con lại
    DODGE("dodge"), // né tránh sát thương (trừ các sát thương cuối lượt)
    ENERGY_SILENCE_FEAR("energySilenceFear"), // Nếu mục tiêu trên 100 nộ gây câm lặng mục tiêu, nếu mục tiêu dưới 100 nộ gây Tàn Phế
    MARK_THEO_DOI("theodoi"),
    DE_BUFF_HURT("debuffHurt"),
    ENERGY_HURT("energyHurt"),
    BONUS_HURT("bonusHurt"),
    COUNTER_MARK("counterMark"),
    LOST_HP_HURT("lostHpHurt"), // gây damage theo công của bản thân và máu mất của đối thủ
    DICH_BENH("dichbenh"), // cuối lượt gây damage theo máu tối đa của queen
    ;

    public String value;

    SkillEffectType(String value) {
        this.value = value;
    }

    public static List<SkillEffectType> aBuff = Arrays.asList(STUN, ASSASSIN_STUN, MAGE_STUN, PRIEST_STUN, RANGER_STUN, WARRIOR_STUN,
            STUN_IF_BELOW_HP,
            SILENCE, ASSASSIN_SILENCE, PRIEST_SILENCE, WARRIOR_SILENCE,
            FREEZE, WARRIOR_ICE,
            STONE, ASSASSIN_STONE,
            WARRIOR_ARMP,
            RANGER_ATKP,
            HOANG_LOAN,
            POINT_CRIT_TIME_REDUCE, POINT_CRIT_TIME_REDUCE2, POINT_REDUCE_DAMAGE_A,
            ATTACK_PER_LEVEL2, ATTACK_PER_LEVEL, ARMOR_PER_LEVEL, HP_PER_LEVEL, SPEED, REDUCE_DAMAGE, ARMOR_BREAK, CRIT, CRIT_TIME, ANGER, GAIN_IMMUNE_CONTROL, PRECISION, DODGE_BLOCK, SKILL_DAMAGE, ARMOR_BY_NUMBER, ANTI_ARMOR_BREAK,
            ATTACK_PER_LEVEL_POS, CRIT_POS, HP_PER_LEVEL_POS, PRECISION_POS, HOLY_DAMAGE,
            HEAL_BY_ATTACK, HEAL_BY_MAX_HP, HEAL_HP_FROM_DAMAGE, STEAL_ATTACK, STEAL_ARMOR, CONTINUE_HEAL, CONTINUE_HEAL_2, HEAL_BY_BLOCK_DAMAGE, POINT_MORE_HEAL,
            DOT_FIRE, DOT_POISON, DOT_BLOOD, ROUND_MARK_DAMAGE, ROUND_MARK_DAMAGE2, WEAKEN, CRITICAL_STRIKE_MARK, DOT_BLOOD_EXACT_DAMAGE, DOT_POISON_EXACT_DAMAGE, WATCHER_MARK_MORE_DAMAGE_TAKEN,
            DOT_BLOOD_EXTRA_DAMAGE, DOT_FIRE_EXTRA_DAMAGE, DOT_POISON_EXTRA_DAMAGE, FRONT_DOT_BLOOD,
            LIGHTNING_MARK_SKEREI, WARRIOR_FIRE, RANGER_DOT_BLOOD, MAGE_DOT_BLOOD,
            DEATH_MARK, DEATH_MARK_2, DEATH_MARK_B, DEATH_MARK_B2,
            REVIVE, IMMORTAL, IMMORTAL2, IMMORTAL_ENEMY_DARK_LIGHT_FACTION, IMMORTAL_ENEMY_NORMAL_FACTION, IMMORTAL_BY_OPP_TURN,
            ATTACK_PER_LEVEL_NUMBER_BURN_ENEMY, SKILL_DAMAGE_NUMBER_BURN_ENEMY, ANGER_ENDROUND,
            FEAR, IMMUNE_FEAR, END_ROUND_SKILL,
            ASSASSIN_POISON,
            ENERGY_SEAL, ENERGY_SEAL_2, ENERGY_SEAL_3, COPY_ENEMY_ATTACK, REMOVE_BAD_EFFECT, REMOVE_BAD_EFFECT2, COPY_ENEMY_ATTACK2, BUFF_POINT, BUFF_POINT_X_FACTION,
            TRUY_SAT, SUY_NHUOC, DIVIDE_DEC_DAME, COUNTER_SHEILD,
            ATTACK_PER_LEVEL_NUMBER_STONE_ENEMY, STONE_ATK_EXACT_DAMAGE,
            ATTACK_FRONT_LINE_ALLY, ATTACK_FRONT_LINE_ALLY2, STEAL_HP_3_ROUND, REDUCE_CONTROL_IMMUNE,
            ATTACK_PER_LEVEL_NUMBER_CONTROL_ENEMY, SKILL_PER_LEVEL_NUMBER_CONTROL_ENEMY, ANGER_PER_STONE_ENEMY, SPD_PER_STONE_ENEMY,
            CAM_LO, LOAN_KHONG, MAX_DAMAGE_SUFFER_BY_HP, REMOVE_1BAD_EFFECT, REMOVE_1BAD_MARK, REMOVE_1GOOD_EFFECT,
            PHA_CAM, REDUCE_DAMAGE_FROM_ACTIVE_SKILL, REDUCE_DAMAGE_FROM_NORMAL_ATTACK,
            DOT_MAX_HP, DOT_ENERGY, DODGE, ENERGY_SILENCE_FEAR, MARK_THEO_DOI, COUNTER_MARK, DICH_BENH);

    public static Map<String, List<SkillEffectType>> mBuffByClass = new HashMap<>();
    public static Map<SkillEffectType, BattleEffectType> lookupBattleEffect = new HashMap<>();

    public static Map<String, Integer> mEffectPointIndexByClass = new HashMap<String, Integer>() {{
        put(WARRIOR_ARMP.value, Point.ARMOR);
        put(RANGER_ATKP.value, Point.ATTACK);
    }};

    public static Map<String, Integer> mEffectPointIndex = new HashMap<String, Integer>() {{
        put(ATTACK_PER_LEVEL.value, Point.ATTACK);
        put(ARMOR_PER_LEVEL.value, Point.ARMOR);
        put(HP_PER_LEVEL.value, Point.HP);
        put(SPEED.value, Point.SPEED);
        put(REDUCE_DAMAGE.value, Point.REDUCE_DAMAGE);
        put(ARMOR_BREAK.value, Point.ARMOR_BREAK);
        put(ANTI_ARMOR_BREAK.value, Point.ANTI_ARMOR_BREAK);
        put(CRIT.value, Point.CRIT);
        put(CRIT_TIME.value, Point.CRIT_DAMAGE);
        put(ANGER.value, Point.ANGER);
        put(SKILL_DAMAGE.value, Point.SKILL_DAMAGE);
        put(GAIN_IMMUNE_CONTROL.value, Point.CONTROL_IMMUNE);
        put(PRECISION.value, Point.PRECISION);
        put(HOLY_DAMAGE.value, Point.HOLY_DAMAGE);
        put(DODGE_BLOCK.value, Point.BLOCK);
        //
        put(ATTACK_PER_LEVEL_POS.value, Point.ATTACK);
        put(CRIT_POS.value, Point.CRIT);
        put(HP_PER_LEVEL_POS.value, Point.HP);
        put(PRECISION_POS.value, Point.PRECISION);
        put(ARMOR_PER_LEVEL_POS.value, Point.ARMOR);
        put(DODGE_BLOCK_POS.value, Point.BLOCK);

        //
        put(ASSASSIN.value, Point.SPEC_ADD_DAMAGE_AGAINST_ASSASIN);
        put(MAGE.value, Point.SPEC_ADD_DAMAGE_AGAINST_MAGE);
        put(PRIEST.value, Point.SPEC_ADD_DAMAGE_AGAINST_PRIEST);
        put(RANGER.value, Point.SPEC_ADD_DAMAGE_AGAINST_RANGER);
        put(WARRIOR.value, Point.SPEC_ADD_DAMAGE_AGAINST_WARRIOR);
        put(IMMUNE_SILENCE.value, Point.SPEC_IMMUNE_SILENCE);
        put(IMMUNE_FEAR.value, Point.SPEC_IMMUNE_FEAR);
        put(IMMUNE_STONE.value, Point.SPEC_IMMUNE_STONE);
        put(IMMUNE_STUN.value, Point.SPEC_IMMUNE_STUN);
        put(IMMUNE_FREEZE.value, Point.SPEC_IMMUNE_FREEZE);
        put(DOT_FIRE_EXTRA_DAMAGE.value, Point.SPEC_ADD_DAMAGE_AGAINST_BURN_FOE);
        put(DOT_POISON_EXTRA_DAMAGE.value, Point.SPEC_ADD_DAMAGE_AGAINST_POISON_FOE);
        put(DOT_BLOOD_EXTRA_DAMAGE.value, Point.SPEC_ADD_DAMAGE_AGAINST_BLOOD_FOE);
        put(EXTRA_DAMAGE_IF_STUN.value, Point.SPEC_ADD_DAMAGE_AGAINST_STUN_FOE);
        put(EXTRA_DAMAGE_IF_STONE.value, Point.SPEC_ADD_DAMAGE_AGAINST_STONE_FOE);
        put(EXTRA_DAMAGE_IF_FREEZE.value, Point.SPEC_ADD_DAMAGE_AGAINST_FREEZE_FOE);
        put(DEATH_MARK_B.value, Point.SPEC_ADD_DAMAGE_AGAINST_DEATH_MARK);
        put(DEATH_MARK_B2.value, Point.SPEC_ADD_DAMAGE_AGAINST_DEATH_MARK_2);
        put(STONE_ATK_EXACT_DAMAGE.value, Point.SPEC_ADD_DAMAGE_AGAINST_STONE_FOE);
        //
        put(POINT_CRIT_TIME_REDUCE.value, Point.SPEC_CRIT_TIME_REDUCE);
        put(POINT_CRIT_TIME_REDUCE2.value, Point.SPEC_CRIT_TIME_REDUCE2);
        put(POINT_ATTACK_MORE_DAMAGE_IF_HIGH_HP.value, Point.SPEC_ATTACK_MORE_DAMAGE_IF_HIGH_HP);
        put(POINT_MORE_HEAL.value, Point.SPEC_MORE_HEAL);
        put(POINT_HEAL_LOST_HP_PER_ROUND.value, Point.SPEC_HEAL_LOST_HP_PER_ROUND);
        put(POINT_BUFF_ATK_PER_ROUND_ALIVE_HERO.value, Point.SPEC_BUFF_ATK_PER_ROUND_ALIVE_HERO);
        put(POINT_REMOVE_BAD_EFFECT_PER_ROUND.value, Point.SPEC_REMOVE_BAD_EFFECT_PER_ROUND);
        put(POINT_HEAL_BY_CRIT_ATTACK.value, Point.SPEC_HEAL_BY_CRIT_ATTACK);
        put(POINT_MORE_DAMAGE_NOT_CRIT.value, Point.SPEC_MORE_DAMAGE_NOT_CRIT);
        put(POINT_REDUCE_DAMAGE_A.value, Point.SPEC_REDUCE_DAMAGE_A);
        //
        put(MORE_TURN_AFTER_ACTIVE_SKILL.value, Point.SPEC_CHANCE_MORE_TURN_AFTER_ACTIVE_SKILL);
        put(DODGE.value, Point.DODGE);
    }};

    //region lookup
    static Map<String, SkillEffectType> lookup = new HashMap<>();

    static {
        for (SkillEffectType target : SkillEffectType.values()) lookup.put(target.value, target);

        mBuffByClass.put(HeroType.CLASS_ASSASSIN.name, Arrays.asList(ASSASSIN_ATTACK, ASSASSIN_POISON, ASSASSIN_SILENCE, ASSASSIN_STONE, ASSASSIN_STUN));
        mBuffByClass.put(HeroType.CLASS_MAGE.name, Arrays.asList(MAGE_DOT_BLOOD, MAGE_SILENCE, MAGE_STUN));
        mBuffByClass.put(HeroType.CLASS_PRIEST.name, Arrays.asList(PRIEST_STUN, PRIEST_ATTACK, PRIEST_SILENCE));
        mBuffByClass.put(HeroType.CLASS_RANGER.name, Arrays.asList(RANGER_ATKP, RANGER_ATTACK, RANGER_DOT_BLOOD, RANGER_STUN));
        mBuffByClass.put(HeroType.CLASS_WARRIOR.name, Arrays.asList(WARRIOR_ARMP, WARRIOR_ATTACK, WARRIOR_FIRE, WARRIOR_ICE, WARRIOR_SILENCE, WARRIOR_STUN));
        mBuffByClass.put("", new ArrayList<>());
        mBuffByClass.forEach((key, values) -> mBuffByClass.get("").addAll(values));

        setLookupBattleEffect(BattleEffectType.EFFECT_STUN, Arrays.asList(STUN, STUN_IF_BELOW_HP, ASSASSIN_STUN, MAGE_STUN, RANGER_STUN, WARRIOR_STUN, PRIEST_STUN));
        setLookupBattleEffect(BattleEffectType.EFFECT_SILENCE, Arrays.asList(SILENCE, ASSASSIN_SILENCE, MAGE_SILENCE, WARRIOR_SILENCE, PRIEST_SILENCE));
        setLookupBattleEffect(BattleEffectType.EFFECT_STONE, Arrays.asList(STONE, ASSASSIN_STONE));
        setLookupBattleEffect(BattleEffectType.EFFECT_FREEZE, Arrays.asList(FREEZE, WARRIOR_ICE));
        setLookupBattleEffect(BattleEffectType.EFFECT_FEAR, Arrays.asList(FEAR));
        setLookupBattleEffect(BattleEffectType.BUFF_ARMOR, Arrays.asList(WARRIOR_ARMP));
    }

    static void setLookupBattleEffect(BattleEffectType effect, List<SkillEffectType> skillEffects) {
        skillEffects.forEach(value -> lookupBattleEffect.put(value, effect));
    }

    public static SkillEffectType get(String value) {
        return lookup.get(value);
    }

    public static BattleEffectType getBattleEffect(SkillEffectType effectType) {
        return lookupBattleEffect.get(effectType);
    }

    public static Integer buffPointIndex(String value, String clazz) {
        if (mEffectPointIndex.containsKey(value)) return mEffectPointIndex.get(value);
        if (mBuffByClass.get(clazz).contains(lookup.get(value))) {
            return mEffectPointIndexByClass.get(value);
        }
        return null;
    }
    //endregion


}

