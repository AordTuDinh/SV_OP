package monster.dao.mapping;

import com.google.gson.JsonArray;
import grep.database.DBJPA;
import grep.helper.DateTime;
import grep.helper.GsonUtil;
import grep.helper.StringHelper;
import grep.log.Logs;
import lombok.Data;
import monster.cache.memcached.MCache;
import monster.config.CfgClan;
import monster.config.CfgClanFire;
import monster.config.lang.Lang;
import monster.config.penum.ChatType;
import monster.config.penum.ClanPosition;
import monster.controller.AHandler;
import monster.dao.ClanDAO;
import monster.object.ChatObject;
import monster.object.MyUser;
import monster.service.monitor.ChatMonitor;
import monster.service.monitor.ClanMonitor;
import monster.service.monitor.UserOnline;
import monster.service.user.Actions;
import net.sf.json.JSONArray;
import protocol.Pbmethod;

import javax.persistence.*;
import java.util.*;
import java.util.stream.Collectors;

@Entity
@Table(name = "clan")
@Data
public class ClanEntity implements java.io.Serializable {

    public static List<Integer> CLAN_RULE = Arrays.asList(ClanPosition.LEADER.value, ClanPosition.CO_LEADER.value);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    private String name;
    private String master;
    private String masterName;
    private int masterId, avatar;
    private String activityLog;
    private int level = 1, server;
    private long exp = 0;
    private int trophy;
    private int joinRule = 1;
    private int joinTrophy = 0;
    private Date dateCreated = new Date();
    private int point, flag;
    private int soul, raidLevel = 1;
    private int millLevel = 1, millDonate;
    private String fireDate;

    @Column(name = "\"status\"")
    private String status;

    @Column(name = "\"clan_rank\"")
    private int rank;

    @Column(name = "\"member\"")
    private int member = 1;

    public ClanEntity() {
    }

    public ClanEntity(String name, UserEntity user, String status, int avatar) {
        this.name = name;
        this.master = user.getUsername();
        this.masterName = user.getName();
        this.masterId = user.getId();
        this.status = status;
        JsonArray arr = new JsonArray();

        arr.add(String.format(Lang.instance().get(Lang.clan_message_1), user.getName(), name));
        this.activityLog = arr.toString();
        this.avatar = avatar;
        this.trophy = user.getLevel();
    }

    public synchronized void addExp(int addExp) {
        exp += addExp;
        while (level < CfgClan.MAX_LEVEL && exp >= CfgClan.config.exp[level]) {
            exp -= CfgClan.config.exp[level];
            level++;
        }
        DBJPA.update("clan", Arrays.asList("level", level, "exp", exp), Arrays.asList("id", id));
    }

    public synchronized void addMillDonate(int gold) {
        millDonate += gold;
        while (millLevel < CfgClan.config.mill.upgradeCost.length && millDonate >= CfgClan.config.mill.upgradeCost[millLevel]) {
            millDonate -= CfgClan.config.mill.upgradeCost[millLevel];
            millLevel++;
        }
    }

    public synchronized void kick(AHandler handler, String kickName, UserEntity user) {
        if (new ClanDAO().removeMember(this, user, true) == 0) {
            addMember(-1);
            handler.addResponse(null);
            try {
                MyUser _tmp = UserOnline.getMyUserFromUsername(user.getUsername());
                if (_tmp != null) {
                    UserEntity _u = _tmp.getUser();
                    _u.setClan(0);
                    _u.setClanName("");
                    _u.setClanPosition(0);
                }
            } catch (Exception ex) {
//                    ex.printStackTrace();
            }
            addClanLog(String.format(Lang.instance().get(Lang.clan_message_2), kickName, user.getName()));
//            addChat(user, ChatObject.MSG_RED, CfgMsgTemplate.tplClanKick(kickName, user.getName()));
            Actions.save(user, Actions.GCLAN, Actions.DKICK, "id", id,
                    "userId", user.getId(), "member", member);

            Integer numberKick = MCache.getInstance().getInt(DateTime.getDateyyyyMMdd(new Date()) + "clan" + id);
            if (numberKick == null) numberKick = 1;
            else numberKick++;
            MCache.getInstance().set(DateTime.getDateyyyyMMdd(new Date()) + "clan" + id, numberKick);
        } else {
            handler.addErrResponse();
        }
    }

