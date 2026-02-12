package monster.config;

import com.google.gson.Gson;
import grep.helper.DateTime;
import monster.object.RandomRewardEntity;
import net.sf.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Random;

public class CfgTrial {
    public static DataConfig config;

    public static List<Long> getRandomAward() {
        int rand = new Random().nextInt(1000);
        for (int i = 0; i < config.randomReward.length; i++) {
            if (rand < config.randomReward[i].percent) return new ArrayList<>(config.randomReward[i].bonus);
        }
        return new ArrayList<>();
    }

    public static int countdown() {
        int hour = 23 - Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        int minute = 60 - Calendar.getInstance().get(Calendar.MINUTE);
        int second = 60 - Calendar.getInstance().get(Calendar.SECOND);
        return hour * 3600 + minute * 60 + second;
    }

    public static boolean inEvent() {
        if (!CfgServer.isRealServer()) return true;
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        long dayPass = (calendar.getTimeInMillis() - config.timeMilli) / 1000 / DateTime.DAY_SECOND;
        return dayPass % 2 == 0;
    }

    public static void loadConfig(String value) {
        config = new Gson().fromJson(value, DataConfig.class);
        config.init();
    }

    public class DataConfig {
        public List<List<Integer>> award1, award60, award80, award100, chestAward;
        public double[] rate;
        public int limit, requiredLevel;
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

        public List<Integer> getChestBonus() {
            List<Integer> aInt = new ArrayList<>();
            for (int i = 0; i < chestAward.size(); i++) {
                aInt.add(-1);
                aInt.addAll(chestAward.get(i));
            }
            aInt.remove(0);
            return aInt;
        }

        public List<Integer> getStageAward(int userLevel, int stageIndex) {
            if (userLevel < 60) return award1.get(stageIndex);
            if (userLevel < 80) return award60.get(stageIndex);
            if (userLevel < 100) return award80.get(stageIndex);
            return award100.get(stageIndex);
        }
    }

}
