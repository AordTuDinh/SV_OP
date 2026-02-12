package tmp;

import com.google.gson.Gson;
import grep.database.DBJPA;
import grep.helper.Filer;
import grep.log.Config;
import monster.config.CfgServer;
import monster.config.penum.BattleType;
import monster.dao.mapping.BattleTestEntity;
import monster.server.AppInit;
import monster.server.Main;
import monster.service.battle.common.AMode;
import monster.service.battle.dependence.BattleInput;
import monster.service.battle.dependence.BattleResultEntity;
import monster.service.db.DBResource;

import java.util.List;

class BattleTest {

    public String gameUrl = "http://103.9.206.145:6667/admin/cfg/battle/";
//    public String gameUrl = "http://103.9.206.139:7001/admin/cfg/battle/";

    public static void main(String[] args) throws Exception {
        try {
//            DOMConfigurator.configure("log4j.xml");
            AppInit.initLogs();
            DBJPA.init("localtest");
            DBResource.getInstance().init("localresource");

            Config.load("config.xml");
            CfgServer.serverId = Config.getInt("config.server.id");
            CfgServer.runningPort = Config.getInt("config.server.port");
            CfgServer.serverType = Config.getString("config.server.type");

            Main.initConfig();
        } catch (Exception ex) {
            ex.printStackTrace();
        }

        new BattleTest().inputFile();
    }

    void inputFile() throws Exception {
        boolean binFile = false;
        String battleId = "1417634471"; // 812148229
        if (binFile) {
            replay("b" + battleId);
        } else {
            simulateRelic(battleId);
        }
    }

    void simulateRelic(String battleId) throws Exception {
        String data = Filer.getHttpContent(gameUrl + battleId);
        BattleInput battleInput = new Gson().fromJson(data, BattleInput.class);
        if (battleInput.getBattleType() == null) battleInput.setBattleType(BattleType.NONE);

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