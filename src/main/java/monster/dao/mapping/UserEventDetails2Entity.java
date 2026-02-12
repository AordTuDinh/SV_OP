package monster.dao.mapping;

import com.google.gson.Gson;
import grep.database.DBJPA;
import lombok.Data;
import lombok.NoArgsConstructor;
import monster.config.CfgBrokenSpace;
import monster.dao.mapping.main.ResMonsterEntity;

import javax.persistence.*;
import java.util.Arrays;
import java.util.Date;
import java.util.Objects;

@Entity
@Table(name = "user_event_details")
@NoArgsConstructor
@Data
public class UserEventDetails2Entity implements java.io.Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    private Date createdOn;
    private int userId, serverId, eventId;
    private String metadata, reward;

    //region Logic
    @Transient
    BrokenSpaceData[][] data;

    public ResMonsterEntity[] getMonster(int level) {
        BrokenSpaceData data = getData()[0][level];
        if (data == null) return null;
        ResMonsterEntity[] aMonster = CfgBrokenSpace.getNewBoss(level);
        if (aMonster != null) {
            if (data.curHp != null && data.curHp.length == aMonster.length) {
                for (int i = 0; i < aMonster.length; i++) {
                    if (aMonster[i] != null) aMonster[i].getPoint().setStartHp(data.curHp[i]);
                }
            }
            Arrays.stream(aMonster).filter(Objects::nonNull).forEach(monster -> monster.setLevelShow((level + 1) * 100));
        }
        return aMonster;
    }

    public int getLevel() {
        BrokenSpaceData[] data = getData()[0];
        for (int i = 0; i < data.length; i++) {
            if (data[i].reward.length() == 0) return i;
        }
        return -1;
    }

    public static void main(String[] args) {
        String abc = "[[{\"percent\":0,\"reward\":\"\",\"hp\":0,\"maxHp\":0},{\"percent\":0,\"reward\":\"\",\"hp\":0,\"maxHp\":0},{\"percent\":0,\"reward\":\"\",\"hp\":0,\"maxHp\":0},{\"percent\":0,\"reward\":\"\",\"hp\":0,\"maxHp\":0},{\"percent\":0,\"reward\":\"\",\"hp\":0,\"maxHp\":0}],[{\"percent\":0,\"reward\":\"\",\"hp\":0,\"maxHp\":0},{\"percent\":0,\"reward\":\"\",\"hp\":0,\"maxHp\":0},{\"percent\":0,\"reward\":\"\",\"hp\":0,\"maxHp\":0},{\"percent\":0,\"reward\":\"\",\"hp\":0,\"maxHp\":0},{\"percent\":0,\"reward\":\"\",\"hp\":0,\"maxHp\":0}],[{\"percent\":0,\"reward\":\"\",\"hp\":0,\"maxHp\":0},{\"percent\":0,\"reward\":\"\",\"hp\":0,\"maxHp\":0},{\"percent\":0,\"reward\":\"\",\"hp\":0,\"maxHp\":0},{\"percent\":0,\"reward\":\"\",\"hp\":0,\"maxHp\":0},{\"percent\":0,\"reward\":\"\",\"hp\":0,\"maxHp\":0}]]";
        BrokenSpaceData[][] a = new Gson().fromJson(abc, BrokenSpaceData[][].class);
    }

    public BrokenSpaceData getData(int level) {
        return getData()[0][level];
    }

    private BrokenSpaceData[][] getData() {
        if (data == null) data = new Gson().fromJson(reward, BrokenSpaceData[][].class);
        return data;
    }
    //region

    //region Database
    public boolean updateEndBattle(int level, BrokenSpaceData data) {
        data.percent = (int) (data.hp * 100 / data.maxHp);
        if (data.percent == 0 && data.hp > 0) data.percent = 1;

        if (updateData()) {
            return true;
        }

        return false;
    }

    private boolean updateData() {
        String tmp = new Gson().toJson(data);
        if (DBJPA.update("user_event_details", Arrays.asList("reward", tmp), Arrays.asList("user_id", userId, "event_id", eventId))) {
            this.reward = tmp;
            return true;
        }
        return false;
    }

    public static UserEventDetails2Entity get(int userId, int eventId) {
        return (UserEventDetails2Entity) DBJPA.getUnique("user_event_details", UserEventDetails2Entity.class, "user_id", userId, "event_id", eventId);
    }
    //endregion

    public class BrokenSpaceData {
        public int percent;
        public long[] curHp;
        public long hp, maxHp;
        public String reward;
    }
}
