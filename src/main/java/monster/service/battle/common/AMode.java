package monster.service.battle.common;

import lombok.Getter;
import lombok.Setter;
import monster.config.CfgServer;
import monster.config.penum.BattleType;
import monster.protocol.pbentity.PbJBattleHero;
import monster.protocol.pbentity.PbJBattleResult;
import monster.service.battle.common.config.BattleEffectType;
import monster.service.battle.common.config.HeroType;
import monster.service.battle.common.config.TriggerType;
import monster.service.battle.common.entity.EffectController;
import monster.service.battle.common.entity.HeroBattleEntity;
import monster.service.battle.common.entity.SkillEntity;
import monster.service.battle.common.entity.proto.AttackInfoEntity;
import monster.service.battle.common.entity.proto.EffectEntity;
import monster.service.battle.common.entity.proto.HeroTurnEntity;
import monster.service.battle.dependence.BattleAnalysis;
import monster.service.battle.dependence.BattleConfig;
import monster.service.battle.dependence.IMath;
import monster.service.battle.dependence.Point;
import monster.service.battle.dependence.entity.SimulateResult;

import java.util.*;
import java.util.stream.Collectors;

public abstract class AMode {
    int[][] distance = new int[][]{{1, 2, 3, 4, 5, 6},// 0
            {2, 1, 3, 5, 4, 6},// 1
            {3, 2, 1, 6, 5, 4},// 2
            {1, 2, 3, 4, 5, 6},// 3
            {2, 1, 3, 5, 4, 6},// 4
            {3, 2, 1, 6, 5, 4},// 5
    };

    public BattleType battleType = BattleType.NONE; // common
    public String debug = "";
    public List<HeroTurnEntity> aHeroTurn = new ArrayList<>();
    public HeroTurnEntity currentTurn, camloHeroTurn = new HeroTurnEntity(0);
    public Map<TriggerType, List<HeroBattleEntity>> mTrigger = new HashMap<>();

    // Turn info
    public List<HeroBattleEntity> heroBeSkillDamage = new ArrayList<>();
    public List<HeroBattleEntity> heroBeAttack = new ArrayList<>();
    public List<HeroBattleEntity> heroBeCrit = new ArrayList<>();
    public List<HeroBattleEntity> heroBlock = new ArrayList<>();
    public List<HeroBattleEntity> heroDie = new ArrayList<>();
    public List<HeroBattleEntity> heroBelow80HP = new ArrayList<>();
    public List<HeroBattleEntity> heroBelow50HP = new ArrayList<>();
    public List<HeroBattleEntity> heroBelow30HP = new ArrayList<>();
    public HeroBattleEntity atkHero;
    public long totalDamageByTurn, totalDamageByTeam1;
    public long atkPower = 0, defPower = 0, highestTotalDamage = 0;
    public long atkLucthuc = 0, defLucthuc = 0;
    public BattleAnalysis analysis = new BattleAnalysis();

    List<HeroBattleEntity> atkTeam = new ArrayList<>(6);
    List<HeroBattleEntity> defTeam = new ArrayList<>(6);
    List<HeroBattleEntity> aHero = new ArrayList<>();

    // các biến hộ trợ cho relic
    public int damageEndRound = 0, killerBelowHp = 0;
    public float energySealBelow15 = 0, energySealWhenOppActiveSkill = 0;

    @Getter
    @Setter
    HeroBattleEntity atkPet, defPet;
    public List<Integer> aRand = new ArrayList<>();
    int teamWin = 0, turnIndex = 0;
    @Getter
    int round = 0;
    int maxRound = 15;
    private List<HeroBattleEntity> team;

    public AMode() {
        for (int i = 0; i < 100; i++) aRand.add(new Random().nextInt(1000));
    }

    public abstract List<HeroTurnEntity> simulate();

    public abstract void processSkill(HeroBattleEntity hero, SkillEntity skill, int skillType);

    public void processTriggerSkill(HeroBattleEntity hero, TriggerType trigger) {
        if (mTrigger.containsKey(trigger)) {
            mTrigger.get(trigger).forEach(triggerHero -> {
                if (triggerHero.sameHero(hero)) {
                    hero.getTriggerSkill(trigger).forEach(skillEntity -> processSkill(hero, skillEntity, BattleConfig.SKILL_PASSIVE));
                }
            });
        }
    }

