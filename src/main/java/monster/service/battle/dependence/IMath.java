package monster.service.battle.dependence;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import grep.helper.GUtil;
import grep.helper.GsonUtil;
import grep.log.Logs;
import monster.config.*;
import monster.dao.mapping.*;
import monster.dao.mapping.main.*;
import monster.object.MyUser;
import monster.object.PointDescArtifactEntity;
import monster.object.PointDescHeroEntity;
import monster.service.battle.common.AMode;
import monster.service.battle.common.config.BattleEffectType;
import monster.service.battle.common.config.HeroType;
import monster.service.battle.common.config.SkillEffectType;
import monster.service.battle.common.config.TriggerType;
import monster.service.battle.common.entity.HeroBattleEntity;
import monster.service.battle.common.entity.SkillEntity;
import monster.service.battle.common.entity.proto.AttackInfoEntity;
import monster.service.resource.ResArtifact;
import monster.service.resource.ResHero;
import monster.service.resource.ResItem;
import monster.service.resource.ResTreasure;

import java.util.*;

public class IMath {

    public static final int CRIT_NORMAL = 0, CRIT_TRUE = 1, CRIT_FALSE = 2;

    private static final int OFFSET_PERCENT = 100, OFFSET_PERCENT_FOR_POINT = 200;

    public static long noNegative(long number) {
        return number < 0 ? 0 : number;
    }

    /**
     * - end round
     * - by percent hp
     *
     * @return
     */
    public static long calculateSpecDamage(AMode mode, HeroBattleEntity atkHero, HeroBattleEntity defHero, long attack) {
        int level = defHero.levelCalculate == 0 ? defHero.level : defHero.levelCalculate;
        float armorMitigation = (float) defHero.point.getArmor() / (180 + 20 * level);
        if (armorMitigation > 0.8f) armorMitigation = 0.8f;
        long damageTaken = (long) (attack * (1f - defHero.point.getReduceDamage(getMoreDamageReduce(atkHero, defHero), defHero.effectController.contain(BattleEffectType.EFFECT_PHA_CAM)) / 1000f) * (1f - armorMitigation));
        if (defHero != null && mode.battleType.isPvp()) {
            damageTaken = reduceDamageLucThuc(defHero, damageTaken);
        }
        if (damageTaken < 0) damageTaken = 1;
        return damageTaken;
    }

    /**
     * @param mode
     * @param atkInfo
     * @param atkHero
     * @param defHero
     * @param attack
     * @param shouldCrit 0 normal, 1 là forceCrit, 2 là forceNoCrit
     * @return
     */
    public static Object[] calculateBattleDamage(AMode mode, AttackInfoEntity atkInfo, HeroBattleEntity atkHero, HeroBattleEntity defHero, long attack, int shouldCrit) {
        Point point = defHero.point;
        boolean isCrit = false, isKhacHe = HeroType.isKhacHe(atkHero.faction, defHero.faction);
        boolean isBlock = false;
        double morePrecision = isKhacHe ? 0.15 : 0;
        int level = defHero.levelCalculate == 0 ? defHero.level : defHero.levelCalculate;
        float armorMitigation = (float) point.getArmor() / (180 + 20 * level);
        if (armorMitigation > 0.8f) armorMitigation = 0.8f;

        long damageTaken = (int) (attack
                * (1f - point.getReduceDamage(getMoreDamageReduce(atkHero, defHero), defHero.effectController.contain(BattleEffectType.EFFECT_PHA_CAM)) / 1000f)
                * ((1f - armorMitigation * (1f - noNegative(atkHero.point.getArmorBreak() - defHero.point.getAntiArmorBreak()) / 1000f)) + 0.7f * noNegative(atkHero.point.getHolyDamage()) / 1000));

        // Passive Skill không gây crit
        if (!atkInfo.isPassiveSkill() && shouldCrit != 2) {
            if (shouldCrit == 1 || mode.nextRand() < atkHero.point.getCrit()) {
                int strikeMarkValue = defHero.effectController.countBattleEffect(BattleEffectType.EFFECT_CRITICAL_STRIKE_MARK);
                isCrit = true;
                long damageCrit1 = (long) (damageTaken * 0.5f);
                long damageCrit2 = (long) (damageTaken * strikeMarkValue / 1000);
                long damageCrit3 = (long) (damageTaken * 2 * (float) noNegative(atkHero.point.getCritDamage()) / 1000);
                if (defHero.point.get(Point.SPEC_CRIT_TIME_REDUCE2) > 0) {
                    damageCrit3 = (long) (damageCrit3 * ((float) (1000 - defHero.point.get(Point.SPEC_CRIT_TIME_REDUCE2)) / 1000));
                    if (damageCrit3 < 0) damageCrit3 = 0;
                }
                damageTaken += damageCrit1 + damageCrit2 + damageCrit3;
            }
        }
        if (isKhacHe) {
            damageTaken += damageTaken * (0.3 + 0.3 * atkHero.point.get(Point.SPEC_MORE_DAMAGE_KHAC_HE) / 1000);
        }

        if (isBlock || (mode.nextRand() < point.getBlock() - (atkHero.point.getPrecision() + atkHero.point.getPrecision() * morePrecision))) {
            damageTaken = damageTaken * 7 / 10;
            isBlock = true;
        }

        if (atkHero.point.getPrecision() > point.getBlock()) {
            damageTaken += damageTaken * (atkHero.point.getPrecision() - point.getBlock()) / 4000;
        }
        long moreDamage = 0;
        // E skill: thêm sát thương nếu không chí mạng
        if (!isCrit && atkHero.point.get(Point.SPEC_MORE_DAMAGE_NOT_CRIT) > 0) {
            moreDamage += damageTaken * atkHero.point.get(Point.SPEC_MORE_DAMAGE_NOT_CRIT) / 1000;
        }
        if (atkHero.point.get(Point.SPEC_MORE_DAMAGE) > 0) {
            moreDamage += damageTaken * atkHero.point.get(Point.SPEC_MORE_DAMAGE) / 1000;
        }
        // E skill: gây thêm sát thương với đối thủ máu cao hơn
        if (atkInfo.skillIndex != 2) {
            if (atkHero.point.getHP() < defHero.point.getHP() && atkHero.point.get(Point.SPEC_ATTACK_MORE_DAMAGE_IF_HIGH_HP) > 0) {
                moreDamage += damageTaken * atkHero.point.get(Point.SPEC_ATTACK_MORE_DAMAGE_IF_HIGH_HP) / 1000;
            }
            if (atkHero.point.getHP() > defHero.point.getHP() && atkHero.point.get(Point.SPEC_ATTACK_MORE_DAMAGE_IF_BELOW_HP) > 0) {
                moreDamage += damageTaken * atkHero.point.get(Point.SPEC_ATTACK_MORE_DAMAGE_IF_BELOW_HP) / 1000;
            }
        }
        damageTaken += moreDamage;
        // E skill: giảm damage chí mạng
        if (isCrit && defHero.point.get(Point.SPEC_CRIT_TIME_REDUCE) > 0) {
            damageTaken -= damageTaken * defHero.point.get(Point.SPEC_CRIT_TIME_REDUCE) / 1000;
        }

        //Giảm dame do chêch lệch point lục thức giữa 2 tướng
        if (mode.battleType.isPvp()) {
            damageTaken = reduceDamageLucThuc(defHero, damageTaken);
        }

        if (damageTaken <= 0) {
            damageTaken = 1;
        }
        return new Object[]{isCrit, isBlock, isKhacHe, damageTaken};
    }

