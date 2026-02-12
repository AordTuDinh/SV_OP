package monster.service.battle.common;

import com.google.gson.Gson;
import monster.config.CfgBattle;
import monster.config.penum.BattleType;
import monster.dao.mapping.main.ResHeroEntity;
import monster.server.Constans;
import monster.service.battle.common.config.*;
import monster.service.battle.common.entity.EffectCount;
import monster.service.battle.common.entity.HeroBattleEntity;
import monster.service.battle.common.entity.SkillEntity;
import monster.service.battle.common.entity.proto.AttackInfoEntity;
import monster.service.battle.common.entity.proto.EffectEntity;
import monster.service.battle.common.entity.proto.HeroTurnEntity;
import monster.service.battle.common.service.TargetService;
import monster.service.battle.dependence.BattleConfig;
import monster.service.battle.dependence.IMath;
import monster.service.battle.dependence.Point;
import monster.service.resource.ResHero;

import java.util.*;

public class PVPMode extends AMode {

    public PVPMode() {
        super();
    }

    public PVPMode(BattleType battleType) {
        super();
        this.battleType = battleType;
    }

    @Override
    public List<HeroTurnEntity> simulate() {
        initBattle();
        analysis.init(aHero);
        showTeam();

        currentTurn = new HeroTurnEntity(round);
        specTrigger(TriggerType.START_BATTLE);
        addTurn(currentTurn);

        while (round < maxRound && teamWin == 0) {
            if (isEndBattle()) break;
            debug("------------- round " + round + " -------------");
            // start round trigger
            specTrigger(TriggerType.START_ROUND);
            if (round == 3) checkSkillStealHp();
            if (round == 4) specTrigger(TriggerType.ROUND_4);
            else if (round == 6) specTrigger(TriggerType.ROUND_6);

            // process hero turn
            atkTeam.stream().filter(HeroBattleEntity::isHero).forEach(hero -> hero.roundAttack = false);
            defTeam.stream().filter(HeroBattleEntity::isHero).forEach(hero -> hero.roundAttack = false);
            this.turnIndex = -1;
            aHero.forEach(hero -> {
                int percent = Math.round(hero.point.getHP() / hero.point.getMaxHp() * 100);
                analysis.cntPercentHpStart(hero.id, percent);
            });
            int countTurn = 0;
            while (++turnIndex < aHero.size() && countTurn < 50) {
                processPetTurn(atkPet);
                processPetTurn(defPet);

                if (turnIndex == -1) turnIndex = 0;
                if (aHero.get(turnIndex).couldAttack()) {
                    processHeroTurn(aHero.get(turnIndex));
                    //if (aHero.get(turnIndex).team == 1) this.totalDamageByTeam1 += totalDamageByTurn;
                }
                if (isEndBattle()) break;
                countTurn++;
            }

            // process end round
            endRound();
            round++;
        }
        isEndBattle(); // check endRound phát cuối cho chắc
        checkSkillStealHp(); // check lần nữa trong trường hợp chưa đến round3
        if (teamWin == 0) teamWin = 2; // if deuce then atk team loose
        debug("teamWin = " + teamWin);
        return aHeroTurn;
    }

    private void checkSkillStealHp() {
        List<EffectEntity> aBattleEffect = new ArrayList<>();
        for (HeroBattleEntity hero : defTeam) {
            if (hero.isAlive() && hero.stealHp > 0) {
                long effectHp = hero.addHp(null, hero.stealHp, aBattleEffect);
                aBattleEffect.add(new EffectEntity(hero, BattleEffectType.BUFF_HP.value, hero.point.getHP(), effectHp, BattleConfig.HP_END_ROUND));
                hero.stealHp = 0;
            }
        }
        if (!aBattleEffect.isEmpty()) {
            HeroTurnEntity triggerTurn = new HeroTurnEntity(round);
            AttackInfoEntity atkInfo = new AttackInfoEntity();
            atkInfo.addListEffect(aBattleEffect);
            triggerTurn.aAttack.add(atkInfo);
            addTurn(triggerTurn);
        }
    }

    private void processPetTurn(HeroBattleEntity petHero) {
        if (petHero != null && petHero.point.getAnger() >= 8) {
            clearHeroCache(petHero);
            currentTurn = new HeroTurnEntity(petHero, round);

            petHero.buffSkillDamage = (float) petHero.point.getAnger() / 8 - 1;
            petHero.point.set(Point.ANGER, 0);

            processSkill(petHero, petHero.activeSkill, BattleConfig.SKILL_ACTIVE);

            List<HeroBattleEntity> aHero = new ArrayList<>(this.aHero);
            aHero.forEach(hero -> {
                if (hero.point.isHpBelow80Percent() && !heroBelow80HP.contains(hero)) {
                    heroBelow80HP.add(hero);
                    processTriggerSkill(hero, TriggerType.HP_BELOW_80);
                }
                if (hero.point.isHpBelow50Percent() && !heroBelow50HP.contains(hero)) {
                    heroBelow50HP.add(hero);
                    processTriggerSkill(hero, TriggerType.HP_BELOW_50);
                }
                if (hero.point.isHpBelow30Percent() && !heroBelow30HP.contains(hero)) {
                    heroBelow30HP.add(hero);
                    processTriggerSkill(hero, TriggerType.HP_BELOW_30);
                }
            });
            for (int i = 0; i < heroDie.size(); i++) {
                HeroBattleEntity hero = heroDie.get(i);
                increasePetEnergy(hero.team);
                processTriggerSkill(hero, TriggerType.SELF_DIE);
                hero.myTeam.stream().filter(HeroBattleEntity::isAlive).filter(tmpHero -> hero.position != tmpHero.position)
                        .forEach(allyHero -> processTriggerSkill(allyHero, TriggerType.ALLY_DIE));
                hero.oppTeam.stream().filter(HeroBattleEntity::isAlive).forEach(enemyHero -> processTriggerSkill(enemyHero, TriggerType.ENEMY_DIE));
            }
            currentTurn.anger = (int) petHero.point.getAnger();
            addTurn(currentTurn);
        }
    }