    public int setTeam(boolean isAtkTeam, HeroBattleEntity[] team) {
        List<HeroBattleEntity> aTeam = isAtkTeam ? atkTeam : defTeam;
        for (int i = 0; i < team.length; i++) {
            if (team[i] != null) aTeam.add(team[i]);
            else aTeam.add(new HeroBattleEntity());
        }
        return IMath.checkBonusFormation(aTeam);
    }

    public int getTeam(boolean isAtkTeam, HeroBattleEntity[] team) {
        List<HeroBattleEntity> aTeam = isAtkTeam ? atkTeam : defTeam;
        return IMath.checkBonusFormation(aTeam);
    }

    boolean isEndBattle() {
        boolean team1Loose = true, team2Loose = true;
        for (HeroBattleEntity hero : atkTeam) {
            if (hero.point.getHP() > 0) {
                team1Loose = false;
                break;
            }
        }
        for (HeroBattleEntity hero : defTeam) {
            if (hero.point.getHP() > 0) {
                team2Loose = false;
                break;
            }
        }
        if (team1Loose && team2Loose) teamWin = 2;
        else teamWin = team1Loose ? 2 : (team2Loose ? 1 : 0);
        return teamWin > 0;
    }

    void initHeroInfo(HeroBattleEntity hero) {
        if (hero != null && hero.isHero()) {
            if (hero.position != 6) aHero.add(hero); // no target for pet
            hero.setMyTeam(hero.team == 1 ? atkTeam : defTeam);
            hero.setOppTeam(hero.team == 1 ? defTeam : atkTeam);
            hero.effectController = new EffectController(hero);
            hero.mode = this;
            if (hero.point.get(Point.SPEC_IMMORTAL_FOREVER) == 1) {
                hero.point.set(Point.SPEC_IMMORTAL_FOREVER, 0);
                for (HeroBattleEntity tmpHero : hero.oppTeam) {
                    if (tmpHero.isHero()) {
                        if (tmpHero.faction == HeroType.FACTION_DARK || tmpHero.faction == HeroType.FACTION_LIGHT) {
                            hero.point.set(Point.SPEC_IMMORTAL_FOREVER, 1);
                            break;
                        }
                    }
                }
            } else if (hero.point.get(Point.SPEC_IMMORTAL_FOREVER) == 2) {
                hero.point.set(Point.SPEC_IMMORTAL_FOREVER, 0);
                for (HeroBattleEntity tmpHero : hero.oppTeam) {
                    if (tmpHero.isHero()) {
                        if (tmpHero.faction != HeroType.FACTION_DARK && tmpHero.faction != HeroType.FACTION_LIGHT) {
                            hero.point.set(Point.SPEC_IMMORTAL_FOREVER, 1);
                            break;
                        }
                    }
                }
            }
        }
    }

    void initBattle() {
        this.round = 0;
        this.turnIndex = 0;
        //
        for (HeroBattleEntity hero : atkTeam) {
            if (hero != null && hero.isHero()) {
                initHeroInfo(hero);
                atkLucthuc += hero.point.get(Point.LUC_THUC);
            }
        }
        for (HeroBattleEntity hero : defTeam) {
            if (hero != null && hero.isHero()) {
                initHeroInfo(hero);
                defLucthuc += hero.point.get(Point.LUC_THUC);
            }
        }
        // set điểm lục thức cho tướng
        for (HeroBattleEntity hero : atkTeam) {
            if (hero != null && hero.isHero()) hero.lucthuc = atkLucthuc > defLucthuc ? atkLucthuc - defLucthuc : 0;
        }
        for (HeroBattleEntity hero : defTeam) {
            if (hero != null && hero.isHero()) hero.lucthuc = defLucthuc > atkLucthuc ? defLucthuc - atkLucthuc : 0;
        }
        //
        initHeroInfo(atkPet);
        initHeroInfo(defPet);
        //
        sortHeroSpeed();
        aHero.forEach(hero -> hero.passiveSkills.forEach(passiveSkill -> addTrigger(hero, passiveSkill)));
    }