    public static long reduceDamageLucThuc(HeroBattleEntity defHero, long damageTaken) {
//        long value = defHero.point.get(Point.LUC_THUC) - atkHero.point.get(Point.LUC_THUC);
//        if (value < 0) return damageTaken;
//        return Math.max(damageTaken - value, (long) (damageTaken * 0.3f));
        return defHero.lucthuc <= 0 ? damageTaken : Math.max(damageTaken - defHero.lucthuc, (long) (damageTaken * 0.3f));
    }

    public static long getMoreDamageReduce(HeroBattleEntity atkHero, HeroBattleEntity defHero) {
        long totalReduce = 0;
        if (atkHero != null && defHero != null) {
            switch (atkHero.clazz) {
                case CLASS_WARRIOR:
                    totalReduce += defHero.point.get(Point.SPEC_REDUCE_DAMAGE_WARRIOR);
                    break;
                case CLASS_MAGE:
                    totalReduce += defHero.point.get(Point.SPEC_REDUCE_DAMAGE_MAGE);
                    break;
                case CLASS_RANGER:
                    totalReduce += defHero.point.get(Point.SPEC_REDUCE_DAMAGE_RANGER);
                    break;
                case CLASS_ASSASSIN:
                    totalReduce += defHero.point.get(Point.SPEC_REDUCE_DAMAGE_ASSASSIN);
                    break;
                case CLASS_PRIEST:
                    totalReduce += defHero.point.get(Point.SPEC_REDUCE_DAMAGE_PRIEST);
                    break;
            }
            // Giảm sát thương khi tướng công hệ gì
            if (atkHero.faction == HeroType.FACTION_DARK || atkHero.faction == HeroType.FACTION_LIGHT) {
                totalReduce += defHero.point.get(Point.SPEC_REDUCE_DAMAGE_FROM_DARK_LIGHT);
            } else {
                totalReduce += defHero.point.get(Point.SPEC_REDUCE_DAMAGE_FROM_OTHER_FACTION);
            }
            // Giảm sát thương theo cấp độ chênh lệch
            if (atkHero.level > defHero.level) {
                totalReduce += (atkHero.level - defHero.level) * defHero.point.get(Point.SPEC_REDUCE_DAMAGE_BY_BELOW_LEVEL);
            }
        }
        // Giảm sát thương khi có tướng hàng trước
        if (defHero != null) {
            if (defHero.isBackLine() && defHero.hasFrontLineAlive()) {
                totalReduce += defHero.point.get(Point.SPEC_REDUCE_DAMAGE_BACK_LINE_IF_FRONT_LINE_ALIVE);
            }
        }

        return totalReduce;
    }

    public static int HP_WEIGHT_7 = 80;
    public static int ATTACK_WEIGHT_7 = 30;

    public static int HP_WEIGHT_8 = 45;
    public static int ATTACK_WEIGHT_8 = 13;

    public static int HP_WEIGHT_9 = 45;
    public static int ATTACK_WEIGHT_9 = 13;

    public static double getRatioHP(ResHeroEntity resHero, int star, int tier) {

        double attackPassive = getPassiveAtkPoint(resHero, star, tier);
        double hpPassive = getPassiveHpPoint(resHero, star, tier);

        double ratioHP = ((resHero.getHpScaleOrigin() * hpPassive) / 6 / ((resHero.getHpScaleOrigin() * hpPassive) / 6 + resHero.getAttackScaleOrigin() * attackPassive)) / 100;
        return ratioHP;

    }

    public static double getRatioAttack(ResHeroEntity resHero, int star, int tier) {

        double attackPassive = getPassiveAtkPoint(resHero, star, tier);
        double hpPassive = getPassiveHpPoint(resHero, star, tier);

        double ratioAttack = (resHero.getAttackScaleOrigin() * attackPassive / ((resHero.getHpScaleOrigin() * hpPassive) / 6 + resHero.getAttackScaleOrigin() * attackPassive)) / 100;
        return ratioAttack;

    }

