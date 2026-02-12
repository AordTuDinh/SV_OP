package monster.dao.mapping;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import grep.database.DBJPA;
import grep.helper.DateTime;
import lombok.Data;
import monster.config.CfgCasino;
import net.sf.json.JSONArray;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

@Entity
@Table(name = "user_casino")
@Data
public class UserCasinoEntity implements Serializable {
    @Id
    int userId;
    long casinoRefresh;
    String casinoBonus, casinoEnable;
    long timeFreeRefresh;

    public UserCasinoEntity() {
    }

    public UserCasinoEntity(int userId) {
        this.userId = userId;
    }

    public boolean checkRefresh() {
        boolean hasRefresh = false;
        long currDay = Calendar.getInstance().get(Calendar.YEAR) + Calendar.getInstance().get(Calendar.MONTH) + Calendar.getInstance().get(Calendar.DAY_OF_YEAR);
        if (casinoRefresh < currDay || casinoRefresh > currDay) { // force refresh
            forceRefreshCasino();
            hasRefresh = true;
        }
//        if (System.currentTimeMillis() - superCasinoRefresh > DateTime.DAY_MILI_SECOND) { // force refresh
//            refreshSuperCasino();
//            hasRefresh = true;
//        }
        if (hasRefresh) {
            update();
        }

        return hasRefresh;
    }

    public boolean checkFreeRefresh() {
        boolean checkFreeRefresh = false;
        if ((System.currentTimeMillis() - timeFreeRefresh) >= (CfgCasino.config.timeFreeRefresh * 3600000)) {
            checkFreeRefresh = true;
        }
        return checkFreeRefresh;
    }

    //region Casino
    public List<Long> getListCasinoBonus() {
        List<Long> aLong = new ArrayList<>();
        JSONArray arr = JSONArray.fromObject(casinoBonus);
        for (int i = 0; i < arr.size(); i++) {
            JSONArray tmp = arr.getJSONArray(i);
            for (int j = 0; j < tmp.size(); j++) aLong.add(tmp.getLong(j));
        }
        return aLong;
    }

    public List<Long> getListCasinoEnable() {
        return new Gson().fromJson(casinoEnable, new TypeToken<List<Long>>() {
        }.getType());
    }

    public long casinoCountdown() {
//        long timeRemain = DateTime.DAY_SECOND - (System.currentTimeMillis() - casinoRefresh) / 1000;
//        return timeRemain < 0 ? 0 : timeRemain;
        return DateTime.secondsUntilEndDay();
    }

    public void forceRefreshCasino() {
        this.casinoEnable = "[1,1,1,1,1,1,1,1]";
        casinoRefresh = Calendar.getInstance().get(Calendar.YEAR) + Calendar.getInstance().get(Calendar.MONTH) + Calendar.getInstance().get(Calendar.DAY_OF_YEAR);
        this.casinoBonus = "[]";
    }

    public void refreshCasino() {
        this.casinoEnable = "[1,1,1,1,1,1,1,1]";
//        this.casinoBonus = "[]";
    }

    //endregion

    public boolean updateCasinoEnable() {
        return DBJPA.update("user_casino", Arrays.asList("casino_enable", casinoEnable), Arrays.asList("user_id", userId));
    }

    public boolean update() {
        return DBJPA.update(this);
    }
}
