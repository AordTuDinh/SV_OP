package monster.dao.mapping;

import com.google.gson.Gson;
import grep.database.DBJPA;
import lombok.Data;
import lombok.NoArgsConstructor;
import monster.config.CfgBrokenSpace;
import monster.dao.mapping.main.ResMonsterEntity;
import monster.service.battle.dependence.Point;

import javax.persistence.*;
import java.util.Arrays;
import java.util.Date;
import java.util.Objects;
import java.util.stream.Stream;

@Entity
@Table(name = "user_event_details")
@NoArgsConstructor
@Data
public class UserEventDetailsEntity implements java.io.Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    private Date createdOn;
    private int userId, serverId, eventId;
    private String metadata, reward;

    //region Logic
    @Transient
    BrokenSpaceData[][] data;

    public ResMonsterEntity[] getMonster(int type, int level) {
        BrokenSpaceData data = getData()[type][level];
        if (data == null) return null;
        ResMonsterEntity[] aMonster = CfgBrokenSpace.getBoss(type, level);
        if (aMonster != null) {
            long totalHp = Stream.of(aMonster).filter(Objects::nonNull).mapToLong(monster -> monster.getPoint().getHP()).sum();
            if (data.maxHp == 0) {
                data.maxHp = totalHp;
                data.hp = totalHp;
                updateData();
            } else if (totalHp != data.maxHp) {
                data.maxHp = totalHp;
                updateData();
            }

            float hpPercent = (float) data.hp / (float) data.maxHp;
            if (hpPercent > 1f) hpPercent = 1f;
            for (ResMonsterEntity monster : aMonster) {
                if (monster != null) {
//                    monster.getPoint().set(Point.HP, (long) (monster.getPoint().get(Point.BASE_HP) * hpPercent));
                    monster.getPoint().setStartHp((long) (monster.getPoint().get(Point.BASE_HP) * hpPercent));
                }
            }
            Arrays.stream(aMonster).filter(Objects::nonNull).forEach(monster -> monster.setLevelShow((level + 1) * 100));
        }
        return aMonster;
    }

    public int getLevel(int type) {
        BrokenSpaceData[] data = getData()[type];
        for (int i = 0; i < data.length; i++) {
            if (data[i].reward.length() == 0) return i;
        }
        return -1;
    }

    public static void main(String[] args) {
        String abc = "[[{\"percent\":0,\"reward\":\"\",\"hp\":0,\"maxHp\":0},{\"percent\":0,\"reward\":\"\",\"hp\":0,\"maxHp\":0},{\"percent\":0,\"reward\":\"\",\"hp\":0,\"maxHp\":0},{\"percent\":0,\"reward\":\"\",\"hp\":0,\"maxHp\":0},{\"percent\":0,\"reward\":\"\",\"hp\":0,\"maxHp\":0}],[{\"percent\":0,\"reward\":\"\",\"hp\":0,\"maxHp\":0},{\"percent\":0,\"reward\":\"\",\"hp\":0,\"maxHp\":0},{\"percent\":0,\"reward\":\"\",\"hp\":0,\"maxHp\":0},{\"percent\":0,\"reward\":\"\",\"hp\":0,\"maxHp\":0},{\"percent\":0,\"reward\":\"\",\"hp\":0,\"maxHp\":0}],[{\"percent\":0,\"reward\":\"\",\"hp\":0,\"maxHp\":0},{\"percent\":0,\"reward\":\"\",\"hp\":0,\"maxHp\":0},{\"percent\":0,\"reward\":\"\",\"hp\":0,\"maxHp\":0},{\"percent\":0,\"reward\":\"\",\"hp\":0,\"maxHp\":0},{\"percent\":0,\"reward\":\"\",\"hp\":0,\"maxHp\":0}]]";
        BrokenSpaceData[][] a = new Gson().fromJson(abc, BrokenSpaceData[][].class);
    }

    private BrokenSpaceData[][] getData() {
        if (data == null) data = new Gson().fromJson(reward, BrokenSpaceData[][].class);
        return data;
    }
    //region

    //region Database
    public boolean updateEndBattle(int type, int level, long hp) {
        BrokenSpaceData data = getData()[type][level];
        long curHp = data.hp;
        int percent = data.percent;
        data.hp = hp;
        data.percent = (int) (hp * 100 / data.maxHp);
        if (data.percent == 0 && hp > 0) data.percent = 1;

        if (updateData()) {
            return true;
        }

        data.hp = curHp;
        data.percent = percent;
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

    public static UserEventDetailsEntity get(int userId, int eventId) {
        return (UserEventDetailsEntity) DBJPA.getUnique("user_event_details", UserEventDetailsEntity.class, "user_id", userId, "event_id", eventId);
    }
    //endregion

    class BrokenSpaceData {
        int percent;
        long hp, maxHp;
        String reward;
    }
}
