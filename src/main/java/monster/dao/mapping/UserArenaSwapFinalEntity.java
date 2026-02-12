package monster.dao.mapping;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import monster.config.CfgCluster;
import monster.service.monitor.ClanMonitor;
import monster.service.monitor.UserOnline;
import protocol.Pbmethod;

import javax.persistence.*;
import java.util.Date;

@Entity
@Table(name = "user_arena_swap_final")
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Data
public class UserArenaSwapFinalEntity implements java.io.Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    private int eventId, cluster;
    @Builder.Default
    private int eventRound = 1;
    private int userId1, userId2;
    private int win1, win2, battleId;
    private long number;
    @Builder.Default
    private Date dateCreated = new Date(), dateModified = new Date();

    public int getWinUserId() {
        if (win1 > win2) return userId1;
        return userId2;
    }

    public int getLooseUserId() {
        if (win1 > win2) return userId2;
        return userId1;
    }

    public Pbmethod.CommonVector.Builder toProtoFinal() {
        Pbmethod.CommonVector.Builder builder = Pbmethod.CommonVector.newBuilder();
        UserEntity user1 = UserOnline.getDbUser(userId1);
        UserEntity user2 = UserOnline.getDbUser(userId2);
        ClanEntity clan1 = user1.getClan() > 0 ? ClanMonitor.getClan(user1.getClan()) : null;
        ClanEntity clan2 = user2.getClan() > 0 ? ClanMonitor.getClan(user2.getClan()) : null;
        builder.addALong(battleId);
        builder.addALong(userId1).addALong(CfgCluster.getShowServer(user1.getServer())).addALong(user1.getAvatarType()).addALong(user1.getAvatar()).addALong(user1.getLevel()).addALong(win1);
        builder.addALong(userId2).addALong(CfgCluster.getShowServer(user2.getServer())).addALong(user2.getAvatarType()).addALong(user2.getAvatar()).addALong(user2.getLevel()).addALong(win2);
        builder.addAString(user1.getName()).addAString(clan1 == null ? "" : clan1.getName());
        builder.addAString(user2.getName()).addAString(clan2 == null ? "" : clan2.getName());
        return builder;
    }

    public Pbmethod.CommonVector.Builder toProtoFinalFake() {
        Pbmethod.CommonVector.Builder builder = Pbmethod.CommonVector.newBuilder();
        UserEntity user1 = UserOnline.getDbUser(userId1);
        UserEntity user2 = UserOnline.getDbUser(userId2);
        ClanEntity clan1 = user1.getClan() > 0 ? ClanMonitor.getClan(user1.getClan()) : null;
        ClanEntity clan2 = user2.getClan() > 0 ? ClanMonitor.getClan(user2.getClan()) : null;
        builder.addALong(0);
        builder.addALong(userId1).addALong(CfgCluster.getShowServer(user1.getServer())).addALong(user1.getAvatarType()).addALong(user1.getAvatar()).addALong(user1.getLevel()).addALong(win1);
        builder.addALong(userId2).addALong(CfgCluster.getShowServer(user2.getServer())).addALong(user2.getAvatarType()).addALong(user2.getAvatar()).addALong(user2.getLevel()).addALong(win2);
        builder.addAString(user1.getName()).addAString(clan1 == null ? "" : clan1.getName());
        builder.addAString(user2.getName()).addAString(clan2 == null ? "" : clan2.getName());
        return builder;
    }

}
