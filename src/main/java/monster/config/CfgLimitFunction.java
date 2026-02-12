package monster.config;

import com.google.gson.Gson;

import java.util.List;

public class CfgLimitFunction {
    public final static String functionSealLand = "sealland";
    public static DataConfig config;

    public static boolean isOffFunction(String function) {
        return config.offFunction.contains(function);
    }

    public static int getMaxTower1() {
        return config.maxTower1; // !CfgServer.isRealServer() ? 5000 : config.maxTower1;
    }

    public static int getMaxTower2() {
        return config.maxTower2; // !CfgServer.isRealServer() ? 5000 : config.maxTower2;
    }

    public static void loadConfig(String strJson) {
        config = new Gson().fromJson(strJson, DataConfig.class);
    }

    public class DataConfig {
        public int maxTower1, maxTower2;
        public LimitByLevel level;
        public LimitByVip vip;
        public LimitGuildLevel guildLevel;
        public List<String> offFunction;
    }

    public class LimitGuildLevel {
        public int mission, war;
    }

    public class LimitByLevel {
        public int guild, dungeon, braveTrial, trialChampion, speedX2, casinoX10, bossFriend;
        public int tavern, island, arena, towerOfOblivion, petMonster;
    }

    public class LimitByVip {
        public int speedX2, casinoX10, energySummon;
    }
}