    public static double getGrowHP7(ResHeroEntity resHero, int tier) {
        return 1 + HP_WEIGHT_7 * getRatioHP(resHero, 6, tier);
    }

    public static double getGrowAttack7(ResHeroEntity resHero, int tier) {
        return 1 + ATTACK_WEIGHT_7 * getRatioAttack(resHero, 6, tier);
    }

    public static double getGrowHP8(ResHeroEntity resHero, int tier) {
        //7->8
        return getGrowHP7(resHero, tier) * (1 + HP_WEIGHT_8 * getRatioHP(resHero, 7, tier));
    }

    public static double getGrowAttack8(ResHeroEntity resHero, int tier) {
        //7->8
        return getGrowAttack7(resHero, tier) * (1 + ATTACK_WEIGHT_8 * getRatioAttack(resHero, 7, tier));
    }

    public static double getGrowHP9(ResHeroEntity resHero, int tier) {
        //8->9
        return getGrowHP8(resHero, tier) * (1 + HP_WEIGHT_9 * getRatioHP(resHero, 8, tier));
    }

    public static double getGrowAttack9(ResHeroEntity resHero, int tier) {
        //8->9
        return getGrowAttack8(resHero, tier) * (1 + ATTACK_WEIGHT_9 * getRatioAttack(resHero, 8, tier));
    }

    public static void calculateBaseHeroPoint(int heroId, Point heroPoint, int tier, int star, int level) {
        heroPoint.clear();
        ResHeroEntity resHero = ResHero.getHero(heroId);
        heroPoint.set(Point.ATTACK, (int) (CfgHero.config.tierPointScale[tier] * (level + 9) * resHero.getAttackScaleOrigin()));
        heroPoint.set(Point.ARMOR, (int) ((level + 9) * resHero.getArmorScaleOrigin()));
        heroPoint.set(Point.HP, (int) (CfgHero.config.tierPointScale[tier] * (level + 9) * resHero.getHpScaleOrigin()));
        heroPoint.set(Point.SPEED, (int) (Math.pow(1.08, CfgHero.config.tierSpeedScale[tier]) * ((level - 1) * 2 + resHero.getSpeedOrigin())));
        if (star > 6) {
            double growHp = 1;
            double growAttack = 1;
            if (star == 7) {
                growHp = getGrowHP7(resHero, tier);
                growAttack = getGrowAttack7(resHero, tier);
            } else if (star == 8) {
                growHp = getGrowHP8(resHero, tier);
                growAttack = getGrowAttack8(resHero, tier);
            } else if (star == 9) {
                growHp = getGrowHP9(resHero, tier);
                growAttack = getGrowAttack9(resHero, tier);
            } else if (star == 10) { // do IH buff máu của tướng 10 sao
                growHp = 1.17f;
            } else if (star > 10) {
                growHp = 1.17f;

                float eGrowAtk = CfgHero.config.eGrowAtk;
                float eGrowHp = CfgHero.config.eGrowHp;
                if (ResHero.mEGrow.containsKey(heroId)) {
                    eGrowAtk = ResHero.mEGrow.get(heroId).getGrowAtk();
                    eGrowHp = ResHero.mEGrow.get(heroId).getGrowHp();
                }
                for (int i = 0; i < (star - 10); i++) {
                    growAttack *= eGrowAtk;
                    growHp *= eGrowHp;
                }
            }

            heroPoint.set(Point.ATTACK, (int) (heroPoint.getAttack() * growAttack));
            heroPoint.set(Point.HP, (int) (heroPoint.getHP() * growHp));
        }
//        heroPoint.set(Point.SKILL_DAMAGE, (int) (resHero.getSkillDamageOrigin() * 10));
//        heroPoint.set(Point.PRECISION, (int) (resHero.getPrecisionOrigin() * 10));
//        heroPoint.set(Point.BLOCK, (int) (resHero.getBlockOrigin() * 10));
//        heroPoint.set(Point.CRIT, (int) (resHero.getCritOrigin() * 10));
//        heroPoint.set(Point.CRIT_DAMAGE, (int) (resHero.getCritDamageOrigin() * 10));
//        heroPoint.set(Point.ARMOR_BREAK, (int) (resHero.getArmorBreakOrigin() * 10));
//        heroPoint.set(Point.CONTROL_IMMUNE, (int) (resHero.getControlImmuneOrigin() * 10));
//        heroPoint.set(Point.REDUCE_DAMAGE, (int) (resHero.getReduceDamageOrigin() * 10));
//        heroPoint.set(Point.HOLY_DAMAGE, (int) (resHero.getHolyDamageOrigin() * 10));
        heroPoint.setBase();
    }

    public static void calculateBaseHeroPoint(UserHeroEntity uHero) {
        int heroKey = uHero.getHeroId();
        int tier = uHero.getTier();
        int star = uHero.getStar();
        int level = uHero.getLevel();
        Point heroPoint = uHero.getPoint();
        calculateBaseHeroPoint(heroKey, heroPoint, tier, star, level);
    }

    public static void calculateBaseHeroPointForClone(UserHeroCloneEntity uHeroOpp) {
        int heroKey = uHeroOpp.getHeroId();
        int tier = uHeroOpp.getTier();
        int star = uHeroOpp.getStar();
        int level = uHeroOpp.getLevel();
        Point heroPoint = uHeroOpp.getPoint();
        calculateBaseHeroPoint(heroKey, heroPoint, tier, star, level);
    }

    private static Map<Integer, float[]> mPassive = new HashMap<>();

    private static float getPassiveAtkPoint(ResHeroEntity resHero, int star, int tier) {
        return getPassivePoint(resHero, star, tier)[0];
    }