    void processHeroTurn(HeroBattleEntity atkHero) {
        clearHeroCache(atkHero);
        atkHero.roundAttack = true;
        boolean activeSkill = false;
        currentTurn = new HeroTurnEntity(atkHero, round);

        boolean forceNormalSkill = atkHero.forceNormalSkill();

        if (!forceNormalSkill && atkHero.point.getAnger() >= 100 && atkHero.couldDoActiveSkill()) {
            activeSkill = true;
            atkHero.buffSkillDamage = (float) atkHero.point.getAnger() / 100 - 1;
            atkHero.point.set(Point.ANGER, 0);
        } else atkHero.addAnger(50);

        if (atkHero.point.get(Point.SPEC_ADD_ENERGY_WHEN_ACTIVE_SKILL) >= 1000) {
            atkHero.point.set(Point.SPEC_ADD_ENERGY_WHEN_ACTIVE_SKILL, atkHero.point.get(Point.SPEC_ADD_ENERGY_WHEN_ACTIVE_SKILL) - 1000);
            if (activeSkill)
                atkHero.point.set(Point.ANGER, atkHero.point.get(Point.SPEC_ADD_ENERGY_WHEN_ACTIVE_SKILL) % 1000);
        }

        if (activeSkill) {
            processSkill(atkHero, atkHero.activeSkill, BattleConfig.SKILL_ACTIVE);
            analysis.get(atkHero.id).cntActiveSkill++;
        } else {
            processSkill(atkHero, atkHero.normalSkill, BattleConfig.SKILL_NORMAL);
        }

        if (!activeSkill) {
            processTriggerSkill(atkHero, TriggerType.NORMAL_ATTACK);
            analysis.get(atkHero.id).cntNormalAttack++;
        } else processTriggerSkill(atkHero, TriggerType.SELF_SKILL_ATTACK);

        for (int i = 0; i < heroBeAttack.size(); i++) processTriggerSkill(heroBeAttack.get(i), TriggerType.TAKE_DAMAGE);
        heroBeSkillDamage.forEach(hero -> processTriggerSkill(hero, TriggerType.TAKE_SKILL_DAMAGE));
        heroBeCrit.forEach(hero -> processTriggerSkill(hero, TriggerType.TAKE_CRIT_DAMAGE));
        if (!heroBeCrit.isEmpty()) {
            processTriggerSkill(atkHero, TriggerType.SELF_CRIT);
            atkHero.myTeam.stream().filter(hero -> hero.position != atkHero.position).forEach(hero -> processTriggerSkill(hero, TriggerType.ALLY_CRIT));
        }
        {
            int size = heroBlock.size();
            for (int i = 0; i < size; i++) {
                processTriggerSkill(heroBlock.get(i), TriggerType.SELF_BLOCK_DODGE);
            }
        }
        if (!heroBlock.isEmpty()) {
            processTriggerSkill(atkHero, TriggerType.SELF_ATTACK_BLOCK_DODGE);
            atkHero.myTeam.stream().filter(hero -> hero.position != atkHero.position).forEach(hero -> processTriggerSkill(hero, TriggerType.ENEMY_BLOCK_DODGE));
        }
        aHero.stream().forEach(hero -> {
            if (hero.point.isHpBelow80Percent() && !heroBelow80HP.contains(hero)) {
                heroBelow80HP.add(hero);
                processTriggerSkill(hero, TriggerType.HP_BELOW_80);
            }
            if (hero.point.isHpBelow50Percent() && !heroBelow50HP.contains(hero)) {
                heroBelow50HP.add(hero);
                processTriggerSkill(hero, TriggerType.HP_BELOW_50);
            }
            if (hero.point.isHpBelow30Percent() && !heroBelow30HP.contains(hero)) {
                heroBelow30HP.add(hero);
                processTriggerSkill(hero, TriggerType.HP_BELOW_30);
            }
        });
        if (activeSkill) {
            atkHero.myTeam.stream().filter(HeroBattleEntity::isAlive).filter(hero -> hero.position != atkHero.position)
                    .forEach(allyHero -> processTriggerSkill(allyHero, TriggerType.ALLY_SKILL_ATTACK));
            atkHero.myTeam.stream().filter(HeroBattleEntity::isAlive).forEach(hero -> processTriggerSkill(hero, TriggerType.ANY_SKILL_ATTACK));
            atkHero.oppTeam.stream().filter(HeroBattleEntity::isAlive).forEach(hero -> processTriggerSkill(hero, TriggerType.ANY_SKILL_ATTACK));
        }
        atkHero.myTeam.stream().filter(HeroBattleEntity::isAlive).filter(hero -> hero.position != atkHero.position)
                .forEach(allyHero -> processTriggerSkill(allyHero, TriggerType.ALLY_ATTACK_NORMAL_OR_SKILL));
        triggerHeroDie();
        currentTurn.anger = (int) atkHero.point.getAnger();
        addTurn(currentTurn);

        if (activeSkill && atkHero.point.get(Point.SPEC_CHANCE_MORE_TURN_AFTER_ACTIVE_SKILL) > 0) {
            if (nextRand() < atkHero.point.get(Point.SPEC_CHANCE_MORE_TURN_AFTER_ACTIVE_SKILL) * 1000) {
                this.turnIndex--;
                atkHero.roundAttack = false;
            }
        }

        { // kiểm tra khắc dấu truy sát
            this.heroDie.clear();
            heroBeAttack.stream().filter(hero -> hero.couldTarget() && hero.effectController.contain(BattleEffectType.EFFECT_TRUY_SAT)).forEach(hero -> {
                Set<HeroBattleEntity> heroTruySat = new HashSet<>();
                List<EffectCount> effects = hero.effectController.get(BattleEffectType.EFFECT_TRUY_SAT);
                for (EffectCount effect : effects) {
                    if (effect.hero != null && effect.hero.couldCounterAttack() && hero.couldTarget() && hero.isAlive() && !atkHero.sameHero(effect.hero)) {
                        if (!heroTruySat.contains(effect.hero)) {
                            heroTruySat.add(effect.hero);
                            currentTurn = new HeroTurnEntity(effect.hero, round);

                            AttackInfoEntity atkInfo = new AttackInfoEntity(effect.hero, BattleConfig.SKILL_PASSIVE, 0); // BattleConfig.SKILL_PASSIVE
                            List<EffectEntity> aBattleEffect = new ArrayList<>();
//                            aBattleEffect.addAll(hero.beAttack(atkInfo, effect.hero, (int) effect.value));
                            aBattleEffect.addAll(hero.beCounterAttack(atkInfo, effect.hero, (int) effect.value));

                            atkInfo.addListEffect(aBattleEffect);

                            currentTurn.anger = (int) effect.hero.point.getAnger();
                            currentTurn.aAttack.add(atkInfo);
                            addTurn(currentTurn);
                        }
                    }
                }
            });

            if (activeSkill && atkHero.team == 2 && energySealWhenOppActiveSkill > 0) {
                SkillEntity energySealSkill = new Gson().fromJson(String.format(Constans.energySealSkill, energySealWhenOppActiveSkill), SkillEntity.class);
                for (HeroBattleEntity hero : atkHero.oppTeam) {
                    if (hero.isAlive()) {
                        getLastAttack().addListEffect(hero.beBuff(null, atkHero, energySealSkill.effect.get(0)));
                    }
                }
                energySealWhenOppActiveSkill = 0;
            }
            if (energySealBelow15 > 0) {
                for (HeroBattleEntity hero : atkTeam) {
                    if (hero.isAlive() && hero.point.percentHp() < 15) {
                        SkillEntity energySealSkill = new Gson().fromJson(String.format(Constans.energySealSkill, energySealBelow15), SkillEntity.class);
                        getLastAttack().addListEffect(hero.beBuff(null, atkHero, energySealSkill.effect.get(0)));
                        energySealBelow15 = 0;
                        break;
                    }
                }
            }

            // count effect immortalByOppRound
            atkHero.oppTeam.forEach(hero -> {
                if (hero.isAlive() && hero.immortalByOppTurn > 0) {
                    if (--hero.immortalByOppTurn <= 0 && !currentTurn.aAttack.isEmpty()) {
                        currentTurn.aAttack.get(currentTurn.aAttack.size() - 1).addListEffect(Arrays.asList(EffectEntity.getRemoveInstance(hero, BattleEffectType.EFFECT_IMMORTAL_BY_OPP_TURN.value)));
                    }
                }
            });

            // if có truy sát thì có thể có thêm tướng die
            triggerHeroDie();
        }

        // count effect immortalByOppTurn
        atkHero.oppTeam.stream().filter(HeroBattleEntity::isAlive).forEach(hero -> {
            if (hero.immortalByOppTurn > 0 && --hero.immortalByOppTurn <= 0) {
                int size = currentTurn.aAttack.size();
                if (size > 0)
                    currentTurn.aAttack.get(size - 1).addListEffect(Arrays.asList(EffectEntity.getRemoveInstance(hero, BattleEffectType.EFFECT_IMMORTAL_BY_OPP_TURN.value)));
            }
        });
    }

