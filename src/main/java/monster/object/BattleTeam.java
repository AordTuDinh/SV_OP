package monster.object;

import com.google.gson.Gson;
import lombok.Builder;
import lombok.Getter;
import monster.dao.mapping.UserHeroCloneEntity;
import monster.dao.mapping.UserHeroEntity;
import monster.dao.mapping.UserPetEntity;
import monster.service.battle.common.entity.HeroInfoEntity;
import monster.service.battle.dependence.BattleConfig;
import monster.service.battle.dependence.IMath;
import monster.service.battle.dependence.Point;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Builder
@Getter
public class BattleTeam {
    HeroInfoEntity[] aHero;
    UserPetEntity[] aPet;

    public boolean isOk() {
        if (aHero == null) return false;
        HeroInfoEntity hero = Stream.of(aHero).filter(Objects::nonNull).findFirst().orElse(null);
        return hero != null;
    }

    public static BattleTeam getInstance(MyUser mUser, List<Long> heroIds) {
        if (heroIds.size() == BattleConfig.TEAM_INPUT || heroIds.size() == BattleConfig.TEAM_INPUT * 3 || heroIds.size() == BattleConfig.TEAM_INPUT * 2) {
            int number = heroIds.size() / BattleConfig.TEAM_INPUT;
            HeroInfoEntity[] aHero = new HeroInfoEntity[BattleConfig.TEAM_HERO_SIZE * number];
            UserPetEntity[] aPet = new UserPetEntity[number];
            for (int index = 0; index < number; index++) {
                int petIndex = index * BattleConfig.TEAM_INPUT + BattleConfig.TEAM_HERO_SIZE;
                aPet[index] = mUser.getResources().getPet(heroIds.get(petIndex).intValue());
                UserHeroEntity[] tmpHero = mUser.getResources().getTeam(heroIds.subList(index * BattleConfig.TEAM_INPUT, index * BattleConfig.TEAM_INPUT + BattleConfig.TEAM_HERO_SIZE));
                for (int i = 0; i < tmpHero.length; i++) {
                    if (tmpHero[i] != null) aHero[index * BattleConfig.TEAM_HERO_SIZE + i] = tmpHero[i].toHeroInfo();
                }
            }
            return BattleTeam.builder().aHero(aHero).aPet(aPet).build();
        }
        return BattleTeam.builder().aHero(null).aPet(null).build();
    }

    public static BattleTeam getInstanceClone(MyUser mUser, List<Integer> heroIds) {
        if (heroIds.size() == BattleConfig.TEAM_INPUT || heroIds.size() == BattleConfig.TEAM_INPUT * 3 || heroIds.size() == BattleConfig.TEAM_INPUT * 2) {
            int number = 1;
            HeroInfoEntity[] aHero = new HeroInfoEntity[BattleConfig.TEAM_HERO_SIZE * number];
            UserPetEntity[] aPet = new UserPetEntity[number];
            List<UserHeroCloneEntity> allHeroClone = mUser.getCache().getAllHeroClone(null, mUser);
            List<UserHeroCloneEntity> allHeroCloneById = allHeroClone.stream().filter(heroClone -> heroIds.contains(heroClone.getId())).collect(Collectors.toList());
            int index = 0;
            int petIndex = index * BattleConfig.TEAM_INPUT + BattleConfig.TEAM_HERO_SIZE;
            aPet[index] = mUser.getResources().getPet(heroIds.get(petIndex));
            for (int i = 0; i < allHeroCloneById.size(); i++) {
                if (allHeroCloneById.get(i) != null)
                    aHero[index * BattleConfig.TEAM_HERO_SIZE + i] = allHeroCloneById.get(i).toHeroInfo();
            }

            return BattleTeam.builder().aHero(aHero).aPet(aPet).build();
        }
        return BattleTeam.builder().aHero(null).aPet(null).build();
    }

//    public static BattleTeam getInstanceFake(List<Long> heroIds) {
//        if (heroIds.size() == BattleConfig.TEAM_INPUT || heroIds.size() == BattleConfig.TEAM_INPUT * 3 || heroIds.size() == BattleConfig.TEAM_INPUT * 2) {
//            int number = heroIds.size() / BattleConfig.TEAM_INPUT;
//            HeroInfoEntity[] aHero = new HeroInfoEntity[BattleConfig.TEAM_HERO_SIZE * number];
//            UserPetEntity[] aPet = new UserPetEntity[number];
//            for (int index = 0; index < number; index++) {
//                int petIndex = index * BattleConfig.TEAM_INPUT + BattleConfig.TEAM_HERO_SIZE;
//                aPet[index] = mUser.getResources().getPet(heroIds.get(petIndex).intValue());
//                UserHeroEntity[] tmpHero = mUser.getResources().getTeam(heroIds.subList(index * BattleConfig.TEAM_INPUT, index * BattleConfig.TEAM_INPUT + BattleConfig.TEAM_HERO_SIZE));
//                for (int i = 0; i < tmpHero.length; i++) {
//                    if (tmpHero[i] != null) aHero[index * BattleConfig.TEAM_HERO_SIZE + i] = tmpHero[i].toHeroInfo();
//                }
//            }
//            return BattleTeam.builder().aHero(aHero).aPet(aPet).build();
//        }
//        return BattleTeam.builder().aHero(null).aPet(null).build();
//    }

    public void recovery() {
        for (HeroInfoEntity hero : aHero) {
            if (hero != null) {
                hero.point.setStartHp(-1);
                hero.point.setPercentHp(-1);
                hero.point.setMaxHp(-1);
                hero.point.setStartHpPercent(-1);
                hero.point.set(Point.REVIVED, 0);
                hero.point.set(Point.HP, hero.point.get(Point.BASE_HP));
            }
        }
    }