    private static float getPassiveHpPoint(ResHeroEntity resHero, int star, int tier) {
        return getPassivePoint(resHero, star, tier)[1];
    }

    private static float[] getPassivePoint(ResHeroEntity resHero, int star, int tier) {
        if (mPassive.containsKey(key(resHero.getId(), star, tier))) {
            return mPassive.get(key(resHero.getId(), star, tier));
        }
        List<SkillEntity> aSkill = resHero.getSkills(star, tier);
        aSkill.remove(0);
        float atkPassive = 1;
        float hpPassive = 1;
        for (SkillEntity skill : aSkill) {
            if (skill.effect != null && skill.trigger == TriggerType.IMMEDIATELY.value)
                for (SkillEntity.SkillEffect effect : skill.effect) {
                    if (effect.type.equals(SkillEffectType.ATTACK_PER_LEVEL.value)) {
                        atkPassive *= effect.num;
                    }
                    if (effect.type.equals(SkillEffectType.HP_PER_LEVEL.value)) {
                        hpPassive *= effect.num;
                    }
                }

            if (skill.effect2 != null && skill.trigger == TriggerType.IMMEDIATELY.value)
                for (SkillEntity.SkillEffect effect : skill.effect2) {
                    if (effect.type.equals(SkillEffectType.ATTACK_PER_LEVEL.value)) {
                        atkPassive *= effect.num;
                    }
                    if (effect.type.equals(SkillEffectType.HP_PER_LEVEL.value)) {
                        hpPassive *= effect.num;
                    }
                }
        }
        mPassive.put(resHero.getId(), new float[]{atkPassive, hpPassive});
        return mPassive.get(resHero.getId());
    }

    public static long getPower(Point point) {
        return point.get(Point.BASE_ATTACK) + point.get(Point.BASE_ARMOR) + point.get(Point.BASE_HP) / 6;
    }

    public static long getPower(long atk, long armor, long hp) {
        return atk + armor + hp / 6;
    }

    public static long getPetPower(UserPetEntity pet) {
        return pet.getLevel() * 3000
                + (pet.getPassive1() + pet.getPassive2() + pet.getPassive3() + pet.getPassive4()) * 2286
                + pet.getRune1() + pet.getRune2() * 6 + pet.getRune3();
    }

    public static void main(String[] args) {
        long total = 0;
        long[] a = {285888, 1823, 7225005, 254460, 1764, 7386959, 327424, 1913, 7360032, 218382, 1764, 7511331, 210481, 1674, 7094014, 303257, 1794, 7165929};
        for (int i = 0; i < a.length; i += 3) {
            total += getPower(a[i], a[i + 1], a[i + 2]);
        }
        System.out.println(total);
    }

    public static int checkBonusFormation(List<HeroBattleEntity> team) {
        if (true) return checkNewBonusFormation(team);

        int[] countFaction = new int[7];
        team.stream().filter(HeroBattleEntity::isHero).forEach(hero -> countFaction[hero.faction.value]++);
        CfgBuffTeam.BuffInfo buffInfo = CfgBuffTeam.getPointDesc(countFaction);
        if (buffInfo != null) {
            PointDescArtifactEntity pointDesc = buffInfo.buff;
            team.stream().filter(HeroBattleEntity::isHero).forEach(hero -> {
                for (int index = 0; index < pointDesc.point.length; index += 2) {
                    int pointIndex = pointDesc.point[index], value = pointDesc.point[index + 1];
                    if (pointIndex >= OFFSET_PERCENT) {
                        pointIndex -= OFFSET_PERCENT;
                        hero.point.add(pointIndex, (int) (hero.point.get(pointIndex) * value / 1000f));
                    } else {
                        hero.point.add(pointIndex, value);
                    }
                }
            });
            return buffInfo.id;
        }
        return 0;
    }

    public static int checkNewBonusFormation(List<HeroBattleEntity> team) {
        int[] countFaction = new int[7];
        team.stream().filter(HeroBattleEntity::isHero).forEach(hero -> countFaction[hero.faction.value]++);
        float[] cfgBonusHp = new float[]{2, 5, 8, 11, 14, 18};
        float[] cfgBonusAtk = new float[]{1.5f, 3.5f, 5.5f, 7.5f, 9.5f, 12};
        float cfgDamageReduce = 20f, cfgControlImmune = 40;

        float totalBonusHp = 0, totalBonusAtk = 0;
        for (int i = 0; i < countFaction.length; i++) {
            if (countFaction[i] > 0) {
                totalBonusHp += cfgBonusHp[countFaction[i] - 1];
                totalBonusAtk += cfgBonusAtk[countFaction[i] - 1];
            }
        }
        float totalDamageReduce = (countFaction[1] + countFaction[2] + countFaction[3] + countFaction[4]) * cfgDamageReduce;
        float totalControlImmune = (countFaction[5] + countFaction[6]) * cfgControlImmune;

        for (HeroBattleEntity hero : team) {
            if (hero.isHero()) {
                hero.point.add(Point.HP, (int) (hero.point.getHP() * totalBonusHp / 100));
                hero.point.add(Point.ATTACK, (int) (hero.point.getAttack() * totalBonusAtk / 100));
                hero.point.add(Point.REDUCE_DAMAGE, (long) totalDamageReduce);
                hero.point.add(Point.CONTROL_IMMUNE, (long) totalControlImmune);
            }
        }

        return 0;
    }