    private int randomEffectLoanKhong() {
//        long controlImmune = aHero.point.getControlImmune();
//        int newRatio = (int) (100 * (((float) CfgBattle.config.skill.perLoanKhong / 100) * (1f - controlImmune / 1000f)));
//        boolean rd = atkHero.mode.nextRand() / 10 < newRatio ? true : false;
//        if (rd) {
        int rdValue = nextRand() / 10;
        int per = 0;
        for (int i = 0; i < 4; i++) {
            per += CfgBattle.config.skill.perControlLoanKhong[i];
            if (rdValue < per) {
                return i;
            }
        }
//        }
//        return -1;
        return -1;
    }

    private void triggerHeroDie() {
        for (int i = 0; i < heroDie.size(); i++) {
            HeroBattleEntity hero = heroDie.get(i);
            increasePetEnergy(hero.team);

            // kiem tra dau an cam lo
            if (hero.effectController.contain(BattleEffectType.EFFECT_CAM_LO)) {
                boolean revive = hero.mode.nextRand() / 10 < CfgBattle.config.skill.camlo[0] ? true : false;
                if (revive) {
                    List<EffectEntity> aBattleEffect = new ArrayList<>();
                    hero.point.set(Point.REVIVED, 1);
                    long newHp = hero.point.get(Point.BASE_HP) * CfgBattle.config.skill.camlo[1] / 100;
                    if (newHp > hero.point.get(Point.BASE_HP)) newHp = hero.point.get(Point.BASE_HP);
                    aBattleEffect.add(new EffectEntity(hero, BattleEffectType.EFFECT_REVIVE.value, newHp));
                    hero.point.set(Point.HP, newHp);

                    aBattleEffect.addAll(hero.effectController.forceRemoveAllEffect());

                    camloHeroTurn.round = round;
                    AttackInfoEntity atk = new AttackInfoEntity();
                    atk.addListEffect(aBattleEffect);
                    camloHeroTurn.aAttack.add(atk);
                    currentTurn.aAttack.add(atk);
                }
            }
            processTriggerSkill(hero, TriggerType.SELF_DIE);
            hero.myTeam.stream().filter(HeroBattleEntity::isAlive).filter(tmpHero -> hero.position != tmpHero.position)
                    .forEach(allyHero -> processTriggerSkill(allyHero, TriggerType.ALLY_DIE));
            hero.oppTeam.stream().filter(HeroBattleEntity::isAlive).forEach(enemyHero -> processTriggerSkill(enemyHero, TriggerType.ENEMY_DIE));
        }
    }

    void specTrigger(TriggerType trigger) {
        if (mTrigger.containsKey(trigger)) {
            HeroTurnEntity triggerTurn = new HeroTurnEntity(round);
            mTrigger.get(trigger).stream().filter(hero -> trigger == TriggerType.START_ROUND ? hero.isAlive() : hero.isHero())
                    .forEach(triggerHero -> triggerHero.getTriggerSkill(trigger).forEach(skillEntity -> processSkill(triggerHero, skillEntity, BattleConfig.SKILL_PASSIVE)));

            addTurn(triggerTurn);
        }
    }

