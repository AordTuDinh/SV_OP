package monster.service.battle.dependence;

import com.google.gson.Gson;
import grep.helper.GUtil;
import grep.log.Logs;
import monster.config.CfgServer;
import monster.config.penum.BattleType;
import monster.dao.mapping.BattleLogEntity;
import monster.dao.mapping.BattleTestEntity;
import monster.dao.mapping.UserHeroEntity;
import monster.dao.mapping.UserPetEntity;
import monster.object.BattleTeam;
import monster.protocol.CommonProto;
import monster.protocol.pbentity.PbJBattleResult;
import monster.server.IAction;
import monster.service.battle.common.PVPMode;
import monster.service.battle.common.entity.HeroBattleEntity;
import monster.service.battle.common.entity.HeroBattleInterface;
import monster.service.battle.common.entity.HeroInfoEntity;
import monster.service.battle.common.entity.proto.HeroTurnEntity;
import monster.service.battle.dependence.entity.SimulateResult;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.ByteArrayEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;
import protocol.Pbmethod;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Stream;

public class BattleUtil {
    public static BattleResultEntity battle(BattleTeam myTeam, HeroBattleInterface[] oppHero) {
        return battle(myTeam.getAHero(), myTeam.getAPet(), oppHero, null);
    }

    public static BattleResultEntity battle(BattleTeam myTeam, BattleTeam defTeam) {
        return battle(myTeam.getAHero(), myTeam.getAPet(), defTeam.getAHero(), defTeam.getAPet());
    }

    public static BattleResultEntity battle(HeroBattleInterface[] myHero, HeroBattleInterface[] oppHero) {
        return battle(myHero, null, oppHero, null);
    }

    public static BattleResultEntity battleReplay(List<HeroBattleEntity[]> atkHeroes, UserPetEntity[] atkPets,
                                                  List<HeroBattleEntity[]> defHeroes, UserPetEntity[] defPets, List<List<Integer>> aRand) {
        BattleResultEntity battleResult = new BattleResultEntity();
        battleResult.battleId = System.currentTimeMillis();
        for (int index = 0; index < atkHeroes.size(); index++) {
            UserPetEntity atkPet = atkPets != null && atkPets.length > index ? atkPets[index] : null;
            UserPetEntity defPet = defPets != null && defPets.length > index ? defPets[index] : null;
            Pbmethod.PbBattleResult.Builder builder = Pbmethod.PbBattleResult.newBuilder();
            PbJBattleResult aJBattleResult = new PbJBattleResult();
            PVPMode mode = new PVPMode();
            if (aRand.size() <= index) continue;
            mode.aRand = aRand.get(index);
            {
                HeroBattleEntity[] team = atkHeroes.get(index);
                if (atkPet != null) mode.setAtkPet(atkPet.toHeroBattle(1));
                builder.addBuffTeam(mode.setTeam(true, team));
                aJBattleResult.addBuffTeam(mode.getTeam(true, team));
                mode.standardizedHero(mode.getAtkTeam());
                Stream.of(team).filter(hero -> hero != null && hero.isHero()).forEach(hero -> {
                    builder.addTeam1(hero.toProto());
                    aJBattleResult.addTeam1(hero.toPbJ());
                });
            }
            {
                HeroBattleEntity[] team = defHeroes.get(index);
                if (defPet != null) mode.setAtkPet(defPet.toHeroBattle(1));
                builder.addBuffTeam(mode.setTeam(false, team));
                aJBattleResult.addBuffTeam(mode.getTeam(false, team));
                mode.standardizedHero(mode.getDefTeam());
                Stream.of(team).filter(hero -> hero != null && hero.isHero()).forEach(hero -> {
                    builder.addTeam2(hero.toProto());
                    aJBattleResult.addTeam2(hero.toPbJ());
                });
            }
            List<HeroTurnEntity> aTurn = mode.simulate();
            mode.setEndBattleInfo(builder);
            mode.setEndBattleInfo(aJBattleResult);
            aTurn.forEach(turn -> {
                builder.addATurn(turn.toProto());
                aJBattleResult.addATurn(turn.toPbj());
            });
            battleResult.addBattle(mode, builder, aJBattleResult);

            if (index == 1 && !battleResult.isDraw()) break;
        }

        return battleResult;
    }

