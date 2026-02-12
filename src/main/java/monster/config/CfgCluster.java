package monster.config;

import com.google.gson.Gson;
import grep.database.DBJPA;
import grep.helper.GUtil;
import grep.log.Logs;
import grep.net.http.HttpRequestHandler;
import monster.config.penum.FunctionType;
import monster.controller.GameHandler;
import monster.controller.game.ArenaCrystalHandler;
import monster.controller.game.ArenaTrialHandler;
import monster.dao.mapping.main.ResBossServerPowerEntity;
import net.sf.json.JSONObject;

import javax.persistence.EntityManager;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class CfgCluster {
    public static DataConfig config;

    /**
     * turn on when user of this server joining game
     *
     * @param serverId
     */
    public static Set<Integer> mInitServer = new HashSet<>();

    public static void turnOnServerId(int serverId) {
        if (!mInitServer.contains(serverId)) {
            synchronized (mInitServer) {
                GameHandler gameHandler = new GameHandler();

                new ArenaCrystalHandler(GameHandler.mGameHandler, serverId);
                new ArenaTrialHandler(GameHandler.mGameHandler, serverId);

                GameHandler.mGameHandler.forEach((key, value) -> {
                    if (key.contains(":"))
                        HttpRequestHandler.mHandler.put(new Integer(key.substring(key.indexOf(":") + 1)), gameHandler);
                    else HttpRequestHandler.mHandler.put(new Integer(key), gameHandler);
                });

                mInitServer.add(serverId);

                //Power boss server
                if (FunctionType.BOSS_SERVER.isEnable() && !CfgBossServer.mPower.containsKey(serverId)) {
                    EntityManager session = null;
                    try {
                        session = DBJPA.getEntityManager();
                        ResBossServerPowerEntity resPower = new ResBossServerPowerEntity(serverId);
                        session.getTransaction().begin();
                        session.persist(resPower);
                        session.getTransaction().commit();
                        CfgBossServer.mPower.put(serverId, resPower.getScale());
                    } catch (Exception ex) {
                        Logs.error(GUtil.exToString(ex));
                    } finally {
                        DBJPA.closeSession(session);
                    }
                }
            }
        }
    }

//    public static boolean isRealServer() {
//        return CfgServer.runningPort == config.port;
//    }

    public static int getServer(String username) {
        if (username.contains("_")) return new Integer(username.substring(0, username.indexOf("_")));
        return 1;
    }

    public static String getRealUsername(String username) {
        if (username.contains("_")) return username.substring(username.indexOf("_") + 1);
        return username;
    }

    public static int getShowServer(int serverId) {
        return serverId >= 4 ? serverId - 3 : serverId;
    }

    public static String getKey(Object serverId, Object key) {
        return String.format("%s:%s", serverId, key);
    }

    public static String getKey(int serverId, String key) {
        if (!CfgServer.isRealServer()) return String.format("%s:%s", serverId + 100, key);
        return String.format("%s:%s", serverId, key);
    }

    public static void loadConfig(String strJson) {
        config = new Gson().fromJson(strJson, DataConfig.class);
        config.init();
    }

    public class DataConfig {
        public List<Integer> serverIds;
        public String strServerIds;
        public int port, totalServer;

        public void init() {
            strServerIds = "";
            serverIds.forEach(serverId -> strServerIds += "," + serverId);
            strServerIds = String.format("(%s)", strServerIds.substring(1));
            serverIds.clear();
            for (int i = 1; i <= totalServer; i++) {
                serverIds.add(i);
            }
        }
    }
}