    public void sortHeroSpeed() {
        aHero.sort((hero1, hero2) -> (int) (hero2.point.getSpeed() - hero1.point.getSpeed()));
        this.turnIndex = -1;
    }

    void addTrigger(HeroBattleEntity hero, SkillEntity passive) {
        TriggerType trigger = TriggerType.get(passive.trigger);
        if (!mTrigger.containsKey(trigger)) mTrigger.put(trigger, new ArrayList<>());
        if (!mTrigger.get(trigger).contains(hero)) mTrigger.get(trigger).add(hero);
    }

    protected void showTeam() {
        addDebugString(aRand.toString());
        debug(aRand);
        atkTeam.stream().filter(hero -> hero.isHero()).forEach(hero ->
                {
                    addDebugString(String.format("team %s, pos %s, id %s, heroId %s, level %s skin %s, point %s \n", hero.team, hero.position, hero.id, hero.heroId, hero.levelCalculate, hero.skin, hero.point.toString()));
                    debug(String.format("team %s, pos %s, id %s, heroId %s, level %s skin %s, point %s", hero.team, hero.position, hero.id, hero.heroId, hero.levelCalculate, hero.skin, hero.point.toString()));
                }
        );
        if (atkPet != null)
            debug(String.format("pet id %s, level %s -> %s", atkPet.heroId, atkPet.level, atkPet.point.toString()));
        addDebugString("-----\n");
        debug("---");
        defTeam.stream().filter(hero -> hero.isHero()).forEach(hero ->
                {
                    addDebugString(String.format("team %s, pos %s, id %s, heroId %s, level %s, point %s \n", hero.team, hero.position, hero.id, hero.heroId, hero.levelCalculate, hero.point.toString()));
                    debug(String.format("team %s, pos %s, id %s, heroId %s, level %s, point %s", hero.team, hero.position, hero.id, hero.heroId, hero.levelCalculate, hero.point.toString()));
                }
        );
        if (defPet != null)
            debug(String.format("pet id %s, level %s -> %s ", defPet.id, defPet.level, defPet.point.toString()));
    }

    public SimulateResult setEndBattleInfo(SimulateResult simulate) {
        simulate.teamWin = getTeamWin();
        int index = 0;
        for (HeroBattleEntity hero : atkTeam) {
            if (hero != null && hero.isHero() && index < simulate.team1.size()) {
                if (highestTotalDamage < Math.abs(hero.logDamage)) {
                    highestTotalDamage = Math.abs(hero.logDamage);
                }
                simulate.team1.get(index).logDamage = Math.abs(hero.logDamage);
                simulate.team1.get(index).logHeal = Math.abs(hero.logHeal);
                simulate.team1.get(index).logDef = Math.abs(hero.logDef);
                simulate.team1.get(index).numberKill = Math.abs(hero.numberKill);
                if (analysis.get(hero.id) != null) {
                    simulate.team1.get(index).cntNormalAtk = analysis.get(hero.id).cntNormalAttack;
                    simulate.team1.get(index).cntActiveSkill = analysis.get(hero.id).cntActiveSkill;
                    simulate.team1.get(index).cntCounterAtk = analysis.get(hero.id).cntCounterAttack;
                }
                index++;
            }
        }
        index = 0;
        for (HeroBattleEntity hero : defTeam) {
            if (hero != null && hero.isHero() && index < simulate.team2.size()) {
                if (highestTotalDamage < Math.abs(hero.logDamage)) {
                    highestTotalDamage = Math.abs(hero.logDamage);
                }
                simulate.team2.get(index).logDamage = Math.abs(hero.logDamage);
                simulate.team2.get(index).logHeal = Math.abs(hero.logHeal);
                simulate.team2.get(index).logDef = Math.abs(hero.logDef);
                simulate.team2.get(index).numberKill = Math.abs(hero.numberKill);
                if (analysis.get(hero.id) != null) {
                    simulate.team2.get(index).cntNormalAtk = analysis.get(hero.id).cntNormalAttack;
                    simulate.team2.get(index).cntActiveSkill = analysis.get(hero.id).cntActiveSkill;
                    simulate.team2.get(index).cntCounterAtk = analysis.get(hero.id).cntCounterAttack;
                }
                index++;
            }
        }
        if (atkPet != null) simulate.setPet(atkPet);
        if (defPet != null) simulate.setPet(defPet);
        simulate.numberRound = getRound();
        return simulate;
    }

