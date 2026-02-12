package monster.service.battle.dependence.entity;

import monster.service.battle.common.entity.HeroBattleEntity;
import monster.service.battle.common.entity.proto.HeroTurnEntity;
import monster.service.battle.dependence.Point;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class SimulateResult implements Serializable {
    public int teamWin, numberRound;
    public long atkPower;
    public List<Integer> buffTeam = new ArrayList<>();
    public List<SimulateHero> team1 = new ArrayList<>();
    public List<SimulateHero> team2 = new ArrayList<>();
    public SimulateHero atkPet, defPet;
    public List<HeroTurnEntity> aTurn = new ArrayList<>();

    public void addTeam(HeroBattleEntity hero) {
        SimulateHero simulateHero = new SimulateHero(hero.heroId);
        simulateHero.pos = hero.position;
        simulateHero.level = hero.level;
        simulateHero.star = hero.star;
        simulateHero.tier = hero.tier;
        simulateHero.skin = hero.skin;
        simulateHero.point = hero.point.getListValue();
        simulateHero.logDamage = hero.logDamage;
        simulateHero.logDef = hero.logDef;
        simulateHero.logHeal = hero.logHeal;
        simulateHero.numberKill = hero.numberKill;
        if (hero.team == 1) team1.add(simulateHero);
        else team2.add(simulateHero);
    }

    public void setPet(HeroBattleEntity hero) {
        SimulateHero pet = new SimulateHero(hero.heroId);
        pet.pos = hero.position;
        pet.level = hero.level;
        pet.tier = hero.tier;
        pet.point = hero.point.getListValue();
        pet.point.set(Point.BASE_ANGER, 8f);
        pet.logDamage = hero.logDamage;
        pet.logHeal = hero.logHeal;
        pet.logDef = hero.logDef;
        if (hero.team == 1) atkPet = pet;
        else defPet = pet;
    }
}