    //region calculate hero point
    public static void calculate(MyUser mUser, UserHeroEntity uHero, List<Integer> skillIds) {
        try {
            float[] addPercent = new float[]{1f, 1f, 1f, 1f};
            Point heroPoint = uHero.getPoint();
            int heroKey = uHero.getHeroId();
            int heroId = uHero.getId();
            long[] basePoint = new long[2];

            // Tính các chỉ số base của user khi chưa lắp phụ kiện
            calculateBaseHeroPoint(uHero.getHeroId(), heroPoint, uHero.getTier(), uHero.getStar(), uHero.getLevel());
            basePoint[0] = heroPoint.getAttack();
            basePoint[1] = heroPoint.getHP();

            // đồ đeo vào người
            if (uHero.getItem() != null) calculateItemPoint(uHero, addPercent);
            // kỹ năng bang
            if (mUser != null)
                calculateClanSkillPoint(heroKey, heroPoint, mUser.getCache().getUserClan(mUser), addPercent);
            calculateSkill(uHero, addPercent, skillIds);

            for (int i = 0; i < addPercent.length; i++) {
                if (addPercent[i] > 1) heroPoint.set(i, (long) (heroPoint.get(i) * addPercent[i]));
            }
            uHero.setAddPercent(addPercent);

            // trang bị đặc thù
            calculateSpecialItem(heroPoint, uHero.getLevelEnhance(), uHero.getTierUpgrade(), basePoint);
            // void level
            calculateVoidLevel(heroPoint, uHero.getHeroVoid());
            //đồ nội thất
            if (mUser != null) {
                calculateInteriorItem(heroId, heroKey, heroPoint, mUser, addPercent);
                calculateInteriorCollection(heroId, heroKey, heroPoint, mUser, addPercent);
                calculateAlbum(heroKey, heroPoint, mUser, addPercent);
            }

            heroPoint.setBase();
            heroPoint.set(Point.BASE_ANGER, 100);
        } catch (Exception ex) {
            Logs.error(String.format("userId=%s, heroId=%s, id=%s", uHero.getUserId(), uHero.getHeroId(), uHero.getId()));
            throw ex;
        }
    }

    public static void calculateClone(MyUser mUser, UserHeroCloneEntity uHeroClone, List<Integer> skillIds) {
        try {
            float[] addPercent = new float[]{1f, 1f, 1f, 1f};
            Point heroPoint = uHeroClone.getPoint();
            int heroKey = uHeroClone.getHeroId();
            int heroId = uHeroClone.getId();
            long[] basePoint = new long[2];

            // Tính các chỉ số base của user khi chưa lắp phụ kiện
            calculateBaseHeroPointForClone(uHeroClone);
            basePoint[0] = uHeroClone.getPoint().getAttack();
            basePoint[1] = uHeroClone.getPoint().getHP();

            // đồ đeo vào người
            if (uHeroClone.getItem() != null) calculateItemPointForClone(uHeroClone, addPercent);

            // kỹ năng bang
            if (mUser != null)
                calculateClanSkillPoint(heroKey, heroPoint, mUser.getCache().getUserClan(mUser), addPercent);

            calculateSkillForClone(uHeroClone, addPercent, skillIds);

            for (int i = 0; i < addPercent.length; i++) {
                if (addPercent[i] > 1) heroPoint.set(i, (long) (heroPoint.get(i) * addPercent[i]));
            }
            uHeroClone.setAddPercent(addPercent);

            // trang bị đặc thù
            calculateSpecialItem(heroPoint, uHeroClone.getLevelEnhance(), uHeroClone.getTierUpgrade(), basePoint);
            // void level
            calculateVoidLevel(heroPoint, uHeroClone.getHeroVoid());
            //đồ nội thất
            if (mUser != null) {
                calculateInteriorItem(heroId, heroKey, heroPoint, mUser, addPercent);
                calculateInteriorCollection(heroId, heroKey, heroPoint, mUser, addPercent);
                calculateAlbum(heroKey, heroPoint, mUser, addPercent);
            }

            heroPoint.setBase();
            heroPoint.set(Point.BASE_ANGER, 100);
        } catch (Exception ex) {
            Logs.error(String.format("userId=%s, heroId=%s, id=%s", uHeroClone.getUserId(), uHeroClone.getHeroId(), uHeroClone.getId()));
            throw ex;
        }
    }

