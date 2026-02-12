package monster.service.battle.common.entity;

import monster.config.CfgBattle;
import monster.service.battle.common.config.BattleEffectType;
import monster.service.battle.common.config.SkillEffectType;
import monster.service.battle.common.entity.proto.EffectEntity;
import monster.service.battle.dependence.BattleConfig;
import monster.service.battle.dependence.Point;

import java.util.*;

public class EffectController {

    private HeroBattleEntity hero;
    private Map<BattleEffectType, List<EffectCount>> mEffect = new HashMap<>(); // các hiệu ứng đang buff trên tướng

    public EffectController(HeroBattleEntity hero) {
        this.hero = hero;
    }

    public List<EffectCount> get(BattleEffectType effectType) {
        return mEffect.get(effectType);
    }

    public boolean contain(BattleEffectType effectType) {
        return mEffect.containsKey(effectType);
    }

    public void remove(BattleEffectType effectType) {
        mEffect.remove(effectType);
    }

    public boolean isEmptyEffect(BattleEffectType effectType) {
        return mEffect.get(effectType) == null || mEffect.get(effectType).isEmpty();
    }

    //region Calculate Effect
    public int countTotalDeBuff() {
        int count = 0;
        for (Integer value : BattleEffectType.aIndexEffect) {
            List<EffectCount> effectCounts = mEffect.get(BattleEffectType.get(value));
            if (effectCounts != null) {
                for (EffectCount effectCount : effectCounts) {
                    if (effectCount.value < 0) {
                        count++;
                        break;
                    }
                }
            }
        }
        for (BattleEffectType battleEffectType : BattleEffectType.aBadEffect) {
            if (battleEffectType != BattleEffectType.EFFECT_LOAN_KHONG && mEffect.containsKey(battleEffectType)) {
                count++;
            }
        }
        return count;
    }

    /**
     * Tính số lượng effect gây ra theo tướng
     *
     * @param effectType
     * @return
     */
    public int countBattleEffect(HeroBattleEntity hero, BattleEffectType effectType) {
        if (contain(effectType)) {
            int totalEffect = 0;
            List<EffectCount> effectCounts = mEffect.get(effectType);
            for (EffectCount effectCount : effectCounts) {
                if (effectCount.hero != null && effectCount.hero.sameHero(hero)) {
                    totalEffect += effectCount.value;
                }
            }
            return totalEffect;
        }
        return 0;
    }

    /**
     * Tính tất cả số lượng effect gây ra
     *
     * @param effectType
     * @return
     */
    public int countBattleEffect(BattleEffectType effectType) {
        if (contain(effectType)) {
            int totalEffect = 0;
            List<EffectCount> effectCounts = mEffect.get(effectType);
            for (EffectCount effectCount : effectCounts) totalEffect += effectCount.value;
            return totalEffect;
        }
        return 0;
    }

    public long countContinueHeal() {
        long totalEffect = 0;
        if (contain(BattleEffectType.EFFECT_CONTINUE_HEAL)) {
            List<EffectCount> effectCounts = mEffect.get(BattleEffectType.EFFECT_CONTINUE_HEAL);
            for (EffectCount effectCount : effectCounts) {
                long realEffect = hero.point.addHp(effectCount.value);
                effectCount.hero.addLogHeal(realEffect);
                totalEffect += realEffect;
            }
        }
        return totalEffect;
    }

    public List<EffectEntity> countBattleEffect() {
        List<EffectEntity> aEffect = new ArrayList<>();
        List<BattleEffectType> removeEffect = new ArrayList<>();
        mEffect.forEach((effectType, aEffectCount) -> {
            for (int i = aEffectCount.size() - 1; i >= 0; i--) {
                if (--aEffectCount.get(i).round <= 0) {
                    EffectCount tmpEffect = aEffectCount.get(i);
                    aEffectCount.remove(tmpEffect);
                    removeEffect(effectType, tmpEffect, aEffect);
                }
            }
            if (aEffectCount.isEmpty()) removeEffect.add(effectType);
        });
        removeEffect.forEach(effect -> {
            mEffect.remove(effect);
            if (!BattleEffectType.isBuffIndex(effect.value))
                aEffect.add(EffectEntity.getRemoveInstance(hero, effect.value));
        });
        return aEffect;
    }

