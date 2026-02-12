package monster.config;

import com.google.gson.Gson;
import grep.database.DBJPA;
import grep.helper.LogicUtil;
import grep.log.Logs;
import monster.config.penum.MaterialType;
import monster.config.penum.SummonType;
import monster.object.MyUser;
import monster.service.battle.common.config.HeroType;
import monster.util.DBHelper;

import java.util.*;
import java.util.concurrent.CompletableFuture;

public class CfgSummonSS {

    public static DataConfig config;

    public static int getOrbSummonType(HeroType faction, int number) {
        switch (faction) {
            case FACTION_ABYSS:
                return config.orbAbyss.getSummonType(number);
            case FACTION_FOREST:
                return config.orbForest.getSummonType(number);
            case FACTION_FORTRESS:
                return config.orbFortress.getSummonType(number);
            case FACTION_SHADOW:
                return config.orbShadow.getSummonType(number);
        }
        return -1;
    }

    public static int getOrbNoSS100SummonType(HeroType faction) {
        switch (faction) {
            case FACTION_ABYSS:
                return SummonType.NO_SS_100_ABYSS.value;
            case FACTION_FOREST:
                return SummonType.NO_SS_100_FOREST.value;
            case FACTION_FORTRESS:
                return SummonType.NO_SS_100_FORTRESS.value;
            case FACTION_SHADOW:
                return SummonType.NO_SS_100_SHADOW.value;
        }
        return -1;
    }

    public static void loadConfig(String strJson) {
        config = new Gson().fromJson(strJson, DataConfig.class);
    }

    public class DataConfig {
        public SummonData orbAbyss, orbShadow, orbForest, orbFortress;
        public SummonData orbDl, heroicGod, ssl1, ssl2, shardGod;
        private List<Long> rewardNormal, rewardRare;
    }

    /**
     * Mapping các mốc quay với id SummonRate
     */
    public class SummonData {
        int[] milestone, summonId;

        /**
         * @param number lần quay thứ mấy
         * @return id SummonRate
         */
        public int getSummonType(int number) {
            int size = milestone.length;
            int summonIndex = size - 1;
            for (int i = 0; i < milestone.length; i++) {
                if (number <= milestone[i]) {
                    summonIndex = i;
                    break;
                }
            }
            return summonId[summonIndex];
        }
    }


    public static List<Long> getRewardNormal(int numberHero) {
        if (numberHero == 0) return new ArrayList<>();
        if (config.rewardNormal == null || config.rewardNormal.isEmpty()) return new ArrayList<>();

        long value = LogicUtil.getLast(config.rewardNormal) * numberHero;

        return LogicUtil.setLast(config.rewardNormal, value);
    }

    public static List<Long> getRewardRare(int numberHero) {
        if (numberHero == 0) return new ArrayList<>();
        if (config.rewardRare == null || config.rewardRare.isEmpty()) return new ArrayList<>();

        long value = LogicUtil.getLast(config.rewardRare) * numberHero;

        return LogicUtil.setLast(config.rewardRare, value);
    }

}