package monster.config;

import com.google.gson.Gson;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CfgAccount {
    public static DataConfig config;
    public static Map<Integer, String> mBot = new HashMap<>();

    public static boolean isAccTest(String username) {
        return config.accountTest.contains(username);
    }

    public static boolean isAdmin(String username) {
        return config.accountAdmin.contains(username);
    }

    public static void loadConfig(String strJson) {
        config = new Gson().fromJson(strJson, DataConfig.class);

        mBot.clear();
        for (int i = 0; i < config.botName.size(); i++) {
            mBot.put(-i - 1, config.botName.get(i));
        }
    }

    public class DataConfig {
        public List<String> accountTest, accountAdmin, botName;
        public List<Integer> accountFixTavern;
    }

}
