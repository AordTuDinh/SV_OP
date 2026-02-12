package monster.dao.mapping;

import com.google.gson.JsonArray;
import com.google.gson.JsonPrimitive;
import grep.database.DBJPA;
import grep.helper.DateTime;
import grep.helper.GsonUtil;
import grep.helper.StringHelper;
import lombok.Data;
import monster.config.CfgClan;
import monster.config.CfgClanFire;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;
import java.util.Arrays;
import java.util.Date;

@Entity
@Table(name = "user_clan")
@Data
public class UserClanEntity implements Serializable {
    @Id
    int userId;
    int millDonate, clanId;
    long millGetOrder;
    String millOrder;
    String skills, skills2, skillsReset;
    long raidCountdown;
    int raidFee;
    String bossRaid = "[]", prayFire = "[]";
    String checkIn = "";

    public UserClanEntity() {
    }

    public UserClanEntity(int userId, int clanId) {
        this.userId = userId;
        this.clanId = clanId;
        this.millOrder = "[]";
        this.skills = "[[0,0,0,0,0,0,0,0],[0,0,0,0,0,0,0,0],[0,0,0,0,0,0,0,0],[0,0,0,0,0,0,0,0],[0,0,0,0,0,0,0,0]]";
        this.skills2 = "[[0,0,0,0,0,0,0,0],[0,0,0,0,0,0,0,0],[0,0,0,0,0,0,0,0],[0,0,0,0,0,0,0,0],[0,0,0,0,0,0,0,0]]";
    }

    public String getSkills2() {
        if (StringHelper.isEmpty(skills2)) {
            this.skills2 = "[[0,0,0,0,0,0,0,0],[0,0,0,0,0,0,0,0],[0,0,0,0,0,0,0,0],[0,0,0,0,0,0,0,0],[0,0,0,0,0,0,0,0]]";
        }
        return this.skills2;
    }

    public long getTimeOrder() {
        long timerRemain = CfgClan.config.order.timeGetOrder * DateTime.HOUR_MILLI_SECOND - (System.currentTimeMillis() - millGetOrder);
        return timerRemain < 0 ? 0 : timerRemain / 1000;
    }

    public long getRaidRemainTime() {
        long timerRemain = CfgClan.config.raid.freeTime * DateTime.HOUR_MILLI_SECOND - (System.currentTimeMillis() - raidCountdown);
        return timerRemain < 0 ? 0 : timerRemain / 1000;
    }

    public boolean canCheckIn() {
        if (StringHelper.isEmpty(checkIn)) return true;
        return !checkIn.equals(DateTime.getDateyyyyMMdd(new Date()));
    }

    public int getFeeFire() {
        if (getNumberAtk() >= 3) return 0;
        return CfgClanFire.config.feeAtk;
    }

    public int getNumberAtk() {
        if (prayFire.length() <= 2) {
            prayFire = String.format("[%s,0]", DateTime.getDateyyyyMMdd(new Date()));
            DBJPA.update("user_clan", Arrays.asList("pray_fire", prayFire), Arrays.asList("user_id", userId));
        }
        JsonArray arr = GsonUtil.parseJsonArray(prayFire);
        {
            int curDate = new Integer(DateTime.getDateyyyyMMdd(new Date()));
            if (arr.get(0).getAsInt() != curDate) {
                arr.set(0, new JsonPrimitive(curDate));
                arr.set(1, new JsonPrimitive(0));
                prayFire = arr.toString();
                DBJPA.update("user_clan", Arrays.asList("pray_fire", prayFire), Arrays.asList("user_id", userId));
            }
        }
        return CfgClanFire.config.maxAtk - arr.get(1).getAsInt();
    }
}
