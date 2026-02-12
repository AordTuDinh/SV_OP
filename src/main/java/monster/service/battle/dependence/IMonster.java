package monster.service.battle.dependence;

import grep.log.Logs;
import monster.config.CfgHero;
import monster.config.penum.MonsterType;
import monster.dao.mapping.main.ResHeroEntity;
import monster.dao.mapping.main.ResMonsterEntity;
import monster.service.battle.common.config.SkillEffectType;
import monster.service.battle.common.config.TriggerType;
import monster.service.battle.common.entity.SkillEntity;
import monster.service.resource.ResHero;

import java.util.Arrays;
import java.util.List;

public class IMonster {

    /**
     * @param resMonster  -> trong bang res_monster
     * @param level       -> level config trong các tính năng
     * @param monsterType
     * @return
     */
    public static ResMonsterEntity get(ResMonsterEntity resMonster, int level, MonsterType monsterType) {
        if (resMonster.isFormula()) {
            buffPassiveSkill(resMonster);
            return resMonster;
        }

        switch (monsterType) {
            case CAMPAIGN:
            case TOWER_OBLIVION:
            case TOWER2:
            case ASPEN_DUNGEON:
            case GUILD_BOSS:
            case EVENT_RAID:
            case FRIEND_BOSS:
            case BROKEN_SPACE:
            case BOSS_SERVER:
            case SEAL_LAND:
                formula1(resMonster);
                break;
            case ISLAND_BOSS:
                formulaBossIsland(resMonster, level);
                break;
            case ISLAND_CREEP:
                formulaCreepIsland(resMonster);
                break;
        }
        buffPassiveSkill(resMonster);
        return resMonster;
    }

    private static void formula1(ResMonsterEntity resMonster) {
        try {
            ResHeroEntity resHero = ResHero.getHero(resMonster.getHeroLinkNew());
            int level = resMonster.getLevel();
            Point point = resMonster.getPoint();
            point.set(Point.HP, (long) (1.4f * resMonster.getHpScale() * level * resHero.getHpScaleOrigin()));
            point.set(Point.ATTACK, (long) (1.4f * resMonster.getAtkScale() * level * resHero.getAttackScaleOrigin()));
            point.set(Point.ARMOR, (long) (1.4f * resMonster.getArmScale() * level * resHero.getArmorScaleOrigin()));
            point.setBase();
            point.set(Point.BASE_ANGER, 100);
        } catch (Exception ex) {
            Logs.error(String.format("monsterId=%s, heroLinkNew=%s", resMonster.getId(), resMonster.getHeroLinkNew()));
            throw ex;
        }
    }

    private static void formulaBossIsland(ResMonsterEntity resMonster, int towerLevel) {
        ResHeroEntity resHero = ResHero.getHero(resMonster.getHeroLinkNew());
        int level = resMonster.getLevel();
        Point point = resMonster.getPoint();
        point.set(Point.HP, (long) (towerLevel * 150 * resMonster.getHpScale() * level * resHero.getHpScaleOrigin()));
        point.set(Point.ATTACK, (long) (25 * resMonster.getAtkScale() * level * resHero.getAttackScaleOrigin()));
        point.set(Point.ARMOR, (long) (1.5f * resMonster.getArmScale() * level * resHero.getArmorScaleOrigin()));
        point.setBase();
        point.set(Point.BASE_ANGER, 100);
    }

    private static void formulaCreepIsland(ResMonsterEntity resMonster) {
        ResHeroEntity resHero = ResHero.getHero(resMonster.getHeroLinkNew());
        int level = resMonster.getLevel();
        Point point = resMonster.getPoint();
        point.set(Point.HP, (long) (2.8f * resMonster.getHpScale() * level * resHero.getHpScaleOrigin()));
        point.set(Point.ATTACK, (long) (8 * resMonster.getAtkScale() * level * resHero.getAttackScaleOrigin()));
        point.set(Point.ARMOR, (long) (1f * resMonster.getArmScale() * level * resHero.getArmorScaleOrigin()));
        point.setBase();
        point.set(Point.BASE_ANGER, 100);
    }

    private static void buffPassiveSkill(ResMonsterEntity resMonster) {
        ResHeroEntity resHero = ResHero.getHero(resMonster.getHeroLinkNew());
        List<SkillEntity> aSkill = resHero.getSkills(resHero.getStar(), CfgHero.getMaxTier(resHero.getStar()));
        aSkill.remove(0); // remove active skill
        Point point = resMonster.getPoint();
        Point addPoint = new Point();
        for (int i = aSkill.size() - 1; i >= 0; i--) {
            SkillEntity buffSkill = aSkill.get(i);
            if (buffSkill.trigger == TriggerType.IMMEDIATELY.value) {
                buffSkill.effect.forEach(effect -> {
                    if (effect.type.equals("immortalWithDarkLight")) {
                        point.set(Point.SPEC_IMMORTAL_FOREVER, 1);
                    } else if (effect.type.equals("immortalWithNormalFaction")) {
                        point.set(Point.SPEC_IMMORTAL_FOREVER, 2);
                    } else if (!effect.type.equals("changeCombat")) {
                        Integer pointIndex = SkillEffectType.mEffectPointIndex.get(effect.type);
                        if (effect.type.equals("buffpoint") || effect.type.equals("buffpointXFaction"))
                            pointIndex = effect.pointIndex;
                        
                        if (pointIndex < 3)
                            addPoint.set(pointIndex, addPoint.get(pointIndex) + (int) (point.get(pointIndex) * effect.num));
                        else if (pointIndex == Point.SPEC_IMMUNE_SILENCE) addPoint.set(pointIndex, 1);
                        else if (pointIndex == Point.SPEC_IMMUNE_STONE) addPoint.set(pointIndex, 1);
                        else if (pointIndex == Point.SPEC_IMMUNE_STUN) addPoint.set(pointIndex, 1);
                        else if (pointIndex == Point.SPEC_IMMUNE_FREEZE) addPoint.set(pointIndex, 1);
                        else if (pointIndex >= 35)
                            addPoint.set(pointIndex, addPoint.get(pointIndex) + (int) (effect.num * 1000));
                        else {
                            float addValue = (int) effect.num;
                            if (Arrays.asList(Point.CRIT, Point.CRIT_DAMAGE, Point.PRECISION, Point.BLOCK).contains(pointIndex))
                                addValue = addValue / 2;

                            addPoint.set(pointIndex, addPoint.get(pointIndex) + (int) addValue);
                        }
                    }
                });
            }
        }
        for (
                int i = 0;
                i < 50; i++) {
            point.add(i, addPoint.get(i));
        }
        point.setBase();
        point.set(Point.BASE_ANGER, 100);
    }
}