    private static void calculateClanSkillPoint(int heroKey, Point heroPoint, UserClanEntity uClan, float[] addPercent) {
        if (uClan == null) return;

        HeroType heroClass = ResHero.getHero(heroKey).getHeroClass();
        int classIndex = CfgClanSkill.mClassToIndex.get(heroClass);
        { // Skill 1
            try {
                JsonArray arrLevel = GsonUtil.parseJsonArray(uClan.getSkills()).get(classIndex).getAsJsonArray();
                PointDescArtifactEntity pointDesc = CfgClanSkill.getBuffPoint(classIndex, arrLevel);
                if (pointDesc != null) buffPointDesc(heroKey, heroPoint, pointDesc, addPercent);
            } catch (Exception ex) {
                Logs.error(String.format("calculateClanSkill heroId=%s -> %s", heroKey, GUtil.exToString(ex)));
            }
        }

        /**
         * skill 2
         * Stun Freeze Petrify Twine
         */
        {
            try {
                JsonArray arrLevel = GsonUtil.parseJsonArray(uClan.getSkills2()).get(classIndex).getAsJsonArray();
                List<Integer> pointIndex = null;
                switch (heroClass) {
                    case CLASS_WARRIOR:
                        pointIndex = Arrays.asList(Point.SPEC_REDUCE_DAMAGE_MAGE, Point.SPEC_REDUCE_DAMAGE_RANGER, Point.SPEC_REDUCE_DAMAGE_ASSASSIN, Point.SPEC_REDUCE_DAMAGE_PRIEST);
                        break;
                    case CLASS_MAGE:
                        pointIndex = Arrays.asList(Point.SPEC_REDUCE_DAMAGE_WARRIOR, Point.SPEC_REDUCE_DAMAGE_RANGER, Point.SPEC_REDUCE_DAMAGE_ASSASSIN, Point.SPEC_REDUCE_DAMAGE_PRIEST);
                        break;
                    case CLASS_RANGER:
                        pointIndex = Arrays.asList(Point.SPEC_REDUCE_DAMAGE_WARRIOR, Point.SPEC_REDUCE_DAMAGE_MAGE, Point.SPEC_REDUCE_DAMAGE_ASSASSIN, Point.SPEC_REDUCE_DAMAGE_PRIEST);
                        break;
                    case CLASS_ASSASSIN:
                        pointIndex = Arrays.asList(Point.SPEC_REDUCE_DAMAGE_WARRIOR, Point.SPEC_REDUCE_DAMAGE_MAGE, Point.SPEC_REDUCE_DAMAGE_RANGER, Point.SPEC_REDUCE_DAMAGE_PRIEST);
                        break;
                    case CLASS_PRIEST:
                        pointIndex = Arrays.asList(Point.SPEC_REDUCE_DAMAGE_WARRIOR, Point.SPEC_REDUCE_DAMAGE_MAGE, Point.SPEC_REDUCE_DAMAGE_RANGER, Point.SPEC_REDUCE_DAMAGE_ASSASSIN);
                        break;
                }
                if (pointIndex != null && pointIndex.size() == 4) {
                    heroPoint.set(pointIndex.get(0), arrLevel.get(0).getAsInt() * 10);
                    heroPoint.set(pointIndex.get(1), arrLevel.get(1).getAsInt() * 10);
                    heroPoint.set(pointIndex.get(2), arrLevel.get(2).getAsInt() * 10);
                    heroPoint.set(pointIndex.get(3), arrLevel.get(3).getAsInt() * 10);
                }
                heroPoint.set(Point.SPEC_CONTROL_IMMUNE_STUN, arrLevel.get(4).getAsInt() * 10);
                heroPoint.set(Point.SPEC_CONTROL_IMMUNE_FREEZE, arrLevel.get(5).getAsInt() * 10);
                heroPoint.set(Point.SPEC_CONTROL_IMMUNE_STONE, arrLevel.get(6).getAsInt() * 10);
                heroPoint.set(Point.SPEC_CONTROL_IMMUNE_FEAR, arrLevel.get(7).getAsInt() * 10);
            } catch (Exception ex) {
                Logs.error(String.format("calculateClanSkill2 heroId=%s -> %s", heroKey, GUtil.exToString(ex)));
            }
        }
    }

    private static void calculateSkill(UserHeroEntity uHero, float[] addPercent, List<Integer> skillIds) {
        ResHeroEntity resHero = ResHero.getHero(uHero.getHeroId());
        List<SkillEntity> aSkill = resHero.getSkills(uHero.getStar(), uHero.getTier(), uHero.getIntVoidLevel(), skillIds);
        uHero.setActiveSkill(aSkill.get(0));
        aSkill.remove(0);

        for (int i = aSkill.size() - 1; i >= 0; i--) {
            SkillEntity skill = aSkill.get(i);
            if (skill.trigger == TriggerType.IMMEDIATELY.value) {
                aSkill.remove(i);
                buffPointSkill(uHero.getPoint(), skill, addPercent);
            }
        }
        uHero.setPassiveSkills(aSkill);
    }

    private static void calculateSkillForClone(UserHeroCloneEntity uHeroClone, float[] addPercent, List<Integer> skillIds) {
        ResHeroEntity resHero = ResHero.getHero(uHeroClone.getHeroId());
        List<SkillEntity> aSkill = resHero.getSkills(uHeroClone.getStar(), uHeroClone.getTier(), uHeroClone.getIntVoidLevel(), skillIds);
        uHeroClone.setActiveSkill(aSkill.get(0));
        aSkill.remove(0);

        for (int i = aSkill.size() - 1; i >= 0; i--) {
            SkillEntity skill = aSkill.get(i);
            if (skill.trigger == TriggerType.IMMEDIATELY.value) {
                aSkill.remove(i);
                buffPointSkill(uHeroClone.getPoint(), skill, addPercent);
            }
        }
        uHeroClone.setPassiveSkills(aSkill);
    }

    private static void calculateItemPoint(int id, int heroKey, Point heroPoint, String heroItem, int[] treasureInfo, float[] addPercent) {
        int[] setCount = new int[CfgItemSet.numberSet() + 1];
        JsonArray arrItem = GsonUtil.parseJsonArray(heroItem);
        { // item+
            for (int i = 0; i < 4; i++) {
                ResItemEntity item = ResItem.getItem(arrItem.get(i).getAsInt());
                if (item != null) {
                    setCount[CfgItemSet.setIndex(item.getId())]++;
                    PointDescArtifactEntity[] aPoint = new Gson().fromJson(item.getPointDesc(), PointDescArtifactEntity[].class);
                    for (PointDescArtifactEntity point : aPoint) buffPointDesc(heroKey, heroPoint, point, addPercent);
                }
            }
            for (int i = 1; i < setCount.length; i++) {
                if (setCount[i] > 1) {
                    CfgItemSet.ItemSetEntity setItem = CfgItemSet.getSet(i);
                    for (int index = 0; index < setCount[i] - 1; index++) {
                        buffPointDesc(heroKey, heroPoint, setItem.effect[index], addPercent);
                    }
                }
            }
        }
        {// artifact
            ResArtifactEntity resArtifact = ResArtifact.getArtifact(arrItem.get(ResArtifact.SLOT_ID).getAsInt());
            if (resArtifact != null) {
                PointDescArtifactEntity[] aPoint = resArtifact.getPointEffect(arrItem.get(ResArtifact.SLOT_STAR).getAsInt());
                if (aPoint != null)
                    for (PointDescArtifactEntity point : aPoint) buffPointDesc(heroKey, heroPoint, point, addPercent);
            }
        }
        {// treasure
            int treasure = treasureInfo[0];
            int treasureEffect = treasureInfo[1];
            int treasureIndex = treasureInfo[2];
            ResTreasureEntity resTreasure = ResTreasure.getTreasure(treasure);
            if (resTreasure != null) {
                try {
                    buffPointDesc(heroKey, heroPoint, resTreasure.getPointDesc(treasureEffect, treasureIndex), addPercent);
                } catch (Exception ex) {
                    Logs.error(String.format("idHero=%s, effect=%s, eIndex=%s -> %s -> %s", id, treasureEffect, treasureIndex,
                            new Gson().toJson(resTreasure), GUtil.exToString(ex)));
                }
            }
        }
    }

