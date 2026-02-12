package monster.dao.mapping;

import grep.database.DBJPA;
import lombok.Data;
import lombok.NoArgsConstructor;
import monster.config.CfgTavern;
import net.sf.json.JSONArray;

import javax.persistence.*;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Entity
@Table(name = "user_tavern")
@Data
@NoArgsConstructor
public class UserTavernEntity implements Serializable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    int tavernId;
    int userId, tavernStatus, tavernLock, tavernStar;
    String tavernBonus, tavernTeam, tavernRequire;
    long tavernTimeStart;

    public boolean containHeroId(long heroId) {
        return getTavernTeam().contains(heroId);
    }

    public List<Long> getTavernTeam() {
        List<Long> lstIdHero = new ArrayList<>();
        JSONArray arr = JSONArray.fromObject(tavernTeam);

        for (int i = 0; i < arr.size(); i++) {
            lstIdHero.add(arr.getLong(i));
        }

        return lstIdHero;
    }

    public List<Long> getTavernBonus() {
        List<Long> bonus = new ArrayList<>();
        JSONArray arr = JSONArray.fromObject(tavernBonus);

        for (int i = 0; i < arr.size(); i++) {
            bonus.add(arr.getLong(i));
        }

        return bonus;
    }

    public List<Long> getTavernRequire() {
        List<Long> lstRequire = new ArrayList<>();
        JSONArray arr = JSONArray.fromObject(tavernRequire);

        for (int i = 0; i < arr.size(); i++) {
            lstRequire.add(arr.getLong(i));
        }

        return lstRequire;
    }

    public long getTavernCoundown() {
        long timeRemain = 0;
        if (tavernStatus != 0) {
            timeRemain = CfgTavern.config.timeComplete[tavernStar - 1] - (System.currentTimeMillis() - tavernTimeStart) / 1000;
        }

        return timeRemain <= 0 ? 0 : timeRemain;
    }

    //
    public UserTavernEntity(int userId) {
        this.userId = userId;
        this.tavernStatus = 0;
        this.tavernBonus = "[]";
        this.tavernLock = 0;
        this.tavernTeam = "[]";
        this.tavernTimeStart = 0;
        this.tavernStar = 0;
        this.tavernRequire = "[]";
    }

    //

    public boolean updateTavernStatus() {
        return DBJPA.update("user_tavern", Arrays.asList("tavern_status", tavernStatus), Arrays.asList("tavern_id", tavernId));
    }

    public void updateTavernLock() {
        DBJPA.update("user_tavern", Arrays.asList("tavern_lock", tavernLock), Arrays.asList("tavern_id", tavernId));
    }

    public boolean deleteTavern() {
        return DBJPA.delete("user_tavern", "tavern_id", tavernId);
    }

    public boolean update() {
        return DBJPA.update(this);
    }
}
