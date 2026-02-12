package monster.server;

import com.google.gson.Gson;
import grep.helper.Filer;
import grep.helper.StringHelper;
import grep.log.Logs;

import java.util.List;

public class AppConfig {
    public static DataConfig cfg;

    public static boolean isServerRealTest() {
        return cfg.isRealTest;
    }

    public static boolean isDeepServer() {
        return cfg.isDeepServer;
    }

    public static int getAdminPort() {
        return cfg.backdoor;
    }

    public static void load(String filename) {
        String data = Filer.readFile(filename);
        if (StringHelper.isEmpty(data)) {
            Logs.error("Couldn't load json config file");
        }
        cfg = new Gson().fromJson(data, DataConfig.class);
    }

    public class DataConfig {
        public String name, mongodb;
        public boolean battleFake;
        public boolean mainnet = false;
        public boolean battleFakeTower;
        public boolean isRealTest;
        public TelegramConfig telegram;
        public RedisConfig redis;
        public List<String> memcached;
        public int backdoor;
        public DBConfig db;
        public boolean isDeepServer;
    }

    public class DBConfig {
        public String mysqlUsername, mysqlPassword;
        public String entity1, entity2, entity3;
    }

    public class TelegramConfig {
        public String redisChannel, prefix;
        public String botId, chatId;
    }

    public class RedisConfig {
        public String pubSubHost, gameHost, redis3, redisEvent;
    }
}