    void endRound() {
        increasePetEnergy(1);
        increasePetEnergy(2);
        clearHeroCache(null);
        currentTurn = new HeroTurnEntity(round);
        AttackInfoEntity atkInfo = new AttackInfoEntity();

        // heals
        List<EffectEntity> aHealEffect = new ArrayList<>();
        getAliveHero().stream().filter(hero -> hero.effectController.contain(BattleEffectType.EFFECT_CONTINUE_HEAL)).forEach(hero -> {
            long effectHp = hero.effectController.countContinueHeal();
            aHealEffect.add(new EffectEntity(hero, BattleEffectType.BUFF_HP.value, hero.point.getHP(), effectHp));
        });
        if (!aHealEffect.isEmpty()) atkInfo.addListEffect(aHealEffect);

        getAliveHero().forEach(hero -> processTriggerSkill(hero, TriggerType.END_ROUND));
        getAliveHero().forEach(hero -> {
            if (hero.effectController.contain(BattleEffectType.EFFECT_SKILL_END_ROUND)) {
                hero.effectController.get(BattleEffectType.EFFECT_SKILL_END_ROUND).forEach(effect -> {
                    SkillEntity skill = ResHero.getSkill((int) effect.value);
                    if (skill != null) {
                        processSkill(hero, skill, BattleConfig.SKILL_PASSIVE);
                    }
                });
            }
        });
        getAliveHero().forEach(hero -> {
            // hiệu ứng không cộng dồn
            if (hero.effectController.contain(BattleEffectType.EFFECT_ANGER_END_ROUND)) {
                int addAnger = (int) hero.addAnger(hero.effectController.get(BattleEffectType.EFFECT_ANGER_END_ROUND).get(0).value);
                atkInfo.addListEffect(Arrays.asList(new EffectEntity(hero, BattleEffectType.BUFF_ANGER.value, hero.point.getAnger(), addAnger)));
            }
        });
        // damage effects end round : poison, fire, poison
        {
            List<HeroBattleEntity> aliveHeroes = getAliveHero();
            if (!aliveHeroes.isEmpty()) {
                long maxAttack = aliveHeroes.stream().mapToLong(hero -> hero.point.getAttack()).max().getAsLong();
                List<EffectEntity> aDamageEffect = new ArrayList<>();
                aliveHeroes.forEach(hero -> {
                    // TODO E skill: hồi máu đã mất cuối lượt
                    if (hero.point.get(Point.SPEC_HEAL_LOST_HP_PER_ROUND) > 0) {
                        long effectHp = hero.point.addHp((hero.point.get(Point.BASE_HP) - hero.point.getHP()) * hero.point.get(Point.SPEC_HEAL_LOST_HP_PER_ROUND) / 1000);
                        hero.addLogHeal(effectHp);
                        aDamageEffect.add(new EffectEntity(hero, BattleEffectType.BUFF_HP.value, hero.point.getHP(), effectHp, BattleConfig.HP_END_ROUND));
                    }
                    // TODO E skill: buff atk by alive heroes, round=2 vif buff xong bị trừ luôn 1 lượt
                    if (hero.point.get(Point.SPEC_BUFF_ATK_PER_ROUND_ALIVE_HERO) > 0) {
                        long effectAttack = hero.point.addAttack((int) (hero.point.get(Point.SPEC_BUFF_ATK_PER_ROUND_ALIVE_HERO) * aliveHeroes.size() * hero.point.getAttack() / 1000));
                        hero.effectController.addBattleEffect(new EffectCount(BattleEffectType.BUFF_ATTACK, 2, effectAttack));
                        aDamageEffect.add(new EffectEntity(hero, BattleEffectType.BUFF_ATTACK.value, hero.point.getAttack(), effectAttack));
                    }
                    // TODO E skill: bỏ 1 hiệu ứng bất lợi
                    if (hero.point.get(Point.SPEC_REMOVE_BAD_EFFECT_PER_ROUND) > 0) {
                        if (nextRand() < CfgBattle.config.skill.remove1BadEffect * 1000) {
                            aDamageEffect.addAll(hero.effectController.removeOneBadEffect());
                        }
                    }
                    // TODO máu mất từ các hiệu ứng thiêu đốt, độc, chảy máu và các hiệu ứng gây damage cuối vòng
                    int effectHp = hero.effectController.getTotalEffectDamageEachRound(aDamageEffect, maxAttack);
                    if (effectHp != 0) {
                        aDamageEffect.add(new EffectEntity(hero, BattleEffectType.BUFF_HP.value, hero.point.getHP(), effectHp, BattleConfig.HP_END_ROUND));
                    }
                    // TODO máu mất từ các hiệu ứng của PET
                    int effectExactHp = hero.effectController.getTotalEffectDamageExactEachRound(aDamageEffect);
                    if (effectExactHp != 0)
                        aDamageEffect.add(new EffectEntity(hero, BattleEffectType.BUFF_HP.value, hero.point.getHP(), effectExactHp, BattleConfig.HP_END_ROUND));
                });
                if (!aDamageEffect.isEmpty()) {
                    atkInfo.addListEffect(aDamageEffect);
                }
            }
        }
        // count effect
        List<EffectEntity> aRemoveEffect = new ArrayList<>();
        getAliveHero().forEach(hero -> aRemoveEffect.addAll(hero.effectController.countBattleEffect()));
        if (!aRemoveEffect.isEmpty()) atkInfo.addListEffect(aRemoveEffect);

        // máu dưới bn % thì tự chết -> chỉ áp dụng cho team thủ
        List<EffectEntity> aKillerEffect = new ArrayList<>();
        for (HeroBattleEntity hero : defTeam) {
            if (hero.isAlive() && hero.point.percentHp() < killerBelowHp) {
                long effectHp = hero.point.addHp(-hero.point.getHP());
                hero.addLogDef(effectHp);
                aKillerEffect.add(new EffectEntity(hero, BattleEffectType.BUFF_HP.value, hero.point.getHP(), effectHp, BattleConfig.HP_END_ROUND));
            }
        }
        if (!aKillerEffect.isEmpty()) atkInfo.addListEffect(aKillerEffect);

        if (!atkInfo.aListEffect.isEmpty()) {
            currentTurn.aAttack.add(atkInfo);
        }

        // trigger skill -> hero die because of round effect
        triggerHeroDie();
        getAliveHero().forEach(hero -> analysis.get(hero.id).cntAlive = round);

        if (!currentTurn.aAttack.isEmpty()) addTurn(currentTurn);
    }

    private int getSkillIndex(int skillType, int animation) {
        if (skillType == 0 || skillType == 1) return skillType;
        return animation;
    }

