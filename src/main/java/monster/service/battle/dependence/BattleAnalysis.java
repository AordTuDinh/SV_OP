package monster.service.battle.dependence;

import monster.service.battle.common.config.BattleEffectType;
import monster.service.battle.common.entity.HeroBattleEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BattleAnalysis {
    public int i = -1;

    public Map<Integer, List<Integer>> percentHp = new HashMap<>();

    private Map<Integer, BattleHeroAnalysis> mHero = new HashMap<>();

    public BattleHeroAnalysis get(int idHero) {
        return mHero.get(idHero);
    }

    public void addControlEffect(HeroBattleEntity atkHero, HeroBattleEntity targetHero, BattleEffectType battleEffect) {
        try {
            int idHero = atkHero != null ? atkHero.id : 0;
            if (idHero != 0) {
                BattleHeroAnalysis hero = get(idHero);
                switch (battleEffect) {
                    case EFFECT_STONE:
                        hero.cntStone++;
                        break;
                    case EFFECT_STUN:
                        hero.cntStun++;
                        break;
                    case EFFECT_FREEZE:
                        hero.cntFreeze++;
                        break;
                    case EFFECT_FEAR:
                        hero.cntFear++;
                        break;
                    case EFFECT_WEAKEN:
                        hero.cntWeaken++;
                        break;
                    case EFFECT_SUY_NHUOC:
                        hero.cntExhaust++;
                        break;
                }
            }
            targetHero.cntLostTurn(battleEffect);
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    public void cntMaxDamageTurn(int idHero, long damage) {
        try {
            if (get(idHero) != null)
                get(idHero).cntMaxDamageTurn = Math.max(damage, Math.abs(get(idHero).cntMaxDamageTurn));
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    public void cntTotalDamageDot(int idHero, long damage) {
        try {
            if (get(idHero) != null)
                get(idHero).cntTotalDamageDot += Math.abs(damage);
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    public void cntPercentHpStart(int idHero, int percentHp) {
        try {
            if (this.percentHp.containsKey(idHero))
                this.percentHp.get(idHero).add(percentHp);
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    public void init(List<HeroBattleEntity> aHero) {
        for (HeroBattleEntity hero : aHero) {
            if (hero != null && !mHero.containsKey(hero.id)) {
                mHero.put(hero.id, new BattleHeroAnalysis(hero.id));
                percentHp.put(hero.id, new ArrayList<>());
            }
        }
    }
}
