package monster.service.battle.dependence;

import com.google.gson.Gson;
import lombok.Getter;
import lombok.Setter;
import monster.config.penum.BattleType;
import monster.dao.mapping.UserPetEntity;
import monster.object.BattleTeam;
import monster.service.battle.common.PVPMode;
import monster.service.battle.common.entity.HeroBattleEntity;
import monster.service.battle.common.entity.HeroBattleInterface;
import monster.service.battle.common.entity.proto.HeroTurnEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public class BattleBuilder {

    private List<HeroBattleEntity[]> atkTeams = new ArrayList<>(), defTeams = new ArrayList<>();
    private HeroBattleEntity[] atkPets, defPets;
    private PVPMode mode;
    @Setter
    private BattleType battleType = BattleType.NONE;
    private protocol.Pbmethod.PbBattleResult.Builder builder;
    @Getter
    private RelicController relicController = new RelicController();
    @Getter
    private BattleResultEntity battleResult = new BattleResultEntity();

    /**
     * init khi đánh trực tiếp
     */
    public BattleBuilder(HeroBattleInterface[] atkTeams, UserPetEntity[] atkPets, HeroBattleInterface[] defTeams, UserPetEntity[] defPets) {
        init(atkTeams, atkPets, defTeams, defPets);
    }

    /**
     * init khi đánh trực tiếp
     */
    public BattleBuilder(BattleTeam myTeam, BattleTeam defTeam) {
        init(myTeam.getAHero(), myTeam.getAPet(), defTeam.getAHero(), defTeam.getAPet());
    }

    /**
     * init khi xem lại trận đấu từ logs
     */
    public BattleBuilder(List<HeroBattleEntity[]> atkTeams, UserPetEntity[] atkPets, List<HeroBattleEntity[]> defTeams, UserPetEntity[] defPets) {
        int numberBattle = atkTeams.size();
        this.atkTeams = atkTeams;
        this.defTeams = defTeams;
        this.atkPets = new HeroBattleEntity[numberBattle];
        this.defPets = new HeroBattleEntity[numberBattle];
        if (atkPets != null) {
            for (int index = 0; index < atkPets.length; index++) {
                if (atkPets[index] != null && atkPets[index].getPetId() > 0)
                    this.atkPets[index] = atkPets[index].toHeroBattle(1);
            }
        }
        if (defPets != null) {
            for (int index = 0; index < defPets.length; index++) {
                if (defPets[index] != null && defPets[index].getPetId() > 0)
                    this.defPets[index] = defPets[index].toHeroBattle(2);
            }
        }

        battleResult.battleInput = new BattleInput();
    }

    private void init(HeroBattleInterface[] atkTeams, UserPetEntity[] atkPets, HeroBattleInterface[] defTeams, UserPetEntity[] defPets) {
        int number = atkTeams.length / BattleConfig.TEAM_HERO_SIZE;
        this.atkPets = new HeroBattleEntity[number];
        this.defPets = new HeroBattleEntity[number];

        for (int index = 0; index < number; index++) {
            int startIndex = index * BattleConfig.TEAM_HERO_SIZE;
            UserPetEntity atkPet = atkPets != null && atkPets.length > index ? atkPets[index] : null;
            UserPetEntity defPet = defPets != null && defPets.length > index ? defPets[index] : null;
            {
                HeroBattleEntity[] atkTeam = new HeroBattleEntity[BattleConfig.TEAM_HERO_SIZE];
                this.atkTeams.add(atkTeam);
                for (int i = startIndex; i < startIndex + BattleConfig.TEAM_HERO_SIZE; i++) {
                    int teamPos = i - startIndex;
                    if (atkTeams[i] != null) {
                        atkTeam[teamPos] = atkTeams[i].toHeroBattle(1, teamPos);
                        if (!atkTeam[teamPos].point.isAlive()) atkTeam[teamPos] = null;
                        else {
                            atkTeam[teamPos].point.add(Point.ANGER, 50);
                        }
                    }
                }
                if (atkPet != null) this.atkPets[index] = atkPet.toHeroBattle(1);
            }
            {
                HeroBattleEntity[] defTeam = new HeroBattleEntity[BattleConfig.TEAM_HERO_SIZE];
                this.defTeams.add(defTeam);
                for (int i = startIndex; i < startIndex + BattleConfig.TEAM_HERO_SIZE; i++) {
                    int teamPos = i - startIndex;
                    if (defTeams[i] != null) {
                        defTeam[teamPos] = defTeams[i].toHeroBattle(2, teamPos);
                        if (!defTeam[teamPos].point.isAlive()) defTeam[teamPos] = null;
                        else {
                            defTeam[teamPos].point.add(Point.ANGER, 50);
                        }
                    }
                }
                if (defPet != null) this.defPets[index] = defPet.toHeroBattle(2);
            }
        }

        battleResult.battleInput = getBattleInput();
    }

    public BattleResultEntity battle() {
        List<List<Integer>> aRand = new ArrayList<>();

        for (int index = 0; index < this.atkTeams.size(); index++) {
            builder = protocol.Pbmethod.PbBattleResult.newBuilder();
            HeroBattleEntity[] atkTeam = this.atkTeams.get(index), defTeam = this.defTeams.get(index);
            HeroBattleEntity atkPet = this.atkPets[index], defPet = this.defPets[index];

            mode = new PVPMode(battleType);

            relicController.process(mode, atkTeam, defTeam);

            aRand.add(mode.aRand);
            { // atkTeam
                if (atkPet != null) mode.setAtkPet(atkPet);
                builder.addBuffTeam(mode.setTeam(true, atkTeam));
                mode.standardizedHero(mode.getAtkTeam());
                Stream.of(atkTeam).filter(hero -> hero != null && hero.isHero()).forEach(hero -> builder.addTeam1(hero.toProto()));
            }
            { // defTeam
                if (defPet != null) mode.setDefPet(defPet);
                builder.addBuffTeam(mode.setTeam(false, defTeam));
                mode.standardizedHero(mode.getDefTeam());
                Stream.of(defTeam).filter(hero -> hero != null && hero.isHero()).forEach(hero -> builder.addTeam2(hero.toProto()));
            }
            List<HeroTurnEntity> aTurn = mode.simulate();
            mode.setEndBattleInfo(builder);
            aTurn.forEach(turn -> builder.addATurn(turn.toProto()));
            battleResult.addBattle(mode, builder, null);

            if (index == 1 && !battleResult.isDraw()) break;
        }

        battleResult.battleInput.setRandNumber(new Gson().toJson(aRand));
        battleResult.battleInput.setRelics(relicController.getStringData());

        return battleResult;
    }

    public BattleResultEntity replay(List<List<Integer>> aRand) {
        for (int index = 0; index < this.atkTeams.size(); index++) {
            builder = protocol.Pbmethod.PbBattleResult.newBuilder();
            HeroBattleEntity[] atkTeam = this.atkTeams.get(index), defTeam = this.defTeams.get(index);
            HeroBattleEntity atkPet = this.atkPets[index], defPet = this.defPets[index];
            mode = new PVPMode(battleType);

            relicController.process(mode, atkTeam, defTeam);

            mode.aRand = aRand.get(index);
            { // atkTeam
                if (atkPet != null) mode.setAtkPet(atkPet);
                builder.addBuffTeam(mode.setTeam(true, atkTeam));
                mode.standardizedHero(mode.getAtkTeam());
                Stream.of(atkTeam).filter(hero -> hero != null && hero.isHero()).forEach(hero -> builder.addTeam1(hero.toProto()));
            }
            { // defTeam
                if (defPet != null) mode.setDefPet(defPet);
                builder.addBuffTeam(mode.setTeam(false, defTeam));
                mode.standardizedHero(mode.getDefTeam());
                Stream.of(defTeam).filter(hero -> hero != null && hero.isHero()).forEach(hero -> builder.addTeam2(hero.toProto()));
            }
            List<HeroTurnEntity> aTurn = mode.simulate();
            mode.setEndBattleInfo(builder);
            aTurn.forEach(turn -> builder.addATurn(turn.toProto()));
            battleResult.addBattle(mode, builder, null);

            if (index == 1 && !battleResult.isDraw()) break;
        }

        battleResult.battleInput.setRandNumber(new Gson().toJson(aRand));
        battleResult.battleInput.setRelics(relicController.getStringData());

        return battleResult;
    }

    private BattleInput getBattleInput() {
        Gson gson = new Gson();

        BattleInput input = new BattleInput();
        input.setAtkHero(gson.toJson(this.atkTeams));
        input.setDefHero(gson.toJson(this.defTeams));
        input.setAtkPet(gson.toJson(this.atkPets));
        input.setDefPet(gson.toJson(this.defPets));

        return input;
    }

}
