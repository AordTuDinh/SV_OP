package monster.config;

import com.google.gson.Gson;
import grep.database.DBJPA;
import grep.helper.DateTime;
import monster.dao.mapping.UserDungeonEntity;
import monster.dao.mapping.main.MarketDetailEntity;
import monster.dao.mapping.main.MarketEntity;

import java.io.Serializable;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CfgShopCry implements Serializable {
    public static DataConfig config;
    public static Map<Integer, LevelShopCry> mShopCry = new HashMap<>();
    public static Map<Integer, LevelShopCry> mShopSpecial = new HashMap<>();

    public static void loadConfig(String strJson) {
        config = new Gson().fromJson(strJson, DataConfig.class);
        config.init();
    }

    public class DataConfig {
        public int dayOfWeek, hour, minute;
        public List<LevelShopCry> levelShops;
        public List<LevelShopCry> special;

        public void init() {
            mShopCry.clear();
            mShopSpecial.clear();
            levelShops.forEach(shop -> mShopCry.put(shop.level, shop));
            special.forEach(shop -> mShopSpecial.put(shop.level, shop));
        }
    }

    public class LevelShopCry {
        public int level;
        public String desc;
        public int soLuong;
        public int star;
    }
}
