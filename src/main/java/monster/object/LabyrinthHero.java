package monster.object;

import lombok.Builder;
import lombok.Getter;
import monster.dao.mapping.UserHeroEntity;
import monster.service.battle.common.entity.HeroInfoEntity;
import monster.service.battle.dependence.IMath;

@Builder
public class LabyrinthHero {
    public static final int MAX_PERCENT_HP = 10000;
    public int id, anger;
    @Getter
    public long percentHp;
    public long revive;
    public HeroInfoEntity hero;

    public protocol.Pbmethod.PbHero.Builder toProto(MyUser mUser) {
        if (id > 0) {
            UserHeroEntity uHero = mUser.getResources().getHero(id);
            if (uHero != null) {
                return protocol.Pbmethod.PbHero.newBuilder().setId(id).setHeroId(uHero.getHeroId()).setLevel(uHero.getLevel())
                        .setStar(uHero.getStar()).setTier(uHero.getTier()).addInfo((int) getShowPercentHp()).addInfo((int) IMath.getPower(uHero.getPoint()));
            }
            return null;
        }
        return protocol.Pbmethod.PbHero.newBuilder().setId(id).setHeroId(hero.heroId).setLevel(hero.level)
                .setStar(hero.star).setTier(hero.tier).addInfo((int) getShowPercentHp()).addInfo((int) IMath.getPower(hero.point));
    }

    public long getShowPercentHp() {
        if (percentHp > 100) return percentHp / 100;
        return percentHp > 0 ? 1 : 0;
    }

    public boolean isAlive() {
        return percentHp > 0;
    }

    public boolean isFullHp() {
        return percentHp == MAX_PERCENT_HP;
    }

    public Long getPower(MyUser mUser) {
        if (id < 0) return 0L;
        UserHeroEntity uHero = mUser.getResources().getHero(id);
        if (uHero == null) return 0L;
        return IMath.getPower(uHero.getPoint());
    }
}