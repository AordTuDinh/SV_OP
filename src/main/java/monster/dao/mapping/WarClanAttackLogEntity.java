package monster.dao.mapping;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.NoArgsConstructor;
import protocol.Pbmethod;

import javax.persistence.*;
import java.util.Date;

@Entity
@Table(name = "war_clan_attack_log")
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class WarClanAttackLogEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    private int atkClanId, defClanId;
    private int warId;
    private int atkLevel, defLevel;
    private int atkAvatar, defAvatar;
    private int win, flagReceived, flagEarn;
    private int battleId;
    private String atkName, defName;
    private Date dateCreated;

    public Pbmethod.CommonVector.Builder toProto() {
        Pbmethod.CommonVector.Builder builder = Pbmethod.CommonVector.newBuilder();
        builder.addALong(atkClanId).addALong(defClanId);
        builder.addAString(atkName).addAString(defName);
        builder.addALong(atkLevel).addALong(defLevel);
        builder.addALong(atkAvatar).addALong(defAvatar);
        builder.addALong(win).addALong(flagReceived).addALong(flagEarn).addALong(battleId);
        builder.addALong((System.currentTimeMillis() - dateCreated.getTime()) / 1000);
        return builder;
    }
}
