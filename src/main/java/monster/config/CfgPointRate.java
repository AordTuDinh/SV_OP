package monster.config;

import com.google.gson.Gson;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CfgPointRate {
    public static DataConfig config;
    public static Map<Integer, Integer> mapStar;

    public static int[] getRateBoss(int star) {
        return config.guildBoss.get(mapStar.get(star));
    }

    public static int[] getRateCampaign(int star) {
        return config.campaign.get(mapStar.get(star));
    }

    public static int[] getRateTower(int star) {
        return config.towerOblivion.get(mapStar.get(star));
    }

    public static int[] getRateIsland(int star) {
        return config.island.get(mapStar.get(star));
    }

    public static int[] getRateIslandCreep(int star) {
        return config.islandCreep.get(mapStar.get(star));
    }

    public static int[] getRateDungeon(int star) {
        return config.dungeon.get(mapStar.get(star));
    }

    public static void loadConfig(String strJson) {
        config = new Gson().fromJson(strJson, DataConfig.class);

        int[] star = {1, 2, 3, 4, 5, 6, 10};
        mapStar = new HashMap<>();
        for (int i = 0; i < star.length; i++) {
            mapStar.put(star[i], i);
            if (star[i] == 6) {
                mapStar.put(7, i);
                mapStar.put(8, i);
                mapStar.put(9, i);
            }
        }
    }

    public class DataConfig {
        List<int[]> guildBoss, campaign, towerOblivion;
        List<int[]> island, islandCreep, dungeon;
    }
}