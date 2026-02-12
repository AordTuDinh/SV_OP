package monster.service.battle.common.entity;

import monster.config.CfgBattle;
import monster.dao.mapping.main.ResHeroEntity;
import monster.protocol.pbentity.PbJBattleHero;
import monster.server.Constans;
import monster.service.battle.common.AMode;
import monster.service.battle.common.config.BattleEffectType;
import monster.service.battle.common.config.HeroType;
import monster.service.battle.common.config.SkillEffectType;
import monster.service.battle.common.config.TriggerType;
import monster.service.battle.common.entity.proto.AttackInfoEntity;
import monster.service.battle.common.entity.proto.EffectEntity;
import monster.service.battle.common.entity.proto.TargetEntity;
import monster.service.battle.dependence.BattleConfig;
import monster.service.battle.dependence.IMath;
import monster.service.battle.dependence.Point;
import monster.service.resource.ResHero;
import protocol.Pbmethod;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class HeroBattleEntity {

    //region Variables
    public List<HeroBattleEntity> myTeam, oppTeam;
    public int position, team, level, id, tier, star, skin, levelCalculate, voidLevel;
    public Point point = new Point();
    public AMode mode;
    public boolean roundAttack = false, isBoss = false;
    public HeroType faction, clazz;
    public int heroId;
    public SkillEntity activeSkill, normalSkill;
    public List<SkillEntity> passiveSkills;
    public float buffSkillDamage = 0;
    public long logDamage, logHeal, logDef, logCritDamage;
    public float[] addPercent = new float[]{1f, 1f, 1f, 1f};
    public long damageBlock, stealHp = 0;
    public int immortal = 0, immortal2 = 0, immortalByOppTurn = 0, numberKill = 0;
    public EffectController effectController;
    public long lucthuc;
    public long turnDamageHp; // tổng damage hp nhận được trong 1 lượt hiệu ứng
    //endregion

    public void setHeroInfo(List<Integer> eSkills) {
        ResHeroEntity resHero = ResHero.getHero(heroId);
        faction = resHero.getHeroFaction();
        clazz = resHero.getHeroClass();

        SkillEntity changeSkill = null;
        passiveSkills = resHero.getSkills(Math.max(resHero.getStar(), star), tier, voidLevel, eSkills);
        activeSkill = passiveSkills.get(0);
        passiveSkills.remove(0);
        for (int i = passiveSkills.size() - 1; i >= 0; i--) {
            SkillEntity skill = passiveSkills.get(i);
            if (skill.trigger == TriggerType.IMMEDIATELY.value) {
                passiveSkills.remove(i);
                if (skill.isChangeCombat()) {
                    changeSkill = ResHero.getChangeSkill(skill.id);
                }
            }
        }
        normalSkill = changeSkill == null ? Constans.normalSkill : changeSkill;
    }

    public void setMyTeam(List<HeroBattleEntity> aTeam) {
        this.myTeam = aTeam;
    }

    public void setOppTeam(List<HeroBattleEntity> aTeam) {
        this.oppTeam = aTeam;
    }

    public List<EffectEntity> extraDamage(AttackInfoEntity atkInfo, HeroBattleEntity atkHero, long attack) {
        return beAttack(atkInfo, atkHero, attack, false, false, 0);
    }

    public List<EffectEntity> beAttack(AttackInfoEntity atkInfo, HeroBattleEntity atkHero, long attack, boolean isActiveTrigger) {
        return beAttack(atkInfo, atkHero, attack, isActiveTrigger, true, 0);
    }

    public List<EffectEntity> beAttack(AttackInfoEntity atkInfo, HeroBattleEntity atkHero, long attack, boolean isActiveTrigger, boolean addTarget, int forceCrit) {
        List<EffectEntity> aBattleEffect = new ArrayList<>();
        if (!mode.currentTurn.isTurnEndRound() && mode.nextRand() < point.get(Point.DODGE)) {
            if (isActiveTrigger) {
                addAnger(10); // không crit thì add 10 nộ
                aBattleEffect.add(new EffectEntity(this, BattleEffectType.BUFF_ANGER.value, point.getAnger(), 10));
                mode.addHeroBeAttack(this);
                if (atkInfo.isActiveSkill()) mode.addHeroBeSkillDamage(this);
            }
            aBattleEffect.add(new EffectEntity(this, BattleEffectType.BUFF_HP.value, point.getHP(), -1, BattleConfig.HP_NORMAL));
            return aBattleEffect;
        }

        Object[] objects = IMath.calculateBattleDamage(mode, atkInfo, atkHero, this, attack, forceCrit);
        boolean isCrit = (boolean) objects[0];
        boolean isBlock = (boolean) objects[1];
        boolean isKhacHe = (boolean) objects[2];
        long damageTaken = (long) objects[3];
        int addAnger = 0;
        if (isActiveTrigger) {
            addAnger = isCrit ? 20 : 10;
            if (isCrit) mode.addHeroBeCrit(this);
        }
        if (isBlock) {
            aBattleEffect.add(new EffectEntity(this, BattleEffectType.ATTACK_BLOCK.value));
            damageBlock += damageTaken;
            mode.addHeroBeBlock(this);
        }

        damageTaken = checkReduceDamage(atkInfo, damageTaken);

        long[] damageInfo = calculateDamageToSeal(atkHero, damageTaken);
        damageTaken = damageInfo[0];
        long damageToSeal = damageInfo[1];
        long counterDamage = damageInfo[2];
        long counterDamage2 = 0, counterDamage3 = 0;
        { // seal 2
            long[] damageInfo2 = calculateDamageToSeal2(atkHero, damageTaken);
            damageTaken = damageInfo2[0];
            damageToSeal += damageInfo2[1]; // total damage to two type of seal
            counterDamage2 = damageInfo2[2];
        }
        { // seal 3
            long[] damageInfo3 = calculateDamageToSeal3(atkHero, damageTaken);
            damageTaken = damageInfo3[0];
            damageToSeal += damageInfo3[1]; // total damage to two type of seal
            counterDamage3 = damageInfo3[2];
        }

        if (addTarget) atkInfo.aTarget.add(new TargetEntity(this));
        long effectHp = addHp(atkHero, -damageTaken, aBattleEffect) - damageToSeal;
        if (isCrit) {
            aBattleEffect.add(new EffectEntity(this, BattleEffectType.BUFF_HP.value, point.getHP(), effectHp, BattleConfig.HP_CRIT));
            aBattleEffect.addAll(effectController.forceRemoveEffect(BattleEffectType.EFFECT_CRITICAL_STRIKE_MARK));
            addLogCrit(atkHero, effectHp);
        } else if (isKhacHe)
            aBattleEffect.add(new EffectEntity(this, BattleEffectType.BUFF_HP.value, point.getHP(), effectHp, BattleConfig.HP_KHAC_HE));
        else
            aBattleEffect.add(new EffectEntity(this, BattleEffectType.BUFF_HP.value, point.getHP(), effectHp, BattleConfig.HP_NORMAL));
        if (isActiveTrigger) {
            addAnger(addAnger);
            aBattleEffect.add(new EffectEntity(this, BattleEffectType.BUFF_ANGER.value, point.getAnger(), addAnger));
            mode.addHeroBeAttack(this);
            if (atkInfo.isActiveSkill()) mode.addHeroBeSkillDamage(this);
        }
        if (!isAlive()) mode.addHeroDie(this, atkHero, aBattleEffect);

        if (counterDamage + counterDamage2 + counterDamage3 > 0)
            aBattleEffect.addAll(atkHero.beCounterAttack(atkInfo, this, (int) (counterDamage + counterDamage2), false, IMath.CRIT_NORMAL));

        // remove seal if has counter attack
        if (counterDamage > 0 && effectController.isEmptyEffect(BattleEffectType.EFFECT_ENERGY_SEAL))
            aBattleEffect.add(EffectEntity.getRemoveInstance(this, BattleEffectType.EFFECT_ENERGY_SEAL.value));
        // remove seal 2 if has counter attack
        if (counterDamage2 > 0 && effectController.isEmptyEffect(BattleEffectType.EFFECT_ENERGY_SEAL_2))
            aBattleEffect.add(EffectEntity.getRemoveInstance(this, BattleEffectType.EFFECT_ENERGY_SEAL_2.value));
        // remove seal 3 if has counter attack
        if (counterDamage3 > 0 && effectController.isEmptyEffect(BattleEffectType.EFFECT_ENERGY_SEAL_3))
            aBattleEffect.add(EffectEntity.getRemoveInstance(this, BattleEffectType.EFFECT_ENERGY_SEAL_3.value));

        if (isActiveTrigger && point.getHP() > 0) {
            int bonusDamage = checkBonusBeAttack(atkHero, attack, atkInfo.isActiveSkill());
            if (bonusDamage > 0)
                aBattleEffect.addAll(beAttack(atkInfo, atkHero, bonusDamage, false, false, IMath.CRIT_NORMAL));
        }
        if (isActiveTrigger && point.getHP() > 0) {
            int bonusDamage = checkBonusBeAttackNoCrit(atkHero, attack, atkInfo.isActiveSkill());
            if (bonusDamage > 0)
                aBattleEffect.addAll(beAttack(atkInfo, atkHero, bonusDamage, false, false, IMath.CRIT_FALSE));
        }
        if (atkInfo.skillIndex != 2) {
            if (!isAlive() && atkHero.point.get(Point.SPEC_HEAL_MAX_HP_BY_KILL) > 0) { // tướng chết
                long newEffectHp = atkHero.point.addHp(atkHero.point.getMaxHp() * atkHero.point.get(Point.SPEC_HEAL_MAX_HP_BY_KILL) / 1000);
                atkHero.addLogHeal(newEffectHp);
                aBattleEffect.add(new EffectEntity(atkHero, BattleEffectType.BUFF_HP.value, atkHero.point.getHP(), newEffectHp, BattleConfig.HP_NORMAL));
            }
            if (atkHero.isAlive() && atkHero.point.get(Point.SPEC_HUT_MAU) > 0) {
                long newEffectHp = atkHero.point.addHp(Math.abs(effectHp) * atkHero.point.get(Point.SPEC_HUT_MAU) / 1000);
                atkHero.addLogHeal(newEffectHp);
                aBattleEffect.add(new EffectEntity(atkHero, BattleEffectType.BUFF_HP.value, atkHero.point.getHP(), newEffectHp, BattleConfig.HP_NORMAL));
            }
        }
        if (atkInfo.skillIndex != 2 && isCrit && atkHero.point.get(Point.SPEC_HEAL_BY_CRIT_ATTACK) > 0 && atkHero.isAlive()) {
            long newEffectHp = atkHero.point.addHp(Math.abs(effectHp) * atkHero.point.get(Point.SPEC_HEAL_BY_CRIT_ATTACK) / 1000);
            atkHero.addLogHeal(newEffectHp);
            aBattleEffect.add(new EffectEntity(atkHero, BattleEffectType.BUFF_HP.value, atkHero.point.getHP(), newEffectHp, BattleConfig.HP_NORMAL));
        }

        return aBattleEffect;
    }

    public List<EffectEntity> beCounterAttack(AttackInfoEntity atkInfo, HeroBattleEntity atkHero, long attack) {
        return beCounterAttack(atkInfo, atkHero, attack, true, IMath.CRIT_NORMAL);
    }

    public List<EffectEntity> beCounterAttack(AttackInfoEntity atkInfo, HeroBattleEntity atkHero, long attack, boolean addTarget, int forceCrit) {
        List<EffectEntity> aBattleEffect = new ArrayList<>();
        if (!mode.currentTurn.isTurnEndRound() && mode.nextRand() < point.get(Point.DODGE)) {
            if (addTarget) atkInfo.aTarget.add(new TargetEntity(this));
            aBattleEffect.add(new EffectEntity(this, BattleEffectType.BUFF_HP.value, point.getHP(), -1, BattleConfig.HP_NORMAL));
            return aBattleEffect;
        }

        forceCrit = IMath.CRIT_FALSE;
        Object[] objects = IMath.calculateBattleDamage(mode, atkInfo, atkHero, this, attack, forceCrit);
        boolean isCrit = (boolean) objects[0];
        boolean isBlock = (boolean) objects[1];
        boolean isKhacHe = (boolean) objects[2];
        long damageTaken = (long) objects[3];

        if (isBlock) {
            aBattleEffect.add(new EffectEntity(this, BattleEffectType.ATTACK_BLOCK.value));
//            damageBlock += damageTaken;
//            mode.addHeroBeBlock(this);
        }

        damageTaken = checkReduceDamage(atkInfo, damageTaken);

        long[] damageInfo = calculateDamageToSeal(atkHero, damageTaken);
        damageTaken = damageInfo[0];
        long damageToSeal = damageInfo[1];
        long counterDamage = damageInfo[2];
        long counterDamage2 = 0, counterDamage3 = 0;
        { // seal 2
            long[] damageInfo2 = calculateDamageToSeal2(atkHero, damageTaken);
            damageTaken = damageInfo2[0];
            damageToSeal += damageInfo2[1]; // total damage to two type of seal
            counterDamage2 = damageInfo2[2];
        }
        { // seal 3
            long[] damageInfo3 = calculateDamageToSeal3(atkHero, damageTaken);
            damageTaken = damageInfo3[0];
            damageToSeal += damageInfo3[1]; // total damage to two type of seal
            counterDamage3 = damageInfo3[2];
        }

        if (addTarget) atkInfo.aTarget.add(new TargetEntity(this));
        long effectHp = addHp(atkHero, -damageTaken, aBattleEffect) - damageToSeal;
        if (isCrit) {
            aBattleEffect.add(new EffectEntity(this, BattleEffectType.BUFF_HP.value, point.getHP(), effectHp, BattleConfig.HP_CRIT));
            aBattleEffect.addAll(effectController.forceRemoveEffect(BattleEffectType.EFFECT_CRITICAL_STRIKE_MARK));
        } else if (isKhacHe)
            aBattleEffect.add(new EffectEntity(this, BattleEffectType.BUFF_HP.value, point.getHP(), effectHp, BattleConfig.HP_KHAC_HE));
        else
            aBattleEffect.add(new EffectEntity(this, BattleEffectType.BUFF_HP.value, point.getHP(), effectHp, BattleConfig.HP_NORMAL));

        if (!isAlive()) mode.addHeroDie(this, atkHero, aBattleEffect);

        if (counterDamage + counterDamage2 + counterDamage3 > 0)
            aBattleEffect.addAll(atkHero.beCounterAttack(atkInfo, this, (int) (counterDamage + counterDamage2), false, IMath.CRIT_NORMAL));

        // remove seal if has counter attack
        if (counterDamage > 0 && effectController.isEmptyEffect(BattleEffectType.EFFECT_ENERGY_SEAL))
            aBattleEffect.add(EffectEntity.getRemoveInstance(this, BattleEffectType.EFFECT_ENERGY_SEAL.value));
        // remove seal 2 if has counter attack
        if (counterDamage2 > 0 && effectController.isEmptyEffect(BattleEffectType.EFFECT_ENERGY_SEAL_2))
            aBattleEffect.add(EffectEntity.getRemoveInstance(this, BattleEffectType.EFFECT_ENERGY_SEAL_2.value));
        // remove seal 3 if has counter attack
        if (counterDamage3 > 0 && effectController.isEmptyEffect(BattleEffectType.EFFECT_ENERGY_SEAL_3))
            aBattleEffect.add(EffectEntity.getRemoveInstance(this, BattleEffectType.EFFECT_ENERGY_SEAL_3.value));

        if (addTarget && point.getHP() > 0) {
            int bonusDamage = checkBonusBeAttack(atkHero, attack, atkInfo.isActiveSkill());
            if (bonusDamage > 0)
                aBattleEffect.addAll(beCounterAttack(atkInfo, atkHero, bonusDamage, false, IMath.CRIT_NORMAL));
        }
        if (addTarget && point.getHP() > 0) {
            int bonusDamage = checkBonusBeAttackNoCrit(atkHero, attack, atkInfo.isActiveSkill());
            if (bonusDamage > 0)
                aBattleEffect.addAll(beCounterAttack(atkInfo, atkHero, bonusDamage, false, IMath.CRIT_FALSE));
        }
        return aBattleEffect;
    }

    long checkReduceDamage(AttackInfoEntity atkInfo, long damageTaken) {
        long newDamageTaken = damageTaken;
        if (effectController.contain(BattleEffectType.EFFECT_MAX_DAMAGE_SUFFER)) {
            if (damageTaken > point.getMaxHp() * 20 / 100) newDamageTaken = point.getMaxHp() * 20 / 100;
        }
        if (atkInfo != null) {
            if (atkInfo.isNormalSkill() && effectController.contain(BattleEffectType.EFFECT_REDUCE_DAMAGE_NORMAL_ATTACK)) {
                long number = effectController.countBattleEffect(BattleEffectType.EFFECT_REDUCE_DAMAGE_NORMAL_ATTACK);
                if (number > 0) newDamageTaken = newDamageTaken * (1000 - number) / 1000;
            }
            if (atkInfo.isActiveSkill() && effectController.contain(BattleEffectType.EFFECT_REDUCE_DAMAGE_ACTIVE_SKILL)) {
                long number = effectController.countBattleEffect(BattleEffectType.EFFECT_REDUCE_DAMAGE_ACTIVE_SKILL);
                if (number > 0) newDamageTaken = newDamageTaken * (1000 - number) / 1000;
            }
        }
        return newDamageTaken > 0 ? newDamageTaken : 0;
    }

    int checkBonusBeAttackNoCrit(HeroBattleEntity atkHero, long attack, boolean isActiveSkill) {
        long addAttack = 0;
        if (isActiveSkill && effectController.contain(BattleEffectType.EFFECT_LIGHTNING_MARK_SKEREI) && ResHero.HERO_SKEREI.contains(atkHero.heroId)) {
            addAttack += attack * effectController.countBattleEffect(BattleEffectType.EFFECT_LIGHTNING_MARK_SKEREI) / 1000;
        }
        return (int) addAttack;
    }

    int checkBonusBeAttack(HeroBattleEntity atkHero, long attack, boolean isActiveSkill) {
        long addAttack = 0;
        if (effectController.contain(BattleEffectType.EFFECT_WATCHER_MARK_MORE_DAMAGE_TAKEN)) {
            addAttack += attack * effectController.countBattleEffect(BattleEffectType.EFFECT_WATCHER_MARK_MORE_DAMAGE_TAKEN) / 1000;
        }
        if (effectController.contain(BattleEffectType.EFFECT_MARK_THEO_DOI)) {
            addAttack += attack * Math.min(effectController.countBattleEffect(atkHero, BattleEffectType.EFFECT_MARK_THEO_DOI), 5000) / 1000;
        }
        if (effectController.contain(BattleEffectType.EFFECT_WEAKEN)) {
            addAttack += attack * 0.5;
        }
        addAttack += attack * atkHero.point.getMoreDamageAgainstClassAndFaction(clazz.name, faction.name) / 1000;
        for (BattleEffectType effectType : BattleEffectType.aEffectExtra) {
            if (effectController.contain(effectType)) {
                addAttack += attack * atkHero.point.getMoreDamageAgainstEffect(effectType) / 1000;
            }
        }
        // Các hiệu ứng gây thêm dam buff trong trận
        if (effectController.contain(BattleEffectType.EFFECT_DOT_BLOOD) || effectController.contain(BattleEffectType.EFFECT_EXACT_DOT_BLOOD)) {
            addAttack += attack * atkHero.effectController.countBattleEffect(BattleEffectType.EFFECT_EXTRA_BLEED) / 1000;
        }
        if (effectController.contain(BattleEffectType.EFFECT_DOT_POISON) || effectController.contain(BattleEffectType.EFFECT_EXACT_DOT_POISON)) {
            addAttack += attack * atkHero.effectController.countBattleEffect(BattleEffectType.EFFECT_EXTRA_POISON) / 1000;
        }
        if (effectController.contain(BattleEffectType.EFFECT_DOT_FIRE) || effectController.contain(BattleEffectType.EFFECT_EXACT_DOT_FIRE)) {
            addAttack += attack * atkHero.effectController.countBattleEffect(BattleEffectType.EFFECT_EXTRA_BURNING) / 1000;
        }
        if (effectController.contain(BattleEffectType.EFFECT_STONE) && atkHero.effectController.contain(BattleEffectType.EFFECT_EXTRA_STONE)) {
            addAttack += attack * atkHero.effectController.countBattleEffect(BattleEffectType.EFFECT_EXTRA_STONE) / 1000;
        }
        return (int) addAttack;
    }

    /*
     * damage gây ra do đốt, độc chỉ xảy ra vào cuối round
     * nổ khiên không ảnh hưởng tới ai
     */
    public List<EffectEntity> beExactDamage(HeroBattleEntity atkHero, long damageTaken, int typeHp) {
        List<EffectEntity> aBattleEffect = new ArrayList<>();
        if (!mode.currentTurn.isTurnEndRound() && mode.nextRand() < point.get(Point.DODGE)) {
            aBattleEffect.add(new EffectEntity(this, BattleEffectType.BUFF_HP.value, point.getHP(), -1, BattleConfig.HP_NORMAL));
            return aBattleEffect;
        }
        long[] damageInfo = calculateDamageToSeal(null, damageTaken);
        damageTaken = damageInfo[0];

        long effectHp = addHp(atkHero, -damageTaken, aBattleEffect);
        if (effectHp != 0) {
            aBattleEffect.add(new EffectEntity(this, BattleEffectType.BUFF_HP.value, point.getHP(), effectHp, typeHp));
        }
        if (!isAlive()) mode.addHeroDie(this, atkHero, aBattleEffect);
        return aBattleEffect;
    }

    /**
     * các damage đốt, độc, chảy máu không chịu ảnh hưởng của hiệu ứng maxDamageSufferByHp
     * values
     * [0]: có phải damage DOT không
     * [1]: có check heroDie không
     */
    public List<EffectEntity> beDamage(HeroBattleEntity atkHero, long attack, int typeHp, boolean... values) {
        List<EffectEntity> aBattleEffect = new ArrayList<>();
        if (!mode.currentTurn.isTurnEndRound() && mode.nextRand() < point.get(Point.DODGE)) {
            aBattleEffect.add(new EffectEntity(this, BattleEffectType.BUFF_HP.value, point.getHP(), -1, BattleConfig.HP_NORMAL));
            return aBattleEffect;
        }

        if (!mode.currentTurn.isTurnEndRound() && mode.nextRand() < point.get(Point.DODGE)) {
            aBattleEffect.add(new EffectEntity(this, BattleEffectType.BUFF_HP.value, point.getHP(), -1, BattleConfig.HP_NORMAL));
            return aBattleEffect;
        }
        long damageTaken = IMath.calculateSpecDamage(mode, atkHero, this, attack);
        // TODO E skill: giảm sát thương các hiệu ứng (đốt, độc, chảy máu -> là các hiệu ứng gây damage cuối vòng)
        if (typeHp == BattleConfig.HP_END_ROUND && point.get(Point.SPEC_REDUCE_DAMAGE_A) > 0) {
            long reducePoint = Math.min(point.get(Point.SPEC_REDUCE_DAMAGE_A), 990);
            damageTaken -= damageTaken * reducePoint / 1000;
        }
        long[] damageInfo = calculateDamageToSeal(null, damageTaken);
        damageTaken = damageInfo[0];
        // không phải DOT damage thì mới giảm
        if (values.length == 0 || !values[0]) {
            damageTaken = checkReduceDamage(null, damageTaken);
        }
        long effectHp = addHp(atkHero, -damageTaken, aBattleEffect);
        if (effectHp != 0) {
            aBattleEffect.add(new EffectEntity(this, BattleEffectType.BUFF_HP.value, point.getHP(), effectHp, typeHp));
        }
        if (!isAlive() && (values.length < 2 || values[1])) mode.addHeroDie(this, atkHero, aBattleEffect);
        return aBattleEffect;
    }

    //region Buff Effect
    public List<EffectEntity> beBuff(AttackInfoEntity atkInfo, HeroBattleEntity atkHero, SkillEntity.SkillEffect skillEffect) {
        List<EffectEntity> resultEffect = new ArrayList<>();
        SkillEffectType effectType = SkillEffectType.get(skillEffect.type);
        if (isBuffSuccess(effectType, skillEffect)) {
            switch (effectType) {
                case DICH_BENH: {
                    effectController.addBattleEffect(new EffectCount(atkHero, BattleEffectType.EFFECT_DICH_BENH, skillEffect.round, (long) (skillEffect.num * atkHero.point.getMaxHp())));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_DICH_BENH.value));
                    break;
                }
                case COUNTER_MARK: {
                    effectController.addBattleEffect(new EffectCount(atkHero, BattleEffectType.EFFECT_COUNTER_MARK, skillEffect.round, skillEffect.getNumLong()));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_COUNTER_MARK.value));
                    break;
                }
                case ENERGY_SILENCE_FEAR: {
                    if (mode.battleType.isEnergySilenceFear()) {
                        if (point.getAnger() >= 100) {
                            effectController.addBattleEffect(new EffectCount(BattleEffectType.EFFECT_SILENCE, skillEffect.round));
                            resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_SILENCE.value));
                        } else {
                            effectController.addBattleEffect(new EffectCount(BattleEffectType.EFFECT_FEAR, skillEffect.round));
                            resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_FEAR.value));
                        }
                    }
                    break;
                }
                case PHA_CAM: {
                    effectController.addBattleEffect(new EffectCount(BattleEffectType.EFFECT_PHA_CAM, skillEffect.round));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_PHA_CAM.value));
                    break;
                }
                case REDUCE_DAMAGE_FROM_NORMAL_ATTACK: {
                    effectController.addBattleEffect(new EffectCount(BattleEffectType.EFFECT_REDUCE_DAMAGE_NORMAL_ATTACK, skillEffect.round, (long) (skillEffect.num * 1000)));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_REDUCE_DAMAGE_NORMAL_ATTACK.value));
                    break;
                }
                case REDUCE_DAMAGE_FROM_ACTIVE_SKILL: {
                    effectController.addBattleEffect(new EffectCount(BattleEffectType.EFFECT_REDUCE_DAMAGE_ACTIVE_SKILL, skillEffect.round, (long) (skillEffect.num * 1000)));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_REDUCE_DAMAGE_ACTIVE_SKILL.value));
                    break;
                }
                case MAX_DAMAGE_SUFFER_BY_HP: {
                    effectController.addBattleEffect(new EffectCount(BattleEffectType.EFFECT_MAX_DAMAGE_SUFFER, skillEffect.round, (long) (skillEffect.num * point.getMaxHp())));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_MAX_DAMAGE_SUFFER.value));
                    break;
                }
                case ATTACK_PER_LEVEL_NUMBER_CONTROL_ENEMY: {
                    int number = countControlEnemy();
                    for (int i = 0; i < number; i++) {
                        long pAttack = point.addAttack(skillEffect.num);
                        effectController.addBattleEffect(new EffectCount(BattleEffectType.BUFF_ATTACK, skillEffect.round, pAttack));
                        resultEffect.add(new EffectEntity(this, BattleEffectType.BUFF_ATTACK.value, point.getAttack(), pAttack));
                    }
                    break;
                }
                case SKILL_PER_LEVEL_NUMBER_CONTROL_ENEMY: {
                    int number = countControlEnemy();
                    for (int i = 0; i < number; i++) {
                        long sAtk = point.addSkillDamage((int) (skillEffect.num));
                        effectController.addBattleEffect(new EffectCount(BattleEffectType.BUFF_SKILL_DAMAGE, skillEffect.round, sAtk));
                        resultEffect.add(new EffectEntity(this, BattleEffectType.BUFF_SKILL_DAMAGE.value, point.getSkillDamage(), sAtk));
                    }
                    break;
                }
                case STEAL_HP_3_ROUND: {
                    stealHp = (int) (point.getHP() * skillEffect.num);
                    point.addHp(-stealHp);
                    resultEffect.add(new EffectEntity(this, BattleEffectType.BUFF_HP.value, point.getHP(), -stealHp, BattleConfig.HP_END_ROUND));
                    break;
                }
                case ATTACK_FRONT_LINE_ALLY2:
                case ATTACK_FRONT_LINE_ALLY: {
                    BattleEffectType battleEffect = effectType == SkillEffectType.ATTACK_FRONT_LINE_ALLY ? BattleEffectType.EFFECT_ATTACK_FRONT_LINE_ALLY : BattleEffectType.EFFECT_ATTACK_FRONT_LINE_ALLY2;
                    effectController.addBattleEffect(new EffectCount(battleEffect, skillEffect.round, (int) skillEffect.num));
                    resultEffect.add(new EffectEntity(this, battleEffect.value));
                    break;
                }
                case HP_PER_LEVEL_NUMBER_STONE_ENEMY: {
                    long number = oppTeam.stream().filter(hero -> hero.isAlive() && hero.effectController.contain(BattleEffectType.EFFECT_STONE)).count();
                    long addHp = (long) (point.get(Point.BASE_HP) * number * skillEffect.num);
                    long effectHp = point.addHp(addHp);
                    resultEffect.add(new EffectEntity(this, BattleEffectType.BUFF_HP.value, point.getHP(), effectHp, BattleConfig.HP_NORMAL));
                    break;
                }
                case LOAN_KHONG: {
                    effectController.addBattleEffect(new EffectCount(atkHero, BattleEffectType.EFFECT_LOAN_KHONG, skillEffect.round, 0));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_LOAN_KHONG.value));
                    break;
                }
                case CAM_LO: {
                    effectController.addBattleEffect(new EffectCount(atkHero, BattleEffectType.EFFECT_CAM_LO, skillEffect.round, 0));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_CAM_LO.value));
                    break;
                }
                case REDUCE_CONTROL_IMMUNE: {
                    point.reduceControlImmune((int) skillEffect.num);
                    effectController.addBattleEffect(new EffectCount(BattleEffectType.BUFF_CONTROL_IMMUNE, skillEffect.round, -(int) skillEffect.num));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.BUFF_CONTROL_IMMUNE.value, point.getControlImmune(), -(int) skillEffect.num));
                    break;
                }
                case SPD_PER_STONE_ENEMY: {
                    long number = oppTeam.stream().filter(hero -> hero.isAlive() && hero.effectController.contain(BattleEffectType.EFFECT_STONE)).count();
                    point.addSpeed((int) (skillEffect.num * number));
                    effectController.addBattleEffect(new EffectCount(BattleEffectType.BUFF_SPEED, skillEffect.round, (int) skillEffect.num));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.BUFF_SPEED.value, point.getSpeed(), (int) skillEffect.num));
                    mode.sortHeroSpeed();
                    break;
                }
                case ANGER_PER_STONE_ENEMY: {
                    long number = oppTeam.stream().filter(hero -> hero.isAlive() && hero.effectController.contain(BattleEffectType.EFFECT_STONE)).count();
                    long effectAnger = addAnger((long) skillEffect.num * number);
                    effectController.addBattleEffect(new EffectCount(BattleEffectType.BUFF_ANGER, skillEffect.round, effectAnger));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.BUFF_ANGER.value, point.getAnger(), effectAnger));
                    break;
                }
                case ATTACK_PER_LEVEL_NUMBER_STONE_ENEMY: {
                    long number = oppTeam.stream().filter(hero -> hero.isAlive() && hero.effectController.contain(BattleEffectType.EFFECT_STONE)).count();
                    long effectAttack = point.addAttack(skillEffect.num * number);
                    effectController.addBattleEffect(new EffectCount(BattleEffectType.BUFF_ATTACK, skillEffect.round, effectAttack));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.BUFF_ATTACK.value, point.getAttack(), effectAttack));
                    break;
                }
                case BRK_PER_LEVEL_NUMBER_STONE_ENEMY: {
                    long number = oppTeam.stream().filter(hero -> hero.isAlive() && hero.effectController.contain(BattleEffectType.EFFECT_STONE)).count();
                    point.addArmorBreak((int) (skillEffect.num * number));
                    effectController.addBattleEffect(new EffectCount(BattleEffectType.BUFF_ARMOR_BREAK, skillEffect.round, (int) skillEffect.num));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.BUFF_ARMOR_BREAK.value, point.getArmorBreak(), (int) skillEffect.num));
                    break;
                }
                case IMMORTAL_ENEMY_DARK_LIGHT_FACTION: {
                    for (HeroBattleEntity hero : oppTeam) {
                        if (hero.isHero())
                            if (hero.faction == HeroType.FACTION_DARK || hero.faction == HeroType.FACTION_LIGHT) {
                                point.set(Point.SPEC_IMMORTAL_FOREVER, 1);
                                break;
                            }
                    }
                    break;
                }
                case IMMORTAL_ENEMY_NORMAL_FACTION: {
                    for (HeroBattleEntity hero : oppTeam) {
                        if (hero.isHero())
                            if (hero.faction != HeroType.FACTION_DARK && hero.faction != HeroType.FACTION_LIGHT) {
                                point.set(Point.SPEC_IMMORTAL_FOREVER, 1);
                                break;
                            }
                    }
                    break;
                }
                case COUNTER_SHEILD: {
                    effectController.addBattleEffect(new EffectCount(atkHero, BattleEffectType.EFFECT_COUNTER_SHIELD, skillEffect.round, (int) skillEffect.num, (int) skillEffect.num1));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_COUNTER_SHIELD.value));
                    break;
                }
                case DIVIDE_DEC_DAME: {
                    List<HeroBattleEntity> sameRow = myTeam.stream().filter(hero -> hero.isAlive() && hero.isSameLine(atkHero)).collect(Collectors.toList());
                    float percent = skillEffect.num / sameRow.size();

                    point.addReduceDamage((int) percent);
                    effectController.addBattleEffect(new EffectCount(BattleEffectType.BUFF_REDUCE_DAMAGE, skillEffect.round, (int) percent));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.BUFF_REDUCE_DAMAGE.value, point.getReduceDamage(), (int) percent));
                    break;
                }
                case SUY_NHUOC: {
                    effectController.addBattleEffect(new EffectCount(atkHero, BattleEffectType.EFFECT_SUY_NHUOC, skillEffect.round, 0));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_SUY_NHUOC.value));
                    mode.analysis.addControlEffect(atkHero, this, BattleEffectType.EFFECT_SUY_NHUOC); //Count
                    break;
                }
                case TRUY_SAT: {
                    long damage = (long) (atkHero.point.getAttack() * skillEffect.num);
                    effectController.addBattleEffect(new EffectCount(atkHero, BattleEffectType.EFFECT_TRUY_SAT, skillEffect.round, damage));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_TRUY_SAT.value));
                    break;
                }
                case REMOVE_1GOOD_EFFECT: {
                    resultEffect.addAll(effectController.removeOneGoodEffect());
                    break;
                }
                case REMOVE_1BAD_MARK: {
                    resultEffect.addAll(effectController.removeOneBadMark());
                    break;
                }
                case REMOVE_1BAD_EFFECT: {
                    resultEffect.addAll(effectController.removeOneBadEffect());
                    break;
                }
                case REMOVE_BAD_EFFECT: {
                    resultEffect.addAll(effectController.removeAllBadEffect());
                    break;
                }
                case REMOVE_BAD_EFFECT2: {
                    resultEffect.addAll(effectController.removeAllBadEffect2());
                    break;
                }
                case STEAL_ATTACK: {
                    long effectAttack = atkHero.point.addAttack((int) (skillEffect.num * point.getAttack()));
                    atkHero.point.add(Point.TOTAL_STEAL_ATTACK, effectAttack);

                    atkHero.effectController.addBattleEffect(new EffectCount(BattleEffectType.BUFF_ATTACK, skillEffect.round, effectAttack).setSkillType(effectType.value));
                    resultEffect.add(new EffectEntity(atkHero, BattleEffectType.BUFF_ATTACK.value, atkHero.point.getAttack(), effectAttack));
                    break;
                }
                case ATTACK_PER_LEVEL2: {
                    int sign = skillEffect.num > 0 ? 1 : -1;
                    long effectAttack = (long) (point.getAttack() * skillEffect.num);
                    effectAttack = Math.min(Math.abs(effectAttack), atkHero.point.getAttack()) * sign;

                    effectAttack = point.addAttack(effectAttack);
                    effectController.addBattleEffect(new EffectCount(BattleEffectType.BUFF_ATTACK, skillEffect.round, effectAttack));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.BUFF_ATTACK.value, point.getAttack(), effectAttack));
                    break;
                }
                case COPY_ENEMY_ATTACK2: {
                    long effectAttack = atkHero.point.addAttack((int) (skillEffect.num * point.getAttack()));
                    atkHero.point.add(Point.TOTAL_COPY_ATTACK2, effectAttack);

                    atkHero.effectController.addBattleEffect(new EffectCount(BattleEffectType.BUFF_ATTACK, skillEffect.round, effectAttack).setSkillType(effectType.value));
                    resultEffect.add(new EffectEntity(atkHero, BattleEffectType.BUFF_ATTACK.value, atkHero.point.getAttack(), effectAttack));
                    break;
                }
                case COPY_ENEMY_ATTACK: {
                    long addAtk = oppTeam.stream().filter(hero -> hero.isAlive()).mapToLong(hero -> (long) (hero.point.getAttack() * skillEffect.num)).sum();
                    if (addAtk > 0) {
                        long effectAttack = atkHero.point.addAttack((int) addAtk);
                        atkHero.point.add(Point.TOTAL_COPY_ATTACK, effectAttack);

                        atkHero.effectController.addBattleEffect(new EffectCount(BattleEffectType.BUFF_ATTACK, skillEffect.round, effectAttack).setSkillType(effectType.value));
                        resultEffect.add(new EffectEntity(atkHero, BattleEffectType.BUFF_ATTACK.value, atkHero.point.getAttack(), effectAttack));
                    }
                    break;
                }
                case ENERGY_SEAL: {
                    int sealHp = (int) (point.get(Point.BASE_HP) * skillEffect.num);
                    int sealAtk = (int) (atkHero.point.getAttack() * skillEffect.num1);

                    // Chỉ có 1 khiên duy nhất
                    effectController.remove(BattleEffectType.EFFECT_ENERGY_SEAL);

                    effectController.addBattleEffect(new EffectCount(BattleEffectType.EFFECT_ENERGY_SEAL, skillEffect.round, sealHp).setValue2(sealAtk));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_ENERGY_SEAL.value));
                    break;
                }
                case ENERGY_SEAL_2: {
                    int sealHp = (int) (point.get(Point.BASE_HP) * skillEffect.num);
                    int sealAtk = (int) (atkHero.point.getAttack() * skillEffect.num1);
                    // Chỉ có 1 khiên duy nhất
                    effectController.remove(BattleEffectType.EFFECT_ENERGY_SEAL_2);

                    effectController.addBattleEffect(new EffectCount(BattleEffectType.EFFECT_ENERGY_SEAL_2, skillEffect.round, sealHp).setValue2(sealAtk));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_ENERGY_SEAL_2.value));
                    break;
                }
                case ENERGY_SEAL_3: {
                    int sealHp = (int) (point.get(Point.BASE_HP) * skillEffect.num);
                    int sealAtk = (int) (atkHero.point.getAttack() * skillEffect.num1);
                    // Chỉ có 1 khiên duy nhất
                    effectController.remove(BattleEffectType.EFFECT_ENERGY_SEAL_3);

                    effectController.addBattleEffect(new EffectCount(BattleEffectType.EFFECT_ENERGY_SEAL_3, skillEffect.round, sealHp).setValue2(sealAtk));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_ENERGY_SEAL_3.value));
                    break;
                }
                case END_ROUND_SKILL: {
                    effectController.addBattleEffect(new EffectCount(atkHero, BattleEffectType.EFFECT_SKILL_END_ROUND, skillEffect.round, (int) skillEffect.num));
                    break;
                }
                case ANGER_ENDROUND: {
                    effectController.addBattleEffect(new EffectCount(atkHero, BattleEffectType.EFFECT_ANGER_END_ROUND, skillEffect.round, (int) skillEffect.num));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_ANGER_END_ROUND.value));
                    break;
                }
                case HOANG_LOAN: {
                    effectController.addBattleEffect(new EffectCount(atkHero, BattleEffectType.EFFECT_HOANG_LOAN, skillEffect.round, (int) (skillEffect.num * 1000)));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_HOANG_LOAN.value));
                    break;
                }
                case SKILL_DAMAGE_NUMBER_BURN_ENEMY: {
                    long number = oppTeam.stream().filter(hero -> hero.isAlive() && hero.effectController.contain(BattleEffectType.EFFECT_DOT_FIRE)).count();
                    for (int i = 0; i < number; i++) {
                        point.addSkillDamage((int) (skillEffect.num));
                        effectController.addBattleEffect(new EffectCount(BattleEffectType.BUFF_SKILL_DAMAGE, skillEffect.round, (int) (skillEffect.num * number)));
                        resultEffect.add(new EffectEntity(this, BattleEffectType.BUFF_SKILL_DAMAGE.value, point.getSkillDamage(), (int) (skillEffect.num * number)));
                    }
                    break;
                }
                case ATTACK_PER_LEVEL_NUMBER_BURN_ENEMY: {
                    long number = oppTeam.stream().filter(hero -> hero.isAlive() && hero.effectController.contain(BattleEffectType.EFFECT_DOT_FIRE)).count();
                    for (int i = 0; i < number; i++) {
                        long effectAttack = point.addAttack(skillEffect.num);
                        effectController.addBattleEffect(new EffectCount(BattleEffectType.BUFF_ATTACK, skillEffect.round, effectAttack));
                        resultEffect.add(new EffectEntity(this, BattleEffectType.BUFF_ATTACK.value, point.getAttack(), effectAttack));
                    }
                    break;
                }
                case IMMORTAL:
                    resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_IMMORTAL.value));
                    immortal = (int) skillEffect.num;
                    break;
                case IMMORTAL2:
                    resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_IMMORTAL2.value));
                    immortal2 = (int) skillEffect.num;
                    break;
                case IMMORTAL_BY_OPP_TURN:
                    resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_IMMORTAL_BY_OPP_TURN.value));
                    immortalByOppTurn = (int) skillEffect.num;
                    break;
                case CONTINUE_HEAL: { // Chỉ số công của người buff
                    if (point.getHP() > 0) {
                        long healHp = (long) (skillEffect.num * atkHero.point.getAttack() / 2);
                        long effectHp = point.addHp(healHp);
                        resultEffect.add(new EffectEntity(this, BattleEffectType.BUFF_HP.value, point.getHP(), effectHp));
                        addLogHeal(effectHp);

                        effectController.addBattleEffect(new EffectCount(this, BattleEffectType.EFFECT_CONTINUE_HEAL, skillEffect.round, healHp));
                        resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_CONTINUE_HEAL.value));
                    }
                    break;
                }
                case CONTINUE_HEAL_2: { // máu tối đa của bản thân
                    if (point.getHP() > 0) {
                        long healHp = (long) (skillEffect.num * point.get(Point.BASE_HP) / 2);
                        long effectHp = point.addHp(healHp);
                        resultEffect.add(new EffectEntity(this, BattleEffectType.BUFF_HP.value, point.getHP(), effectHp));
                        addLogHeal(effectHp);

                        effectController.addBattleEffect(new EffectCount(this, BattleEffectType.EFFECT_CONTINUE_HEAL, skillEffect.round, healHp));
                        resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_CONTINUE_HEAL.value));
                    }
                    break;
                }
                case REVIVE: {
                    if (!point.isRevived() && point.getHP() <= 0) {
                        point.set(Point.REVIVED, 1);
                        long newHp = (long) (point.get(Point.BASE_HP) * skillEffect.num);
                        if (newHp > point.get(Point.BASE_HP)) newHp = point.get(Point.BASE_HP);
                        point.set(Point.HP, newHp);
                        resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_REVIVE.value, newHp));
                        resultEffect.addAll(effectController.forceRemoveAllEffect());
                    }
                    break;
                }
                case WATCHER_MARK_MORE_DAMAGE_TAKEN: {
                    effectController.addBattleEffect(new EffectCount(BattleEffectType.EFFECT_WATCHER_MARK_MORE_DAMAGE_TAKEN, skillEffect.round, (int) (skillEffect.num * 1000)));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_WATCHER_MARK_MORE_DAMAGE_TAKEN.value));
                    break;
                }
                case RANGER_DOT_BLOOD: {
                    if (HeroType.CLASS_RANGER == clazz) {
                        int damage = (int) (atkHero.point.getAttack() * skillEffect.num);
                        effectController.addBattleEffect(new EffectCount(atkHero, BattleEffectType.EFFECT_DOT_BLOOD, skillEffect.round, damage));
                        resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_DOT_BLOOD.value));
                    }
                    break;
                }
                case FRONT_DOT_BLOOD: {
                    if (isFrontLine()) {
                        int damage = (int) (atkHero.point.getAttack() * skillEffect.num);
                        effectController.addBattleEffect(new EffectCount(atkHero, BattleEffectType.EFFECT_DOT_BLOOD, skillEffect.round, damage));
                        resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_DOT_BLOOD.value));
                    }
                    break;
                }
                case MAGE_DOT_BLOOD: {
                    if (HeroType.CLASS_MAGE == clazz) {
                        int damage = (int) (atkHero.point.getAttack() * skillEffect.num);
                        effectController.addBattleEffect(new EffectCount(atkHero, BattleEffectType.EFFECT_DOT_BLOOD, skillEffect.round, damage));
                        resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_DOT_BLOOD.value));
                    }
                    break;
                }
                case WARRIOR_FIRE: {
                    if (HeroType.CLASS_WARRIOR == clazz) {
                        int damage = (int) (atkHero.point.getAttack() * skillEffect.num);
                        effectController.addBattleEffect(new EffectCount(BattleEffectType.EFFECT_DOT_FIRE, skillEffect.round, damage));
                        resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_DOT_FIRE.value));
                    }
                    break;
                }
                case WEAKEN: {
                    effectController.addBattleEffect(new EffectCount(BattleEffectType.EFFECT_WEAKEN, skillEffect.round, 0));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_WEAKEN.value));
                    mode.analysis.addControlEffect(atkHero, this, BattleEffectType.EFFECT_WEAKEN);
                    break;
                }
                case DEATH_MARK: {
                    effectController.addBattleEffect(new EffectCount(BattleEffectType.EFFECT_DEATH_MARK, skillEffect.round));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_DEATH_MARK.value));
                    break;
                }
                case DEATH_MARK_2: {
                    effectController.addBattleEffect(new EffectCount(BattleEffectType.EFFECT_DEATH_MARK_2, skillEffect.round));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_DEATH_MARK_2.value));
                    break;
                }
                case FEAR: {
                    if (!isBoss) {
                        effectController.addBattleEffect(new EffectCount(BattleEffectType.EFFECT_FEAR, skillEffect.round));
                        resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_FEAR.value));
                        mode.analysis.addControlEffect(atkHero, this, BattleEffectType.EFFECT_FEAR);
                    }
                    break;
                }
                case MARK_THEO_DOI: {
                    effectController.addBattleEffect(new EffectCount(atkHero, BattleEffectType.EFFECT_MARK_THEO_DOI, skillEffect.round, (int) (skillEffect.num * 1000)));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_MARK_THEO_DOI.value));
                    break;
                }
                case LIGHTNING_MARK_SKEREI: {
                    effectController.addBattleEffect(new EffectCount(BattleEffectType.EFFECT_LIGHTNING_MARK_SKEREI, skillEffect.round, (int) (skillEffect.num * 1000)));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_LIGHTNING_MARK_SKEREI.value));
                    break;
                }
                case CRITICAL_STRIKE_MARK: {
                    effectController.addBattleEffect(new EffectCount(BattleEffectType.EFFECT_CRITICAL_STRIKE_MARK, 15, (int) (skillEffect.num * 1000)));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_CRITICAL_STRIKE_MARK.value));
                    break;
                }
                case STEAL_ARMOR: {
                    long effectArmor = atkHero.point.addAttack((int) (skillEffect.num * point.getArmor()));
                    atkHero.effectController.addBattleEffect(new EffectCount(BattleEffectType.BUFF_ARMOR, skillEffect.round, effectArmor));
                    resultEffect.add(new EffectEntity(atkHero, BattleEffectType.BUFF_ARMOR.value, atkHero.point.getArmor(), effectArmor));
                    break;
                }
                case HEAL_BY_BLOCK_DAMAGE: {
                    if (atkHero.point.getHP() > 0 && damageBlock > 0) {
                        long effectHp = atkHero.point.addHp((int) (skillEffect.num * damageBlock / 2));
                        resultEffect.add(new EffectEntity(atkHero, BattleEffectType.BUFF_HP.value, atkHero.point.getHP(), effectHp));
                        atkHero.addLogHeal(effectHp);
                    }
                    break;
                }
                case HEAL_HP_FROM_DAMAGE: {
                    if (atkHero.point.getHP() > 0) {
                        long effectHp = atkHero.point.addHp((int) (skillEffect.num * atkHero.point.getAttack()));
                        resultEffect.add(new EffectEntity(atkHero, BattleEffectType.BUFF_HP.value, atkHero.point.getHP(), effectHp));
                        atkHero.addLogHeal(effectHp);
                    }
                    break;
                }
                case HEAL_BY_ATTACK: {
                    if (point.getHP() > 0) {
                        long effectHp = point.addHp((int) (skillEffect.num * atkHero.point.get(Point.ATTACK) / 2));
                        resultEffect.add(new EffectEntity(this, BattleEffectType.BUFF_HP.value, point.getHP(), effectHp));
                        atkHero.addLogHeal(effectHp);
                    }
                    break;
                }
                case HEAL_BY_MAX_HP: {
                    if (point.getHP() > 0) {
                        long effectHp = point.addHp((int) (skillEffect.num * point.get(Point.BASE_HP)));
                        resultEffect.add(new EffectEntity(this, BattleEffectType.BUFF_HP.value, point.getHP(), effectHp));
                        atkHero.addLogHeal(effectHp);
                    }
                    break;
                }
                case DOT_FIRE: {
                    int effectAttack = (int) (atkHero.point.getAttack() * skillEffect.num);
                    effectController.addBattleEffect(new EffectCount(atkHero, BattleEffectType.EFFECT_DOT_FIRE, skillEffect.round, effectAttack));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_DOT_FIRE.value));
                    break;
                }
                case DOT_MAX_HP: {
                    long effectAttack = (long) (point.getMaxHp() * skillEffect.num);
                    long maxAttack = (long) (atkHero.point.getAttack() * skillEffect.num1 / 100);
                    effectAttack = effectAttack < maxAttack ? effectAttack : maxAttack;
                    effectController.addBattleEffect(new EffectCount(atkHero, BattleEffectType.EFFECT_DOT_FIRE, skillEffect.round, effectAttack));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_DOT_FIRE.value));
                    break;
                }
                case DOT_ENERGY: {
                    long effectAttack = (long) (atkHero.point.getAttack() * skillEffect.num * point.getAnger());
                    effectController.addBattleEffect(new EffectCount(atkHero, BattleEffectType.EFFECT_DOT_FIRE, skillEffect.round, effectAttack));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_DOT_FIRE.value));
                    break;
                }
                case DOT_BLOOD: {
                    int effectAttack = (int) (atkHero.point.getAttack() * skillEffect.num);
                    effectController.addBattleEffect(new EffectCount(atkHero, BattleEffectType.EFFECT_DOT_BLOOD, skillEffect.round, effectAttack));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_DOT_BLOOD.value));
                    break;
                }
                case ASSASSIN_POISON: {
                    if (HeroType.CLASS_ASSASSIN == clazz) {
                        int effectAttack = (int) (atkHero.point.getAttack() * skillEffect.num);
                        effectController.addBattleEffect(new EffectCount(atkHero, BattleEffectType.EFFECT_DOT_POISON, skillEffect.round, effectAttack));
                        resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_DOT_POISON.value));
                    }
                    break;
                }
                case DOT_POISON: {
                    int effectAttack = (int) (atkHero.point.getAttack() * skillEffect.num);
                    effectController.addBattleEffect(new EffectCount(atkHero, BattleEffectType.EFFECT_DOT_POISON, skillEffect.round, effectAttack));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_DOT_POISON.value));
                    break;
                }
                case DOT_BLOOD_EXACT_DAMAGE: {
                    effectController.addBattleEffect(new EffectCount(atkHero, BattleEffectType.EFFECT_EXACT_DOT_BLOOD, skillEffect.round, (int) skillEffect.num));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_EXACT_DOT_BLOOD.value));