    private static void calculateItemPoint(UserHeroEntity uHero, float[] addPercent) {
        int id = uHero.getId();
        int heroKey = uHero.getHeroId();
        Point heroPoint = uHero.getPoint();
        String heroItem = uHero.getItem();
        int[] treasureInfo = uHero.getTreasureInfo();
        calculateItemPoint(id, heroKey, heroPoint, heroItem, treasureInfo, addPercent);
    }

    private static void calculateItemPointForClone(UserHeroCloneEntity uHeroClone, float[] addPercent) {
        int id = uHeroClone.getId();
        int heroKey = uHeroClone.getHeroId();
        Point heroPoint = uHeroClone.getPoint();
        String heroItem = uHeroClone.getItem();
        int[] treasureInfo = uHeroClone.getTreasureInfo();
        calculateItemPoint(id, heroKey, heroPoint, heroItem, treasureInfo, addPercent);
    }


    private static void calculateSpecialItem(Point heroPoint, int[] levelEnhance, int[] tierUpgrade, long[] basePoint) {
        List<Long> specialItemInfo = CfgSpecialItem.getListInfo(levelEnhance, tierUpgrade);
        if (specialItemInfo == null) return;
        int attPoint = specialItemInfo.get(1).intValue();
        int hpPoint = specialItemInfo.get(5).intValue();
        int attPercent = specialItemInfo.get(3).intValue();
        int hpPercent = specialItemInfo.get(7).intValue();
        heroPoint.add(Point.ATTACK, Math.round(basePoint[0] * attPercent / 100f)); //cộng điểm attack theo %
        heroPoint.add(Point.HP, Math.round(basePoint[1] * hpPercent / 100f)); // cộng điểm hp theo %
        heroPoint.add(Point.ATTACK, attPoint); //cộng điểm attack normal
        heroPoint.add(Point.HP, hpPoint); // cộng điểm hp normal
    }

    private static void calculateInteriorItem(int heroId, int heroKey, Point heroPoint, MyUser myUser, float[] addPercent) {
        List<UserInteriorHeroEntity> aUIHero = myUser.getCache().getUIHero(null, myUser);
        List<UserInteriorItemEntity> inventory = myUser.getCache().getUInteriorItem(myUser);
        UserInteriorHeroEntity uIHero = null;

        for (UserInteriorHeroEntity hero : aUIHero) {
            if (hero.getHeroId() == heroId) uIHero = hero;
        }

        if (uIHero == null) {
            return;
        }

        List<UserInteriorItemEntity> aUIItem = new ArrayList<>();
        for (UserInteriorItemEntity item : inventory) {
            if (uIHero.getShipId() == item.getShipId() && uIHero.getFloorIndex() == item.getFloorIndex())
                aUIItem.add(item);
        }

        for (UserInteriorItemEntity uIItem : aUIItem) {
            ResInteriorItemEntity resIItem = CfgInterior.mResItem.get(uIItem.getItemKey());
            buffPointDesc(heroKey, heroPoint, resIItem.getAEffect(), addPercent);
        }
    }

    private static void calculateInteriorCollection(int heroId, int heroKey, Point heroPoint, MyUser myUser, float[] addPercent) {
        ResInteriorCollectionEntity collection = CfgInterior.mCollection.get(heroKey);
        if (collection == null) return;

        List<UserInteriorHeroEntity> aUIHero = myUser.getCache().getUIHero(null, myUser);
        List<UserInteriorItemEntity> inventory = myUser.getCache().getUInteriorItem(myUser);
        UserInteriorHeroEntity uIHero = null;
        for (UserInteriorHeroEntity hero : aUIHero) {
            if (hero.getHeroId() == heroId) uIHero = hero;
        }

        if (uIHero == null) return;
        List<UserInteriorItemEntity> aUIItem = new ArrayList<>();
        for (UserInteriorItemEntity item : inventory) {
            if (item.isSetInShipAndOnFloor(uIHero.getShipId(), uIHero.getFloorIndex()))
                aUIItem.add(item);
        }

        PointDescHeroEntity[] effect = collection.getEffect(aUIItem);
        if (effect == null) return;

        buffPointDesc(heroKey, heroPoint, effect, addPercent);
    }

    private static void calculateAlbum(int heroKey, Point heroPoint, MyUser mUser, float[] addPercent) {
        if (mUser.getResources() != null && mUser.getResources().mImage != null) {
            for (UserAlbumEntity userAlbumEntity : mUser.getResources().mImage.values()) {
                if (userAlbumEntity.isFinish()) {
                    ResAlbumImageEntity image = CfgAlbum.getImage(userAlbumEntity.getAlbumId(), userAlbumEntity.getImageId());
                    if (image != null && image.getBuffEffect() != null) {
                        buffPointDesc(heroKey, heroPoint, image.getBuffEffect(), addPercent);
                    }
                }
            }
        }
    }

