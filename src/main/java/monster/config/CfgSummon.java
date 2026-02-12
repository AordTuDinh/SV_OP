package monster.config;

import com.google.gson.Gson;
import net.sf.json.JSONObject;

public class CfgSummon {
    public static DataConfig config;

    public static long basicCountdown(int lastSummon) {
        long timeRemain = CfgSummon.config.basicCountdown - (System.currentTimeMillis() / 1000 - lastSummon);
        return timeRemain < 0 ? 0 : timeRemain;
    }

    public static long heroicCountdown(int lastSummon) {
        long timeRemain = CfgSummon.config.heroicCountdown - (System.currentTimeMillis() / 1000 - lastSummon);
        return timeRemain < 0 ? 0 : timeRemain;
    }

    public static void loadConfig(String strJson) {
        config = new Gson().fromJson(strJson, DataConfig.class);
    }

    public class DataConfig {
        public int basicCountdown, heroicCountdown;
        public int heroicFee1, heroicFee10;
        public int friendship1, friendship10;
        public int energy, maxEnergy, vipRequired;
        public int summonMaxSS;
        public  float summonPercentSS;
    }
}