    public void reducePowerStar(int maxStar) {
        HeroInfoEntity tmpHero = null;
        for (int i = 0; i < aHero.length; i++) {
            if (aHero[i] != null && tmpHero == null) tmpHero = aHero[i];

            if (aHero[i] != null && aHero[i].star > maxStar) {
                aHero[i] = null;
            }
        }
        HeroInfoEntity testHero = Arrays.stream(aHero).filter(Objects::nonNull).findFirst().orElse(null);
        if (testHero == null) {
            aHero[0] = tmpHero;
        }
    }

    public void removePet() {
        if (aPet != null) {
            for (int i = 0; i < aPet.length; i++) {
                aPet[i] = null;
            }
        }
    }

    /**
     * percent > 0 -> giam
     * percent < 0 -> tang
     *
     * @param percent
     */
    public void reducePowerPercent(int percent) {
        for (int i = 0; i < aHero.length; i++) {
            if (aHero[i] != null) {
                long newHp = aHero[i].point.getHP() * (100 - percent) / 100;
                long newAtk = aHero[i].point.getAttack() * (100 - percent) / 100;
                aHero[i].point.set(Point.HP, newHp);
                aHero[i].point.set(Point.BASE_HP, newHp);
                aHero[i].point.set(Point.ATTACK, newAtk);
                aHero[i].point.set(Point.BASE_ATTACK, newAtk);
            }
        }
    }

    public void increasePowerPercent(int percent) {
        for (int i = 0; i < aHero.length; i++) {
            if (aHero[i] != null) {
                long newHp = aHero[i].point.getHP() * (100 + percent) / 100;
                long newAtk = aHero[i].point.getAttack() * (100 + percent) / 100;
                aHero[i].point.set(Point.HP, newHp);
                aHero[i].point.set(Point.BASE_HP, newHp);
                aHero[i].point.set(Point.ATTACK, newAtk);
                aHero[i].point.set(Point.BASE_ATTACK, newAtk);
            }
        }
    }

    public void increaseHpPercent(int percent) {
        for (int i = 0; i < aHero.length; i++) {
            if (aHero[i] != null) {
                long newHp = aHero[i].point.getHP() * (100 + percent) / 100;
                aHero[i].point.set(Point.HP, newHp);
                aHero[i].point.set(Point.BASE_HP, newHp);
            }
        }
    }

    public void reducePower(long power) {
        List<Long> aPower = new ArrayList<>();
        List<Integer> aIndex = new ArrayList<>();
        List<Integer> aStar = new ArrayList<>();
        for (int i = 0; i < aHero.length; i++) {
            if (aHero[i] != null) {
                aPower.add(IMath.getPower(aHero[i].point));
                aIndex.add(i);
                aStar.add(aHero[i].star);
            }
        }
        while (aIndex.size() > 1) {
            if (aPower.stream().collect(Collectors.summingLong(Long::longValue)) > power) {
                Integer maxStar = aStar.stream().max(Integer::compareTo).get();
                int index = aStar.indexOf(maxStar);
                aHero[aIndex.get(index)] = null;
                aPower.remove(index);
                aIndex.remove(index);
                aStar.remove(index);
            } else break;
        }
    }

    public int getHighestStar() {
        return Stream.of(aHero).filter(Objects::nonNull).mapToInt(hero -> hero.star).max().getAsInt();
    }

    public void fakedOdd() {
        int rand = new Random().nextInt(2);
        for (HeroInfoEntity hero : aHero) {
            if (hero != null) {
                hero.point.set(Point.ATTACK, hero.point.getAttack() + rand);
                hero.point.set(Point.ARMOR, hero.point.getArmor() + rand);
            }
        }
    }

    public static void toPbUserProto(protocol.Pbmethod.PbUser.Builder pbUser, BattleTeam team) {
        if (team != null && team.getAPet() != null) {
            for (int index = 0; index < team.getAPet().length; index++) {
                if (team.getAPet()[index] != null)
                    pbUser.addTeamPet(team.getAPet()[index].getPetId()).addTeamPet(team.getAPet()[index].getTier());
            }
        }
        if (team != null) {
            long power = 0;
            for (HeroInfoEntity heroEntity : team.getAHero()) {
                if (heroEntity != null) {
                    pbUser.addTeam(heroEntity.protoTeamHero());
                    power += IMath.getPower(heroEntity.point);
                } else pbUser.addTeam(protocol.Pbmethod.PbTeamHeroInfo.newBuilder());
            }
            pbUser.setPower(power);
        } else {
            for (int index = 0; index < 5; index++)
                pbUser.addTeam(protocol.Pbmethod.PbTeamHeroInfo.newBuilder());
        }
    }

    public long getPower() {
        long power = 0;
        for (HeroInfoEntity heroEntity : getAHero()) {
            if (heroEntity != null) {
                power += IMath.getPower(heroEntity.point);
            }
        }
        return power;
    }

    public List<Integer> getHeroIds() {
        return Arrays.stream(getAHero()).filter(Objects::nonNull).map(hero -> hero.heroId).collect(Collectors.toList());
    }

    public boolean isEmpty() {
        int numberTeam = aHero.length / 6;
        for (int index = 1; index <= numberTeam; index++) {
            boolean isEmpty = true;
            for (int i = 0; i < index * 6; i++) {
                if (aHero[i] != null) {
                    isEmpty = false;
                    break;
                }
            }
            if (isEmpty) return true;
        }
        return false;
    }

    public String toString() {
        return new Gson().toJson(this);
    }
}