    public synchronized boolean joinUser(UserEntity user) {
        int ret = new ClanDAO().acceptMemberReq(this, user);
        if (ret == 0) {
            // get session from username
            addMember(1);
            addClanLog(String.format(Lang.instance().get(Lang.clan_message_3), user.getName()));
            try {
                MyUser _tmp = UserOnline.getMyUserFromUsername(user.getUsername());
                if (_tmp != null) {
                    UserEntity _u = _tmp.getUser();
                    if (_u.getServer() == server) {
                        _u.setClanPosition(0);
                        _u.setClan(id);
                        _u.setClanName(name);
                    }
                }
            } catch (Exception ex) {
            }
            Actions.save(user, Actions.GCLAN, Actions.DAREQ,
                    "id", id, "userId", user.getId(), "member", member);
            return true;
        }
        return false;
    }

    public synchronized void leaveClan(AHandler handler, UserEntity user) {
        int result = new ClanDAO().removeMember(this, user, false);
        if (result != 0) {
            handler.addErrResponse();
            return;
        }
        addMember(-1);

        handler.addResponse(null);
        // addChat(user, ChatObject.MSG_RED, CfgMsgTemplate.tplClanLeave(user.getName()));
        addClanLog(String.format(Lang.instance().get(Lang.clan_message_4), user.getName()));
        Actions.save(user, Actions.GCLAN, Actions.DLEAVE, "id", id, "member", member);
        if (member == 0) {
            DBJPA.rawSQL("delete from clan where id=" + id,
                    "update user set clan=0, clan_name='', clan_position='' where clan=" + id);
            Actions.save(user, Actions.GCLAN, Actions.DDESTROY, "id", id, "member", "0");
            ClanMonitor.destroyClan(this);
        }
    }

    public synchronized String setPosition(MyUser mUser, int promoteId, int newPosition) {
        UserEntity promoteUser = getUser(promoteId);
        if (promoteUser == null) {
            return Lang.instance().get(Lang.clan_message_5);
        }
        if (mUser.getUser().getClanPosition() <= promoteUser.getClanPosition()) {
            return Lang.instance().get(Lang.clan_message_6);
        }
        if (mUser.getUser().getClanPosition() < newPosition) {
            return Lang.instance().get(Lang.clan_message_7);
        }
        if (newPosition == ClanPosition.LEADER.value && System.currentTimeMillis() - promoteUser.getLastAction() >= DateTime.DAY_MILLI_SECOND * 5) {
            return Lang.instance().get(Lang.clan_message_8);
        }
        int myPosition = newPosition == ClanPosition.LEADER.value ? ClanPosition.CO_LEADER.value : -1;
        if (new ClanDAO().promote(mUser.getUser().getId(), myPosition, promoteUser, newPosition)) {
            int oldPosition = promoteUser.getClanPosition();
            promoteUser.setClanPosition(newPosition);
            addPositionMsg(mUser.getUser().getName(), promoteUser, newPosition > oldPosition);
            if (myPosition > -1) {
                mUser.getUser().setClanPosition(myPosition);
                addPositionMsg(mUser.getUser().getName(), mUser.getUser(), false);
            }
            if (ClanPosition.isLeader(newPosition)) {
                masterId = promoteUser.getId();
                masterName = promoteUser.getName();
                master = promoteUser.getUsername();
            }
            //updateClanActivityLog();
            Actions.save(mUser.getUser(), Actions.GCLAN, "position", "clanId", String.valueOf(id),
                    "oldPos", String.valueOf(oldPosition), "newPos", String.valueOf(newPosition), "userId", String.valueOf(promoteId));
            MyUser mPromoteUser = UserOnline.getMyUserFromUsername(promoteUser.getUsername());
            if (mPromoteUser != null) mPromoteUser.getUser().setClanPosition(newPosition);
            return "";
        }
        return mUser.getLang().get(Lang.err_system_down);
    }

