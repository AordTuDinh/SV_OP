package monster.service.battle.common.entity.proto;

import com.google.gson.Gson;
import monster.protocol.pbentity.PbJEffect;
import monster.service.battle.common.config.BattleEffectType;
import monster.service.battle.common.entity.EffectCount;
import monster.service.battle.common.entity.HeroBattleEntity;
import protocol.Pbmethod;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class EffectEntity implements Serializable {
    public int team, position, effectId;
    public List<Long> info = new ArrayList<>();

    public EffectEntity(HeroBattleEntity hero, int effectId, long... info) {
        init(hero, effectId, new ArrayList<>());
        if (BattleEffectType.aIndexEffect.contains(effectId)) {
            if (info[1] == 0) this.info.add(1L);
            else this.info.add(info[1] / Math.abs(info[1]));
        } else {
            for (int i = 0; i < info.length; i++) this.info.add(info[i]);
        }
    }

    public EffectEntity(HeroBattleEntity hero, int effectId) {
        init(hero, effectId, new ArrayList<>());
    }

    void init(HeroBattleEntity hero, int effectId, List<Long> info) {
        this.team = hero.team;
        this.position = hero.position;
        this.effectId = effectId;
        this.info.addAll(info);
    }

    public Pbmethod.PbEffect.Builder toProto() {
        Pbmethod.PbEffect.Builder builder = Pbmethod.PbEffect.newBuilder();
        builder.setTeam(team);
        builder.setPosition(position);
        builder.setEffectId(effectId);
        builder.addAllInfo(info);
        return builder;
    }

    public PbJEffect toPbJ() {
        PbJEffect aJEffect = new PbJEffect();
        aJEffect.setTeam(team);
        aJEffect.setPosition(position);
        aJEffect.setEffectId(effectId);
        aJEffect.addAllInfo(info);

        return aJEffect;
    }

    @Override
    public String toString() {
        return String.format("effect team=%s, position=%s, effectId=%s, info=%s", team, position, effectId, new Gson().toJson(info));
    }

    public static EffectEntity getRemoveBuffIndexInstance(HeroBattleEntity hero, int effectId, EffectCount effectCount) {
        EffectEntity effectEntity = new EffectEntity(hero, -effectId);
        if (effectCount.value == 0) effectEntity.info.add(1L);
        else effectEntity.info.add(effectCount.value / Math.abs(effectCount.value));
        return effectEntity;
    }

    public static EffectEntity getRemoveInstance(HeroBattleEntity hero, int effectId) {
        return new EffectEntity(hero, -effectId);
    }
}