    public static BattleResultEntityNew battleReplayNew(List<HeroBattleEntity[]> atkHeroes, UserPetEntity[] atkPets,
                                                        List<HeroBattleEntity[]> defHeroes, UserPetEntity[] defPets, List<List<Integer>> aRand) {
        return battleReplayNew(BattleType.NONE, atkHeroes, atkPets, defHeroes, defPets, aRand);
    }

    public static BattleResultEntityNew battleReplayNew(BattleType battleType, List<HeroBattleEntity[]> atkHeroes, UserPetEntity[] atkPets,
                                                        List<HeroBattleEntity[]> defHeroes, UserPetEntity[] defPets, List<List<Integer>> aRand) {
        BattleResultEntityNew battleResult = new BattleResultEntityNew();
        battleResult.battleId = System.currentTimeMillis();
        for (int index = 0; index < atkHeroes.size(); index++) {
            UserPetEntity atkPet = atkPets != null && atkPets.length > index ? atkPets[index] : null;
            UserPetEntity defPet = defPets != null && defPets.length > index ? defPets[index] : null;

            SimulateResult simulateResult = new SimulateResult();
            PVPMode mode = new PVPMode(battleType);
            if (aRand.size() <= index) continue;
            mode.aRand = aRand.get(index);
            {
                HeroBattleEntity[] team = atkHeroes.get(index);
                if (atkPet != null) mode.setAtkPet(atkPet.toHeroBattle(1));
                simulateResult.buffTeam.add(mode.setTeam(true, team));
                mode.standardizedHero(mode.getAtkTeam());
                Stream.of(team).filter(hero -> hero != null && hero.isHero()).forEach(hero -> simulateResult.addTeam(hero));
                simulateResult.atkPower = mode.atkPower;
            }
            {
                HeroBattleEntity[] team = defHeroes.get(index);
                if (defPet != null) mode.setDefPet(defPet.toHeroBattle(2));
                simulateResult.buffTeam.add(mode.setTeam(false, team));
                mode.standardizedHero(mode.getDefTeam());
                Stream.of(team).filter(hero -> hero != null && hero.isHero()).forEach(hero -> simulateResult.addTeam(hero));
            }
            simulateResult.aTurn.addAll(mode.simulate());
            mode.setEndBattleInfo(simulateResult);
            battleResult.addBattle(simulateResult);

            if (index == 1 && !battleResult.isDraw()) break;
        }

        return battleResult;
    }

    public static BattleResultEntityNew reallyReplay(BattleTestEntity input) {
        return replay1(input);
    }

