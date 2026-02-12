package monster.service.battle.dependence;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import grep.helper.GsonUtil;
import grep.log.Logs;
import monster.config.CfgLabyrinth;
import monster.dao.mapping.main.ResRelicEntity;
import monster.service.battle.common.AMode;
import monster.service.battle.common.config.SkillEffectType;
import monster.service.battle.common.config.TriggerType;
import monster.service.battle.common.entity.HeroBattleEntity;
import monster.service.battle.common.entity.SkillEntity;

import java.util.*;

public class RelicController {

    private List<Integer> aRelicId = new ArrayList<>();
    private Map<Integer, List<ResRelicEntity>> mRelic = new HashMap<>();
    private int numberWin = 0;
    private int[] rankCounter = new int[3];

    public void addListRelic(List<Integer> relicIds) {
        for (Integer relicId : relicIds) {
            addRelic(relicId);
        }
    }

    public void addRelic(int relicId) {
        ResRelicEntity resRelicEntity = CfgLabyrinth.getRelic(relicId);
        if (resRelicEntity != null) {
            aRelicId.add(relicId);
            getListType(resRelicEntity.getSpecialType()).add(resRelicEntity);
            rankCounter[resRelicEntity.getRrank() - 1]++;
        }
    }

    public void process(AMode mode, HeroBattleEntity[] atkTeam, HeroBattleEntity[] defTeam) {
        // Super Common -> easy
        for (ResRelicEntity relic : getListType(ResRelicEntity.SPECIAL_TYPE_IN_BATTLE)) {
            SkillEntity skill = relic.getSkill();
            if (skill != null) {
                List<HeroBattleEntity> aHero = relic.getSupportHero(atkTeam, defTeam);
                if (skill.trigger == TriggerType.IMMEDIATELY.value) {
                    for (HeroBattleEntity hero : aHero) {
                        if (hero != null) {
                            buffPointSkill(hero, skill, aHero);
                        }
                    }
                } else {
                    for (HeroBattleEntity hero : aHero) {
                        hero.passiveSkills.add(skill);
                    }
                }
            }
        }

        // SPECIAL_TYPE_POINT_X_NUMBER_WIN = 3
        for (ResRelicEntity relic : getListType(ResRelicEntity.SPECIAL_TYPE_POINT_X_NUMBER_WIN)) {
            try {
                JsonObject obj = GsonUtil.parseJsonObject(relic.getSkillData());
                float number = obj.get("num").getAsFloat() * numberWin;
                float max = obj.get("max").getAsFloat();
                int pointIndex = obj.get("pointIndex").getAsInt();
                if (number > max) number = max;
                String newData = String.format("{\"effect\":[{\"num\":%s,\"ratio\":1,\"round\":0,\"type\":\"buffpoint\",\"pointIndex\":%s}],\"obj1\":1,\"trigger\":23}", number, pointIndex);
                SkillEntity skill = new Gson().fromJson(newData, SkillEntity.class);
                if (skill != null) {
                    List<HeroBattleEntity> aHero = relic.getSupportHero(atkTeam, defTeam);
                    if (skill.trigger == TriggerType.IMMEDIATELY.value) {
                        for (HeroBattleEntity hero : aHero) {
                            if (hero != null) buffPointSkill(hero, skill, aHero);
                        }
                    }
                }
            } catch (Exception ex) {
                Logs.error(ex);
            }
        }

        // SPECIAL_TYPE_FRAGMENT_POWER = 4
        // SPECIAL_TYPE_X_FRAGMENT_POWER = 5;
        {
            try {
                int number = getListType(ResRelicEntity.SPECIAL_TYPE_FRAGMENT_POWER).size();
                int rate = 1;
                for (ResRelicEntity resRelicEntity : getListType(ResRelicEntity.SPECIAL_TYPE_X_FRAGMENT_POWER)) {
                    rate = new Integer(resRelicEntity.getSkillData());
                    break;
                }
                if (number > 1) {
                    ResRelicEntity resRelic = getListType(ResRelicEntity.SPECIAL_TYPE_FRAGMENT_POWER).get(0);
                    JsonArray arrData = GsonUtil.parseJsonArray(resRelic.getSkillData());
                    for (int i = 1; i < number; i++) {
                        JsonObject obj = arrData.get(i - 1).getAsJsonObject();
                        int pointIndex = obj.get("pointIndex").getAsInt();
                        float num = obj.get("num").getAsFloat() * rate;
                        String newData = String.format("{\"effect\":[{\"num\":%s,\"ratio\":1,\"round\":0,\"type\":\"buffpoint\",\"pointIndex\":%s}],\"obj1\":1,\"trigger\":23}", num, pointIndex);
                        SkillEntity skill = new Gson().fromJson(newData, SkillEntity.class);
                        if (skill != null) {
                            List<HeroBattleEntity> aHero = resRelic.getSupportHero(atkTeam, defTeam);
                            if (skill.trigger == TriggerType.IMMEDIATELY.value) {
                                for (HeroBattleEntity hero : aHero) {
                                    if (hero != null) buffPointSkill(hero, skill, aHero);
                                }
                            }
                        }
                    }
                }
            } catch (Exception ex) {
                Logs.error(ex);
            }
        }

        // SPECIAL_TYPE_BUFF_ATK_HP = 6
        {
            int number = rankCounter[1] + rankCounter[2];
            if (number > 0) {
                for (ResRelicEntity resRelic : getListType(ResRelicEntity.SPECIAL_TYPE_BUFF_ATK_HP)) {
                    JsonObject obj = GsonUtil.parseJsonObject(resRelic.getSkillData());
                    float rate = obj.get("num").getAsFloat() * number;
                    float max = obj.get("max").getAsFloat();
                    rate = Math.min(rate, max);
                    if (rate > 0) {
                        SkillEntity skill = new Gson().fromJson(String.format("{\"effect\":[{\"num\":%s,\"ratio\":1,\"round\":0,\"type\":\"hpP\"},{\"num\":%s,\"ratio\":1,\"round\":0,\"type\":\"atkP\"}],\"obj1\":1,\"trigger\":23}", rate, rate), SkillEntity.class);
                        List<HeroBattleEntity> aHero = resRelic.getSupportHero(atkTeam, defTeam);
                        if (skill.trigger == TriggerType.IMMEDIATELY.value) {
                            for (HeroBattleEntity hero : aHero) {
                                if (hero != null) buffPointSkill(hero, skill, aHero);
                            }
                        }
                    }
                }
            }
        }
        // SPECIAL_TYPE_END_ROUND_EXTRA_DAMAGE = 7
        if (!getListType(ResRelicEntity.SPECIAL_TYPE_END_ROUND_EXTRA_DAMAGE).isEmpty()) {
            mode.damageEndRound = new Integer(getListType(ResRelicEntity.SPECIAL_TYPE_END_ROUND_EXTRA_DAMAGE).get(0).getSkillData());
        }
        // SPECIAL_TYPE_END_ROUND_KILLER = 8
        if (!getListType(ResRelicEntity.SPECIAL_TYPE_END_ROUND_KILLER).isEmpty()) {
            mode.killerBelowHp = new Integer(getListType(ResRelicEntity.SPECIAL_TYPE_END_ROUND_KILLER).get(0).getSkillData());
        }
        // SPECIAL_TYPE_FRONTLINE_ATTACK_TEAMMATE = 9
//        for (ResRelicEntity resRelicEntity : getListType(ResRelicEntity.SPECIAL_TYPE_FRONTLINE_ATTACK_TEAMMATE)) {
//            int number = new Integer(resRelicEntity.getSkillData());
//            mode.frontLineAtkSelf = Math.max(number, mode.frontLineAtkSelf);
//        }
        // SPECIAL_TYPE_ENERGY_SEAL_BELOW_15 = 10
        if (!getListType(ResRelicEntity.SPECIAL_TYPE_ENERGY_SEAL_BELOW_15).isEmpty()) {
            mode.energySealBelow15 = new Float(getListType(ResRelicEntity.SPECIAL_TYPE_ENERGY_SEAL_BELOW_15).get(0).getSkillData());
        }
        // SPECIAL_TYPE_ENERGY_SEAL_WHEN_OPP_ACTIVE_SKILL = 11
        for (ResRelicEntity resRelicEntity : getListType(ResRelicEntity.SPECIAL_TYPE_ENERGY_SEAL_WHEN_OPP_ACTIVE_SKILL)) {
            mode.energySealWhenOppActiveSkill = Math.max(mode.energySealWhenOppActiveSkill, new Float(resRelicEntity.getSkillData()));
        }
        // SPECIAL_TYPE_STEAL_HP = 13
//        if (!getListType(ResRelicEntity.SPECIAL_TYPE_STEAL_HP).isEmpty()) {
//            mode.stealHp = new Float(getListType(ResRelicEntity.SPECIAL_TYPE_STEAL_HP).get(0).getSkillData());
//        }

        // thử cho vào đây xem thế nào
        for (HeroBattleEntity hero : atkTeam) {
            if (hero != null) {
                for (int i = 0; i < hero.addPercent.length; i++) {
                    if (hero.addPercent[i] > 0) hero.point.set(i, (long) (hero.point.get(i) * hero.addPercent[i]));
                }
            }
        }
        // thử cho vào đây xem thế nào
        for (HeroBattleEntity hero : defTeam) {
            if (hero != null) {
                for (int i = 0; i < hero.addPercent.length; i++) {
                    if (hero.addPercent[i] > 0) hero.point.set(i, (long) (hero.point.get(i) * hero.addPercent[i]));
                }
            }
        }

    }

