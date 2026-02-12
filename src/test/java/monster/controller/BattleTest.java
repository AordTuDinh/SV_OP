package monster.controller;

import com.google.gson.Gson;
import grep.helper.Filer;
import monster.dao.mapping.BattleTestEntity;
import monster.service.battle.common.AMode;
import monster.service.battle.dependence.BattleInput;
import monster.service.battle.dependence.BattleResultEntity;
import org.junit.jupiter.api.Test;

import java.util.List;

class BattleTest extends AbstractTest {

//    public String gameUrl = "http://103.9.206.145:6667/admin/cfg/battle/";
//    public String gameUrl = "http://103.9.206.183:6661/admin/cfg/battle/";
    public String gameUrl = "http://103.9.206.183:7001/admin/cfg/battle/";

    @Test
    void inputFile() throws Exception {
        boolean binFile = false;
        String battleId = "1531874560"; // 812148229
        if (binFile) {
            replay("b" + battleId);
        } else {
            simulateRelic(battleId);
        }
    }

    void simulateRelic(String battleId) throws Exception {
        String data = Filer.getHttpContent(gameUrl + battleId);
        BattleInput battleInput = new Gson().fromJson(data, BattleInput.class);

        BattleResultEntity result = battleInput.replayWithRelic();
        for (AMode aMode : result.aMode) {
            System.out.println(aMode.getTeamWin());
        }
        System.out.println(result.builder.build().toString());
    }

    void simulate(String battleId) throws Exception {
        String data = Filer.getHttpContent(gameUrl + battleId);
        System.out.println("data = " + data);
        BattleTestEntity testEntity = new Gson().fromJson(data, BattleTestEntity.class);
        BattleResultEntity result = testEntity.replay();
        for (AMode aMode : result.aMode) {
            System.out.println(aMode.getTeamWin());
        }
        System.out.println(result.builder.build().toString());
    }

    void replay(String battleId) throws Exception {
        String tmp = Filer.getHttpContent(gameUrl + battleId);
        String[] explode = tmp.split(",");
        byte[] data = new byte[explode.length];
        for (int i = 0; i < explode.length; i++) {
            data[i] = new Byte(explode[i]);
        }
        System.out.println(data.length);
        protocol.Pbmethod.PbListBattleResult builder = protocol.Pbmethod.PbListBattleResult.parseFrom(data);
        System.out.println(builder.getABattleList().size());
        protocol.Pbmethod.PbBattleResult result = builder.getABattleList().get(0);
        System.out.println("--------team1");
        for (protocol.Pbmethod.PbBattleHero hero : result.getTeam1List()) {
            System.out.println(String.format("heroId=%s, pos=%s", hero.getHeroId(), hero.getPos()));
        }
        System.out.println("--------team2");
        for (protocol.Pbmethod.PbBattleHero hero : result.getTeam2List()) {
            System.out.println(String.format("heroId=%s, pos=%s", hero.getHeroId(), hero.getPos()));
        }
        List<protocol.Pbmethod.PbHeroTurn> aTurn = result.getATurnList();
        for (protocol.Pbmethod.PbHeroTurn turn : aTurn) {
            System.out.println(String.format("----round=%s, team=%s, pos=%s", turn.getRound(), turn.getTeam(), turn.getPosition()));
            for (protocol.Pbmethod.PbHeroAttack attack : turn.getAAttackList()) {
                System.out.println(String.format("team=%s, pos=%s", attack.getRound(), attack.getTeam(), attack.getPosition()));
                for (protocol.Pbmethod.ListPbEffect effects : attack.getAListEffectList()) {
                    for (protocol.Pbmethod.PbEffect effect : effects.getAEffectList()) {
                        System.out.println(effect.toString().replaceAll("\n", " "));
                    }
                }
            }
        }

//        System.out.println(builder.toString());
    }
}