    public List<EffectEntity> forceRemoveAllEffect() {
        List<EffectEntity> aEffect = new ArrayList<>();
        mEffect.forEach((effectType, aEffectCount) -> {
            for (int i = aEffectCount.size() - 1; i >= 0; i--) {
                removeEffect(effectType, aEffectCount.get(i), aEffect);
                aEffectCount.remove(aEffectCount.get(i));
            }
        });
        Object[] effects = mEffect.keySet().toArray();
        for (Object obj : effects) {
            BattleEffectType effect = (BattleEffectType) obj;
            mEffect.remove(effect);
            if (!BattleEffectType.isBuffIndex(effect.value))
                aEffect.add(EffectEntity.getRemoveInstance(hero, effect.value));
        }
        return aEffect;
    }

    public List<EffectEntity> removeAllBadEffect() {
        List<EffectEntity> aRemoveEff = new ArrayList<>();
        for (int i = 0; i < BattleEffectType.aBadEffect.size(); i++) {
            aRemoveEff.addAll(removeOneBadEffect(BattleEffectType.aBadEffect.get(i)));
        }
        return aRemoveEff;
    }

    // remove bad effect + các hiệu ứng debuff
    public List<EffectEntity> removeAllBadEffect2() {
        List<EffectEntity> aRemoveEff = new ArrayList<>();
        for (int i = 0; i < BattleEffectType.aBadEffect.size(); i++) {
            aRemoveEff.addAll(removeOneBadEffect(BattleEffectType.aBadEffect.get(i)));
        }
        for (BattleEffectType battleEffect : BattleEffectType.aDebuffEffect) {
            List<EffectCount> aEffectCount = mEffect.get(battleEffect);
            for (int i = aEffectCount.size() - 1; i >= 0; i--) {
                if (aEffectCount.get(i).value < 0) { // buff giảm chỉ số
                    EffectCount tmpEffect = aEffectCount.get(i);
                    aEffectCount.remove(tmpEffect);
                    removeEffect(battleEffect, tmpEffect, aRemoveEff);
                }
            }
        }
        return aRemoveEff;
    }

    public List<EffectEntity> removeOneGoodEffect() {
        int rand = hero.mode.nextRand();
        if (rand % 2 == 0) { // Chạy xuôi cho có vẻ random
            for (int i = 0; i < BattleEffectType.aGoodEffect.size(); i++) {
                List<EffectEntity> aEffect = removeOneGoodEffect(BattleEffectType.aGoodEffect.get(i));
                if (!aEffect.isEmpty()) return aEffect;
            }
            return new ArrayList<>();
        }

        // Chạy ngược cho có vẻ random
        for (int i = BattleEffectType.aGoodEffect.size() - 1; i >= 0; i--) {
            List<EffectEntity> aEffect = removeOneGoodEffect(BattleEffectType.aGoodEffect.get(i));
            if (!aEffect.isEmpty()) return aEffect;
        }
        return new ArrayList<>();
    }

    public List<EffectEntity> removeOneBadEffect() {
        int rand = hero.mode.nextRand();
        if (rand % 2 == 0) { // Chạy xuôi cho có vẻ random
            for (int i = 0; i < BattleEffectType.aBadEffect.size(); i++) {
                List<EffectEntity> aEffect = removeOneBadEffect(BattleEffectType.aBadEffect.get(i));
                if (!aEffect.isEmpty()) return aEffect;
            }
            return new ArrayList<>();
        }

        // Chạy ngược cho có vẻ random
        for (int i = BattleEffectType.aBadEffect.size() - 1; i >= 0; i--) {
            List<EffectEntity> aEffect = removeOneBadEffect(BattleEffectType.aBadEffect.get(i));
            if (!aEffect.isEmpty()) return aEffect;
        }
        return new ArrayList<>();
    }

