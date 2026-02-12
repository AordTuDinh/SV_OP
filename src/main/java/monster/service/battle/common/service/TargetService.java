package monster.service.battle.common.service;

import monster.service.battle.common.AMode;
import monster.service.battle.common.config.TargetType;
import monster.service.battle.common.entity.HeroBattleEntity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class TargetService {

    private static final TargetService instance = new TargetService();

    public static TargetService getInstance() {
        return instance;
    }

    public List<HeroBattleEntity> findTargetHero(AMode mode, HeroBattleEntity atkHero, int targetValue, int numberRand) {
        List<HeroBattleEntity> aHero = new ArrayList<>();
        TargetType target = TargetType.get(targetValue);
        switch (target) {
            case ALLY_SAME_ROW:
                aHero.addAll(atkHero.myTeam.stream().filter(hero -> hero.isAlive() && hero.isFrontLine() == atkHero.isFrontLine()).collect(Collectors.toList()));
                break;
            case SELF:
                return Arrays.asList(atkHero);
            case ALLY_ALL:
                aHero.addAll(atkHero.myTeam.stream().filter(HeroBattleEntity::couldTarget).collect(Collectors.toList()));
                break;
            case ALLY_LOWEST_HP: {
                HeroBattleEntity retHero = atkHero.myTeam.stream().filter(hero -> hero.couldTarget())
                        .min(Comparator.comparingDouble(hero -> hero.point.percentHp())).orElse(null);
                if (retHero != null) aHero.add(retHero);
                break;
            }
            case ALLY_FRONT_LINE:
                aHero.addAll(atkHero.myTeam.stream().filter(hero -> hero.couldTarget() && hero.isFrontLine()).collect(Collectors.toList()));
                break;
            case ALLY_BACK_LINE:
                aHero.addAll(atkHero.myTeam.stream().filter(hero -> hero.couldTarget() && hero.isBackLine()).collect(Collectors.toList()));
                break;
            case ENEMY_NEAREST: {
                HeroBattleEntity retHero = atkHero.oppTeam.stream().filter(hero -> hero.couldTarget()).findFirst().orElse(null);
                //.min(Comparator.comparingInt(hero -> distance[atkHero.position][hero.position])).orElse(null);
                if (retHero != null) aHero.add(retHero);
                break;
            }
            case ENEMY_ALL:
                aHero.addAll(atkHero.oppTeam.stream().filter(hero -> hero.couldTarget()).collect(Collectors.toList()));
                break;
            case ENEMY_LOWEST_HP: {
                HeroBattleEntity retHero = atkHero.oppTeam.stream().filter(hero -> hero.couldTarget())
                        .min(Comparator.comparingLong(hero -> hero.point.getHP())).orElse(null);
                if (retHero != null) aHero.add(retHero);
                break;
            }
            case ENEMY_FRONT_LINE:
                aHero.addAll(atkHero.oppTeam.stream().filter(hero -> hero.couldTarget() && hero.isFrontLine()).collect(Collectors.toList()));
                break;
            case ENEMY_BACK_LINE:
                aHero.addAll(atkHero.oppTeam.stream().filter(hero -> hero.couldTarget() && hero.isBackLine()).collect(Collectors.toList()));
                break;
            case ALLY_ANY: {
                aHero.addAll(getNumberRandomHero(mode, atkHero.myTeam.stream().filter(hero -> hero.couldTarget()).collect(Collectors.toList()), numberRand));
                break;
            }
            case ALLY_ANY_FRONT_LINE: {
                aHero.addAll(getNumberRandomHero(mode, atkHero.myTeam.stream().filter(hero -> hero.couldTarget() && hero.isFrontLine()).collect(Collectors.toList()), numberRand));
                break;
            }
            case ALLY_ANY_BACK_LINE: {
                aHero.addAll(getNumberRandomHero(mode, atkHero.myTeam.stream().filter(hero -> hero.couldTarget() && hero.isBackLine()).collect(Collectors.toList()), numberRand));
                break;
            }
            case ENEMY_ANY: {
                aHero.addAll(getNumberRandomHero(mode, atkHero.oppTeam.stream().filter(hero -> hero.couldTarget()).collect(Collectors.toList()), numberRand));
                break;
            }
            case ENEMY_ANY_BACK_LINE: {
                aHero.addAll(getNumberRandomHero(mode, atkHero.oppTeam.stream().filter(hero -> hero.couldTarget() && hero.isBackLine()).collect(Collectors.toList()), numberRand));
                break;
            }
            case ENEMY_ANY_FRONT_LINE: {
                aHero.addAll(getNumberRandomHero(mode, atkHero.oppTeam.stream().filter(hero -> hero.couldTarget() && hero.isFrontLine()).collect(Collectors.toList()), numberRand));
                break;
            }
            case ENEMY_WHO_ATTACK:
                aHero.add(mode.atkHero);
                break;
            case ENEMY_WAS_ATTACKED:
                aHero.addAll(mode.heroBeAttack);
                break;
            case ENEMY_WAS_CRIT:
                aHero.addAll(mode.heroBeCrit);
                break;
            case ENEMY_WHO_CRIT_ME:
                aHero.add(mode.atkHero);
                break;
            case ENEMY_HIGHEST_HP:
                HeroBattleEntity targetHero = atkHero.oppTeam.stream().filter(HeroBattleEntity::couldTarget).max(Comparator.comparingLong(hero -> hero.point.getHP())).orElseGet(null);
                if (targetHero != null) aHero.add(targetHero);
                break;
            case ALLY_NLOWEST_HP: // find number of lowest hp
                aHero.addAll(atkHero.myTeam.stream().filter(HeroBattleEntity::isAlive).collect(Collectors.toList()));
                aHero.sort(Comparator.comparingLong(hero -> hero.point.getHP()));
                while (aHero.size() > numberRand) aHero.remove(aHero.size() - 1);
                break;
            case ENEMY_NLOWEST_HP: // find number of lowest hp
                aHero.addAll(atkHero.oppTeam.stream().filter(HeroBattleEntity::isAlive).collect(Collectors.toList()));
                aHero.sort(Comparator.comparingLong(hero -> hero.point.getHP()));
                while (aHero.size() > numberRand) aHero.remove(aHero.size() - 1);
                break;
            case ENEMY_NHIGHEST_ATTACK: // find number of highest attack
                aHero.addAll(atkHero.oppTeam.stream().filter(HeroBattleEntity::isAlive).collect(Collectors.toList()));
                aHero.sort(Comparator.comparingLong(hero -> hero.point.getAttack()));
                while (aHero.size() > numberRand) aHero.remove(0);
                break;
            case ALLY_NHIGHEST_ATTACK: // find number of highest attack
                aHero.addAll(atkHero.myTeam.stream().filter(HeroBattleEntity::isAlive).collect(Collectors.toList()));
                aHero.sort(Comparator.comparingLong(hero -> hero.point.getAttack()));
                while (aHero.size() > numberRand) aHero.remove(0);
                break;
            case ENEMY_NHIGHEST_ANGER: // find number of highest hp
                aHero.addAll(atkHero.oppTeam.stream().filter(HeroBattleEntity::isAlive).collect(Collectors.toList()));
                aHero.sort(Comparator.comparingLong(hero -> hero.point.getAnger()));
                while (aHero.size() > numberRand) aHero.remove(0);
                break;
            case ENEMY_A_HIGHEST_ATTACK_AND_RANDOM:
                List<HeroBattleEntity> tmpHero = atkHero.oppTeam.stream().filter(HeroBattleEntity::isAlive).collect(Collectors.toList());
                tmpHero.sort(Comparator.comparingLong(hero -> hero.point.getAttack()));
                aHero.add(tmpHero.get(tmpHero.size() - 1));
                if (tmpHero.size() > 1) {
                    tmpHero.remove(tmpHero.size() - 1);
                    aHero.addAll(getNumberRandomHero(mode, tmpHero, numberRand));
                }
                break;
            case ANY_ALLIES_NOT_SEFT: // tìm đồng đội trừ bản thân
                List<HeroBattleEntity> okHero = atkHero.myTeam.stream().filter(hero -> hero.couldTarget()).collect(Collectors.toList());
                okHero.remove(atkHero);
                aHero.addAll(getNumberRandomHero(mode, okHero, numberRand));
                break;
        }
        return aHero.stream().filter(HeroBattleEntity::couldTarget).collect(Collectors.toList());
    }

    List<HeroBattleEntity> getNumberRandomHero(AMode mode, List<HeroBattleEntity> okHero, int numberRand) {
        if (okHero.size() <= numberRand) return okHero;
        while (okHero.size() > numberRand)
            okHero.remove(mode.nextRand() % okHero.size());
        return okHero;
    }

}