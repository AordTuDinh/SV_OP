package monster.service.battle.common.entity;

import monster.service.battle.common.config.BattleEffectType;

public class EffectCount {
    public BattleEffectType type;
    public long round, value, value2;
    public String skillType = ""; // kiểu copy, hay skillCopy gì, để cap theo skill đó
    public HeroBattleEntity hero;

    public EffectCount(BattleEffectType type, int round) {
        this.type = type;
        this.round = round;
    }

    public EffectCount(BattleEffectType type, int round, long value) {
        this.type = type;
        this.round = round;
        this.value = value;
    }

    public EffectCount(HeroBattleEntity hero, BattleEffectType type, int round, long value) {
        this.hero = hero;
        this.type = type;
        this.round = round;
        this.value = value;
    }

    public EffectCount(HeroBattleEntity hero, BattleEffectType type, int round, long value, long value2) {
        this.hero = hero;
        this.type = type;
        this.round = round;
        this.value = value;
        this.value2 = value2;
    }

    public EffectCount setValue2(long value2) {
        this.value2 = value2;
        return this;
    }

    public EffectCount setSkillType(String skillType) {
        this.skillType = skillType;
        return this;
    }
}