    public List<EffectEntity> removeOneBadMark() {
        int rand = hero.mode.nextRand();
        if (rand % 2 == 0) { // Chạy xuôi cho có vẻ random
            for (int i = 0; i < BattleEffectType.aBadMark.size(); i++) {
                List<EffectEntity> aEffect = removeOneGoodEffect(BattleEffectType.aBadMark.get(i));
                if (!aEffect.isEmpty()) return aEffect;
            }
            return new ArrayList<>();
        }

        // Chạy ngược cho có vẻ random
        for (int i = BattleEffectType.aBadMark.size() - 1; i >= 0; i--) {
            List<EffectEntity> aEffect = removeOneGoodEffect(BattleEffectType.aBadMark.get(i));
            if (!aEffect.isEmpty()) return aEffect;
        }
        return new ArrayList<>();
    }

    private List<EffectEntity> removeOneGoodEffect(BattleEffectType battleEffect) {
        if (battleEffect.pointIndex > -1) { // nếu là buff chỉ số thì bỏ phần tăng chỉ số
            if (mEffect.containsKey(battleEffect)) {
                List<EffectCount> aEffectCount = mEffect.get(battleEffect);
                List<EffectEntity> aEffect = new ArrayList<>();
                List<BattleEffectType> removeEffect = new ArrayList<>();
                for (int i = aEffectCount.size() - 1; i >= 0; i--) {
                    if (aEffectCount.get(i).value > 0) { // buff tăng chỉ số
                        EffectCount tmpEffect = aEffectCount.get(i);
                        aEffectCount.remove(tmpEffect);
                        removeEffect(battleEffect, tmpEffect, aEffect);
                    }
                }
                if (aEffectCount.isEmpty()) removeEffect.add(battleEffect);
                removeEffect.forEach(effect -> {
                    mEffect.remove(effect);
                    if (!BattleEffectType.isBuffIndex(effect.value))
                        aEffect.add(EffectEntity.getRemoveInstance(hero, effect.value));
                });
                return aEffect;
            }
        }
        return forceRemoveEffect(battleEffect);
    }

    private List<EffectEntity> removeOneBadEffect(BattleEffectType battleEffect) {
        if (battleEffect.pointIndex > -1) { // nếu là buff chỉ số thì chỉ bỏ phần buff -
        }
        return forceRemoveEffect(battleEffect);
    }

    public List<EffectEntity> forceRemoveEffect(BattleEffectType battleEffect) {
        if (contain(battleEffect)) {
            mEffect.remove(battleEffect);
            return Arrays.asList(EffectEntity.getRemoveInstance(hero, battleEffect.value));
        }
        return new ArrayList<>();
    }

    public void addBattleEffect(EffectCount effect) {
        if (!contain(effect.type)) mEffect.put(effect.type, new ArrayList<>());
        mEffect.get(effect.type).add(effect);
    }

    public int getTotalEffectDamageExactEachRound(List<EffectEntity> aBattleEffect) {
        float rate = contain(BattleEffectType.EFFECT_SUY_NHUOC) ? CfgBattle.config.skill.suynhuoc : 1;
        int effectHp = 0;
        for (BattleEffectType effectType : BattleEffectType.aEffectExactDamageByRound) {
            if (contain(effectType)) {
                List<EffectCount> effectCounts = mEffect.get(effectType);
                for (EffectCount effectCount : effectCounts) {
                    List<EffectEntity> aEffect = hero.beExactDamage(effectCount.hero, (int) (effectCount.value * rate), BattleConfig.HP_END_ROUND);
                    if (!aEffect.isEmpty())
                        effectHp += aEffect.stream().mapToLong(effectEntity -> {
                            if (effectEntity.effectId < 0 || effectEntity.effectId == BattleEffectType.EFFECT_KILLER.value) {
                                aBattleEffect.add(effectEntity);
                                return 0;
                            }
                            return effectEntity.info.get(1);
                        }).sum();
                }
            }
        }
        return effectHp;
    }

