package monster.config;

import com.google.gson.Gson;
import lombok.Data;

public class CfgTower {
    public static DataConfig config;

    public static void loadConfig(String strJson) {
        config = new Gson().fromJson(strJson, DataConfig.class);
        config.init();
    }

    public class DataConfig {
        public TowerLock tower,tower2;

        public void init() {
        }
    }

    public static Integer getBaseTower(){
        return config.tower.base;
    }

    public static Integer getStepTower(){
        return config.tower.step;
    }

    public static Integer getBaseTower2(){
        return config.tower2.base;
    }

    public static Integer getStepTower2(){
        return config.tower2.step;
    }

    @Data
    private class TowerLock {
        int base,step;
    }
}