//                    addBattleEffect(new EffectCount(BattleEffectType.EFFECT_DOT_BLOOD, skillEffect.round, (int) skillEffect.num));
//                    resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_DOT_BLOOD.value));
                    break;
                }
                case DOT_POISON_EXACT_DAMAGE: {
                    effectController.addBattleEffect(new EffectCount(atkHero, BattleEffectType.EFFECT_EXACT_DOT_POISON, skillEffect.round, (int) skillEffect.num));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_EXACT_DOT_POISON.value));
//                    addBattleEffect(new EffectCount(BattleEffectType.EFFECT_DOT_POISON, skillEffect.round, (int) skillEffect.num));
//                    resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_DOT_POISON.value));
                    break;
                }
                case DOT_FIRE_EXTRA_DAMAGE: {
                    effectController.addBattleEffect(new EffectCount(atkHero, BattleEffectType.EFFECT_EXTRA_BURNING, skillEffect.round, (int) (skillEffect.num * 1000)));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_EXTRA_BURNING.value));
                    break;
                }
                case DOT_BLOOD_EXTRA_DAMAGE: {
                    effectController.addBattleEffect(new EffectCount(atkHero, BattleEffectType.EFFECT_EXTRA_BLEED, skillEffect.round, (int) (skillEffect.num * 1000)));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_EXTRA_BLEED.value));
                    break;
                }
                case DOT_POISON_EXTRA_DAMAGE: {
                    effectController.addBattleEffect(new EffectCount(atkHero, BattleEffectType.EFFECT_EXTRA_POISON, skillEffect.round, (int) (skillEffect.num * 1000)));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_EXTRA_POISON.value));
                    break;
                }
                case ROUND_MARK_DAMAGE: {
                    int effectAttack = (int) (atkHero.point.getAttack() * skillEffect.num);
                    effectController.addBattleEffect(new EffectCount(atkHero, BattleEffectType.EFFECT_ROUND_MARK, skillEffect.round, effectAttack));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_ROUND_MARK.value));
                    break;
                }
                case ROUND_MARK_DAMAGE2: {
                    int effectAttack = (int) (atkHero.point.getAttack() * skillEffect.num);
                    effectController.addBattleEffect(new EffectCount(atkHero, BattleEffectType.EFFECT_ROUND_MARK2, skillEffect.round, effectAttack));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_ROUND_MARK2.value));
                    break;
                }
                case STUN_IF_BELOW_HP: {
                    if (point.getHP() > atkHero.point.getHP() && point.get(Point.SPEC_IMMUNE_STUN) == 0) {
                        effectController.addBattleEffect(new EffectCount(BattleEffectType.EFFECT_STUN, skillEffect.round));
                        resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_STUN.value));
                        mode.analysis.addControlEffect(atkHero, this, BattleEffectType.EFFECT_STUN);
                    }
                    break;
                }
                case STONE_ATK_EXACT_DAMAGE: {
                    effectController.addBattleEffect(new EffectCount(atkHero, BattleEffectType.EFFECT_EXTRA_STONE, skillEffect.round, (int) (skillEffect.num * 1000)));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.EFFECT_EXTRA_STONE.value));
                    break;
                }
                case ARMOR_BY_NUMBER: {
                    long effectArmor = point.addLongArmor((long) skillEffect.num);
                    effectController.addBattleEffect(new EffectCount(BattleEffectType.BUFF_ARMOR, skillEffect.round, effectArmor));
                    resultEffect.add(new EffectEntity(this, BattleEffectType.BUFF_ARMOR.value, point.getArmor(), effectArmor));
                    break;
                }
                default:
                    Integer buffPointIndex = SkillEffectType.buffPointIndex(skillEffect.type, clazz.name);
                    if (buffPointIndex != null) { // buff index
                        switch (buffPointIndex) {
                            case Point.SPEC_CRIT_TIME_REDUCE:
                            case Point.SPEC_REDUCE_DAMAGE_A:
                                point.add(buffPointIndex, (long) (skillEffect.num * 1000));
                                break;
                            case Point.SPEC_CRIT_TIME_REDUCE2:
                                point.add(buffPointIndex, (long) (skillEffect.num / 2));
                                effectController.addBattleEffect(new EffectCount(BattleEffectType.EFFECT_CRIT_TIME_REDUCE2, skillEffect.round, 0));
                                break;
                            case Point.SPEC_MORE_HEAL:
                                int value = (int) (skillEffect.num * 1000);
                                point.addMoreHeal(value);
                                effectController.addBattleEffect(new EffectCount(BattleEffectType.BUFF_MORE_HEAL, skillEffect.round, value));
                                resultEffect.add(new EffectEntity(this, BattleEffectType.BUFF_MORE_HEAL.value, point.getMoreHeal(), value));
                                break;
                            case Point.SKILL_DAMAGE:
                                point.addSkillDamage((int) skillEffect.num);
                                effectController.addBattleEffect(new EffectCount(BattleEffectType.BUFF_SKILL_DAMAGE, skillEffect.round, (int) skillEffect.num));
                                resultEffect.add(new EffectEntity(this, BattleEffectType.BUFF_SKILL_DAMAGE.value, point.getSkillDamage(), (int) skillEffect.num));
                                break;
                            case Point.ATTACK:
                                long effectAttack = point.addAttack(skillEffect.num);
                                effectController.addBattleEffect(new EffectCount(BattleEffectType.BUFF_ATTACK, skillEffect.round, effectAttack));
                                resultEffect.add(new EffectEntity(this, BattleEffectType.BUFF_ATTACK.value, point.getAttack(), effectAttack));
                                break;
                            case Point.ARMOR:
                                long effectArmor = point.addArmor(skillEffect.num);
                                effectController.addBattleEffect(new EffectCount(BattleEffectType.BUFF_ARMOR, skillEffect.round, effectArmor));
                                resultEffect.add(new EffectEntity(this, BattleEffectType.BUFF_ARMOR.value, point.getArmor(), effectArmor));
                                break;
                            case Point.ANGER:
                                long effectAnger = addAnger((int) skillEffect.num);
                                resultEffect.add(new EffectEntity(this, BattleEffectType.BUFF_ANGER.value, point.getAnger(), effectAnger));
                                break;
                            case Point.HP:
                                break;
                            case Point.SPEED:
                                point.addSpeed((int) skillEffect.num);
                                effectController.addBattleEffect(new EffectCount(BattleEffectType.BUFF_SPEED, skillEffect.round, (int) skillEffect.num));
                                resultEffect.add(new EffectEntity(this, BattleEffectType.BUFF_SPEED.value, point.getSpeed(), (int) skillEffect.num));
                                mode.sortHeroSpeed();
                                break;
                            case Point.ANTI_ARMOR_BREAK:
                                point.addAntiArmorBreak((int) skillEffect.num);
                                effectController.addBattleEffect(new EffectCount(BattleEffectType.BUFF_ANTI_ARMOR_BREAK, skillEffect.round, (int) skillEffect.num));
                                resultEffect.add(new EffectEntity(this, BattleEffectType.BUFF_ANTI_ARMOR_BREAK.value, point.getAntiArmorBreak(), (int) skillEffect.num));
                                break;
                            case Point.ARMOR_BREAK:
                                point.addArmorBreak((int) skillEffect.num);
                                effectController.addBattleEffect(new EffectCount(BattleEffectType.BUFF_ARMOR_BREAK, skillEffect.round, (int) skillEffect.num));
                                resultEffect.add(new EffectEntity(this, BattleEffectType.BUFF_ARMOR_BREAK.value, point.getArmorBreak(), (int) skillEffect.num));
                                break;
                            case Point.PRECISION:
                                int addPrecision = (int) (skillEffect.num / 2);
                                point.addPrecision(addPrecision);
                                effectController.addBattleEffect(new EffectCount(BattleEffectType.BUFF_PRECISION, skillEffect.round, addPrecision));
                                resultEffect.add(new EffectEntity(this, BattleEffectType.BUFF_PRECISION.value, point.getPrecision(), addPrecision));
                                break;
                            case Point.BLOCK:
                                int addBlock = (int) (skillEffect.num / 2);
                                point.addBlock(addBlock);
                                effectController.addBattleEffect(new EffectCount(BattleEffectType.BUFF_BLOCK, skillEffect.round, addBlock));
                                resultEffect.add(new EffectEntity(this, BattleEffectType.BUFF_BLOCK.value, point.getPrecision(), addBlock));
                                break;
                            case Point.CRIT:
                                int addCrit = (int) (skillEffect.num / 2);
                                point.addCrit(addCrit);
                                effectController.addBattleEffect(new EffectCount(BattleEffectType.BUFF_CRIT, skillEffect.round, addCrit));
                                resultEffect.add(new EffectEntity(this, BattleEffectType.BUFF_CRIT.value, point.getCrit(), addCrit));
                                break;
                            case Point.CRIT_DAMAGE:
                                int addCritDamage = (int) (skillEffect.num / 2);
                                point.addCritDamage(addCritDamage);
                                effectController.addBattleEffect(new EffectCount(BattleEffectType.BUFF_CRIT_DAMAGE, skillEffect.round, addCritDamage));
                                resultEffect.add(new EffectEntity(this, BattleEffectType.BUFF_CRIT_DAMAGE.value, point.getCritDamage(), addCritDamage));
                                break;
                            case Point.REDUCE_DAMAGE:
                                point.addReduceDamage((int) skillEffect.num);
                                effectController.addBattleEffect(new EffectCount(BattleEffectType.BUFF_REDUCE_DAMAGE, skillEffect.round, (int) skillEffect.num));
                                resultEffect.add(new EffectEntity(this, BattleEffectType.BUFF_REDUCE_DAMAGE.value, point.getReduceDamage(), (int) skillEffect.num));
                                break;
                            case Point.CONTROL_IMMUNE:
                                point.addControlImmune((int) skillEffect.num);
                                effectController.addBattleEffect(new EffectCount(BattleEffectType.BUFF_CONTROL_IMMUNE, skillEffect.round, (int) skillEffect.num));
                                resultEffect.add(new EffectEntity(this, BattleEffectType.BUFF_CONTROL_IMMUNE.value, point.getControlImmune(), (int) skillEffect.num));
                                break;
                            case Point.HOLY_DAMAGE:
                                point.addHolyDamage((int) skillEffect.num);
                                effectController.addBattleEffect(new EffectCount(BattleEffectType.BUFF_HOLY_DAMAGE, skillEffect.round, (int) skillEffect.num));
                                resultEffect.add(new EffectEntity(this, BattleEffectType.BUFF_HOLY_DAMAGE.value, point.getHolyDamage(), (int) skillEffect.num));
                                break;
                            case Point.SPEC_ADD_DAMAGE_AGAINST_DEATH_MARK:
                                point.add(Point.SPEC_ADD_DAMAGE_AGAINST_DEATH_MARK, (int) (skillEffect.num * 1000));
                                break;
                            case Point.SPEC_ADD_DAMAGE_AGAINST_DEATH_MARK_2:
                                point.add(Point.SPEC_ADD_DAMAGE_AGAINST_DEATH_MARK_2, (int) (skillEffect.num * 1000));
                                break;
                        }
                    } else {
                        BattleEffectType battleEffect = getBattleEffect(effectType);
                        if (battleEffect != null) {
                            if ((battleEffect == BattleEffectType.EFFECT_SILENCE && point.get(Point.SPEC_IMMUNE_SILENCE) > 0)
                                    || (battleEffect == BattleEffectType.EFFECT_STONE && point.get(Point.SPEC_IMMUNE_STONE) > 0)
                                    || (battleEffect == BattleEffectType.EFFECT_STUN && point.get(Point.SPEC_IMMUNE_STUN) > 0)
                                    || (battleEffect == BattleEffectType.EFFECT_FREEZE && point.get(Point.SPEC_IMMUNE_FREEZE) > 0))
                                return new ArrayList<>();
//                            if (mode.nextRand() < skillEffect.ratio) {
                            mode.analysis.addControlEffect(atkHero, this, battleEffect);
                            effectController.addBattleEffect(new EffectCount(battleEffect, skillEffect.round));
                            resultEffect.add(new EffectEntity(this, battleEffect.value));
//                            }
                        }
                    }
            }
        }
        return resultEffect;
    }

    private boolean isBuffSuccess(SkillEffectType effectType, SkillEntity.SkillEffect skillEffect) {
        BattleEffectType battleEffect = getBattleEffect(effectType);
        if (battleEffect != null && BattleEffectType.aCCEffect.contains(battleEffect)) {
            long controlImmune = point.getControlImmune();
            switch (battleEffect) {
                case EFFECT_STUN:
                    controlImmune += point.get(Point.SPEC_CONTROL_IMMUNE_STUN);
                    break;
                case EFFECT_FREEZE:
                    controlImmune += point.get(Point.SPEC_CONTROL_IMMUNE_FREEZE);
                    break;
                case EFFECT_STONE:
                    controlImmune += point.get(Point.SPEC_CONTROL_IMMUNE_STONE);
                    break;
                case EFFECT_FEAR:
                    controlImmune += point.get(Point.SPEC_CONTROL_IMMUNE_FEAR);
                    break;
            }
            int newRatio = (int) (1000 * (skillEffect.ratio * (1f - controlImmune / 1000f)));
            return mode.nextRand() < newRatio;
        }
        return mode.nextRand() < skillEffect.ratio * 1000;
    }

    BattleEffectType getBattleEffect(SkillEffectType effect) {
        if (SkillEffectType.mBuffByClass.get("").contains(SkillEffectType.get(effect.value))) { // buff hiệu ứng theo clazz
            if (SkillEffectType.mBuffByClass.get(clazz.name).contains(SkillEffectType.get(effect.value))) {
                return SkillEffectType.getBattleEffect(effect);
            }
            return null;
        }
        return SkillEffectType.getBattleEffect(effect);
    }
    //endregion

    //region Proto
    public Pbmethod.PbBattleHero.Builder toProto() {
        Pbmethod.PbBattleHero.Builder builder = Pbmethod.PbBattleHero.newBuilder();
        builder.setHeroId(heroId);
        builder.setPos(position).setSkin(skin);
        builder.setLevel(level);
        builder.setStar(star);
        builder.setTier(tier);
        builder.addAllPoint(point.getListValue());
        return builder;
    }

    public PbJBattleHero toPbJ() {
        PbJBattleHero hero = new PbJBattleHero();
        hero.setHeroId(heroId);
        hero.setPos(position);
        hero.setLevel(level);
        hero.setStar(star);
        hero.setTier(tier);
        hero.addAllPoint(point.getListValue());

        return hero;
    }
    //endregion

    //region Hero Status
    public boolean isAlive() {
        return isHero() && point.getHP() > 0;
    }

    public boolean isHero() {
        return team != 0;
    }

    public boolean isPet() {
        return team != 0 && position == 6;
    }

    public boolean isSameLine(HeroBattleEntity hero) {
        if ((hero.position == 0 || hero.position == 1) && (position == 0 || position == 1)) {
            return true;
        } else return hero.position != 0 && hero.position != 1 && position != 0 && position != 1;
    }

    public boolean isFrontLine() {
        if (position < 2) return true;
        for (int i = 0; i < 2; i++) {
            if (myTeam.get(i).isHero() && myTeam.get(i).point.getHP() > 0) return false;
        }
        return true;
    }

    public boolean isBackLine() {
        if (position >= 2) return true;
        for (int i = 2; i < 6; i++) {
            if (myTeam.get(i).isHero() && myTeam.get(i).point.getHP() > 0) {
                return false;
            }
        }
        return true;
    }

    public boolean hasFrontLineAlive() {
        return myTeam.stream().filter(hero -> hero.isAlive() && hero.isFrontLine()).findFirst().orElse(null) != null;
    }

    public boolean sameHero(HeroBattleEntity hero) {
        return hero.team == team && hero.position == position;
    }

    public boolean couldTarget() {
        return isHero() && point.getHP() > 0;
    }

    public boolean couldDoActiveSkill() {
        return !effectController.contain(BattleEffectType.EFFECT_SILENCE);
    }

    public boolean couldProcessEffect(int kind) {
        if (kind == 1) {
            return couldCounterAttack();
        }
        return true;
    }

    public boolean couldCounterAttack() {
        return isHero() && point.getHP() > 0
                && !effectController.contain(BattleEffectType.EFFECT_STUN)
                && !effectController.contain(BattleEffectType.EFFECT_FREEZE)
                && !effectController.contain(BattleEffectType.EFFECT_STONE);
    }

    public boolean couldAttack() {
        return isHero() && point.getHP() > 0 && !roundAttack
                && !effectController.contain(BattleEffectType.EFFECT_STUN)
                && !effectController.contain(BattleEffectType.EFFECT_FREEZE)
                && !effectController.contain(BattleEffectType.EFFECT_STONE)
                && !(effectController.contain(BattleEffectType.EFFECT_FEAR) && point.getAnger() < 100)
                && !(effectController.contain(BattleEffectType.EFFECT_FEAR) && effectController.contain(BattleEffectType.EFFECT_SILENCE) && point.getAnger() >= 100);
    }
    //endregion

    public List<SkillEntity> getTriggerSkill(TriggerType trigger) {
        List<SkillEntity> aTriggerSkill = new ArrayList<>();
        for (SkillEntity passive : passiveSkills) {
            if (passive.trigger == trigger.value) aTriggerSkill.add(passive);
        }
        return aTriggerSkill;
    }

    public float getSkillDamage(boolean isActiveSkill) {
        if (isActiveSkill) {
            return buffSkillDamage + (float) point.getSkillDamage() / 1000;
        }
        return (float) point.getSkillDamage() / 1000;
    }

    public void addLogDef(long value) {
        logDef += Math.abs(value);
    }

    public void addLogDamage(long value) {
        logDamage += Math.abs(value);
        if (team == 1) mode.totalDamageByTeam1 += Math.abs(value);
        mode.analysis.cntMaxDamageTurn(id, Math.abs(value)); // Đếm max damage trong 1 turn
    }

    public void addLogHeal(long value) {
        logHeal += Math.abs(value);
    }

    public String toLog() {
        return String.format("team=%s, pos=%s, heroId=%s", team, position, heroId);
    }

    public long addHp(HeroBattleEntity atkHero, long damageTaken, List<EffectEntity> aBattleEffect) {
        if (immortal > 0) {
            if (--immortal <= 0 && aBattleEffect != null)
                aBattleEffect.addAll(Arrays.asList(EffectEntity.getRemoveInstance(this, BattleEffectType.EFFECT_IMMORTAL.value)));
            return damageTaken;
        }
        if (immortal2 > 0) {
            if (--immortal2 <= 0 && aBattleEffect != null)
                aBattleEffect.addAll(Arrays.asList(EffectEntity.getRemoveInstance(this, BattleEffectType.EFFECT_IMMORTAL2.value)));
            return damageTaken;
        }
        if (immortalByOppTurn > 0) {
            return damageTaken;
        }
        long effectHp = point.addHp(damageTaken);
        // Log for statistics
        mode.addTurnDamage(effectHp);
        if (atkHero != null) atkHero.addLogDamage(effectHp);
        addLogDef(effectHp);
        turnDamageHp += Math.abs(effectHp);
        return effectHp;
    }

    public void addLogCrit(HeroBattleEntity atkHero, long effectHp) {
        if (atkHero != null) atkHero.logCritDamage += Math.abs(effectHp);
    }

    private long[] calculateDamageToSeal(HeroBattleEntity atkHero, long damageTaken) {
        long damageToSeal = 0;
        long counterDamage = 0;
        List<EffectCount> aEffect = effectController.get(BattleEffectType.EFFECT_ENERGY_SEAL);
        { // check energy seal
            if (aEffect != null && !aEffect.isEmpty()) {
                for (int i = 0; i < aEffect.size(); i++) {
                    if (damageTaken > 0) {
                        EffectCount effect = aEffect.get(i);
                        long value = Math.min(effect.value, damageTaken);
                        damageToSeal += value;
                        effect.value -= value;
                        damageTaken -= value;
                        if (effect.value <= 0) counterDamage += effect.value2;
                    }
                }
                for (int i = aEffect.size() - 1; i >= 0; i--)
                    if (aEffect.get(i).value <= 0) aEffect.remove(i);
            }
        }

        // Log for statistics
        mode.addTurnDamage(damageToSeal);
        if (atkHero != null) atkHero.addLogDamage(damageToSeal);
        addLogDef(damageToSeal);

        return new long[]{damageTaken, damageToSeal, counterDamage};
    }

    private long[] calculateDamageToSeal2(HeroBattleEntity atkHero, long damageTaken) {
        long damageToSeal = 0;
        long counterDamage = 0;
        List<EffectCount> aEffect = effectController.get(BattleEffectType.EFFECT_ENERGY_SEAL_2);
        { // check energy seal
            if (aEffect != null && !aEffect.isEmpty()) {
                for (int i = 0; i < aEffect.size(); i++) {
                    if (damageTaken > 0) {
                        EffectCount effect = aEffect.get(i);
                        long value = Math.min(effect.value, damageTaken);
                        damageToSeal += value;
                        effect.value -= value;
                        damageTaken -= value;
                        if (effect.value <= 0) counterDamage += effect.value2;
                    }
                }
                for (int i = aEffect.size() - 1; i >= 0; i--)
                    if (aEffect.get(i).value <= 0) aEffect.remove(i);
            }
        }

        // Log for statistics
        mode.addTurnDamage(damageToSeal);
        if (atkHero != null) atkHero.addLogDamage(damageToSeal);
        addLogDef(damageToSeal);

        return new long[]{damageTaken, damageToSeal, counterDamage};
    }

    private long[] calculateDamageToSeal3(HeroBattleEntity atkHero, long damageTaken) {
        long damageToSeal = 0;
        long counterDamage = 0;
        List<EffectCount> aEffect = effectController.get(BattleEffectType.EFFECT_ENERGY_SEAL_3);
        { // check energy seal
            if (aEffect != null && !aEffect.isEmpty()) {
                for (int i = 0; i < aEffect.size(); i++) {
                    if (damageTaken > 0) {
                        EffectCount effect = aEffect.get(i);
                        long value = Math.min(effect.value, damageTaken);
                        damageToSeal += value;
                        effect.value -= value;
                        damageTaken -= value;
                        if (effect.value <= 0) counterDamage += effect.value2;
                    }
                }
                for (int i = aEffect.size() - 1; i >= 0; i--)
                    if (aEffect.get(i).value <= 0) aEffect.remove(i);
            }
        }

        // Log for statistics
        mode.addTurnDamage(damageToSeal);
        if (atkHero != null) atkHero.addLogDamage(damageToSeal);
        addLogDef(damageToSeal);

        return new long[]{damageTaken, damageToSeal, counterDamage};
    }

    public void cntLostTurn(BattleEffectType battleEffect) {
        if (BattleEffectType.aCCEffect.contains(battleEffect) && !mode.currentTurn.isCC && !roundAttack) {
            mode.currentTurn.isCC = true;
            mode.analysis.get(id).cntLostTurn++;
        }
    }

    public boolean hasToAtkTeammate() {
        if (isFrontLine()) {
            if (effectController.contain(BattleEffectType.EFFECT_ATTACK_FRONT_LINE_ALLY)
                    || effectController.contain(BattleEffectType.EFFECT_ATTACK_FRONT_LINE_ALLY2)) {
                int otherPos = position == 0 ? 1 : 0;
                return myTeam.get(otherPos).isAlive();
            }
        }
        return false;
    }

    public boolean forceNormalSkill() {
        if (isFrontLine()) {
            if (effectController.contain(BattleEffectType.EFFECT_ATTACK_FRONT_LINE_ALLY)
                    || effectController.contain(BattleEffectType.EFFECT_ATTACK_FRONT_LINE_ALLY2)) {
                int otherPos = position == 0 ? 1 : 0;
                return myTeam.get(otherPos).isAlive();
            }
        }
        return false;
    }

    public long addAnger(long addAnger) {
        if (addAnger <= 0) return point.addAnger(addAnger);
//        long effectValue = effectController.countBattleEffect(BattleEffectType.EFFECT_HOANG_LOAN); // chỉ sổ giảm buff nộ
//        addAnger -= addAnger * effectValue / 1000;
        addAnger -= addAnger * (effectController.contain(BattleEffectType.EFFECT_HOANG_LOAN) ? CfgBattle.config.skill.hoangloan : 0);
        return point.addAnger(addAnger > 0 ? addAnger : 0);
    }

    private int countControlEnemy() {
        int number = (int) oppTeam.stream().filter(hero -> hero.isAlive() && (hero.effectController.contain(BattleEffectType.EFFECT_STONE) ||
                hero.effectController.contain(BattleEffectType.EFFECT_STUN) || hero.effectController.contain(BattleEffectType.EFFECT_SILENCE) ||
                hero.effectController.contain(BattleEffectType.EFFECT_FREEZE))).count();
        return number;
    }

    public void resetTurnDamageHp() {
        turnDamageHp = 0;
    }
}