    public int getTotalEffectDamageEachRound(List<EffectEntity> aBattleEffect, long maxAtk) {
        // hero.beDamage(atkInfo, null, totalDamage, BattleConfig.HP_END_ROUND)
        float rate = contain(BattleEffectType.EFFECT_SUY_NHUOC) ? CfgBattle.config.skill.suynhuoc : 1;

        Map<HeroBattleEntity, Long> mDamage = new HashMap<>();
        HeroBattleEntity heroTmp = new HeroBattleEntity();
        mDamage.put(heroTmp, 0L);
        int effectHp = 0;
        if (hero.team == 2 && hero.mode.damageEndRound > 0) { // chỉ tác dụng với team thủ
            mDamage.put(heroTmp, mDamage.get(heroTmp) + maxAtk * hero.mode.damageEndRound / 100);
//            List<EffectEntity> aEffect = hero.beDamage(null, (int) (maxAtk * hero.mode.damageEndRound / 100), BattleConfig.HP_END_ROUND);
//            if (!aEffect.isEmpty())
//                aEffect.stream().forEach(effectEntity -> {
//                    if (effectEntity.effectId < 0 || effectEntity.effectId == BattleEffectType.EFFECT_KILLER.value) {
//                        aBattleEffect.add(effectEntity);
//                    } else mDamage.put(heroTmp, mDamage.get(heroTmp) + effectEntity.info.get(1));
//
//                });
        }
        if (contain(BattleEffectType.EFFECT_ROUND_MARK)) {
            List<EffectCount> effectCounts = mEffect.get(BattleEffectType.EFFECT_ROUND_MARK);
            for (EffectCount effectCount : effectCounts) {
                if (effectCount.round == 1) {
                    if (!mDamage.containsKey(effectCount.hero)) mDamage.put(effectCount.hero, 0L);
                    mDamage.put(effectCount.hero, mDamage.get(effectCount.hero) + effectCount.value);
//                    List<EffectEntity> aEffect = hero.beDamage(effectCount.hero, effectCount.value, BattleConfig.HP_END_ROUND);
//                    if (!aEffect.isEmpty())
//                        effectHp += aEffect.stream().mapToLong(effectEntity -> {
//                            if (effectEntity.effectId < 0 || effectEntity.effectId == BattleEffectType.EFFECT_KILLER.value) {
//                                aBattleEffect.add(effectEntity);
//                                return 0;
//                            }
//                            return effectEntity.info.get(1);
//                        }).sum();
                }
            }
        }
        if (contain(BattleEffectType.EFFECT_ROUND_MARK2)) {
            List<EffectCount> effectCounts = mEffect.get(BattleEffectType.EFFECT_ROUND_MARK2);
            for (EffectCount effectCount : effectCounts) {
                if (effectCount.round == 1) {
                    if (!mDamage.containsKey(effectCount.hero)) mDamage.put(effectCount.hero, 0L);
                    mDamage.put(effectCount.hero, mDamage.get(effectCount.hero) + effectCount.value);
//                    List<EffectEntity> aEffect = hero.beDamage(effectCount.hero, effectCount.value, BattleConfig.HP_END_ROUND);
//                    if (!aEffect.isEmpty())
//                        effectHp += aEffect.stream().mapToLong(effectEntity -> {
//                            if (effectEntity.effectId < 0 || effectEntity.effectId == BattleEffectType.EFFECT_KILLER.value) {
//                                aBattleEffect.add(effectEntity);
//                                return 0;
//                            }
//                            return effectEntity.info.get(1);
//                        }).sum();
                }
            }
        }
        long totalDamage = mDamage.values().stream().mapToLong(Long::longValue).sum();
        if (totalDamage > 0) {
            List<EffectEntity> aEffect = hero.beDamage(null, totalDamage, BattleConfig.HP_END_ROUND, false, false);
            if (!aEffect.isEmpty()) {
                effectHp += aEffect.stream().mapToLong(effectEntity -> {
                    if (effectEntity.effectId < 0 || effectEntity.effectId == BattleEffectType.EFFECT_KILLER.value) {
                        aBattleEffect.add(effectEntity);
                        return 0;
                    }
                    return effectEntity.info.get(1);
                }).sum();
            }
            // log damage và tính ai giết địch
            HeroBattleEntity killHero = null;
            for (HeroBattleEntity hero : mDamage.keySet()) {
                if (hero.heroId != 0) {
                    hero.addLogDamage((effectHp * mDamage.get(hero) / totalDamage));
                    killHero = hero;
                }
            }
            if (!hero.isAlive() && killHero != null) {
                hero.mode.addHeroDie(hero, killHero, aBattleEffect);
            }
        }
        // sát thương trực tiếp
        if (contain(BattleEffectType.EFFECT_DICH_BENH)) {
            List<EffectCount> effectCounts = mEffect.get(BattleEffectType.EFFECT_DICH_BENH);
            for (EffectCount effectCount : effectCounts) {
                long tmpHp = hero.addHp(effectCount.hero, -effectCount.value, null);
                effectHp += tmpHp;
                if (effectCount.hero != null)
                    hero.mode.analysis.cntTotalDamageDot(effectCount.hero.id, Math.abs(effectHp));
            }
        }
        // sát thương trừ qua giáp ....
        for (BattleEffectType effectType : BattleEffectType.aEffectDamageByRound) {
            if (contain(effectType)) {
                List<EffectCount> effectCounts = mEffect.get(effectType);
                for (EffectCount effectCount : effectCounts) {
                    List<EffectEntity> aEffect = hero.beDamage(effectCount.hero, (int) (effectCount.value * rate), BattleConfig.HP_END_ROUND, true);
                    if (!aEffect.isEmpty())
                        effectHp += aEffect.stream().mapToLong(effectEntity -> {
                            if (effectEntity.effectId < 0 || effectEntity.effectId == BattleEffectType.EFFECT_KILLER.value) {
                                aBattleEffect.add(effectEntity);
                                return 0;
                            }
                            return effectEntity.info.get(1);
                        }).sum();
                    System.out.println("effectHp x = " + effectHp);
                    if (effectCount.hero != null)
                        hero.mode.analysis.cntTotalDamageDot(effectCount.hero.id, Math.abs(effectHp));
                }
            }
        }
        return effectHp;
    }

