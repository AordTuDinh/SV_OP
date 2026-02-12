package monster.config;

import com.google.gson.Gson;
import grep.helper.DateTime;
import grep.log.Logs;
import monster.config.lang.Lang;
import monster.dao.mapping.UserClanEntity;
import monster.object.MyUser;
import net.sf.json.JSONArray;
import net.sf.json.JSONObject;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class CfgClan {

    static String FREE_SUPPORT = "support:", HERO_KEY = "spphero:";
    static int EXPIRE_TIME_REQUEST = 15 * 60;
    public static DataConfig config;
    public static Map<Integer, List<String>> mNotify = new HashMap<Integer, List<String>>();
    public static int MAX_LEVEL = 50;

    public static int getRewardCoin(int millLevel, int orderLevel) {
        return config.order.rewardCoin[orderLevel - 1] + config.order.rewardCoin[orderLevel - 1] * config.mill.getOrderYield(millLevel - 1) / 100;
    }

    public static int getRewardGold(int millLevel, int orderLevel) {
        return config.order.rewardGold[orderLevel - 1] + config.order.rewardGold[orderLevel - 1] * config.mill.getOrderYield(millLevel - 1) / 100;
    }

    public static int getMaxMember(int level) {
        if (level < 1) level = 1;
        else if (level > config.maxMember.length) level = config.maxMember.length;
        return config.maxMember[level - 1];
    }

    /**
     * có thể nhận nhiệm vụ mới
     * có nhiệm vụ kết thúc
     * có nhiệm vụ chưa bắt đầu
     */
    public static boolean hasMillNotify(MyUser mUser) {
        UserClanEntity userClan = mUser.getCache().getUserClan(null, mUser);
        if (userClan != null) {
            try {
                if (userClan.getTimeOrder() == 0) return true; // nhận nhiệm vụ mới

                JSONArray arrOrders = JSONArray.fromObject(userClan.getMillOrder());
                for (int i = arrOrders.size() - 1; i >= 0; i--) {
                    JSONObject obj = arrOrders.getJSONObject(i);
                    int level = obj.getInt("level");
                    long time = obj.getLong("time");
                    if (time == -1 || config.order.getCountdown(level, time) == 0) return true;
                }
            } catch (Exception ex) {
                Logs.error(ex);
            }
        }
        return false;
    }

    /**
     * Loading config here
     */
    public static void loadConfig(String value) {
        config = new Gson().fromJson(value, DataConfig.class);
        config.order.init();
        MAX_LEVEL = config.exp.length;
    }

    public class DataConfig {
        public int levelCreateClan, feeCreate, feeChangeName;
        public int feeReq, skillBaseLinear;
        public int[] maxMember;
        public float skillBasePercent;
        public List<List<Integer>> skillUpgradeRequired;
        public String[] skillName;
        public DataOrder order;
        public DataMill mill;
        public DataRaid raid;
        public int[] exp;
        public int checkInExp, checkInCoin;

        public int getMaxExp(int level) {
            if (level >= exp.length) return 0;
            return exp[level];
        }
    }

    public class DataRaid {
        public int feeStep, freeTime;
    }

    public class DataOrder {
        public int[] time, rewardGold, rewardCoin, feeUpgrade;
        public float[] chancePercent;
        public int timeGetOrder;

        void init() {
            for (int i = 1; i < chancePercent.length; i++) {
                chancePercent[i] += chancePercent[i - 1];
            }
        }

        public long getTotalTime(int level) {
            return time[level - 1] * DateTime.HOUR_MILLI_SECOND / 1000;
        }

        public long getCountdown(int level, long startTime) {
            if (startTime == -1) return -1;
            long timeRemain = time[level - 1] * DateTime.HOUR_MILLI_SECOND - (System.currentTimeMillis() - startTime); // timeRequired - timePass
            return timeRemain < 0 ? 0 : timeRemain / 1000;
        }

        public int getStar() {
            float rand = new Random().nextFloat() * 100;
            for (int i = 0; i < chancePercent.length; i++) {
                if (chancePercent[i] > rand) return i + 1;
            }
            return 1;
        }

        public int getFeeUpgrade(int level) {
            if (level == feeUpgrade.length) return -1;
            return feeUpgrade[level - 1];
        }
    }

    public class DataMill {
        public int oneDonate;
        public int[] upgradeCost, numberOrder, orderYield;

        public int getUpgradeCost(int level) {
            if (level < upgradeCost.length) return upgradeCost[level];
            return upgradeCost[upgradeCost.length - 1];
        }

        public int getNumberOrder(int level) {
            if (level < numberOrder.length) return numberOrder[level];
            return numberOrder[numberOrder.length - 1];
        }

        public int getOrderYield(int level) {
            if (level < orderYield.length) return orderYield[level];
            return orderYield[orderYield.length - 1];
        }

        public String getCurInfo(int level, Lang lang) {
//            if (lang.isVi())
//                return String.format("Tăng %s phần thưởng\nNhận tối đa %s nhiệm vụ", getOrderYield(level - 1) + "%", getNumberOrder(level - 1));
//            return String.format("+%s Order Yield\n%s Order(s) Available", getOrderYield(level - 1) + "%", getNumberOrder(level - 1));
            return String.format(lang.get(Lang.clan_mill_info), getOrderYield(level - 1), getNumberOrder(level - 1));
        }
    }

}
