package monster.object;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import grep.database.DBJPA;
import grep.database.Database;
import grep.helper.DateTime;
import grep.helper.StringHelper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

/**
 * Created by vieth_000 on 2/22/2017.
 */
public class UserInt {
    public static final int NUMBER_VALUE = 20;
    //
    public static final int MEDAL_USED = 0;
    public static final int SUMMON_BASIC = 1;
    public static final int SUMMON_HEROIC = 2;
    public static final int SUMMON_ENERGY = 3;
    public static final int REFRESH_TAVERN = 4;
    public static final int ONLINE_TIME = 5;
    public static final int ONLINE_RECEIVE = 6;
    public static final int MIDAS_1_TIME = 7;
    public static final int MIDAS_DAY = 8;
    public static final int MIDAS_2 = 9;
    public static final int MIDAS_3 = 10;
    public static final int HIDDEN_VIP = 11;
    public static final int EVENT_RANK_ARENA = 12;
    public static final int EVENT_MAKE_FRIEND = 13;
    public static final int AWARD_ARENA_TRIAL = 14;
    public static final int AWARD_ARENA_SWAP = 15;
    public static final int BROKEN_SPACE_ID = 16;
    public static final int BROKEN_SPACE_BUY_NUMBER = 17;
    public static final int ALBUM_NUMBER_OPEN_FRAGMENT = 18;
    //
    public List<Integer> aInt;

    public UserInt(String dataInt) {
        if (StringHelper.isEmpty(dataInt)) dataInt = "[]";
        aInt = new Gson().fromJson(dataInt, new TypeToken<ArrayList<Integer>>() {
        }.getType());
        while (aInt.size() < NUMBER_VALUE) {
            aInt.add(0);
        }
    }

    public void addValue(int index, int value) {
        aInt.set(index, aInt.get(index) + value);
    }

    public int getValue(int index) {
        return aInt.get(index);
    }

    public void setValue(int index, int value) {
        aInt.set(index, value);
    }

    public String toString() {
        return new Gson().toJson(this);
    }

    public boolean setAndUpdateDB(int userId, int index, int value) {
        setValue(index, value);
        return update(userId);
    }

    public boolean update(long userId) {
        return DBJPA.update("user_data", Arrays.asList("data_int", aInt.toString()), Arrays.asList("user_id", String.valueOf(userId)));
    }

}
