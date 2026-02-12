package monster.service.battle.common.entity.proto;

import monster.protocol.pbentity.PbJTarget;
import monster.service.battle.common.entity.HeroBattleEntity;
import protocol.Pbmethod;

import java.io.Serializable;

public class TargetEntity implements Serializable {
    public int team, position;

    public TargetEntity(HeroBattleEntity hero) {
        this.team = hero.team;
        this.position = hero.position;
    }

    public Pbmethod.PbTarget.Builder toProto() {
        Pbmethod.PbTarget.Builder builder = Pbmethod.PbTarget.newBuilder();
        builder.setTeam(team);
        builder.setPosition(position);
        return builder;
    }

    public PbJTarget toPbj(){
        PbJTarget aJTarget = new PbJTarget();
        aJTarget.setTeam(team);
        aJTarget.setPosition(position);
        return aJTarget;
    }

    @Override
    public String toString() {
        return String.format("target team=%s, position=%s", team, position);
    }
}
