package monster.dao.mapping;

import com.google.gson.Gson;
import grep.database.DBJPA;
import grep.database.DBJPA2;
import lombok.Data;
import monster.config.CfgArenaCrystal;
import monster.config.CfgArenaTrial;
import monster.config.lang.Lang;
import monster.object.BattleTeam;
import monster.object.UserInt;
import monster.service.user.Actions;
import monster.task.dbcache.MailCreatorCache;
import monster.util.DBHelper;
import net.sf.json.JSONArray;
import net.sf.json.JSONObject;
import protocol.Pbmethod;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

@Entity
@Table(name = "user_arena_trial")
@Data
public class UserArenaTrialEntity implements java.io.Serializable {

    @Id
    private int userId;
    private int serverId;
    private int point = 1000, defNotify = 0, lastPoint;
    private int dailyRank = -1, lastSeasonRank = -1, dailyReceive, lastSeasonReceive;
    private int isTeamNull = 1;
    private long power;
    String defTeam, logs;
    Date datePoint = new Date();

    public UserArenaTrialEntity() {
    }

    public UserArenaTrialEntity(int userId, int serverId) {
        this.userId = userId;
        this.serverId = serverId;
        this.logs = "[]";
    }

    public BattleTeam getDefTeamEntity() {
        return new Gson().fromJson(defTeam, BattleTeam.class);
    }

    public int addPoint(int value) {
        if (value != 0) datePoint = new Date();
        point += value;
        if (point < 0) {
            value += point;
            point = 0;
        }
        return value;
    }

    public Pbmethod.ListCommonVector toLogProto() {
        Pbmethod.ListCommonVector.Builder builder = Pbmethod.ListCommonVector.newBuilder();
        JSONArray arr = JSONArray.fromObject(logs);
        for (int i = arr.size() - 1; i >= 0; i--) {
            JSONObject obj = arr.getJSONObject(i);
            int win = obj.containsKey("win") ? obj.getInt("win") : 1;
            long timePass = (System.currentTimeMillis() - obj.getLong("time")) / 1000;
            int atkId = obj.containsKey("atkId") ? obj.getInt("atkId") : 0;
            builder.addAVector(Pbmethod.CommonVector.newBuilder().addAString(obj.getString("name"))
                    .addALong(obj.getLong("userId")).addALong(obj.getLong("battleId")).addALong(obj.getLong("avatarType"))
                    .addALong(obj.getLong("avatar")).addALong(obj.getLong("level")).addALong(obj.getLong("point")).addALong(timePass)
                    .addALong(win).addALong(atkId));
        }
        return builder.build();
    }

    public void addLog(int atkId, UserEntity user, int point, int battleId, boolean isWin) {
        JSONObject obj = new JSONObject();
        obj.put("atkId", atkId);
        obj.put("userId", user.getId());
        obj.put("name", user.getName());
        obj.put("avatarType", user.getAvatarType());
        obj.put("avatar", user.getAvatar());
        obj.put("level", user.getLevel());
        obj.put("point", point);
        obj.put("battleId", battleId);
        obj.put("time", System.currentTimeMillis());
        obj.put("win", isWin ? 1 : 0);
        JSONArray arr = JSONArray.fromObject(logs);
        arr.add(obj);
        while (arr.size() > 10) {
            arr.remove(0);
        }
        logs = arr.toString();
    }

    public boolean canRevenge(int userId) {
        JSONArray arr = JSONArray.fromObject(logs);
        for (int i = 0; i < arr.size(); i++) {
            JSONObject obj = arr.getJSONObject(i);
            if (obj.getInt("userId") == userId && obj.getInt("point") < 0) {
                return true;
            }
        }
        return false;
    }

    public void sendReward(UserInt uInt) {
        if (lastSeasonReceive == 0 && lastSeasonRank >= 0) { // daily reward
            if (DBJPA.update("user_arena_trial", Arrays.asList("last_season_receive", 1), Arrays.asList("user_id", userId))) {
                List<Long> aBonus = CfgArenaTrial.getSeasonReward(lastSeasonRank);
                Actions.save(serverId, userId, "arena_trial", "mail_season", "rank", lastSeasonRank, "bonus", new Gson().toJson(aBonus));
                if (aBonus != null) {
                    String title = Lang.getTitle("title_arena_trial_season");
                    String body = Lang.getTitle("content_arena_trial_season");
//                    String title = Lang.instance().isVi() ? "Phần thưởng liên đấu mùa (%s)" : "Grand Arena Session Reward";
//                    String body = Lang.instance().isVi() ? "Chúc mừng bạn đạt hạng %s trong liên đấu" : "Reward for rank %s";
//                    DBJPA2.rawSQL(DBHelper.sqlMail(userId,
//                            String.format(title, CfgArenaTrial.isOpen() ? CfgArenaTrial.getEventId() - 1 : CfgArenaTrial.getEventId()),
//                            String.format(body, lastSeasonRank), aBonus.toString()));
                    MailCreatorCache.sendMail(UserMailEntity.builder().userId(userId)
                            .title(String.format(title, CfgArenaTrial.isOpen() ? CfgArenaTrial.getEventId() - 1 : CfgArenaTrial.getEventId()))
                            .message(String.format(body, lastSeasonRank))
                            .bonus(aBonus.toString())
                            .build());
                    // đã gửi quà mùa này
                    uInt.setValue(UserInt.AWARD_ARENA_TRIAL, CfgArenaTrial.getEventId());
                    uInt.update(userId);
                }
            }
        }
    }

    public void updateNotify(int value) {
        DBJPA.update("user_arena_trial", Arrays.asList("def_notify", value), Arrays.asList("user_id", userId));
        defNotify = value;
    }
}
