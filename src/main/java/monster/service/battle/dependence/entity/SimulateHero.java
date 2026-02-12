package monster.service.battle.dependence.entity;

import lombok.Data;
import lombok.NonNull;

import java.io.Serializable;
import java.util.List;

@Data
public class SimulateHero implements Serializable {
    @NonNull
    public int heroId;
    public int pos, level, star, tier, numberKill, skin;
    public int cntNormalAtk, cntActiveSkill, cntCounterAtk;
    public List<Float> point;
    public long logDamage, logHeal, logDef;

    public protocol.Pbmethod.PbBattleHero.Builder toPetProto() {
        return getProto();
    }

    public protocol.Pbmethod.PbBattleHero.Builder toProto() {
        return getProto();
    }

    private protocol.Pbmethod.PbBattleHero.Builder getProto() {
        return protocol.Pbmethod.PbBattleHero.newBuilder()
                .setPos(pos).setHeroId(heroId).setLevel(level).setStar(star)
                .setTier(tier).setSkin(skin).addAllPoint(point)
                .setTotalDamage(Math.abs(logDamage)).setTotalDef(Math.abs(logDef)).setTotalHeal(Math.abs(logHeal));
    }
}
