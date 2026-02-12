package monster.dao.mapping;

import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "battle_fake_info")
@Data
@NoArgsConstructor
public class BattleFakeInfoEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    long id;
    long battleId, heroId, heroKey,team;
    long totalDamage, totalDamageNormal, totalDamageDot, totalHpHeal, maxDamageTurn;
    int roundAlive, numAttackNormal, numActive, numPassive1, numPassive2,
            numPassive3, numLostTurn, numStun, numStone, numFreeze, numFear, numWeaken, numExhaust;
    String roundStartPercentHp;

    public BattleFakeInfoEntity(long battleId, long heroId, int heroKey, int team) {
        this.battleId = battleId;
        this.heroId = heroId;
        this.heroKey = heroKey;
        this.team = team;
    }

    public void setHeroInfo(long totalDamage, long totalDamageNormal, long totalDamageDot, long totalHpHeal, long maxDamageTurn, int turnAlive,
                            String roundStartPercentHp, int numAttackNormal, int numActive, int numPassive1, int numPassive2, int numPassive3,
                            int numLostTurn, int numStun, int numStone, int numFreeze, int numFear, int numWeaken, int numExhaust) {
        this.totalDamage = totalDamage;
        this.totalDamageNormal = totalDamageNormal;
        this.totalDamageDot = totalDamageDot;
        this.totalHpHeal = totalHpHeal;
        this.maxDamageTurn = maxDamageTurn;
        this.roundAlive = turnAlive;
        this.roundStartPercentHp = roundStartPercentHp;
        this.numAttackNormal = numAttackNormal;
        this.numActive = numActive;
        this.numPassive1 = numPassive1;
        this.numPassive2 = numPassive2;
        this.numPassive3 = numPassive3;
        this.numLostTurn = numLostTurn;
        this.numStun = numStun;
        this.numStone = numStone;
        this.numFreeze = numFreeze;
        this.numFear = numFear;
        this.numWeaken = numWeaken;
        this.numExhaust = numExhaust;
    }

    public List<Long> getInfo() {
        List<Long> aLong = new ArrayList<>();
        aLong.add(heroId);
        aLong.add(heroKey);
        aLong.add(team);
        aLong.add(totalDamage);
        aLong.add(totalDamageNormal);
        aLong.add(totalDamageDot);
        aLong.add(totalHpHeal);
        aLong.add(maxDamageTurn);
        aLong.add((long) roundAlive);
        aLong.add((long) numAttackNormal);
        aLong.add((long) numActive);
        aLong.add((long) numPassive1);
        aLong.add((long) numPassive2);
        aLong.add((long) numPassive3);
        aLong.add((long) numLostTurn);
        aLong.add((long) numStun);
        aLong.add((long) numStone);
        aLong.add((long) numFreeze);
        aLong.add((long) numFear);
        aLong.add((long) numWeaken);
        aLong.add((long) numExhaust);

        return aLong;
    }
}