    @Override
    public void processSkill(HeroBattleEntity hero, SkillEntity skill, int skillType) {
        if (skill == null) return;
        if (skillType == BattleConfig.SKILL_ACTIVE) increasePetEnergy(hero.team);

        debug(String.format("team %s, heroPos %s, heroId %s, skillId %s, skillType %s, animation %s", hero.team, hero.position, hero.heroId, skill.id, skillType, skill.animation));
        AttackInfoEntity atkInfo = hero.point.getHP() == 0 ? new AttackInfoEntity() : new AttackInfoEntity(hero, skillType, getSkillIndex(skillType, skill.animation));
        List<EffectEntity> aBattleEffect = new ArrayList<>();

        if (!hero.isPet() && hero.hasToAtkTeammate()) {
            int otherPos = hero.position == 0 ? 1 : 0;
            SkillEntity fakeSkill = Constans.normalSkill;
            for (SkillEntity.SkillEffect effect : fakeSkill.effect) {
                processEffect(atkInfo, aBattleEffect, hero, fakeSkill, effect, Arrays.asList(hero.myTeam.get(otherPos)));
            }
        } else if (skill.effects != null) {
            List<HeroBattleEntity> aTargetHero = TargetService.getInstance().findTargetHero(this, hero, skill.obj1, skill.rand1);
            int min = Math.min(aTargetHero.size(), skill.effects.size());
            for (int i = 0; i < min; i++) {
                for (SkillEntity.SkillEffect effect : skill.effects.get(i)) {
                    processEffect(atkInfo, aBattleEffect, hero, skill, effect, Arrays.asList(aTargetHero.get(i)));
                }
            }
        } else {
            { // effect 1
                List<HeroBattleEntity> aTargetHero = TargetService.getInstance().findTargetHero(this, hero, skill.obj1, skill.rand1);
                if (!aTargetHero.isEmpty() && hero.couldProcessEffect(skill.kind1)) {
                    for (SkillEntity.SkillEffect effect : skill.effect) {
                        processEffect(atkInfo, aBattleEffect, hero, skill, effect, aTargetHero);
                    }
                }
            }
            if (skill.obj2 > 0) { // effect 2
                List<HeroBattleEntity> aTargetHero = TargetService.getInstance().findTargetHero(this, hero, skill.obj2, skill.rand2);
                if (!aTargetHero.isEmpty() && hero.couldProcessEffect(skill.kind2)) {
                    for (SkillEntity.SkillEffect effect : skill.effect2) {
                        processEffect(atkInfo, aBattleEffect, hero, skill, effect, aTargetHero);
                    }
                }
            }
            if (skill.obj3 > 0) { // effect 3
                List<HeroBattleEntity> aTargetHero = TargetService.getInstance().findTargetHero(this, hero, skill.obj3, skill.rand3);
                if (!aTargetHero.isEmpty() && hero.couldProcessEffect(skill.kind3)) {
                    for (SkillEntity.SkillEffect effect : skill.effect3) {
                        processEffect(atkInfo, aBattleEffect, hero, skill, effect, aTargetHero);
                    }
                }
            }
        }

        addPetEnergyEffect(aBattleEffect);
        if (!aBattleEffect.isEmpty()) atkInfo.addListEffect(aBattleEffect);

        if (skillType == BattleConfig.SKILL_PASSIVE) {
            if (!atkInfo.aListEffect.isEmpty()) currentTurn.aAttack.add(atkInfo);
            ResHeroEntity resHero = ResHero.getHero(hero.heroId);
            if (skill.id == resHero.getPassive1()) analysis.get(hero.id).cntPassive1++;
            if (skill.id == resHero.getPassive2()) analysis.get(hero.id).cntPassive2++;
            if (skill.id == resHero.getPassive3()) analysis.get(hero.id).cntPassive3++;
        } else currentTurn.aAttack.add(atkInfo);
    }

