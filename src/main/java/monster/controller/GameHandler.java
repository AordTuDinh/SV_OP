package monster.controller;

import monster.config.CfgCluster;
import monster.config.CfgServer;
import monster.controller.game.*;
import monster.server.AppConfig;
import protocol.Pbmethod;

import java.util.HashMap;
import java.util.Map;

public class GameHandler extends AHandler {

    public static Map<String, AGame> mGameHandler = new HashMap<>();

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        if (!CfgServer.isSimulateServer()) {
//            CfgCluster.config.serverIds.forEach(serverId -> {
//                new ArenaCrystalHandler(mGameHandler, serverId);
//                new ArenaTrialHandler(mGameHandler, serverId);
//            });

            new ArenaSwapHandler(mGameHandler, 0);

            new WarClanHandler(mGameHandler, 0);
            new DemoGame(mGameHandler, 0);
            //
            mGameHandler.forEach((key, value) -> {
                if (key.contains(":")) mHandler.put(new Integer(key.substring(key.indexOf(":") + 1)), this);
                else mHandler.put(new Integer(key), this);
            });
        }
    }

    @Override
    public void handle(Pbmethod.ResponseData.Builder response, String session, int actionId, byte[] requestData) {
        super.handle(response, session, actionId, requestData);

        if (!validateSession(session)) {
            addResponse(LOGIN_REQUIRE, null);
            return;
        }
        checkTimeMonitor("s");

        // find controller by action
        if (mGameHandler.containsKey(CfgCluster.getKey(0, actionId))) {
            mGameHandler.get(CfgCluster.getKey(0, actionId)).doAction(this);
        } else if (mGameHandler.containsKey(CfgCluster.getKey(user.getServer(), actionId))) {
            mGameHandler.get(CfgCluster.getKey(user.getServer(), actionId)).doAction(this);
        }

    }

    @Override
    public AHandler newInstance() {
        return new GameHandler();
    }
}