    public void setEndBattleInfo(protocol.Pbmethod.PbBattleResult.Builder builder) {
        builder.setTeamWin(getTeamWin());
        int index = 0;
        for (HeroBattleEntity hero : atkTeam) {
            if (hero != null && hero.isHero() && index < builder.getTeam1Count()) {
                if (highestTotalDamage < Math.abs(hero.logDamage)) {
                    highestTotalDamage = Math.abs(hero.logDamage);
                }
                builder.getTeam1Builder(index).setTotalDamage(Math.abs(hero.logDamage));
                builder.getTeam1Builder(index).setTotalHeal(hero.logHeal);
                builder.getTeam1Builder(index).setTotalDef(Math.abs(hero.logDef));
                index++;
            }
        }
        index = 0;
        for (HeroBattleEntity hero : defTeam) {
            if (hero != null && hero.isHero() && index < builder.getTeam2Count()) {
                if (highestTotalDamage < Math.abs(hero.logDamage)) {
                    highestTotalDamage = Math.abs(hero.logDamage);
                }
                builder.getTeam2Builder(index).setTotalDamage(Math.abs(hero.logDamage));
                builder.getTeam2Builder(index).setTotalHeal(hero.logHeal);
                builder.getTeam2Builder(index).setTotalDef(Math.abs(hero.logDef));
                index++;
            }
        }
        if (atkPet != null) builder.setAtkPet(toPetProto(atkPet));
        if (defPet != null) builder.setDefPet(toPetProto(defPet));
    }

    public void setEndBattleInfo(PbJBattleResult aJBattleResult) {
        aJBattleResult.setTeamWin(getTeamWin());
        int index = 0;
        for (HeroBattleEntity hero : atkTeam) {
            if (hero != null && hero.isHero() && index < aJBattleResult.getTeam1Count()) {
                aJBattleResult.getTeam1().get(index).setTotalDamage(Math.abs(hero.logDamage));
                aJBattleResult.getTeam1().get(index).setTotalHeal(hero.logHeal);
                aJBattleResult.getTeam1().get(index).setTotalDef(Math.abs(hero.logDef));
                index++;
            }
        }
        index = 0;
        for (HeroBattleEntity hero : defTeam) {
            if (hero != null && hero.isHero() && index < aJBattleResult.getTeam2Count()) {
                aJBattleResult.getTeam2().get(index).setTotalDamage(Math.abs(hero.logDamage));
                aJBattleResult.getTeam2().get(index).setTotalHeal(hero.logHeal);
                aJBattleResult.getTeam2().get(index).setTotalDef(Math.abs(hero.logDef));
                index++;
            }
        }
        if (atkPet != null) aJBattleResult.setAtkPet(toPetPbJ(atkPet));
        if (defPet != null) aJBattleResult.setDefPet(toPetPbJ(defPet));
    }

    private protocol.Pbmethod.PbBattleHero.Builder toPetProto(HeroBattleEntity hero) {
        hero.point.set(Point.BASE_ANGER, 8);
        protocol.Pbmethod.PbBattleHero.Builder builder = hero.toProto();
        builder.setTier(hero.tier);
        builder.setTotalDamage(Math.abs(hero.logDamage));
        builder.setTotalHeal(hero.logHeal);
        builder.setTotalDef(Math.abs(hero.logDef));
        return builder;
    }

    private PbJBattleHero toPetPbJ(HeroBattleEntity hero) {
        hero.point.set(Point.BASE_ANGER, 8);
        PbJBattleHero aJBattleHero = hero.toPbJ();
        aJBattleHero.setTier(hero.tier);
        aJBattleHero.setTotalDamage(Math.abs(hero.logDamage));
        aJBattleHero.setTotalHeal(hero.logHeal);
        aJBattleHero.setTotalDef(Math.abs(hero.logDef));

        return aJBattleHero;
    }