    void processEffect(AttackInfoEntity atkInfo, List<EffectEntity> aBattleEffect, HeroBattleEntity
            atkHero, SkillEntity skill,
                       SkillEntity.SkillEffect skillEffect, List<HeroBattleEntity> aTargetHero) {
        aTargetHero.forEach(HeroBattleEntity::resetTurnDamageHp);
        SkillEffectType effect = SkillEffectType.get(skillEffect.type);
        if (effect == null) {
            debug("null effect = " + skillEffect.type);
            return;
        }
        debug("effect = " + effect.value);
        if (SkillEffectType.aBuff.contains(effect)) {
            aTargetHero.forEach(hero -> aBattleEffect.addAll(hero.beBuff(atkInfo, atkHero, skillEffect)));
        } else {
            switch (effect) {
                case ATTACK_NORMAL: {
                    int damage = (int) (atkHero.point.getAttack() * skillEffect.num);
                    for (HeroBattleEntity hero : aTargetHero) {
                        List<EffectEntity> tmpEffects = hero.beAttack(atkInfo, atkHero, damage, true);
                        checkCounterShield(atkInfo, atkHero, hero, tmpEffects);
                        aBattleEffect.addAll(tmpEffects);
                    }
                    break;
                }
                case ATTACK: {
                    int damage = (int) (atkHero.point.getAttack() * skillEffect.num);
                    damage += atkHero.point.getAttack() * atkHero.getSkillDamage(atkInfo.isActiveSkill());
                    for (HeroBattleEntity hero : aTargetHero) {
                        List<EffectEntity> tmpEffects = hero.beAttack(atkInfo, atkHero, damage, true);
                        checkCounterShield(atkInfo, atkHero, hero, tmpEffects);
                        aBattleEffect.addAll(tmpEffects);
                        aBattleEffect.addAll(checkLoanKhong(hero));
                    }
                    break;
                }
                case LOST_HP_HURT: {
                    for (HeroBattleEntity hero : aTargetHero) {
                        long lostHp = Math.min(hero.point.getMaxHp() - hero.point.getHP(), atkHero.point.getAttack() * 10);
                        long effectHp = hero.addHp(atkHero, -lostHp, aBattleEffect);
                        aBattleEffect.add(new EffectEntity(hero, BattleEffectType.BUFF_HP.value, hero.point.getHP(), effectHp, BattleConfig.HP_NORMAL));
                        aBattleEffect.addAll(checkLoanKhong(hero));
                        if (!hero.isAlive()) addHeroDie(hero, atkHero, aBattleEffect);
                    }
                    break;
                }
                case ATTACK_ENEMY_POINT: {
                    long maxDamage = (long) (atkHero.point.getAttack() * skillEffect.num1 / 100);
                    for (HeroBattleEntity hero : aTargetHero) {
                        long damage = (long) (hero.point.getAttack() * skillEffect.num);
                        List<EffectEntity> tmpEffects = hero.beAttack(atkInfo, atkHero, Math.min(maxDamage, damage), true);
                        checkCounterShield(atkInfo, atkHero, hero, tmpEffects);
                        aBattleEffect.addAll(tmpEffects);
                        aBattleEffect.addAll(checkLoanKhong(hero));
                    }
                    break;
                }
                case ATTACK_BY_PERCENT_HP: {
                    aTargetHero.stream().forEach(hero -> {
                        long damage = (long) (hero.point.get(Point.BASE_HP) * skillEffect.num);
                        if (damage > atkHero.point.get(Point.BASE_ATTACK) * 15) {
                            damage = atkHero.point.get(Point.BASE_ATTACK) * 15;
                        }
                        List<EffectEntity> tmpEffects = hero.beAttack(atkInfo, atkHero, damage, true);
                        checkCounterShield(atkInfo, atkHero, hero, tmpEffects);
                        aBattleEffect.addAll(tmpEffects);
                    });
                    break;
                }
                case COUNTER_ATTACK_2: {
                    if (atkHero.point.getHP() > 0 && atkHero.couldCounterAttack()) {
                        if (nextRand() < skillEffect.ratio * 1000) {
                            analysis.get(atkHero.id).cntCounterAttack++;
                            int damage = (int) (atkHero.point.getAttack() * skillEffect.num);
                            aTargetHero.forEach(hero -> {
                                List<EffectEntity> tmpEffects = hero.beCounterAttack(atkInfo, atkHero, damage);
                                checkCounterShield(atkInfo, atkHero, hero, tmpEffects);
                                aBattleEffect.addAll(tmpEffects);
                                addHeroBeAttack(hero);
                            });
                        }
                    }
                    break;
                }
                case COUNTER_ATTACK: {
                    if (atkHero.point.getHP() > 0 && atkHero.couldCounterAttack()) {
                        if (nextRand() < skillEffect.ratio * 1000) {
                            analysis.get(atkHero.id).cntCounterAttack++;
                            int damage = (int) (atkHero.point.getAttack() * skillEffect.num);
                            aTargetHero.forEach(hero -> aBattleEffect.addAll(hero.beCounterAttack(atkInfo, atkHero, damage)));
                        }
                    }
                    break;
                }
                case COUNTER_ATTACK_BELOW_ARMOR: {
                    if (atkHero.point.getHP() > 0 && atkHero.couldCounterAttack()) {
                        int damage = (int) (atkHero.point.getAttack() * skillEffect.num);
                        aTargetHero.stream().filter(hero -> hero.point.getArmor() < atkHero.point.getArmor())
                                .forEach(hero -> aBattleEffect.addAll(hero.beCounterAttack(atkInfo, atkHero, damage)));
                    }
                    break;
                }
                case BACK_CRIT_TIME: {
                    for (HeroBattleEntity hero : aTargetHero) {
                        int damage = (int) (atkHero.point.getAttack() * skillEffect.num);
                        if (hero.isBackLine()) {
                            aBattleEffect.addAll(hero.beAttack(atkInfo, atkHero, damage, true, true, IMath.CRIT_TRUE));
                        }
                    }
                    break;
                }
                case EXACT_DAMAGE_BY_HERO: {
                    long damage = (long) (atkHero.point.getMaxHp() * skillEffect.num);
                    if (damage > atkHero.point.getAttack() * 10) {
                        damage = atkHero.point.getAttack() * 10;
                    }
                    for (HeroBattleEntity hero : aTargetHero) {
                        aBattleEffect.addAll(hero.beExactDamage(atkHero, damage, BattleConfig.HP_NORMAL));
                        aBattleEffect.addAll(checkLoanKhong(hero));
                    }
                    break;
                }
                case EXACT_DAMAGE:
                    aTargetHero.forEach(hero -> {
                        aBattleEffect.addAll(hero.beExactDamage(atkHero, (int) skillEffect.num, BattleConfig.HP_NORMAL));
                        aBattleEffect.addAll(checkLoanKhong(hero));
                    });
                    break;
                case EXTRA_DAMAGE_IF_STUN: {
                    int damage = (int) (atkHero.point.getAttack() * skillEffect.num);
                    aTargetHero.stream().filter(hero -> hero.effectController.contain(BattleEffectType.EFFECT_STUN))
                            .forEach(hero -> {
                                aBattleEffect.addAll(hero.extraDamage(atkInfo, atkHero, damage));
                                aBattleEffect.addAll(checkLoanKhong(hero));
                            });
                    break;
                }
                case EXTRA_DAMAGE_IF_FREEZE: {
                    int damage = (int) (atkHero.point.getAttack() * skillEffect.num);
                    aTargetHero.stream().filter(hero -> hero.effectController.contain(BattleEffectType.EFFECT_FREEZE))
                            .forEach(hero -> {
                                aBattleEffect.addAll(hero.extraDamage(atkInfo, atkHero, damage));
                                aBattleEffect.addAll(checkLoanKhong(hero));
                            });
                    break;
                }
                case EXTRA_DAMAGE_IF_STONE: {
                    int damage = (int) (atkHero.point.getAttack() * skillEffect.num);
                    aTargetHero.stream().filter(hero -> hero.effectController.contain(BattleEffectType.EFFECT_STONE))
                            .forEach(hero -> {
                                aBattleEffect.addAll(hero.extraDamage(atkInfo, atkHero, damage));
                                aBattleEffect.addAll(checkLoanKhong(hero));
                            });
                    break;
                }
                case MORE_DAMAGE_IF_HIGHER_HP: {
                    int damage = (int) (atkHero.point.getAttack() * skillEffect.num);
                    aTargetHero.stream().filter(hero -> atkHero.point.getHP() >= hero.point.getHP())
                            .forEach(hero -> {
                                aBattleEffect.addAll(hero.extraDamage(atkInfo, atkHero, damage));
                                aBattleEffect.addAll(checkLoanKhong(hero));
                            });
                    break;
                }
                case DAMAGE_PERCENT_MAX_HP_ABOVE_CONDITION:
                case DAMAGE_PERCENT_MAX_HP_BELOW_CONDITION: {
//                    aTargetHero.stream().filter(hero -> atkHero.point.getHP() >= hero.point.getHP())
//                            .forEach(hero -> {
//                                long damage = (long) (hero.point.get(Point.BASE_HP) * skillEffect.num);
//                                if (atkHero.heroId == BattleConfig.BAREA_10STAR && damage > atkHero.point.get(Point.BASE_ATTACK) * 15) {
//                                    damage = atkHero.point.get(Point.BASE_ATTACK) * 15;
//                                }
//                                aBattleEffect.addAll(hero.beDamage(atkInfo, atkHero, damage, BattleConfig.HP_NORMAL));
//                            });
                    aTargetHero.stream().forEach(hero -> {
                        long damage = (long) (hero.point.get(Point.BASE_HP) * skillEffect.num);
                        if (damage > atkHero.point.get(Point.BASE_ATTACK) * 15) {
                            damage = atkHero.point.get(Point.BASE_ATTACK) * 15;
                        }
                        aBattleEffect.addAll(hero.beDamage(atkHero, damage, BattleConfig.HP_NORMAL));
                        aBattleEffect.addAll(checkLoanKhong(hero));
                    });
                    break;
                }
//                case DAMAGE_PERCENT_MAX_HP_BELOW_CONDITION: {
//                    aTargetHero.stream().forEach(hero -> {
//                        long damage = (long) (hero.point.get(Point.BASE_HP) * skillEffect.num);
//                        if (damage > atkHero.point.get(Point.BASE_ATTACK) * 15) {
//                            damage = atkHero.point.get(Point.BASE_ATTACK) * 15;
//                        }
//                        aBattleEffect.addAll(hero.beDamage(atkInfo, atkHero, damage, BattleConfig.HP_NORMAL));
//                    });
//                    break;
//                }
                case PRIEST_ATTACK: {
                    int damage = (int) (atkHero.point.getAttack() * skillEffect.num);
                    aTargetHero.stream().filter(hero -> hero.clazz == HeroType.CLASS_PRIEST)
                            .forEach(hero -> {
                                aBattleEffect.addAll(hero.extraDamage(atkInfo, atkHero, damage));
                                aBattleEffect.addAll(checkLoanKhong(hero));
                            });
                    break;
                }
                case WARRIOR_ATTACK: {
                    int damage = (int) (atkHero.point.getAttack() * skillEffect.num);
                    aTargetHero.stream().filter(hero -> hero.clazz == HeroType.CLASS_WARRIOR)
                            .forEach(hero -> {
                                aBattleEffect.addAll(hero.extraDamage(atkInfo, atkHero, damage));
                                aBattleEffect.addAll(checkLoanKhong(hero));
                            });
                    break;
                }
                case ASSASSIN_ATTACK: {
                    int damage = (int) (atkHero.point.getAttack() * skillEffect.num);
                    aTargetHero.stream().filter(hero -> hero.clazz == HeroType.CLASS_ASSASSIN)
                            .forEach(hero -> {
                                aBattleEffect.addAll(hero.extraDamage(atkInfo, atkHero, damage));
                                aBattleEffect.addAll(checkLoanKhong(hero));
                            });
                    break;
                }
                case HURT_DEC_ENEMY_LIVE: {
                    int damage = (int) (atkHero.point.getAttack() * skillEffect.num);
                    damage += atkHero.point.getAttack() * atkHero.getSkillDamage(atkInfo.isActiveSkill()) * skillEffect.num;
                    int aHeroLive = (int) atkHero.oppTeam.stream().filter(hero -> hero.isAlive()).count();
                    int dameValue = damage / aHeroLive;
                    for (HeroBattleEntity hero : aTargetHero) {
                        List<EffectEntity> tmpEffects = hero.beAttack(atkInfo, atkHero, dameValue, true);
                        checkCounterShield(atkInfo, atkHero, hero, tmpEffects);
                        aBattleEffect.addAll(tmpEffects);
                        aBattleEffect.addAll(checkLoanKhong(hero));
                    }
                    break;
                }
                case DE_BUFF_HURT: {
                    for (HeroBattleEntity hero : aTargetHero) {
                        long damage = (long) (atkHero.point.getAttack() * skillEffect.num * hero.effectController.countTotalDeBuff());
                        if (damage > 0) {
                            List<EffectEntity> tmpEffects = hero.beAttack(atkInfo, atkHero, damage, true);
                            checkCounterShield(atkInfo, atkHero, hero, tmpEffects);
                            aBattleEffect.addAll(tmpEffects);
                            aBattleEffect.addAll(checkLoanKhong(hero));
                        }
                    }
                    break;
                }
                case ENERGY_HURT: {
                    for (HeroBattleEntity hero : aTargetHero) {
                        long damage = (long) (atkHero.point.getAttack() * skillEffect.num * hero.point.getAnger());
                        if (damage > 0) {
                            List<EffectEntity> tmpEffects = hero.beAttack(atkInfo, atkHero, damage, true);
                            checkCounterShield(atkInfo, atkHero, hero, tmpEffects);
                            aBattleEffect.addAll(tmpEffects);
                            aBattleEffect.addAll(checkLoanKhong(hero));
                        }
                    }
                    break;
                }
                case BONUS_HURT: {
                    long damage = (long) (this.totalDamageByTurn * skillEffect.num);
                    for (HeroBattleEntity hero : aTargetHero) {
                        if (damage > 0) {
                            List<EffectEntity> tmpEffects = hero.beAttack(atkInfo, atkHero, damage, true);
                            checkCounterShield(atkInfo, atkHero, hero, tmpEffects);
                            aBattleEffect.addAll(tmpEffects);
                            aBattleEffect.addAll(checkLoanKhong(hero));
                        }
                    }
                    break;
                }
            }
            // cần check CounterMark ở đây
            checkCounterMark(atkInfo, aTargetHero, aBattleEffect);
        }
    }

