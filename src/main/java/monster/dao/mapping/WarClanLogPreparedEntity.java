package monster.dao.mapping;

import lombok.Data;
import lombok.NoArgsConstructor;
import protocol.Pbmethod;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.Transient;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;

@Entity
@Table(name = "war_clan_log_prepared")
@Data
@NoArgsConstructor
public class WarClanLogPreparedEntity implements Serializable {
    @Id
    int clanId, serverId, warId;
    private int rank, oppRank;
    private int flag, numberAttack;
    private String clanName;
    private String oppName = "";
    private int clanOpp;
    private int serverOpp, member, memberRegister;
    private Date lastUpdate;

    @Transient
    List<WarClanUserEntity> aMember = new ArrayList<>();

    public WarClanLogPreparedEntity(int warId, ClanEntity clan, ClanEntity defClan, int member) {
        this.clanId = clan.getId();
        this.serverId = clan.getServer();
        this.warId = warId;
        this.clanName = clan.getName();
        this.lastUpdate = new Date();

        this.clanOpp = defClan.getId();
        this.oppName = defClan.getName();
        this.serverOpp = defClan.getServer();
        this.member = member;
    }

    public void updateMemberStatus(List<Integer> userIds) {
        aMember.forEach(member -> member.setStatus(0));
        aMember.stream().filter(member -> userIds.contains(member.getUserId())).forEach(member -> member.setStatus(1));
        sortMember();
    }

    public void setAMember(List<WarClanUserEntity> aMember) {
        this.aMember = aMember;
        sortMember();
    }

    public synchronized void sortMember() {
        aMember.sort(Comparator.comparing(WarClanUserEntity::getStatus).reversed().thenComparing(WarClanUserEntity::getPower).reversed());
    }

    public Pbmethod.PbListWarClanUser toProtoAUser(boolean oppTeam) {
        Pbmethod.PbListWarClanUser.Builder builder = Pbmethod.PbListWarClanUser.newBuilder();
        builder.setClanId(clanId);
        builder.setMemberRequired(member);

        int count = 0;
        for (int i = 0; i < aMember.size(); i++) {
            WarClanUserEntity member = aMember.get(i);
            if (member.getStatus() == 1) {
                count++;
                builder.addAUser(member.toProto(oppTeam, count++));
            } else builder.addAUser(member.toProto(oppTeam, 0));
        }
        return builder.build();
    }

    public void addFlag(int value) {
        flag += value;
        numberAttack++;
    }
}
