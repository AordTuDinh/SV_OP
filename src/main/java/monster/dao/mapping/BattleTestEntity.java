package monster.dao.mapping;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import monster.config.penum.BattleType;
import monster.service.battle.common.entity.HeroBattleEntity;
import monster.service.battle.dependence.BattleResultEntity;
import monster.service.battle.dependence.BattleResultEntityNew;
import monster.service.battle.dependence.BattleUtil;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "battle_test")
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Data
public class BattleTestEntity implements Serializable {
    @Id
    protected long id;
    protected BattleType battleType;
    protected String atkHero, atkPet, defHero, defPet;
    protected String randNumber, relics;

    public BattleResultEntity replay() {
        Gson gson = new Gson();
        List<HeroBattleEntity[]> atkHeroes = gson.fromJson(atkHero, new TypeToken<ArrayList<HeroBattleEntity[]>>() {
        }.getType());

        UserPetEntity[] atkPets = gson.fromJson(atkPet, UserPetEntity[].class);
        List<HeroBattleEntity[]> defHeroes = gson.fromJson(defHero, new TypeToken<ArrayList<HeroBattleEntity[]>>() {
        }.getType());
        UserPetEntity[] defPets = gson.fromJson(defPet, UserPetEntity[].class);
        List<List<Integer>> aRand = gson.fromJson(randNumber, new TypeToken<ArrayList<ArrayList<Integer>>>() {
        }.getType());
        return BattleUtil.battleReplay(atkHeroes, atkPets, defHeroes, defPets, aRand);
    }

    public BattleResultEntityNew reallyReplay() {
        return BattleUtil.reallyReplay(this);
    }

    public BattleResultEntityNew replayNew() {
        Gson gson = new Gson();

        List<HeroBattleEntity[]> atkHeroes = gson.fromJson(atkHero, new TypeToken<ArrayList<HeroBattleEntity[]>>() {
        }.getType());
        UserPetEntity[] atkPets = gson.fromJson(atkPet, UserPetEntity[].class);

        List<HeroBattleEntity[]> defHeroes = gson.fromJson(defHero, new TypeToken<ArrayList<HeroBattleEntity[]>>() {
        }.getType());
        UserPetEntity[] defPets = gson.fromJson(defPet, UserPetEntity[].class);

        List<List<Integer>> aRand = gson.fromJson(randNumber, new TypeToken<ArrayList<ArrayList<Integer>>>() {
        }.getType());

        return BattleUtil.battleReplayNew(battleType, atkHeroes, atkPets, defHeroes, defPets, aRand);
    }

}
