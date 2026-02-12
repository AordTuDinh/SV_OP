package monster.dao.mapping;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonPrimitive;
import grep.database.DBJPA;
import grep.database.DBJPA2;
import grep.helper.DateTime;
import grep.helper.GsonUtil;
import lombok.Data;
import lombok.NoArgsConstructor;
import monster.config.CfgArenaCrystal;
import monster.config.lang.Lang;
import monster.object.BattleTeam;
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
@Table(name = "user_arena_crystal")
@Data
@NoArgsConstructor
public class UserArenaCrystalEntity implements java.io.Serializable {

    @Id
    private int userId;
    private int serverId;
    private int point = 1000, defNotify = 0, lastPoint;
    private int dailyRank = -1, lastSeasonRank = -1;
    private int dailyReceive = 1, lastSeasonReceive = 1;
    private int isTeamNull = 1;
    private long power;
    String dailyFree = "[]";
    String defTeam, logs = "[]";
    Date datePoint = new Date();

    public UserArenaCrystalEntity(int userId, int serverId) {
        this.userId = userId;
        this.serverId = serverId;
    }

    public void addFreeAtk(int value) {
        String curDate = DateTime.getDateyyyyMMdd(new Date());
        if (dailyFree == null || dailyFree.length() < 5) dailyFree = String.format("[%s,%s]", curDate, 0);

        JsonArray jsonArr = GsonUtil.parseJsonArray(dailyFree);
        if (!jsonArr.get(0).getAsString().equals(curDate)) dailyFree = String.format("[%s,%s]", curDate, 0);

        int curAtk = jsonArr.get(1).getAsInt();
        jsonArr.set(1, new JsonPrimitive(curAtk + value));
        dailyFree = jsonArr.toString();
    }

    public boolean isFreeAtk() {
//        String curDate = DateTime.getDateyyyyMMdd(new Date());
//        if (dailyFree == null || dailyFree.length() < 5) dailyFree = String.format("[%s,%s]", curDate, 0);
//
//        JsonArray jsonArr = GsonUtil.parseJsonArray(dailyFree);
//        if (!jsonArr.get(0).getAsString().equals(curDate)) {
//            dailyFree = String.format("[%s,%s]", curDate, 0);
//            return true;
//        }
//        return jsonArr.get(1).getAsInt() < 2;
        return false;
    }

    public BattleTeam getDefTeamEntity() {
        return new Gson().fromJson(defTeam, BattleTeam.class);
    }

    public synchronized int addPoint(int value) {
        if (value != 0) datePoint = new Date();
        point += value;
        if (point < 0) {
            value += point;
            point = 0;
        }
        return value;
    }

    public protocol.Pbmethod.ListCommonVector toLogProto() {
        protocol.Pbmethod.ListCommonVector.Builder builder = protocol.Pbmethod.ListCommonVector.newBuilder();
        JSONArray arr = JSONArray.fromObject(logs);
        for (int i = arr.size() - 1; i >= 0; i--) {
            JSONObject obj = arr.getJSONObject(i);
            int win = obj.containsKey("win") ? obj.getInt("win") : 1;
            long timePass = (System.currentTimeMillis() - obj.getLong("time")) / 1000;
            int atkId = obj.containsKey("atkId") ? obj.getInt("atkId") : 0;
            builder.addAVector(Pbmethod.CommonVector.newBuilder().addAString(obj.getString("name"))
                    .addALong(obj.getLong("userId")).addALong(obj.getLong("battleId"))
                    .addALong(obj.getLong("avatarType")).addALong(obj.getLong("avatar"))
                    .addALong(obj.getLong("level")).addALong(obj.getLong("point")).addALong(timePass)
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
        obj.put("win", isWin ? 1 : 0);
        obj.put("time", System.currentTimeMillis());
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

    public void sendReward() {
        if (dailyReceive == 0 && dailyRank >= 0) { // daily reward
            if (DBJPA.update("user_arena_crystal", Arrays.asList("daily_receive", 1), Arrays.asList("user_id", userId))) {
                List<Long> aBonus = CfgArenaCrystal.getDailyReward(dailyRank);
                Actions.save(serverId, userId, "arena_crystal", "mail_daily", "rank", dailyRank, "bonus", new Gson().toJson(aBonus));
                if (aBonus != null) {
                    String title = Lang.getTitle("title_arena_crystal");
                    String body = Lang.getTitle("content_arena_crystal");
//                    String title = Lang.instance().isVi() ? "Phần thưởng thách đấu ngày (%s)" : "Arena Daily Reward (%s)";
//                    String body = Lang.instance().isVi() ? "Chúc mừng bạn đạt hạng %s trong thách đấu" : "Reward for %s point";
//                    DBJPA2.rawSQL(DBHelper.sqlMail(userId, String.format(title, CfgArenaCrystal.getEventId()),
//                            String.format(body, (dailyRank == 0 ? "3000++" : dailyRank)), aBonus.toString()));
                    MailCreatorCache.sendMail(UserMailEntity.builder().userId(userId)
                            .title(String.format(title, CfgArenaCrystal.getEventId()))
                            .message(String.format(body, (dailyRank == 0 ? "3000++" : dailyRank)))
                            .bonus(aBonus.toString())
                            .build());
                }
            }
        }
        if (lastSeasonReceive == 0 && lastSeasonRank >= 0) { // daily reward
            if (DBJPA.update("user_arena_crystal", Arrays.asList("last_season_receive", 1), Arrays.asList("user_id", userId))) {
                List<Long> aBonus = CfgArenaCrystal.getSeasonReward(lastSeasonRank);
                Actions.save(serverId, userId, "arena_crystal", "mail_season", "rank", lastSeasonRank, "bonus", new Gson().toJson(aBonus));
                if (aBonus != null) {
                    String title = Lang.getTitle("title_arena_crystal_season");
                    String body = Lang.getTitle("content_arena_crystal_season");
//                    String title = Lang.instance().isVi() ? "Phần thưởng thách đấu mùa (%s)" : "Arena Session Reward (%s)";
//                    String body = Lang.instance().isVi() ? "Chúc mừng bạn đạt hạng %s trong thách đấu" : "Reward for rank %s";
//                    DBJPA2.rawSQL(DBHelper.sqlMail(userId, String.format(title, CfgArenaCrystal.getEventId() - 1),
//                            String.format(body, (lastSeasonRank == 0 ? "3000++" : lastSeasonRank)), aBonus.toString()));
                    MailCreatorCache.sendMail(UserMailEntity.builder().userId(userId)
                            .title(String.format(title, CfgArenaCrystal.getEventId() - 1))
                            .message(String.format(body, (lastSeasonRank == 0 ? "3000++" : lastSeasonRank)))
                            .bonus(aBonus.toString())
                            .build());
                }
            }
        }
    }

    public void updateNotify(int value) {
        DBJPA.update("user_arena_crystal", Arrays.asList("def_notify", value), Arrays.asList("user_id", userId));
        defNotify = value;
    }
}
