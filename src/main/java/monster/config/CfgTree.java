package monster.config;

import com.google.gson.Gson;

import java.util.Random;

@SuppressWarnings({"rawtypes", "unchecked"})
public class CfgTree {
    public static DataConfig config;

    public static int getBlessingReward(int number) {
        int total = 0;
        for (int i = 0; i < number; i++) {
            total += config.blessing[0] + new Random().nextInt(config.blessing[1] - config.blessing[0]);
        }
        return total;
    }

    public static void loadConfig(String strJson) {
        config = new Gson().fromJson(strJson, DataConfig.class);
    }

    public class DataConfig {
        public int[] blessing, replacePrice;
    }

}
