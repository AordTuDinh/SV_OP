package monster.config;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonPrimitive;
import grep.helper.DateTime;
import grep.helper.GsonUtil;
import monster.config.penum.MaterialType;
import monster.object.MyUser;
import monster.object.RandomRewardEntity;
import monster.service.user.Bonus;
import net.sf.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;

public class CfgTrialNew {
    public static DataConfig config;

    public static String getDefaultBadge() {
        // number, feeBuy, feeBless, feeHeal, feeRevive, bless1, bless2, bless3
        return "[0, 50, 1, 2, 3, 0, 0, 0]";
    }

    public static List<Integer> getPercentPower() {
        return config.percentPower;
    }

    public static String updateBadgeAfterAtk(String curBadge, boolean isWin) {
        JsonArray arrNew = GsonUtil.parseJsonArray(getDefaultBadge());
        JsonArray arrOld = GsonUtil.parseJsonArray(curBadge);
        arrNew.set(0, new JsonPrimitive(arrOld.get(0).getAsInt() + (isWin ? 1 : 0)));
        return arrNew.toString();
    }

    public static List<Long> getRandomAward() {
        int rand = new Random().nextInt(1000);
        for (int i = 0; i < config.randomReward.length; i++) {
            if (rand < config.randomReward[i].percent) return new ArrayList<>(config.randomReward[i].bonus);
        }
        return new ArrayList<>();
    }

    private static boolean isUnlockEvent(int level) {
        return level >= CfgLimitFunction.config.level.braveTrial;
    }

    private static long getStartEventTime(MyUser mUser) {
        if (isUnlockEvent(mUser.getUser().getLevel())) {
            return mUser.getUData().getEventTimeBraveTrial();
        }
        return System.currentTimeMillis() - DateTime.DAY_MILLI_SECOND;
    }

    public static boolean inEvent(MyUser mUser) {
        if (!isUnlockEvent(mUser.getUser().getLevel())) return false;
        int dayPass = (int) DateTime.numberDayPassed(getStartEventTime(mUser));

        return dayPass % 2 == 0;
    }

    public static int getEventId(MyUser mUser) {
        if (!isUnlockEvent(mUser.getUser().getLevel())) return -1;
        return (int) DateTime.numberDayPassed(getStartEventTime(mUser)) / 2;
    }

    public static int countdown(MyUser mUser) {
        if (!isUnlockEvent(mUser.getUser().getLevel())) return (int) DateTime.DAY_SECOND;

        long startEvent = getStartEventTime(mUser);
        int dayPass = (int) DateTime.numberDayPassed(startEvent);
        long timePassSecond = (System.currentTimeMillis() - (startEvent + dayPass * DateTime.DAY_MILLI_SECOND)) / 1000;
        return (int) (DateTime.DAY_SECOND - timePassSecond);
    }

    public static void loadConfig(String value) {
        config = new Gson().fromJson(value, DataConfig.class);
        config.init();
    }

    public class DataConfig {
        public List<Integer> bonusGold, bonusDragonScale, bonusMoreGold, bonusMoreDragonScale, percentPower;
        public List<List<Integer>> level1Bonus, level1Price;
        public List<List<Integer>> level2Bonus, level2Price;
        public List<List<Integer>> level3Bonus, level3Price;
        public double[] rate;
        public int limit;
        public String startDate;
        public long timeMilli;
        public RandomRewardEntity[] randomReward;

        public void init() {
            try {
                timeMilli = DateTime.yyyyMMddCross.parse(startDate).getTime();
            } catch (Exception ex) {
            }
            for (int i = 1; i < randomReward.length; i++) {
                randomReward[i].percent += randomReward[i - 1].percent;
            }
        }

        public List<Integer> getStageAward(int stageIndex) {
            List<Long> aLong = new ArrayList<>();
            aLong.addAll(Bonus.viewGold(bonusGold.get(stageIndex) * 1000));
            aLong.addAll(Bonus.viewMaterial(MaterialType.DRAGON_SCALE, bonusDragonScale.get(stageIndex)));
            return aLong.stream().map(Long::intValue).collect(Collectors.toList());
        }

        public List<Integer> getStageExtraAward(int stageIndex) {
            int index = stageIndex + 1;
            List<Long> aLong = new ArrayList<>();
            if (index / 3 > 0 && index % 3 == 0) {
                aLong.addAll(Bonus.viewGold(bonusMoreGold.get(index / 3 - 1) * 1000));
                aLong.addAll(Bonus.viewMaterial(MaterialType.DRAGON_SCALE, bonusMoreDragonScale.get(index / 3 - 1)));
            }
            return aLong.stream().map(Long::intValue).collect(Collectors.toList());
        }
    }

}