package monster.config;

import com.google.gson.Gson;
import net.sf.json.JSONObject;

import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

/**
 * Created by TienQuang on 11/11/2014.
 */
public class CfgWarClan {
    public static DataConfig config;

    public static int TimePrepare = 0;
    public static int TimePrepareMin = 30;

    public static int maxMember = 40;
    //
    static List<Integer> preparedDay = Arrays.asList(Calendar.FRIDAY);
    static List<Integer> battleDay = Arrays.asList(Calendar.SATURDAY);
    static List<Integer> awardDay = Arrays.asList(Calendar.SUNDAY);
//    static List<Integer> preparedDay = Arrays.asList(Calendar.SUNDAY);
//    static List<Integer> battleDay = Arrays.asList(Calendar.MONDAY);
//    static List<Integer> awardDay = Arrays.asList(Calendar.SUNDAY);
    //
    public static boolean fakePrepared = true;

    public static long countdown() {
        Calendar ca = Calendar.getInstance();
        int hour = ca.get(Calendar.HOUR_OF_DAY);
        int minute = ca.get(Calendar.MINUTE);
        int second = ca.get(Calendar.SECOND);
        return (23 - hour) * 60 * 60 + (60 - minute) * 60 + 60 - second;
    }

    public static int getWarId() {
        if (CfgServer.isTestServer()) return -1;
        Calendar calendar = Calendar.getInstance();
        while (!preparedDay.contains(calendar.get(Calendar.DAY_OF_WEEK))) {
            calendar.add(Calendar.DATE, -1);
        }
        return calendar.get(Calendar.YEAR) * 1000 + calendar.get(Calendar.DAY_OF_YEAR);
    }

    public static int getNextWarId() {
        Calendar calendar = Calendar.getInstance();
        while (!preparedDay.contains(calendar.get(Calendar.DAY_OF_WEEK))) {
            calendar.add(Calendar.DATE, 1);
        }
        return calendar.get(Calendar.YEAR) * 1000 + calendar.get(Calendar.DAY_OF_YEAR);
    }

    public static boolean isBattleDay() {
        if (CfgServer.isTestServer()) return !fakePrepared;
        return battleDay.contains(Calendar.getInstance().get(Calendar.DAY_OF_WEEK));
    }

    public static boolean isPreparedDay() {
        if (CfgServer.isTestServer()) return fakePrepared;
        return preparedDay.contains(Calendar.getInstance().get(Calendar.DAY_OF_WEEK));
    }

    public static boolean isAwardDay() {
        if (CfgServer.isTestServer()) return true;
        return awardDay.contains(Calendar.getInstance().get(Calendar.DAY_OF_WEEK));
    }

    public static void loadConfig(String strJson) {
        config = new Gson().fromJson(strJson, DataConfig.class);
    }

    public class DataConfig {
        public int[] attackCoin;
        public int baseWinCoin, baseLooseCoin; // baseCoin * guild level / 10
        public List<Long> memberRequired;

        public int getMaxAttackCoin() {
            return attackCoin.length == 0 ? 0 : attackCoin[attackCoin.length - 1];
        }
    }

}