    /**
     * Cần tìm tất cả các tướng bị mất máu trong lượt đánh
     * và tính counterMark
     */
    private void checkCounterMark(AttackInfoEntity atkInfo, List<HeroBattleEntity> targetHeroes, List<EffectEntity> aBattleEffect) {
        for (HeroBattleEntity targetHero : targetHeroes) {
            if (targetHero.turnDamageHp > 0) { // tổng máu mất trong lượt effect này
                targetHero.oppTeam.stream().filter(hero -> hero.isAlive() && hero.effectController.contain(BattleEffectType.EFFECT_COUNTER_MARK)).forEach(hero -> {
                    // team đối thủ có dấu watermark và dấu này của tưởng targetHero
                    List<EffectCount> effectCounts = hero.effectController.get(BattleEffectType.EFFECT_COUNTER_MARK);
                    for (EffectCount effectCount : effectCounts) {
                        if (effectCount.hero != null && effectCount.hero.sameHero(targetHero)) {
                            long damage = targetHero.turnDamageHp * effectCount.value / 1000; // convert to damage
                            long limitDamage = (long) (targetHero.point.getMaxHp() * CfgBattle.config.skill.counterMark);// convert to limit damage
                            damage = Math.min(damage, limitDamage);
                            long effectHp = hero.addHp(targetHero, -damage, aBattleEffect);
                            if (effectHp != 0)
                                aBattleEffect.add(new EffectEntity(hero, BattleEffectType.BUFF_HP.value, hero.point.getHP(), effectHp, BattleConfig.HP_NORMAL));
                        }
                    }
                });
            }
        }
    }