    void addPositionMsg(String name, UserEntity user, boolean isPromote) {
        if (isPromote) {
            addClanLog(String.format(Lang.instance().get(Lang.clan_message_9), user.getName(), ClanPosition.getName(user.getClanPosition()), name));
            // addChat(user, ChatObject.MSG_GREEN, String.format("<color='#FFFF00'><b>%s</b></color> vừa được bổ nhiệm làm <color='#FFFF00'><b>%s</b></color> bởi <color='#FFFF00'><b>%s</b></color>", user.getName(), ClanPosition.getName(user.getClanPosition()), name));
        } else {
            addClanLog(String.format(Lang.instance().get(Lang.clan_message_10), user.getName(), ClanPosition.getName(user.getClanPosition()), name));
            // addChat(user, ChatObject.MSG_RED, String.format("<color='#FFFF00'><b>%s</b></color> vừa giáng chức làm <color='#FFFF00'><b>%s</b></color> bởi <color='#FFFF00'><b>%s</b></color>", user.getName(), ClanPosition.getName(user.getClanPosition()), name));
        }
    }

    synchronized void addMember(int value) {
        member += value;
        dbUpdateNumberMember();
    }

    UserEntity getUser(int userId) {
        return (UserEntity) DBJPA.getUnique("user", UserEntity.class, "id", userId, "clan", id);
    }

    void dbUpdateNumberMember() {
        DBJPA.update("clan", Arrays.asList("member", String.valueOf(member)), Arrays.asList("id", String.valueOf(id)));
    }

    void updateClanActivityLog() {
        DBJPA.update("clan", Arrays.asList("activity_log", activityLog), Arrays.asList("id", String.valueOf(id)));
    }

    public void addClanLog(String msg) {
        JSONArray arr = JSONArray.fromObject(activityLog);
        arr.add(String.format("%s_%s", System.currentTimeMillis(), msg));
        if (arr.size() > 10) {
            arr.remove(0);
        }
        activityLog = arr.toString();
        updateClanActivityLog();
    }

    /* Clan Chat Where to cache */
    @Transient
    ChatMonitor chatMan;

    public long getLastChat() {
        return chatMan.getLastChat();
    }

    public List<ChatObject> getAChat() {
        return chatMan.getAChat();
    }

    public void initChat() {
        chatMan = new ChatMonitor("clanChat:" + id).setType(ChatType.CLAN);
    }

    public protocol.Pbmethod.ChatHistory getChatHistory(long reqTime) {
        return chatMan.getChatHistory(reqTime);
    }

    public void addChat(ChatObject chatObj) {
        if (chatMan != null) chatMan.addChat(chatObj);
    }

    public void addChat(UserEntity user, int msgType, String msg, int vip) {
        if (chatMan != null) chatMan.addChat(new ChatObject(user, vip, msg, msgType));
    }

    public void addChat(UserEntity user, Pbmethod.PbTeamHeroInfo.Builder pbTeamHero, int vip) {
        if (chatMan != null) chatMan.addChat(new ChatObject(user, vip, pbTeamHero));
    }

