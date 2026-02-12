package monster.service.battle.dependence;

public class BattleHeroAnalysis {
    private int idHero;
    public int cntAlive;
    public long cntMaxDamageTurn, cntTotalDamageDot;
    public int cntStun, cntStone, cntFreeze, cntFear, cntLostTurn, cntNormalAttack, cntCounterAttack;
    public int cntActiveSkill, cntPassive1, cntPassive2, cntPassive3, cntWeaken, cntExhaust, cntMark;

    public BattleHeroAnalysis(int idHero) {
        this.idHero = idHero;
    }
}
