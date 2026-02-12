package monster.config;

import com.google.gson.Gson;

import java.util.List;

@SuppressWarnings({"rawtypes", "unchecked"})
public class CfgBoss {
    public static DataConfig config;

    public static boolean isBoss(int id) {
        return config.id.contains(id);
    }

    public static void loadConfig(String strJson) {
        config = new Gson().fromJson(strJson, DataConfig.class);
    }

    public class DataConfig {
        public List<Integer> id;
    }

}
