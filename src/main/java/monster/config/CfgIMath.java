package monster.config;

import com.google.gson.Gson;
import monster.service.battle.dependence.IMath;

@SuppressWarnings({"rawtypes", "unchecked"})
public class CfgIMath {
    public static DataConfig config;

    public static void loadConfig(String strJson) {
        config = new Gson().fromJson(strJson, DataConfig.class);
        IMath.HP_WEIGHT_7 = config.hp7;
        IMath.ATTACK_WEIGHT_7 = config.atk7;
        IMath.HP_WEIGHT_8 = config.hp8;
        IMath.ATTACK_WEIGHT_8 = config.atk8;
        IMath.HP_WEIGHT_9 = config.hp9;
        IMath.ATTACK_WEIGHT_9 = config.atk9;
    }

    public class DataConfig {
        public int hp7, atk7;
        public int hp8, atk8;
        public int hp9, atk9;
    }

}