    public static void calculateVoidLevel(Point heroPoint, String heroVoid) {
        try {
            JsonArray voidLevel = GsonUtil.parseJsonArray(heroVoid);
            for (int i = 0; i < voidLevel.size(); i++) {
                int level = voidLevel.get(i).getAsInt();
                if (i % 4 != 3 && level > 0) { // bỏ qua các nâng cấp lquan tới skill
                    List<Integer> buff = CfgVoid.getBuff(i, level);
                    for (int index = 0; index < buff.size(); index += 2) {
                        heroPoint.add(buff.get(index), buff.get(index + 1)); // cộng điểm hp normal
                    }
                }
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    private static void buffPointDesc(int heroKey, Point heroPoint, PointDescArtifactEntity point, float[] addPercent) {
        if (point.isBuff(heroKey)) {
            for (int index = 0; index < point.point.length; index += 2) {
                int pointIndex = point.point[index], value = point.point[index + 1];
                if (pointIndex >= OFFSET_PERCENT) {
                    pointIndex -= OFFSET_PERCENT;
                    addPercent[pointIndex] *= (1000 + value) / 1000f;
                } else {
                    heroPoint.add(pointIndex, value);
                }
            }
        }
    }

    /**
     * Nếu point index > OFFSET_PERCENT_FOR_POINT thì value sẽ là phần trăm để add thêm cho base point có index - OFFSET_PERCENT_FOR_POINT
     * OFFSET_PERCENT_FOR_POINT = 200
     *
     * @param heroKey
     * @param heroPoint
     * @param aEffect
     * @param addPercent
     */
    private static void buffPointDesc(int heroKey, Point heroPoint, PointDescHeroEntity[] aEffect, float[] addPercent) {
        if (aEffect == null) return;
        for (PointDescHeroEntity point : aEffect) {
            if (point == null) continue;
            if (!point.isBuff(heroKey)) continue;

            for (int index = 0; index < point.point.length; index += 2) {
                int pointIndex = point.point[index], value = point.point[index + 1];
                if (pointIndex >= OFFSET_PERCENT_FOR_POINT) {
                    pointIndex -= OFFSET_PERCENT_FOR_POINT;
                    heroPoint.add(pointIndex, heroPoint.get(pointIndex) * value / 1000);
                } else if (pointIndex >= OFFSET_PERCENT) {
                    pointIndex -= OFFSET_PERCENT;
                    addPercent[pointIndex] *= (1000 + value) / 1000f;
                } else {
                    heroPoint.add(pointIndex, value);
                }
            }
        }
    }

    private static boolean isBuff(UserHeroEntity uHero, PointDescArtifactEntity point) {
        if (point.clazz == 0 && point.faction == 0) return true;
        ResHeroEntity resHero = ResHero.getHero(uHero.getHeroId());
        if (resHero.getHeroClass().value == point.clazz && point.faction == 0) return true;
        if (resHero.getHeroFaction().value == point.faction && point.clazz == 0) return true;
        if (resHero.getHeroClass().value == point.clazz && resHero.getHeroFaction().value == point.faction) return true;
        return false;
    }

    public static void buffPointSkill(Point heroPoint, SkillEntity buffSkill, float[] addPercent) {
        if (buffSkill != null) {
            buffSkill.effect.forEach(effect -> {
                if (effect.type.equals("immortalWithDarkLight")) {
                    heroPoint.set(Point.SPEC_IMMORTAL_FOREVER, 1);
                } else if (effect.type.equals("immortalWithNormalFaction")) {
                    heroPoint.set(Point.SPEC_IMMORTAL_FOREVER, 2);
                } else if (!effect.type.equals("changeCombat")) {
                    Integer pointIndex = SkillEffectType.mEffectPointIndex.get(effect.type);
                    if (effect.type.equals("buffpoint") || effect.type.equals("buffpointXFaction"))
                        pointIndex = effect.pointIndex;

//                    float number = effect.num;
//                    if (effect.type.equals("buffpointXFaction")) {
//                        number *= getNumberFaction(aHero, (int) effect.num1);
//                    }
                    if (pointIndex < 3)
                        addPercent[pointIndex] *= (1000 + effect.num * 1000) / 1000f;
                    else if (pointIndex == Point.SPEC_IMMUNE_SILENCE) heroPoint.set(pointIndex, 1);
                    else if (pointIndex == Point.SPEC_IMMUNE_STONE) heroPoint.set(pointIndex, 1);
                    else if (pointIndex == Point.SPEC_IMMUNE_STUN) heroPoint.set(pointIndex, 1);
                    else if (pointIndex == Point.SPEC_IMMUNE_FREEZE) heroPoint.set(pointIndex, 1);
                    else if (pointIndex == Point.ANTI_ARMOR_BREAK) heroPoint.add(pointIndex, (int) effect.num);
                    else if (pointIndex >= 35)
                        heroPoint.add(pointIndex, (int) (effect.num * 1000));
                    else {
                        float addValue = (int) effect.num;
                        if (Arrays.asList(Point.CRIT, Point.CRIT_DAMAGE, Point.PRECISION, Point.BLOCK).contains(pointIndex))
                            addValue = addValue / 2;

                        heroPoint.add(pointIndex, (int) addValue);
//                        addPoint.set(pointIndex, addPoint.get(pointIndex) + (int) (heroPoint.get(pointIndex) * addValue / 1000));
                    }
                }
            });
        }
    }
    //end region

    private static String key(int heroId, int star, int tier) {
        return String.format("%s_%s_%s", heroId, star, tier);
    }
}