    protected List<HeroBattleEntity> getAliveHero() {
        return aHero.stream().filter(hero -> hero.isAlive()).collect(Collectors.toList());
    }

    public int getNumberDie(boolean team1) {
        List<HeroBattleEntity> team = team1 ? atkTeam : defTeam;
        return (int) team.stream().filter(hero -> hero.isHero() && hero.point.getHP() == 0).count();
    }

    public int getPercentDie(boolean team1) {
        List<HeroBattleEntity> team = team1 ? atkTeam : defTeam;
        int numberDie = (int) team.stream().filter(hero -> hero.isHero() && hero.point.getHP() == 0).count();
        int numberAlive = (int) team.stream().filter(hero -> hero.isHero() && hero.point.getHP() > 0).count();
        return numberAlive == 0 ? 100 : numberDie * 100 / (numberAlive + numberDie);
    }

    public int getTeamWin() {
        return teamWin;
    }

    int randIndex = 0;

    public int nextRand() {
        return aRand.get(randIndex++ % aRand.size());
    }

    public void addHeroBeBlock(HeroBattleEntity hero) {
        if (!this.heroBlock.contains(hero)) this.heroBlock.add(hero);
    }

    public void addHeroDie(HeroBattleEntity hero, HeroBattleEntity atkHero, List<EffectEntity> battleEffects) {
        if (!this.heroDie.contains(hero)) {
            this.heroDie.add(hero);
            if (atkHero != null && battleEffects != null) {
                atkHero.numberKill++;
                for (int i = battleEffects.size() - 1; i >= 0; i--) {
                    EffectEntity tmp = battleEffects.get(i);
                    if (tmp.effectId == BattleEffectType.EFFECT_KILLER.value && tmp.team == atkHero.team && tmp.position == atkHero.position) {
                        battleEffects.remove(i);
                    }
                }
                battleEffects.add(new EffectEntity(atkHero, BattleEffectType.EFFECT_KILLER.value, atkHero.numberKill));
            }
        }
    }

    public void addHeroBeAttack(HeroBattleEntity hero) {
        if (!heroBeAttack.contains(hero)) heroBeAttack.add(hero);
    }

    public void addHeroBeSkillDamage(HeroBattleEntity hero) {
        if (!heroBeSkillDamage.contains(hero)) heroBeSkillDamage.add(hero);
    }

    public void addHeroBeCrit(HeroBattleEntity hero) {
        if (!heroBeCrit.contains(hero)) heroBeCrit.add(hero);
    }

    void clearHeroCache(HeroBattleEntity atkHero) {
        this.heroDie.clear();
        this.heroBeCrit.clear();
        this.heroBeAttack.clear();
        this.heroBeSkillDamage.clear();
        this.heroBlock.clear();
        this.atkHero = atkHero;
        this.totalDamageByTurn = 0;
        atkTeam.stream().filter(HeroBattleEntity::isHero).forEach(hero -> hero.damageBlock = 0);
        defTeam.stream().filter(HeroBattleEntity::isHero).forEach(hero -> hero.damageBlock = 0);
    }

    public void debug(Object msg) {
//        System.out.println(msg);
    }

    public void addTurn(HeroTurnEntity turn) {
        addDebugString(turn.toString());
        aHeroTurn.add(turn);
    }

    public List<HeroBattleEntity> getAtkTeam() {
        return atkTeam;
    }

    public List<HeroBattleEntity> getDefTeam() {
        return defTeam;
    }

    public boolean isAllOpponentDie() {
        for (int i = 0; i < defTeam.size(); i++) {
            if (defTeam.get(i).isHero() && defTeam.get(i).point.getHP() > 0) {
                return false;
            }
        }
        return true;
    }

    public void addTurnDamage(long damage) {
        this.totalDamageByTurn += Math.abs(damage);
    }