    public void buffPointSkill(HeroBattleEntity heroBattle, SkillEntity buffSkill, List<HeroBattleEntity> aHero) { // , float[] addPercent
        if (buffSkill != null) {
            Point point = heroBattle.point;
            buffSkill.effect.forEach(effect -> {
                if (effect.type.equals("immortalWithDarkLight")) {
                    point.set(Point.SPEC_IMMORTAL_FOREVER, 1);
                } else if (effect.type.equals("immortalWithNormalFaction")) {
                    point.set(Point.SPEC_IMMORTAL_FOREVER, 2);
                } else if (!effect.type.equals("changeCombat")) {
                    Integer pointIndex = SkillEffectType.mEffectPointIndex.get(effect.type);
                    if (effect.type.equals("buffpoint") || effect.type.equals("buffpointXFaction"))
                        pointIndex = effect.pointIndex;

                    float number = effect.num;
                    if (effect.type.equals("buffpointXFaction")) {
                        number *= getNumberFaction(aHero, (int) effect.num1);
                    }
                    if (pointIndex < 3) {
                        heroBattle.addPercent[pointIndex] *= (1000 + number * 1000) / 1000f;
                    } else if (pointIndex == Point.SPEC_IMMUNE_SILENCE) point.set(pointIndex, 1);
                    else if (pointIndex == Point.SPEC_IMMUNE_STONE) point.set(pointIndex, 1);
                    else if (pointIndex == Point.SPEC_IMMUNE_STUN) point.set(pointIndex, 1);
                    else if (pointIndex == Point.SPEC_IMMUNE_FREEZE) point.set(pointIndex, 1);
                    else if (pointIndex == Point.SPEC_ADD_ENERGY_WHEN_ACTIVE_SKILL) {
                        if (point.get(Point.SPEC_ADD_ENERGY_WHEN_ACTIVE_SKILL) < effect.num)
                            point.set(Point.SPEC_ADD_ENERGY_WHEN_ACTIVE_SKILL, (int) effect.num);
                    } else if (pointIndex >= 35)
                        point.add(pointIndex, (int) (number * 1000));
                    else {
                        float addValue = (int) number;
                        if (Arrays.asList(Point.CRIT, Point.CRIT_DAMAGE, Point.PRECISION, Point.BLOCK).contains(pointIndex))
                            addValue = addValue / 2;

                        point.add(pointIndex, (int) addValue);
//                        addPoint.set(pointIndex, addPoint.get(pointIndex) + (int) (heroPoint.get(pointIndex) * addValue / 1000));
                    }
                }
            });
        }
    }

    private int getNumberFaction(List<HeroBattleEntity> aHero, int faction) {
        int number = 0;
        for (HeroBattleEntity hero : aHero) {
            if (hero.faction.value == faction) number++;
        }
        return number;
    }

    private List<ResRelicEntity> getListType(int valueType) {
        if (!mRelic.containsKey(valueType))
            mRelic.put(valueType, new ArrayList<>());
        return mRelic.get(valueType);
    }

    public String getStringData() {
        return new Gson().toJson(aRelicId);
    }
}