    private List<EffectEntity> checkLoanKhong(HeroBattleEntity iHero) {
        List<EffectEntity> aBattleEffect = new ArrayList<>();
        // kiểm tra khắc dấu loạn không
        if (iHero.effectController.contain(BattleEffectType.EFFECT_LOAN_KHONG)) {
            int randomEffect = randomEffectLoanKhong();
            if (randomEffect == -1) return aBattleEffect;
            BattleEffectType effectType = null;
            long controlImmune = iHero.point.getControlImmune();
            switch (randomEffect) {
                case 0:
                    controlImmune += iHero.point.get(Point.SPEC_CONTROL_IMMUNE_STUN);
                    if (iHero.point.get(Point.SPEC_IMMUNE_STUN) > 0) controlImmune += 1000;
                    effectType = BattleEffectType.EFFECT_STUN;
                    break;
                case 2:
                    controlImmune += iHero.point.get(Point.SPEC_CONTROL_IMMUNE_FREEZE);
                    if (iHero.point.get(Point.SPEC_IMMUNE_FREEZE) > 0) controlImmune += 1000;
                    effectType = BattleEffectType.EFFECT_FREEZE;
                    break;
                case 1:
                    controlImmune += iHero.point.get(Point.SPEC_CONTROL_IMMUNE_STONE);
                    if (iHero.point.get(Point.SPEC_IMMUNE_STONE) > 0) controlImmune += 1000;
                    effectType = BattleEffectType.EFFECT_STONE;
                    break;
                case 3:
//                    controlImmune += iHero.point.get(Point.SPEC_CONTROL_IMMUNE_);
                    if (iHero.point.get(Point.SPEC_IMMUNE_SILENCE) > 0) controlImmune += 1000;
                    effectType = BattleEffectType.EFFECT_SILENCE;
                    break;
            }
            int newRatio = (int) (1000 * (((float) CfgBattle.config.skill.perLoanKhong / 100)
                    * (1f - controlImmune / 1000f)));
            if (effectType != null && nextRand() < newRatio) { // buff success
                iHero.effectController.addBattleEffect(new EffectCount(iHero, effectType, CfgBattle.config.skill.roundControlLoanKhong, 0));
                aBattleEffect.add(new EffectEntity(iHero, effectType.value));
            }
        }
        return aBattleEffect;
    }

    private void checkCounterShield(AttackInfoEntity atkInfo, HeroBattleEntity atkHero, HeroBattleEntity
            defHero, List<EffectEntity> battleEffects) {
        // hiệu ứng không tác dụng với skill bị động
        if (defHero.effectController.contain(BattleEffectType.EFFECT_COUNTER_SHIELD) && (atkInfo.isActiveSkill() || atkInfo.isNormalSkill())) {
            if (!defHero.effectController.get(BattleEffectType.EFFECT_COUNTER_SHIELD).isEmpty()) {

                if (!currentTurn.isTurnEndRound() && nextRand() < defHero.point.get(Point.DODGE)) {
                    battleEffects.add(new EffectEntity(defHero, BattleEffectType.BUFF_HP.value, defHero.point.getHP(), -1, BattleConfig.HP_NORMAL));
                    return;
                }

                EffectCount effCount = defHero.effectController.get(BattleEffectType.EFFECT_COUNTER_SHIELD).get(0);
                HeroBattleEntity srcHero = effCount.hero;
                long percentHp = effCount.value;
                long maxAtk = effCount.value2;
                long totalHp = 0; // tổng máu bị mất
                for (EffectEntity effect : battleEffects) {
                    if (effect.effectId == BattleEffectType.BUFF_HP.value) {
                        if (effect.team == defHero.team && effect.position == defHero.position) {
                            totalHp += effect.info.get(1);
                        }
                    }
                }
                if (totalHp < 0) {
                    totalHp = -Math.abs(totalHp * percentHp / 1000);
                    maxAtk = srcHero.point.getAttack() * maxAtk / 1000;
                    if (Math.abs(totalHp) > Math.abs(maxAtk)) totalHp = -maxAtk;

                    List<HeroBattleEntity> aTargetHero = TargetService.getInstance().findTargetHero(this, atkHero, TargetType.ALLY_NLOWEST_HP.value, 2);
                    for (HeroBattleEntity hero : aTargetHero) {
                        long damage = Math.abs(totalHp);
                        if (hero.effectController.contain(BattleEffectType.EFFECT_MAX_DAMAGE_SUFFER)) {
                            if (damage > hero.point.getMaxHp() * 20 / 100) damage = hero.point.getMaxHp() * 20 / 100;
                        }
                        if (battleType.isPvp()) {
                            damage = IMath.reduceDamageLucThuc(hero, damage);
                        }
                        long effectHp = hero.addHp(srcHero, -damage, battleEffects);
                        battleEffects.add(new EffectEntity(hero, BattleEffectType.BUFF_HP.value, hero.point.getHP(), effectHp, BattleConfig.HP_NORMAL));
                        if (!hero.isAlive()) addHeroDie(hero, atkHero, battleEffects);
                    }
                }
            }
        }
    }

}
