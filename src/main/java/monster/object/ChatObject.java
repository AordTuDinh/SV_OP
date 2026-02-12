package monster.object;

import lombok.Data;
import monster.config.CfgCluster;
import monster.config.CfgServer;
import monster.dao.mapping.ClanEntity;
import monster.dao.mapping.UserEntity;
import monster.service.monitor.ClanMonitor;
import monster.service.monitor.UserOnline;
import protocol.Pbmethod;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Data
public class ChatObject implements Serializable {
    public static final int MSG = 0;
    public static final int SHOW_HERO = 1, CLAN_RECRUIT = 2, SHARE_BATTLE = 3;
    public static final int DELETE_MSG = 1000;

    String name, msg, username;
    int msgType, userId, id, clanId, level, clanIcon, avatar, avatarType;
    int battleId;
    long time;
    List<Integer> removeIds;
    Pbmethod.PbTeamHeroInfo.Builder pbHero;

    int getNewId() {
        return (int) (System.currentTimeMillis() / 1000);
    }

    public ChatObject(UserEntity user, int vip, String msg, int msgType) {
        init(user, vip, msg, msgType);
    }

    public ChatObject(UserEntity user, int vip, String msg) {
        init(user, vip, msg, 0);
    }

    public ChatObject(UserEntity user, int vip, Pbmethod.PbTeamHeroInfo.Builder pbHero) {
        init(user, vip, "", SHOW_HERO);
        this.pbHero = pbHero;
    }

    public ChatObject(UserEntity user, int vip, int battleId, String title) {
        init(user, vip, title, SHARE_BATTLE);
        this.battleId = battleId;
    }

    void init(UserEntity user, int vip, String msg, int msgType) {
        this.id = getNewId();
        this.level = user.getLevel();
        this.userId = user.getId();
        this.username = user.getUsername();
        this.msg = formatChat(msg);
        this.time = System.currentTimeMillis();
        this.clanId = user.getClan();
        this.avatar = user.getAvatar();
        this.avatarType = user.getAvatarType();
        this.msgType = msgType;
        int showServer = user.getServer() >= 4 ? user.getServer() - 3 : user.getServer();
        if (user.getMainId() == 1923157) {
            this.name = String.format("<color='#fc0303'>%s</color>", user.getName());
        } else {
            if (vip >= 2)
                this.name = String.format("s%s - %s <color='#fffc00'>VIP%s</color>", showServer, user.getName(), vip);
            else this.name = String.format("s%s - %s", showServer, user.getName());
        }

        if (msgType == CLAN_RECRUIT) {
            ClanEntity clan = ClanMonitor.getClan(clanId);
            if (clan != null) {
                this.msg = String.format("[ LV.%s %s ] ", clan.getLevel(), clan.getName()) + this.msg;
            }
        }
    }

    public ChatObject(List<Integer> removeIds) {
        this.id = getNewId();
        this.removeIds = new ArrayList<>(removeIds);
        this.msgType = DELETE_MSG;
        this.time = System.currentTimeMillis();
    }

    public protocol.Pbmethod.ChatMsg.Builder toProto() {
        protocol.Pbmethod.ChatMsg.Builder tmp = protocol.Pbmethod.ChatMsg.newBuilder();
        tmp.setMsgId(id);
        tmp.setReqTime(time);
        tmp.setType(msgType);
        if (removeIds != null) tmp.addAllRemoveIds(removeIds);
        else if (msgType == SHARE_BATTLE) {
            tmp.setInfo(Pbmethod.CommonVector.newBuilder().addALong(battleId).build());
            tmp.setMessage(msg);
        } else if (msgType == SHOW_HERO) {
            tmp.setHero(pbHero);
        } else {
            tmp.setMessage(msg);
        }
        Pbmethod.PbUser.Builder pbUser = Pbmethod.PbUser.newBuilder();
        pbUser.setName(name).setId(userId).addAvatar(avatarType).addAvatar(avatar).setLevel(level);

        UserEntity user = UserOnline.getDbUser(userId);
        if (user != null) {
            pbUser.setUsername(String.format("<color='#03850F'>[s%s] %s</color>", CfgCluster.getShowServer(user.getServer()), user.getName()));
        }

        ClanEntity clan = ClanMonitor.getClan(clanId);
        if (clan != null)
            pbUser.setClanInfo(Pbmethod.CommonVector.newBuilder().addALong(clan.getId()).addALong(0).addALong(clan.getMember())
                    .addAString(clan.getName()).build());
//            for (int i = 0; i < 5; i++) {
//                pbUser.addTeam(1).addTeam(2).addTeam(3);
//            }
        tmp.setUser(pbUser);
        return tmp;
    }

    private String formatChat(String msg) {
        msg = msg.replaceAll("\r", "");
        String[] tmp = msg.split("\n");
        int size = tmp.length < 3 ? tmp.length : 3;
        String output = tmp[0].trim();
        for (int i = 1; i < size; i++) {
            output += "\n" + tmp[i].trim();
        }
        return output;
    }
}
