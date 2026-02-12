package monster.service.battle.dependence;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import monster.config.penum.BattleType;
import monster.dao.mapping.BattleTestEntity;
import monster.dao.mapping.UserPetEntity;
import monster.service.battle.common.entity.HeroBattleEntity;
import monster.service.battle.common.entity.HeroInfoEntity;

import java.util.ArrayList;
import java.util.List;

public class BattleInput extends BattleTestEntity {

    public BattleResultEntity replayWithRelic() {
        Gson gson = new Gson();

        List<HeroBattleEntity[]> atkHeroes = gson.fromJson(atkHero, new TypeToken<ArrayList<HeroBattleEntity[]>>() {
        }.getType());
        UserPetEntity[] atkPets = gson.fromJson(atkPet, UserPetEntity[].class);

        List<HeroBattleEntity[]> defHeroes = gson.fromJson(defHero, new TypeToken<ArrayList<HeroBattleEntity[]>>() {
        }.getType());
        UserPetEntity[] defPets = gson.fromJson(defPet, UserPetEntity[].class);

        List<List<Integer>> aRand = gson.fromJson(randNumber, new TypeToken<ArrayList<ArrayList<Integer>>>() {
        }.getType());
        List<Integer> aRelic = gson.fromJson(relics, new TypeToken<ArrayList<Integer>>() {
        }.getType());
        BattleBuilder builder = new BattleBuilder(atkHeroes, atkPets, defHeroes, defPets);
        builder.setBattleType(battleType == null ? BattleType.NONE : battleType);
        builder.getBattleResult().battleInput = this;
        if (aRelic != null) for (Integer relicId : aRelic) {
            builder.getRelicController().addRelic(relicId);
        }
        return builder.replay(aRand);
    }

    public BattleResultEntity replayWithMonster(HeroInfoEntity[] aMonsters) {
        Gson gson = new Gson();

        List<HeroBattleEntity[]> atkHeroes = gson.fromJson(atkHero, new TypeToken<ArrayList<HeroBattleEntity[]>>() {
        }.getType());
        UserPetEntity[] atkPets = gson.fromJson(atkPet, UserPetEntity[].class);

        int number = aMonsters.length / 6;
        List<HeroBattleEntity[]> defHeroes = new ArrayList<>();
        for (int i = 0; i < number; i++) {
            HeroBattleEntity[] tmp = new HeroBattleEntity[6];
            for (int index = i * 6; index < (i + 1) * 6; index++) {
                if (aMonsters[i] != null) tmp[i % 6] = aMonsters[i].toHeroBattle(2, i % 6);
            }
            defHeroes.add(tmp);
        }
        UserPetEntity[] defPets = gson.fromJson(defPet, UserPetEntity[].class);

        List<List<Integer>> aRand = gson.fromJson(randNumber, new TypeToken<ArrayList<ArrayList<Integer>>>() {
        }.getType());
        List<Integer> aRelic = gson.fromJson(relics, new TypeToken<ArrayList<Integer>>() {
        }.getType());
        BattleBuilder builder = new BattleBuilder(atkHeroes, atkPets, defHeroes, defPets);
        builder.setBattleType(battleType);
        if (aRelic != null) for (Integer relicId : aRelic) {
            builder.getRelicController().addRelic(relicId);
        }

        return builder.battle();
    }
}
