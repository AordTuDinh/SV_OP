package monster.controller;

import grep.log.Logs;
import monster.config.penum.BattleType;
import monster.dao.mapping.UserHeroEntity;
import monster.dao.mapping.UserPetEntity;
import monster.protocol.CommonProto;
import monster.service.battle.dependence.*;
import monster.service.resource.ResHero;
import protocol.Pbmethod;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

/**
 * Battle Test or replay ???
 */
public class BattleTestHandler extends AHandler {

    @Override
    public AHandler newInstance() {
        return new BattleTestHandler();
    }

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(TEST_BATTLE, TEST_BATTLE_WITH_RELIC);
        actions.forEach(action -> mHandler.put(action, this));
    }

    //
    @Override
    public void handle(Pbmethod.ResponseData.Builder response, String session, int actionId, byte[] requestData) {
        super.handle(response, session, actionId, requestData);
        try {
            switch (actionId) {
                case TEST_BATTLE:
                    testBattle(true, requestData);
                    break;
                case TEST_BATTLE_WITH_RELIC:
                    testBattleWithRelic(true, requestData);
                    break;
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    //<editor-fold desc="Handle service">
    /**
     * 91 --> 247
     * [3, 1, 1, 1000, 50, 3000, 100, 50, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1000, 50, 3001, -1, -1, -1, -1, 0]
     * [10, 0, 1, 1000, 50, 3000, 100, 50, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1000, 50, 3000, -1, -1, -1, -1, -1]
     * level: 0
     */
    void testBattleWithRelic(boolean saveBattle, byte[] inputData) {
        Pbmethod.ListCommonVector aVector = CommonProto.parseListCommonVector(inputData);
        UserHeroEntity[] atkTeams = new UserHeroEntity[6];
        UserHeroEntity[] defTeams = new UserHeroEntity[6];
        UserPetEntity[] atkPets = new UserPetEntity[1];
        UserPetEntity[] defPets = new UserPetEntity[1];

        IntStream.of(1, 3).forEach(index -> {
            Pbmethod.CommonVector vector = aVector.getAVector(index);
            List<Long> aLong = vector.getALongList();
            int numberPoint = 106;
            for (int i = 0; i < aLong.size(); i += numberPoint) {
                int heroId = aLong.get(i).intValue();
                int pos = aLong.get(i + 1).intValue();
                int star = aLong.get(i + 2).intValue();
                UserHeroEntity hero = new UserHeroEntity();
                hero.setStar(15);
                hero.setTier(6);
                hero.setHeroId(heroId);
                hero.getHeroPoint().clear();

                for (int j = 3; j < numberPoint - 5; j++) {
                    hero.getHeroPoint().set(j - 3, aLong.get(i + j).intValue());
                }
//                long maxAtk = aLong.get(14 + i + 3);
//                long maxArmor = aLong.get(14 + i + 3);
//                long maxHp = aLong.get(14 + i + 3);
//                long lucthuc = aLong.get(numberPoint - 6);
                List<Integer> skillIndex = new ArrayList<>();
                for (int j = i + numberPoint - 5; j < i + numberPoint; j++) {
                    skillIndex.add(aLong.get(j).intValue());
                }
                hero.setSkills(skillIndex.toString());
                List<Integer> skillIds = hero.getListSkillIds();
                Point addPoint = new Point();
                float[] addPercent = new float[]{1f, 1f, 1f, 1f};
                ResHero.getHero(heroId).getBuffPoints().forEach(buffSkill -> IMath.buffPointSkill(hero.getPoint(), buffSkill, addPercent)); //hero.buffPointSkill(buffSkill)
                skillIds.forEach(id -> IMath.buffPointSkill(hero.getPoint(), ResHero.getSkill(id), addPercent));
                hero.getHeroPoint().setBase();
                addPoint.setBase();
                for (int k = 0; k < 50; k++) {
                    hero.getPoint().add(k, addPoint.get(k));
                }
                hero.getPoint().setBase();
                hero.getPoint().set(Point.BASE_ANGER, 100);

                if (index == 1) atkTeams[pos] = hero;
                else defTeams[pos] = hero;
            }
        });
        IntStream.of(4, 5).forEach(index -> {
            if (aVector.getAVectorList().size() > index) {
                List<Long> aLong = aVector.getAVector(index).getALongList();
                if (aLong.get(0) > 0) {
                    int pet_id = aLong.get(0).intValue();
                    int level_pet = aLong.get(1).intValue();
                    int level_passive1 = aLong.get(2).intValue();
                    int level_passive2 = aLong.get(3).intValue();
                    int level_passive3 = aLong.get(4).intValue();
                    int level_passive4 = aLong.get(5).intValue();
                    UserPetEntity uPet = new UserPetEntity(0, pet_id);
                    uPet.setLevel(level_pet);
                    uPet.setPassive1(level_passive1);
                    uPet.setPassive2(level_passive2);
                    uPet.setPassive3(level_passive3);
                    uPet.setPassive4(level_passive4);
                    if (index == 4) atkPets[0] = uPet;
                    else defPets[0] = uPet;
                }
            }
        });

        BattleBuilder builder = new BattleBuilder(atkTeams, atkPets, defTeams, defPets);
        builder.setBattleType(BattleType.PVP);
        { // atk relics
            List<Long> relicData = aVector.getAVector(6).getALongList();
            for (int index = 0; index < relicData.size(); index += 2) {
                int relicId = relicData.get(index).intValue(), number = relicData.get(index + 1).intValue();
                for (int i = 0; i < number; i++) {
                    builder.getRelicController().addRelic(relicId);
                }
            }
        }
        BattleResultEntity result = builder.battle();
        Pbmethod.PbListBattleResult.Builder proto = result.toProto(null, "test");

        addResponse(TEST_BATTLE_WITH_RELIC, proto.build());
    }

    void testBattle(boolean saveBattle, byte[] inputData) {
        Pbmethod.ListCommonVector aVector = CommonProto.parseListCommonVector(inputData);
        UserHeroEntity[] heroTeam1 = new UserHeroEntity[6];
        UserHeroEntity[] heroTeam2 = new UserHeroEntity[6];
        UserPetEntity[] pet1 = new UserPetEntity[1];
        UserPetEntity[] pet2 = new UserPetEntity[1];

        IntStream.of(1, 3).forEach(index -> {
            Pbmethod.CommonVector vector = aVector.getAVector(index);
            List<Long> aLong = vector.getALongList();
            for (int i = 0; i < aLong.size(); i += 25) {
                int heroId = aLong.get(i).intValue();
                int pos = aLong.get(i + 1).intValue();
                int star = aLong.get(i + 2).intValue();
                UserHeroEntity hero = new UserHeroEntity();
                hero.setStar(15);
                hero.setTier(6);
                hero.setHeroId(heroId);
                hero.getHeroPoint().clear();

                for (int j = 0; j < 14; j++) {
                    hero.getHeroPoint().set(j, aLong.get(j + i + 3).intValue());
                }

                List<Integer> skillIndex = new ArrayList<>();
                for (int j = 17; j < 21; j++) {
                    skillIndex.add(aLong.get(j + i + 3).intValue());
                }
                hero.setSkills(skillIndex.toString());
                List<Integer> skillIds = hero.getListSkillIds();
                Point addPoint = new Point();
                float[] addPercent = new float[]{1f, 1f, 1f, 1f};
                ResHero.getHero(heroId).getBuffPoints().forEach(buffSkill -> IMath.buffPointSkill(hero.getPoint(), buffSkill, addPercent)); //hero.buffPointSkill(buffSkill)
                skillIds.forEach(id -> IMath.buffPointSkill(hero.getPoint(), ResHero.getSkill(id), addPercent));
                hero.getHeroPoint().setBase();
                addPoint.setBase();
                for (int k = 0; k < 50; k++) {
                    hero.getPoint().add(k, addPoint.get(k));
                }
                hero.getPoint().setBase();
                hero.getPoint().set(Point.BASE_ANGER, 100);

                if (index == 1) heroTeam1[pos] = hero;
                else heroTeam2[pos] = hero;
            }
        });
        IntStream.of(4, 5).forEach(index -> {
            if (aVector.getAVectorList().size() > index) {
                List<Long> aLong = aVector.getAVector(index).getALongList();
                if (aLong.get(0) > 0) {
                    int pet_id = aLong.get(0).intValue();
                    int level_pet = aLong.get(1).intValue();
                    int level_passive1 = aLong.get(2).intValue();
                    int level_passive2 = aLong.get(3).intValue();
                    int level_passive3 = aLong.get(4).intValue();
                    int level_passive4 = aLong.get(5).intValue();
                    UserPetEntity uPet = new UserPetEntity(0, pet_id);
                    uPet.setLevel(level_pet);
                    uPet.setPassive1(level_passive1);
                    uPet.setPassive2(level_passive2);
                    uPet.setPassive3(level_passive3);
                    uPet.setPassive4(level_passive4);
                    if (index == 4) pet1[0] = uPet;
                    else pet2[0] = uPet;
                }
            }
        });
        { // atk relics
            List<Long> relicIds = aVector.getAVector(6).getALongList();
            for (int i = 0; i < relicIds.size(); i += 2) {
                int relicId = relicIds.get(i).intValue(), number = relicIds.get(i + 1).intValue();
            }
        }

        BattleResultEntity result = BattleUtil.battle(heroTeam1, pet1, heroTeam2, pet2);
        Pbmethod.PbListBattleResult.Builder proto = result.toProto(null, "test");
        addResponse(TEST_BATTLE, proto.build());
    }
    //</editor-fold>

    //<editor-fold desc="Logic">
    //</editor-fold>

    //<editor-fold desc="Database">
    //</editor-fold>

}
