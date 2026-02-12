package monster.dao.mapping.main;

import grep.log.Logs;
import lombok.Data;
import monster.config.CfgBoss;
import monster.config.CfgHero;
import monster.config.CfgPointRate;
import monster.config.penum.MonsterType;
import monster.service.battle.common.entity.HeroBattleEntity;
import monster.service.battle.common.entity.HeroBattleInterface;
import monster.service.battle.common.entity.HeroInfoEntity;
import monster.service.battle.common.entity.SkillEntity;
import monster.service.battle.dependence.IMonster;
import monster.service.battle.dependence.Point;
import monster.service.resource.ResHero;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.Transient;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "res_monster")
@Data
public class ResMonsterEntity implements HeroBattleInterface {
    @Id
    int id;
    Integer heroLinkNew, level, levelShow, star;
    double hpScale, atkScale, armScale, speedScale;
    double miss, hit, crit, critTime, skill, decDmg, free, brk, trueAtk;
    boolean formula;

    @Transient
    Point point = new Point();
    @Transient
    SkillEntity activeSkill;
    @Transient
    List<SkillEntity> passiveSkills, buffPoints;
    @Transient
    SkillEntity normalSkill;

//    public ResMonsterEntity setLevel(int level) {
//        this.level = level;
//        this.levelShow = level;
//        this.point.set(Point.HP, (int) (hpScale * level));
//        this.point.set(Point.ATTACK, (int) (atkScale * level));
//        this.point.set(Point.ARMOR, (int) (armScale * level));
//        this.point.set(Point.SPEED, (int) (speedScale * level));
//        point.setBase();
//        point.set(Point.BASE_ANGER, 100);
//        return this;
//    }

    public void init() {
        if (heroLinkNew == null) {
            Logs.warn(String.format("Monster %s khong co tuong tuong ung", id));
            return;
        }
        ResHeroEntity resHeroEntity = ResHero.getHero(heroLinkNew);
        if (resHeroEntity != null) {
            point.set(Point.HP, (long) (hpScale * level));
            point.set(Point.ATTACK, (long) (atkScale * level));
            point.set(Point.ARMOR, (long) (armScale * level));
            point.set(Point.SPEED, (long) (speedScale * level));
            point.set(Point.ANGER, 0);

            point.set(Point.SKILL_DAMAGE, (int) (skill)); //  + resHeroEntity.getSkillDamageOrigin() * 10
            point.set(Point.PRECISION, (int) (hit)); //  + resHeroEntity.getPrecisionOrigin() * 10
            point.set(Point.BLOCK, (int) (miss)); //  + resHeroEntity.getBlockOrigin() * 10
            point.set(Point.CRIT, (int) (crit)); //  + resHeroEntity.getCritOrigin() * 10
            point.set(Point.CRIT_DAMAGE, (int) (critTime)); //  + resHeroEntity.getCritDamageOrigin() * 10
            point.set(Point.CONTROL_IMMUNE, (int) (free)); // + resHeroEntity.getControlImmuneOrigin() * 10

            point.set(Point.ARMOR_BREAK, (int) (brk)); // + resHeroEntity.getArmorBreakOrigin() * 10
            point.set(Point.REDUCE_DAMAGE, (int) (decDmg)); // + resHeroEntity.getReduceDamageOrigin() * 10
//            point.set(Point.ARMOR_BREAK, (int) (decDmg)); // + resHeroEntity.getArmorBreakOrigin() * 10
//            point.set(Point.REDUCE_DAMAGE, (int) (brk)); // + resHeroEntity.getReduceDamageOrigin() * 10

            point.set(Point.HOLY_DAMAGE, (int) (trueAtk)); // + resHeroEntity.getHolyDamageOrigin() * 10

            point.setBase();
            point.set(Point.BASE_ANGER, 100);
            if (CfgBoss.isBoss(id)) point.set(Point.IS_BOSS, 1);

            if (resHeroEntity.getActiveSkill() != null) {
                this.activeSkill = resHeroEntity.getActiveSkill().cloneInstance();
                this.normalSkill = resHeroEntity.getNormalSkill().cloneInstance();
                passiveSkills = new ArrayList<>();
                resHeroEntity.getPassiveSkills().stream().filter(Objects::nonNull).forEach(skillEntity -> passiveSkills.add(skillEntity.cloneInstance()));
            }
        } else {
//            Logs.warn(String.format("Monster %s khong co tuong tuong ung", id));
        }
    }

    public HeroBattleEntity toHeroBattle(int team, int position) {
        HeroBattleEntity hero = new HeroBattleEntity();
        hero.id = id;
        hero.star = CfgHero.getMaxTier(star);
        hero.tier = CfgHero.getMaxTier(star);
        hero.heroId = heroLinkNew;
        hero.setHeroInfo(new ArrayList<>());
        hero.position = position;
        hero.team = team;
        hero.level = levelShow;
        hero.levelCalculate = level;
        hero.point = getPoint().cloneInstance();
        hero.point.set(Point.BASE_ANGER, 100);
        hero.isBoss = true;
        return hero;
    }

    public HeroInfoEntity toHeroInfo() {
        HeroInfoEntity hero = new HeroInfoEntity();
        hero.id = id;
        hero.heroId = heroLinkNew;
        hero.level = levelShow;
        hero.levelCalculate = level;
        hero.star = star;
        hero.tier = CfgHero.getMaxTier(star);
        hero.point = getPoint().cloneInstance();
        hero.point.set(Point.BASE_ANGER, 100);
        hero.isBoss = true;
        return hero;
    }

    public ResMonsterEntity get(MonsterType monsterType) {
        return get(monsterType, level);
    }

    public ResMonsterEntity get(MonsterType monsterType, int level) {
        return IMonster.get(this, level, monsterType);
    }

    public ResMonsterEntity getDungeonInstance() {
        return getInstance(CfgPointRate.getRateDungeon(star));
    }

    public ResMonsterEntity getBossInstance() {
        return getInstance(CfgPointRate.getRateBoss(star));
    }

    public ResMonsterEntity getCampaignInstance() {
        return getInstance(CfgPointRate.getRateCampaign(star));
    }

    public ResMonsterEntity getOblivionInstance() {
        return getInstance(CfgPointRate.getRateTower(star));
    }

    public ResMonsterEntity getIslandInstance() {
        return getInstance(CfgPointRate.getRateIsland(star));
    }

    public ResMonsterEntity getIslandCreepInstance() {
        return getInstance(CfgPointRate.getRateIslandCreep(star));
    }

    ResMonsterEntity getInstance(int[] rate) {
        point.set(Point.ATTACK, point.getAttack() * rate[Point.ATTACK]);
        point.set(Point.ARMOR, point.getArmor() * rate[Point.ARMOR]);
        point.set(Point.HP, point.getHP() * rate[Point.HP]);
        point.setBase();
        point.set(Point.BASE_ANGER, 100);
        return this;
    }
}