    public void standardizedHero(List<HeroBattleEntity> aHero) {
        HeroBattleEntity tmpHero = aHero.stream().filter(HeroBattleEntity::isHero).findAny().orElse(null);
        HeroBattleEntity pet = tmpHero == null ? null : (tmpHero.team == 1 ? atkPet : defPet);
        if (pet != null) {
            aHero.stream().filter(HeroBattleEntity::isHero).forEach(hero -> {
                for (int i = 0; i < 13; i++) {
                    if (i == Point.ARMOR) {
                        hero.point.add(i, hero.point.get(i) * pet.point.get(i) / 1000);
                    } else if (i < 4 && hero.addPercent != null && hero.addPercent[i] > 1) {
                        if (hero.addPercent[i] > 100) {
                            hero.point.add(i, (int) (pet.point.get(i) * 2));
                        } else hero.point.add(i, (int) (pet.point.get(i) * hero.addPercent[i]));
                    } else hero.point.add(i, pet.point.get(i));
                }
                hero.point.set(Point.ATTACK, hero.point.get(Point.ATTACK) + (int) pet.point.get(Point.FIX_ATTACK));
                hero.point.set(Point.HP, hero.point.get(Point.HP) + (int) pet.point.get(Point.FIX_HP));
                hero.point.set(Point.SPEED, hero.point.get(Point.SPEED) + (int) pet.point.get(Point.FIX_SPEED));
            });
        }
        //Cộng chỉ số special item
        aHero.stream().filter(HeroBattleEntity::isHero).forEach(hero -> {
            hero.point.set(Point.ATTACK, hero.point.get(Point.ATTACK) + (int) hero.point.get(Point.FIX_ATTACK));
            hero.point.set(Point.HP, hero.point.get(Point.HP) + (int) hero.point.get(Point.FIX_HP));
        });
        aHero.stream().filter(HeroBattleEntity::isHero).forEach(hero -> {
            long baseHp = hero.point.get(Point.BASE_HP);
            hero.point.setBase();
            hero.point.set(Point.BASE_ANGER, 100);
            if (baseHp > hero.point.getHP())
                hero.point.set(Point.BASE_HP, baseHp);

            if (hero.point.getMaxHp() <= 0) hero.point.setMaxHp(hero.point.get(Point.BASE_HP));
            else hero.point.set(Point.BASE_HP, hero.point.getMaxHp());

            if (hero.point.getStartHp() >= 0 && hero.point.getStartHp() < hero.point.get(Point.BASE_HP)) {
                hero.point.set(Point.HP, hero.point.getStartHp());
            } else if (hero.point.getStartHpPercent() >= 0) {
                long newHp = (long) (hero.point.get(Point.BASE_HP) * hero.point.getStartHpPercent() / 100);
                if (hero.point.getStartHpPercent() > 0 && newHp == 0) newHp = 1;
                hero.point.set(Point.HP, newHp);
            } else hero.point.setStartHp(hero.point.getHP());
        });
        if (tmpHero != null && tmpHero.team == 1) {
            atkPower = aHero.stream().mapToLong(hero -> IMath.getPower(hero.point)).sum();
        } else {
            defPower = aHero.stream().mapToLong(hero -> IMath.getPower(hero.point)).sum();
        }
    }

    protected void increasePetEnergy(int team) {
        HeroBattleEntity pet = team == 1 ? atkPet : defPet;
        if (pet != null) pet.point.addAnger(1);
    }

    protected void addPetEnergyEffect(List<EffectEntity> aBattleEffect) {
        if (atkPet != null)
            aBattleEffect.add(new EffectEntity(atkPet, BattleEffectType.BUFF_ANGER.value, atkPet.point.getAnger(), 0));
        if (defPet != null)
            aBattleEffect.add(new EffectEntity(defPet, BattleEffectType.BUFF_ANGER.value, defPet.point.getAnger(), 0));
    }

    protected AttackInfoEntity getLastAttack() {
        if (currentTurn != null && !currentTurn.aAttack.isEmpty())
            return currentTurn.aAttack.get(currentTurn.aAttack.size() - 1);
        return new AttackInfoEntity();
    }

    protected void debug(String msg) {
        if (CfgServer.isTestServer()) {
            System.out.println(msg);
        }
    }

    private void addDebugString(String msg) {
        if (CfgServer.isTestServer()) {
            this.debug += msg;
        }
    }
}