    public int getTotalEffectDamageEachRoundBackup(List<EffectEntity> aBattleEffect, long maxAtk) {
        // hero.beDamage(atkInfo, null, totalDamage, BattleConfig.HP_END_ROUND)
        float rate = contain(BattleEffectType.EFFECT_SUY_NHUOC) ? CfgBattle.config.skill.suynhuoc : 1;

        int effectHp = 0;
        if (hero.team == 2 && hero.mode.damageEndRound > 0) { // chỉ tác dụng với team thủ
            List<EffectEntity> aEffect = hero.beDamage(null, (int) (maxAtk * hero.mode.damageEndRound / 100), BattleConfig.HP_END_ROUND);
            if (!aEffect.isEmpty())
                effectHp += aEffect.stream().mapToLong(effectEntity -> {
                    if (effectEntity.effectId < 0 || effectEntity.effectId == BattleEffectType.EFFECT_KILLER.value) {
                        aBattleEffect.add(effectEntity);
                        return 0;
                    }
                    return effectEntity.info.get(1);
                }).sum();
        }
        if (contain(BattleEffectType.EFFECT_ROUND_MARK)) {
            List<EffectCount> effectCounts = mEffect.get(BattleEffectType.EFFECT_ROUND_MARK);
            for (EffectCount effectCount : effectCounts) {
                if (effectCount.round == 1) {
                    List<EffectEntity> aEffect = hero.beDamage(effectCount.hero, effectCount.value, BattleConfig.HP_END_ROUND);
                    if (!aEffect.isEmpty())
                        effectHp += aEffect.stream().mapToLong(effectEntity -> {
                            if (effectEntity.effectId < 0 || effectEntity.effectId == BattleEffectType.EFFECT_KILLER.value) {
                                aBattleEffect.add(effectEntity);
                                return 0;
                            }
                            return effectEntity.info.get(1);
                        }).sum();
                }
            }
        }
        if (contain(BattleEffectType.EFFECT_ROUND_MARK2)) {
            List<EffectCount> effectCounts = mEffect.get(BattleEffectType.EFFECT_ROUND_MARK2);
            for (EffectCount effectCount : effectCounts) {
                if (effectCount.round == 1) {
                    List<EffectEntity> aEffect = hero.beDamage(effectCount.hero, effectCount.value, BattleConfig.HP_END_ROUND);
                    if (!aEffect.isEmpty())
                        effectHp += aEffect.stream().mapToLong(effectEntity -> {
                            if (effectEntity.effectId < 0 || effectEntity.effectId == BattleEffectType.EFFECT_KILLER.value) {
                                aBattleEffect.add(effectEntity);
                                return 0;
                            }
                            return effectEntity.info.get(1);
                        }).sum();
                }
            }
        }
        for (BattleEffectType effectType : BattleEffectType.aEffectDamageByRound) {
            if (contain(effectType)) {
                List<EffectCount> effectCounts = mEffect.get(effectType);
                for (EffectCount effectCount : effectCounts) {
                    List<EffectEntity> aEffect = hero.beDamage(effectCount.hero, (int) (effectCount.value * rate), BattleConfig.HP_END_ROUND, true);
                    if (!aEffect.isEmpty())
                        effectHp += aEffect.stream().mapToLong(effectEntity -> {
                            if (effectEntity.effectId < 0 || effectEntity.effectId == BattleEffectType.EFFECT_KILLER.value) {
                                aBattleEffect.add(effectEntity);
                                return 0;
                            }
                            return effectEntity.info.get(1);
                        }).sum();
                    if (effectCount.hero != null)
                        hero.mode.analysis.cntTotalDamageDot(effectCount.hero.id, Math.abs(effectHp));
                }
            }
        }
        return effectHp;
    }

