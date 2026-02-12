package monster.config;

import com.google.gson.Gson;
import monster.service.resource.ResArtifact;

public class CfgArtifact {
    public static DataConfig config;

    public static int getUpgradePoint(int artifactId, int artifactStar) {
        if (artifactId == 1) return 10;
        int quality = ResArtifact.getArtifact(artifactId).getQuality() - 1;
        return config.baseValue[quality] + config.upgradeCost[quality] * (artifactStar - 1);
    }

    public static void loadConfig(String strJson) {
        config = new Gson().fromJson(strJson, DataConfig.class);
    }

    public class DataConfig {
        public int[] baseValue, upgradeCost, maxUpgrade;
    }

}