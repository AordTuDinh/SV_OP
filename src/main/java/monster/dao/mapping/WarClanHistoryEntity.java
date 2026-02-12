package monster.dao.mapping;

import lombok.Data;
import lombok.NoArgsConstructor;
import monster.service.monitor.ClanMonitor;
import protocol.Pbmethod;

import javax.persistence.*;
import java.io.Serializable;
import java.util.Date;

@Entity
@Table(name = "war_clan_history")
@Data
@NoArgsConstructor
public class WarClanHistoryEntity implements Serializable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    private int clanId, warId;
    private int serverId;
    private int oppId;
    private int oppServerId;
    private int flag;
    private int oppFlag;
    private String clanName;
    private String oppName;
    private int result;
    private Date dateCreated = new Date();

    public WarClanHistoryEntity(int warId, int clanId, int serverId, int oppId, int oppServerId, String clanName, String oppName, int flag, int oppFlag) {
        this.warId = warId;
        this.clanId = clanId;
        this.serverId = serverId;
        this.oppId = oppId;
        this.oppServerId = oppServerId;
        this.clanName = clanName;
        this.oppName = oppName;
        this.flag = flag;
        this.oppFlag = oppFlag;
    }

    public Pbmethod.CommonVector.Builder toProto(int mainClanId) {
        Pbmethod.CommonVector.Builder builder = Pbmethod.CommonVector.newBuilder();

        if (clanId == mainClanId) {
            builder.addAString(clanName).addAString(oppName);
            builder.addALong(result == 2 ? 1 : 0).addALong(flag).addALong(oppFlag)
                    .addALong(ClanMonitor.getClan(clanId).getAvatar()).addALong(ClanMonitor.getClan(oppId) == null ? 0 : ClanMonitor.getClan(oppId).getAvatar());
        } else {
            builder.addAString(oppName).addAString(clanName);
            builder.addALong(result == 2 ? 0 : 1).addALong(oppFlag).addALong(flag)
                    .addALong(ClanMonitor.getClan(oppId) == null ? 0 : ClanMonitor.getClan(oppId).getAvatar()).addALong(ClanMonitor.getClan(clanId).getAvatar());
        }

        return builder;
    }
}