    private static BattleResultEntityNew replay1(BattleTestEntity input) {
        CompletableFuture<byte[]> battleFuture = CompletableFuture.supplyAsync(() -> {
            try {
                long time = System.currentTimeMillis();
                String url = "http://localhost:7300/" + time;
                if (!CfgServer.isRealServer()) {
                    url = "http://localhost:" + CfgServer.runningPort + "/" + time;
                }
                Pbmethod.RequestData.Builder builder = Pbmethod.RequestData.newBuilder();
                builder.setSession(String.valueOf((time % 1000) * 1000 + new Random().nextInt(1000)));
                Pbmethod.PbAction.Builder action = Pbmethod.PbAction.newBuilder();
                action.setActionId(IAction.SIMULATE_BATTLE);
                action.setData(CommonProto.getCommonVectorProto(Arrays.asList(time), Arrays.asList(new Gson().toJson(input))).toByteString());
                builder.addActions(action);
//                byte[] responseData = Filer.sendByteOverHttp(url, builder.build().toByteArray());
//                if (responseData == null || responseData.length == 0) {
//                    Logs.error("responseData null = " + (responseData == null) + " -> " + (System.currentTimeMillis() - time));
//                }
//                return responseData;

                CloseableHttpClient client = HttpClients.createDefault();
                HttpPost httpPost = new HttpPost(url);
                httpPost.setEntity(new ByteArrayEntity(builder.build().toByteArray()));

                CloseableHttpResponse response = client.execute(httpPost);
                byte[] responseData = EntityUtils.toByteArray(response.getEntity());
                client.close();
                if (responseData == null || responseData.length == 0) {
                    Logs.error("responseData null " + time + " = " + (responseData == null) + " -> " + response.getStatusLine().getStatusCode() + " -> " + (System.currentTimeMillis() - time));
                }
                return responseData;
            } catch (Exception ex) {
                Logs.error("simulate -> " + GUtil.exToString(ex));
            }
            return null;
        });

        try {
            byte[] responseData = battleFuture.get();
            if (responseData != null) {
                try {
                    Pbmethod.ResponseData response = Pbmethod.ResponseData.parseFrom(responseData);
                    String content = CommonProto.parseCommonVector(response.getAAction(0).getData().toByteArray()).getAString(0);
                    BattleResultEntityNew battleResult = new Gson().fromJson(content, BattleResultEntityNew.class);
                    battleResult.input = input;
                    return battleResult;
                } catch (Exception ex) {
                    Logs.error(String.format("data=%s, length=%s, mashi -> " + ex, new String(responseData, "UTF-8"), responseData.length));
                }
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
        return null;
    }

    private static AtomicLong idCounter = new AtomicLong();

    public static String createID() {
        return String.valueOf(idCounter.getAndIncrement());
    }

    public static BattleResultEntityNew battleNew(HeroBattleInterface[] atkHeroes, UserPetEntity[] atkPets, HeroBattleInterface[] defHeroes, UserPetEntity[] defPets) {
        return battleNew(BattleType.NONE, atkHeroes, atkPets, defHeroes, defPets);
    }

    public static BattleResultEntityNew battleNew(BattleType battleType, HeroBattleInterface[] atkHeroes, UserPetEntity[] atkPets, HeroBattleInterface[] defHeroes, UserPetEntity[] defPets) {
        List<List<Integer>> aRand = new ArrayList<>();
        int number = atkHeroes.length / BattleConfig.TEAM_HERO_SIZE;
        for (int index = 0; index < number; index++) {
            List<Integer> aInt = new ArrayList<>();
            for (int i = 0; i < 100; i++) aInt.add(new Random().nextInt(1000));
            aRand.add(aInt);
        }

        BattleTestEntity input = getBattleInput(atkHeroes, atkPets, defHeroes, defPets, aRand);
        input.setBattleType(battleType);
        return replay1(input);
    }

    private static BattleTestEntity getBattleInput(HeroBattleInterface[] atkHeroes, UserPetEntity[] atkPets, HeroBattleInterface[] defHeroes, UserPetEntity[] defPets, List<List<Integer>> aRand) {
        try {
            int number = atkHeroes.length / BattleConfig.TEAM_HERO_SIZE;
            List<HeroBattleEntity[]> saveAtkHeroes = new ArrayList<>();
            List<HeroBattleEntity[]> saveDefHeroes = new ArrayList<>();

            for (int index = 0; index < number; index++) {
                int startIndex = index * BattleConfig.TEAM_HERO_SIZE;
                {
                    HeroBattleEntity[] team = new HeroBattleEntity[BattleConfig.TEAM_HERO_SIZE];
                    saveAtkHeroes.add(team);
                    for (int i = startIndex; i < startIndex + BattleConfig.TEAM_HERO_SIZE; i++) {
                        int teamPos = i - startIndex;
                        if (atkHeroes[i] != null) {
                            team[teamPos] = atkHeroes[i].toHeroBattle(1, teamPos);
                            if (!team[teamPos].point.isAlive()) team[teamPos] = null;
                            else {
                                team[teamPos].point.add(Point.ANGER, 50);
                            }
                        }
                    }
                }
                {
                    HeroBattleEntity[] team = new HeroBattleEntity[BattleConfig.TEAM_HERO_SIZE];
                    saveDefHeroes.add(team);
                    for (int i = startIndex; i < startIndex + BattleConfig.TEAM_HERO_SIZE; i++) {
                        int teamPos = i - startIndex;
                        if (defHeroes[i] != null) {
                            team[teamPos] = defHeroes[i].toHeroBattle(2, teamPos);
                            if (!team[teamPos].point.isAlive()) team[teamPos] = null;
                            else {
                                team[teamPos].point.add(Point.ANGER, 50);
                            }
                        }
                    }
                }
            }

            return BattleTestEntity.builder()
                    .atkHero(new Gson().toJson(saveAtkHeroes)).atkPet(new Gson().toJson(atkPets))
                    .defHero(new Gson().toJson(saveDefHeroes)).defPet(new Gson().toJson(defPets))
                    .randNumber(new Gson().toJson(aRand)).build();
        } catch (Exception ex) {
            Logs.error(ex);
        }
        return null;
    }

    public static BattleResultEntity battle(HeroBattleInterface[] atkHeroes, UserPetEntity[] atkPets, HeroBattleInterface[] defHeroes, UserPetEntity[] defPets) {
        return battle(BattleType.NONE, atkHeroes, atkPets, defHeroes, defPets);
    }

    /**
     * Battle chạy trực tiếp luôn trong game
     * (phân biệt với battle chạy ở simulate)
     *
     * @param atkHeroes
     * @param atkPets
     * @param defHeroes
     * @param defPets
     * @return
     */
    public static BattleResultEntity battle(BattleType battleType, HeroBattleInterface[] atkHeroes, UserPetEntity[] atkPets, HeroBattleInterface[] defHeroes, UserPetEntity[] defPets) {
        List<List<Integer>> aRand = new ArrayList<>();
        int number = atkHeroes.length / BattleConfig.TEAM_HERO_SIZE;
        BattleResultEntity battleResult = new BattleResultEntity();
        battleResult.setBattleId(new Long(String.valueOf(System.currentTimeMillis()).substring(4)));
        for (int index = 0; index < number; index++) {
            if (index == 2 && !battleResult.isDraw()) break; // Kiểm tra có đánh trận liên đấu thứ 3 không

            int startIndex = index * BattleConfig.TEAM_HERO_SIZE;
            UserPetEntity atkPet = atkPets != null && atkPets.length > index ? atkPets[index] : null;
            UserPetEntity defPet = defPets != null && defPets.length > index ? defPets[index] : null;
            Pbmethod.PbBattleResult.Builder builder = Pbmethod.PbBattleResult.newBuilder();
            PbJBattleResult aJBattleResult = new PbJBattleResult();
            PVPMode mode = new PVPMode(battleType);
            aRand.add(mode.aRand);
            {
                HeroBattleEntity[] team = new HeroBattleEntity[BattleConfig.TEAM_HERO_SIZE];
                for (int i = startIndex; i < startIndex + BattleConfig.TEAM_HERO_SIZE; i++) {
                    int teamPos = i - startIndex;
                    if (atkHeroes[i] != null) {
                        team[teamPos] = atkHeroes[i].toHeroBattle(1, teamPos);
                        if (!team[teamPos].point.isAlive()) team[teamPos] = null;
                        else {
                            team[teamPos].point.add(Point.ANGER, 50);
                        }
                    }
                }
                if (atkPet != null) mode.setAtkPet(atkPet.toHeroBattle(1));
                builder.addBuffTeam(mode.setTeam(true, team));
//                aJBattleResult.addBuffTeam(mode.getTeam(true, team));
                mode.standardizedHero(mode.getAtkTeam());
                Stream.of(team).filter(hero -> hero != null && hero.isHero()).forEach(hero -> {
                    builder.addTeam1(hero.toProto());
                    aJBattleResult.addTeam1(hero.toPbJ());
                });
            }
            {
                HeroBattleEntity[] team = new HeroBattleEntity[BattleConfig.TEAM_HERO_SIZE];
                for (int i = startIndex; i < startIndex + BattleConfig.TEAM_HERO_SIZE; i++) {
                    int teamPos = i - startIndex;
                    if (defHeroes[i] != null) {
                        team[teamPos] = defHeroes[i].toHeroBattle(2, teamPos);
                        if (!team[teamPos].point.isAlive()) team[teamPos] = null;
                        else {
                            team[teamPos].point.add(Point.ANGER, 50);
                        }
                    }
                }
                if (defPet != null) mode.setDefPet(defPet.toHeroBattle(2));
                builder.addBuffTeam(mode.setTeam(false, team));
                aJBattleResult.addBuffTeam(mode.getTeam(false, team));
                mode.standardizedHero(mode.getDefTeam());
                Stream.of(team).filter(hero -> hero != null && hero.isHero()).forEach(hero -> {
                    builder.addTeam2(hero.toProto());
                    aJBattleResult.addTeam2(hero.toPbJ());
                });
            }

            List<HeroTurnEntity> aTurn = mode.simulate();
            mode.setEndBattleInfo(builder);
            mode.setEndBattleInfo(aJBattleResult);
            aTurn.forEach(turn -> {
                builder.addATurn(turn.toProto());
                aJBattleResult.addATurn(turn.toPbj());
            });
            battleResult.addBattle(mode, builder, aJBattleResult);
        }

        logBattleInput(battleResult, atkHeroes, atkPets, defHeroes, defPets, aRand);

        return battleResult;
    }

    private static void logBattleInput(BattleResultEntity battleResult, HeroBattleInterface[] atkHeroes, UserPetEntity[] atkPets, HeroBattleInterface[] defHeroes, UserPetEntity[] defPets, List<List<Integer>> aRand) {
        try {
            int number = atkHeroes.length / BattleConfig.TEAM_HERO_SIZE;
            List<HeroBattleEntity[]> saveAtkHeroes = new ArrayList<>();
            List<HeroBattleEntity[]> saveDefHeroes = new ArrayList<>();

            for (int index = 0; index < number; index++) {
                int startIndex = index * BattleConfig.TEAM_HERO_SIZE;
                {
                    HeroBattleEntity[] team = new HeroBattleEntity[BattleConfig.TEAM_HERO_SIZE];
                    saveAtkHeroes.add(team);
                    for (int i = startIndex; i < startIndex + BattleConfig.TEAM_HERO_SIZE; i++) {
                        int teamPos = i - startIndex;
                        if (atkHeroes[i] != null) {
                            team[teamPos] = atkHeroes[i].toHeroBattle(1, teamPos);
                            if (team[teamPos].point.getStartHp() == 0) team[teamPos] = null;
                            else {
                                team[teamPos].point.add(Point.ANGER, 50);
                            }
                        }
                    }
                }
                {
                    HeroBattleEntity[] team = new HeroBattleEntity[BattleConfig.TEAM_HERO_SIZE];
                    saveDefHeroes.add(team);
                    for (int i = startIndex; i < startIndex + BattleConfig.TEAM_HERO_SIZE; i++) {
                        int teamPos = i - startIndex;
                        if (defHeroes[i] != null) {
                            team[teamPos] = defHeroes[i].toHeroBattle(2, teamPos);
                            if (!team[teamPos].point.isAlive()) team[teamPos] = null;
                            else {
                                team[teamPos].point.add(Point.ANGER, 50);
                            }
                        }
                    }
                }
            }

            battleResult.battleInput = BattleTestEntity.builder()
                    .atkHero(new Gson().toJson(saveAtkHeroes)).atkPet(new Gson().toJson(atkPets))
                    .defHero(new Gson().toJson(saveDefHeroes)).defPet(new Gson().toJson(defPets))
                    .randNumber(new Gson().toJson(aRand)).build();
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    public static BattleResultEntity test(HeroBattleEntity[] team1, HeroBattleEntity[] team2) {
        Pbmethod.PbBattleResult.Builder builder = Pbmethod.PbBattleResult.newBuilder();
        PVPMode mode = new PVPMode();
        for (HeroBattleEntity hero : team1) if (hero != null) builder.addTeam1(hero.toProto());
        for (HeroBattleEntity hero : team2) if (hero != null) builder.addTeam2(hero.toProto());
        mode.setTeam(true, team1);
        mode.setTeam(false, team2);

        List<HeroTurnEntity> aTurn = mode.simulate();
        builder.setTeamWin(mode.getTeamWin());
        aTurn.forEach(turn -> builder.addATurn(turn.toProto()));

        return new BattleResultEntity().addBattle(mode, builder, null);
    }

    public static HeroInfoEntity[] fromUserHero(UserHeroEntity[] aUserHero) {
        HeroInfoEntity[] aHeroInfo = new HeroInfoEntity[aUserHero.length];
        for (int i = 0; i < aUserHero.length; i++) {
            if (aUserHero[i] != null) aHeroInfo[i] = aUserHero[i].toHeroInfo();
        }
        return aHeroInfo;
    }

    public static BattleLogEntity saveBattleLog(byte[] data) {
        try {
//            BattleLogEntity log = new BattleLogEntity(data);
//            if (DBJPA.save(log)) return log;
        } catch (Exception ex) {
            Logs.error(ex);
        }
        return null;
    }
}