    /**
     * Tất cả các việc cần làm khi remove 1 effect
     */
    private void removeEffect(BattleEffectType effectType, EffectCount effectCount, List<EffectEntity> aEffect) {
        if (BattleEffectType.isBuffIndex(effectType.value)) {
            aEffect.add(EffectEntity.getRemoveBuffIndexInstance(hero, effectType.value, effectCount));
        }
        // TODO đây là effect buff chỉ số, cần tính lại chỉ số sau khi buff
        if (effectType.pointIndex >= 0) {
            hero.point.set(effectType.pointIndex, hero.point.get(effectType.baseIndex) + countBattleEffect(effectType));
            if (hero.point.get(effectType.pointIndex) < 0 && effectType.pointIndex != Point.SPEC_MORE_HEAL)
                hero.point.set(effectType.pointIndex, 0);

            if (effectType.pointIndex == Point.SPEED) hero.mode.sortHeroSpeed();
            else if (effectType.pointIndex == Point.ATTACK && effectCount.skillType != null) { // cần tính lại nếu buff công theo cap
                if (effectCount.skillType.equals(SkillEffectType.STEAL_ATTACK.value)) {
                    hero.point.add(Point.TOTAL_STEAL_ATTACK, -effectCount.value);
                } else if (effectCount.skillType.equals(SkillEffectType.COPY_ENEMY_ATTACK.value)) {
                    hero.point.add(Point.TOTAL_COPY_ATTACK, -effectCount.value);
                } else if (effectCount.skillType.equals(SkillEffectType.COPY_ENEMY_ATTACK2.value)) {
                    hero.point.add(Point.TOTAL_COPY_ATTACK2, -effectCount.value);
                }
            }
        }
    }
    //endregion
}
