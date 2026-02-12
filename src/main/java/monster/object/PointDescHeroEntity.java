package monster.object;

import monster.dao.mapping.UserHeroEntity;
import monster.dao.mapping.main.ResHeroEntity;
import monster.service.resource.ResHero;

public class PointDescHeroEntity extends PointDescAbstractEntity {
    public int hero;

    public PointDescHeroEntity(int clazz, int faction, Integer[] point, int heroKey) {
        super(clazz, faction, point);
        this.hero = heroKey;
    }

    public PointDescHeroEntity(Integer[] point) {
        super(point);
    }

    @Override
    public boolean isBuff(int heroKey) {
        if ((this.hero == heroKey || this.hero == 0) && this.clazz == 0 && this.faction == 0) return true;
        ResHeroEntity resHero = ResHero.getHero(heroKey);
        if (resHero.getHeroClass().value == this.clazz && this.faction == 0) return true;
        if (resHero.getHeroFaction().value == this.faction && this.clazz == 0) return true;
        if (resHero.getHeroClass().value == this.clazz && resHero.getHeroFaction().value == this.faction) return true;
        return false;
    }
}
