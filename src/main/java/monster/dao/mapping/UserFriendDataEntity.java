package monster.dao.mapping;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonPrimitive;
import grep.database.DBJPA;
import grep.helper.DateTime;
import grep.helper.GsonUtil;
import grep.helper.StringHelper;
import grep.log.Logs;
import lombok.Data;
import monster.config.CfgFriend;
import monster.object.ScoutBossObject;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;
import java.util.Arrays;
import java.util.Date;

@Entity
@Table(name = "user_friend_data")
@Data
public class UserFriendDataEntity implements Serializable {
    @Id
    int userId;
    int stamina;
    long timeRefreshScout, timeIncStamina;
    long pointAtkBoss;
    String boss, cacheHelpBoss, heartReceived;

    public UserFriendDataEntity() {
    }

    public UserFriendDataEntity(int userId) {
        this.userId = userId;
        this.stamina = CfgFriend.config.limitedAtkBoss;
        this.timeRefreshScout = 0;
        this.timeIncStamina = 0;
        this.boss = "";
    }

    public JsonArray getArrHeartReceived() {
        String curDate = DateTime.getDateyyyyMMdd(new Date());
        if (heartReceived == null || heartReceived.length() < 5
                || !heartReceived.contains(curDate)) heartReceived = String.format("[%s,%s]", curDate, 0);

        return GsonUtil.parseJsonArray(heartReceived);
    }

    public boolean enableReceiveFriendship() {
        return getArrHeartReceived().get(1).getAsInt() < 30;
    }

    public int addHeartReceived(int number) {
        JsonArray arr = getArrHeartReceived();
        int curNumber = arr.get(1).getAsInt();
        if (curNumber >= 30) return -1;

        int addNumber = curNumber + number <= 30 ? number : 30 - curNumber;
        if (addNumber > 0) {
            arr.set(1, new JsonPrimitive(addNumber + curNumber));
            if (DBJPA.update("user_friend_data", Arrays.asList("heart_received", arr.toString()), Arrays.asList("user_id", userId))) {
                heartReceived = arr.toString();
                return addNumber;
            }
        }
        return -1;
    }

    public long getCountdownStamina() {
        long timeCountdown = 0;
        long timePass = System.currentTimeMillis() - this.timeIncStamina;
        timeCountdown = DateTime.getMSHour(CfgFriend.config.timeIncStamina) - (timePass % DateTime.getMSHour(CfgFriend.config.timeIncStamina));
        return timeCountdown / 1000;
    }

    public long getCountdownRefreshScout() {
        long timeCountdown = 0;
        timeCountdown = DateTime.getMSHour(CfgFriend.config.timeRefreshScout) - (System.currentTimeMillis() - this.timeRefreshScout);
        return timeCountdown > 0 ? timeCountdown / 1000 : 0;
    }

    public int getStaminaIncrease() {
        int staminaInc = 0;
        long timePass = System.currentTimeMillis() - this.timeIncStamina;
        staminaInc = (int) (timePass / DateTime.getMSHour(CfgFriend.config.timeIncStamina));
        return staminaInc;
    }

    public ScoutBossObject getInfoBoss() {
        return new Gson().fromJson(this.boss, ScoutBossObject.class);
    }

    public int getTotalStamina() {
        int totalStamina = 0;
        totalStamina = this.getStamina() + this.getStaminaIncrease();
        if (totalStamina > CfgFriend.config.limitedAtkBoss)
            totalStamina = CfgFriend.config.limitedAtkBoss;
        return totalStamina;
    }

    public void addHelpBoss() {
        try {
            JsonArray arr = GsonUtil.parseJsonArray(getCacheHelpBoss());
            arr.set(1, new JsonPrimitive(arr.get(1).getAsInt() + 1));
            cacheHelpBoss = arr.toString();
            DBJPA.update("user_friend_data", Arrays.asList("cache_help_boss", cacheHelpBoss), Arrays.asList("user_id", userId));
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    public boolean couldHelpBoss() {
        JsonArray arr = GsonUtil.parseJsonArray(getCacheHelpBoss());
        return arr.get(1).getAsInt() < 3;
    }

    public String getCacheHelpBoss() {
        if (StringHelper.isEmpty(cacheHelpBoss) || cacheHelpBoss.length() < 5) {
            cacheHelpBoss = String.format("[%s,%s]", DateTime.getDateyyyyMMdd(new Date()), 0);
        }
        JsonArray arr = GsonUtil.parseJsonArray(cacheHelpBoss);
        if (arr.get(0).getAsInt() != new Integer(DateTime.getDateyyyyMMdd(new Date()))) {
            cacheHelpBoss = String.format("[%s,%s]", DateTime.getDateyyyyMMdd(new Date()), 0);
        }
        return cacheHelpBoss;
    }

    //
    public boolean updateStamina() {
        return DBJPA.update("user_friend_data", Arrays.asList("stamina", stamina), Arrays.asList("user_id", userId));
    }

    public boolean updateTimeRefreshScout() {
        return DBJPA.update("user_friend_data", Arrays.asList("time_refresh_scout", timeRefreshScout), Arrays.asList("user_id", userId));
    }

    public boolean updateTimeIncStamina() {
        return DBJPA.update("user_friend_data", Arrays.asList("time_inc_stamina", timeIncStamina), Arrays.asList("user_id", userId));
    }

    public boolean updateBoss() {
        return DBJPA.update("user_friend_data", Arrays.asList("boss", boss), Arrays.asList("user_id", userId));
    }

    public boolean update() {
        return DBJPA.update(this);
    }
}