    public Pbmethod.ClanInfor.Builder protoClan() {
        Pbmethod.ClanInfor.Builder builder = Pbmethod.ClanInfor.newBuilder();
        JsonArray arr = GsonUtil.parseJsonArray(activityLog);
        for (int i = arr.size() - 1; i >= 0; i--) {
            builder.addActivityLog(arr.get(i).getAsString());
        }

        List<UserEntity> aUser = new ClanDAO().getListMember(id);

        {
            UserEntity uLeader = aUser.stream().filter(user -> user.getClanPosition() == ClanPosition.LEADER.value).findFirst().orElse(null);
            if (uLeader == null || System.currentTimeMillis() - uLeader.getLastAction() > DateTime.DAY_MILLI_SECOND * 5) { // Không hoạt động trên 5 ngày
                UserEntity uCoLeader = aUser.stream().filter(user -> user.getClanPosition() == ClanPosition.CO_LEADER.value && System.currentTimeMillis() - user.getLastAction() < DateTime.DAY_MILLI_SECOND * 5).findFirst().orElse(null);
                UserEntity uElder = aUser.stream().filter(user -> user.getClanPosition() == ClanPosition.ELDER.value && System.currentTimeMillis() - user.getLastAction() < DateTime.DAY_MILLI_SECOND * 5).findFirst().orElse(null);
                UserEntity uMember = aUser.stream().filter(user -> user.getClanPosition() == ClanPosition.MEMBER.value && System.currentTimeMillis() - user.getLastAction() < DateTime.DAY_MILLI_SECOND * 5).findFirst().orElse(null);

                UserEntity changePosition = uCoLeader;
                if (changePosition == null) changePosition = uElder;
                if (changePosition == null) changePosition = uMember;

                if (changePosition != null && new ClanDAO().promote(uLeader == null ? 0 : uLeader.getId(), ClanPosition.CO_LEADER.value, changePosition, ClanPosition.LEADER.value)) {
                    if (uLeader != null) uLeader.setClanPosition(ClanPosition.CO_LEADER.value);
                    String leaderName = uLeader == null ? "" : uLeader.getName();
                    changePosition.setClanPosition(ClanPosition.LEADER.value);
                    addClanLog(String.format(Lang.instance().get(Lang.clan_message_11), changePosition.getName(), ClanPosition.getName(changePosition.getClanPosition()), leaderName));
                    addChat(changePosition, ChatObject.MSG, String.format(Lang.instance().get(Lang.clan_message_11), changePosition.getName(), ClanPosition.getName(changePosition.getClanPosition()), leaderName), 0);
                }
            }
        }
        for (UserEntity user : aUser) {
            builder.addMember(user.protoClanMember());
        }

        // Update average power top 10
        if (aUser.size() >= 10) {
            aUser.sort(Comparator.comparing(UserEntity::getRealPower).reversed());
            int totalPower = 0;
            for (int i = 0; i < 10; i++) totalPower += aUser.get(i).getRealPower();
            DBJPA.update("update clan set attack_power=" + totalPower + " where id=" + id);
        }

        if (member != aUser.size()) {
            Logs.warn(String.format("fixMember %s %s %s", id, member, aUser.size()));
            setMember(aUser.size());
            DBJPA.update("clan", Arrays.asList("`member`", aUser.size()), Arrays.asList("id", id));
        }

        builder.setId(id).setName(name);
        builder.setOwner(masterName);
        builder.setNumberMember(member);
        builder.setMaxMember(CfgClan.getMaxMember(level));
        builder.setTrophy(trophy).setJoinRule(joinRule).setJoinTrophy(joinTrophy);
        builder.setLevel(level).setExp(level == CfgClan.MAX_LEVEL ? 0 : exp).setMaxExp(CfgClan.config.getMaxExp(level));

        builder.setAvatar(avatar);
        builder.setStatus(status);

        return builder;
    }

    public void countUnreadMsg(MyUser _user, List<Integer> aCount) {
//        int support = 0, count = 0;
//        if (!aChat.isEmpty() && _user.getLastReqClanChat() < aChat.get(aChat.size() - 1).getTime()) {
//            for (int i = aChat.size() - 1; i > 0; i--) {
//                ChatObject obj = aChat.get(i);
//                if (_user.getLastReqClanChat() < obj.getTime()) {
//                    count++;
//                    if (obj.getMsgType() == ChatObject.REQ_TROOP) support = 1;
//                } else {
//                    break;
//                }
//                if (count == 50) break;
//            }
//        }
//        aCount.add(count);
//        aCount.add(support);
    }

    //region Clan Req
    @Transient
    private List<ClanReqEntity> aReq;
    @Transient
    private Object lockObj = new Object();

