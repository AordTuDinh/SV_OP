package monster.service.battle.common.entity;

import com.google.gson.Gson;
import monster.service.battle.dependence.Point;
import protocol.Pbmethod;

import java.util.List;

public class HeroInfoEntity implements HeroBattleInterface {
    public int id, heroId, position;
    public int level, star, tier, skin, levelCalculate, voidLevel;
    public List<Integer> eSkills;
    public Point point;
    public float[] addPercent = new float[]{1f, 1f, 1f, 1f};
    public boolean isBoss = false;

    public HeroBattleEntity toHeroBattle(int team, int position) {
        HeroBattleEntity hero = new HeroBattleEntity();
        hero.id = id;
        hero.skin = skin;
        hero.voidLevel = voidLevel;
        hero.star = star;
        hero.heroId = heroId;
        hero.tier = tier;
        hero.setHeroInfo(eSkills);
        hero.position = position;
        hero.team = team;
        hero.level = level;
        hero.levelCalculate = levelCalculate;
        hero.point = point.cloneInstance();
        hero.point.set(Point.BASE_ANGER, 100);
        hero.addPercent = addPercent;
        hero.isBoss = isBoss;
        return hero;
    }

    public HeroInfoEntity setLevel(int level) {
        this.level = level;
        return this;
    }

    public Pbmethod.PbTeamHeroInfo.Builder protoTeamHero() {
        return Pbmethod.PbTeamHeroInfo.newBuilder().setId(id).setHeroId(heroId).setLevel(level).setStar(star).setSkin(skin);
    }
    public Pbmethod.PbTeamHeroInfo.Builder protoTeamHeroTower(int heroId) {
        return Pbmethod.PbTeamHeroInfo.newBuilder().setId(heroId).setHeroId(heroId).setLevel(level).setStar(star).setSkin(skin);
    }

    public HeroInfoEntity cloneHero() {
        return new Gson().fromJson(new Gson().toJson(this), HeroInfoEntity.class);
    }

    public int getShowPercentHp() {
        if (point.getStartHpPercent() > 0 && point.getStartHpPercent() < 1) return 1;
        return (int) point.getStartHpPercent();
    }

    public Pbmethod.PbHero.Builder toProto() {
        protocol.Pbmethod.PbHero.Builder pbHero = protocol.Pbmethod.PbHero.newBuilder();
        pbHero.setLevel(level);
        pbHero.setStar(star);
        pbHero.setId(id);
        pbHero.setHeroId(heroId).setSkin(skin);
        pbHero.addInfo(getShowPercentHp());
        return pbHero;
    }
}
