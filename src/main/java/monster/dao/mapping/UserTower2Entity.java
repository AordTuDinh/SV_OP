package monster.dao.mapping;

import grep.database.DBJPA;
import grep.helper.DateTime;
import grep.helper.GsonUtil;
import lombok.Data;
import monster.config.CfgOblivion;
import monster.dao.mapping.main.ResTower2Entity;
import monster.server.Constans;
import net.sf.json.JSONArray;
import protocol.Pbmethod;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

@Entity
@Table(name = "user_tower2")
@Data
public class UserTower2Entity implements Serializable {
    @Id
    int userId;
    int serverId;
    int level, numberAttack, dailyBonus;
    long timeCountdown;
    String team;
    Integer cntLevelDaily;
    Date lastTimeAttack;
    String teamLastAttack;

    public UserTower2Entity() {
    }

    public UserTower2Entity(UserEntity user) {
        this.userId = user.getId();
        this.serverId = user.getServer();
        this.level = 1;
        this.numberAttack = CfgOblivion.config.maxAttack;
        this.timeCountdown = System.currentTimeMillis();
        this.team = Constans.DEFAULT_TEAM;
    }

    public void checkCountdown() {
        if (numberAttack >= CfgOblivion.config.maxAttack) {
            timeCountdown = System.currentTimeMillis();
        } else {
            long timePassed = System.currentTimeMillis() - timeCountdown;
            int addNumberAttack = (int) (timePassed / CfgOblivion.config.countdown / 1000);
            numberAttack += addNumberAttack;
            if (numberAttack > CfgOblivion.config.maxAttack) {
                addNumberAttack = numberAttack - CfgOblivion.config.maxAttack;
                numberAttack = CfgOblivion.config.maxAttack;
            }

            if (numberAttack >= CfgOblivion.config.maxAttack) {
                timeCountdown = System.currentTimeMillis();
            } else {
                timeCountdown += addNumberAttack * CfgOblivion.config.countdown * 1000;
            }
        }
    }

    public int getCountdown() {
        if (numberAttack >= CfgOblivion.config.maxAttack) return 0;
        return CfgOblivion.config.countdown - (int) (System.currentTimeMillis() - timeCountdown) / 1000;
    }

    public Pbmethod.ListCommonVector toProto(List<RankTower2Entity> aRank) {
        Pbmethod.ListCommonVector.Builder builder = Pbmethod.ListCommonVector.newBuilder();
        {
            Pbmethod.CommonVector.Builder cmm = Pbmethod.CommonVector.newBuilder();
            cmm.addALong(level);
            cmm.addALong(numberAttack).addALong(CfgOblivion.config.maxAttack);
            cmm.addALong(getCountdown());
            builder.addAVector(cmm);
        }
        {
            JSONArray arr = JSONArray.fromObject(team);
            Pbmethod.CommonVector.Builder cmm = Pbmethod.CommonVector.newBuilder();
            for (int i = 0; i < arr.size(); i++) cmm.addALong(arr.getInt(i));
            builder.addAVector(cmm);
        }
        aRank.forEach(rank -> {
            Pbmethod.CommonVector.Builder cmm = Pbmethod.CommonVector.newBuilder();
            cmm.addALong(rank.getId()).addALong(rank.getAvatarType()).addALong(rank.getAvatar()).addALong(rank.getUserLevel());
            cmm.addAString(rank.name);
            builder.addAVector(cmm);
        });
        return builder.build();
    }

    public Pbmethod.ListCommonVector toProto2(List<RankTower2Entity> aRank, List<Integer> userSkin) {
        Pbmethod.ListCommonVector.Builder builder = Pbmethod.ListCommonVector.newBuilder();
        {
            Pbmethod.CommonVector.Builder cmm = Pbmethod.CommonVector.newBuilder();
            cmm.addALong(level);
            cmm.addALong(numberAttack).addALong(CfgOblivion.config.maxAttack);
            cmm.addALong(getCountdown());
            { // daily bonus
                int curDate = new Integer(DateTime.getDateyyyyMMdd(new Date()));
                cmm.addALong(curDate != this.dailyBonus ? 1 : 0);
                cmm.addAllALong(GsonUtil.strToListLong(CfgOblivion.getTower2(level).getDailyBonus()));
            }
            builder.addAVector(cmm);
        }
        {
            JSONArray arr = JSONArray.fromObject(team);
            Pbmethod.CommonVector.Builder cmm = Pbmethod.CommonVector.newBuilder();
            for (int i = 0; i < arr.size(); i++) cmm.addALong(arr.getInt(i));
            builder.addAVector(cmm);
        }
        aRank.forEach(rank -> {
            Pbmethod.CommonVector.Builder cmm = Pbmethod.CommonVector.newBuilder();
            cmm.addALong(rank.getId()).addALong(rank.getAvatarType()).addALong(rank.getAvatar()).addALong(rank.getUserLevel());
            cmm.addAString(rank.name).addAString(rank.getAvatar2());
            builder.addAVector(cmm);
        });
        return builder.build();
    }

    public boolean dbUpdateTeamLastAttack(String battleTeam) {
        if (!battleTeam.equals(teamLastAttack)) {
            if (dbUpdate("team_last_attack", battleTeam)) {
                teamLastAttack = battleTeam;
                return true;
            }
            return false;
        }
        return true;
    }


    public boolean dbUpdate(Object... values) {
        return dbUpdate(Arrays.asList(values));
    }

    public boolean dbUpdate(List<Object> values) {
        return DBJPA.update("user_tower2", values, Arrays.asList("user_id", userId));
    }

    public boolean isToday() {
        if (lastTimeAttack == null) return false;
        return DateTime.getDateyyyyMMdd(new Date()).equals(DateTime.getDateyyyyMMdd(lastTimeAttack));
    }
}