    public List<ClanReqEntity> getAReq() {
        synchronized (lockObj) {
            if (aReq == null) {
                aReq = DBJPA.getList("clan_req", Arrays.asList("clan_id", id), "order by date_created desc", ClanReqEntity.class);
            }
            List<Integer> removeIds = new ArrayList<>();
            Calendar ca = Calendar.getInstance();
            ca.add(Calendar.DATE, -1);
            for (int i = aReq.size() - 1; i >= 0; i--) {
                if (aReq.get(i).getDateCreated().before(ca.getTime())) {
                    removeIds.add(aReq.get(i).getUserId());
                    aReq.remove(i);
                } else break;
            }
            if (!removeIds.isEmpty()) {
                String strIds = removeIds.stream().map(value -> String.valueOf(value)).collect(Collectors.joining(","));
                DBJPA.rawSQL(String.format("delete from clan_req where clan_id=%s and user_id in (%s)", id, strIds));
            }
        }
        return aReq;
    }

    public void removeRequest(int userId) {
        List<ClanReqEntity> aReq = getAReq();
        synchronized (lockObj) {
            for (int i = aReq.size() - 1; i >= 0; i--) {
                if (aReq.get(i).getUserId() == userId) aReq.remove(i);
            }
        }
    }
    //endregion

    //region pray for fire
    @Transient
    ClanFireEntity fire;
    @Transient
    Date dateStartFire;

    public synchronized ClanFireEntity getFire() {
        if (StringHelper.isEmpty(fireDate)) { // lần đầu tham gia sự kiện
            String tmp = DateTime.getDateyyyyMMdd(new Date());
            if (DBJPA.update("clan", Arrays.asList("fire_date", tmp), Arrays.asList("id", id))) {
                fireDate = tmp;
            }
        }
        if (dateStartFire == null) {
            try {
                dateStartFire = DateTime.get_yyyyMMdd().parse(fireDate);
            } catch (Exception ex) {
                Logs.error(ex);
            }
        }

        String startEvent = CfgClanFire.getStartEvent(dateStartFire);
        if (fire == null || !fire.getEventId().equals(startEvent)) {
            fire = new ClanDAO().getFire(id, startEvent);
        }
        if (fire != null && !fire.isSendLastBonus()) {
            fire.sendBonus(name);
        }
        return fire;
    }

    public synchronized void fireAttack(AHandler handler, MyUser mUser, UserClanEntity userClan, List<Long> heroIds) {
        ClanFireEntity fire = getFire();
        if (fire == null) handler.addErrResponse();
        else {
            fire.attack(handler, mUser, userClan, heroIds, this);
            getFire(); // check send bonus
        }
    }
    //endregion

    //region Raid
    @Transient
    ClanRaidEntity raid;

    public synchronized ClanRaidEntity getRaid() {
        if (raid == null) {
            raid = new ClanDAO().getClanRaid(id, raidLevel <= 60 ? raidLevel : 61);
        }
        if (raid != null && raidLevel <= 60 && raid.isAllMonsterDie()) {
            if (raid.sendBonus(name)) {
                if (++raidLevel <= 61) raid = new ClanDAO().getClanRaid(id, raidLevel);
            } else raid = null;
        }
        return raid;
    }

    public synchronized void raidAttack(AHandler handler, MyUser mUser, UserClanEntity userClan, List<Long> heroIds) {
        ClanRaidEntity raid = getRaid();
        if (raid == null) handler.addErrResponse();
        else {
            raid.attack(handler, mUser, userClan, heroIds, this);
            getRaid(); // check send bonus
        }
    }
    //endregion

    //region Database
    public void deleteRequest(int userId) {
        removeRequest(userId);
        DBJPA.delete("clan_req", "clan_id", id, "user_id", userId);
    }

    public boolean hasClanRequest() {
        List<ClanReqEntity> aReq = getAReq();
        return aReq != null && aReq.size() > 0;
    }
    //endregion
}
