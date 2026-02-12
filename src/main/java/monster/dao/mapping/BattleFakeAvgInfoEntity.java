package monster.dao.mapping;

import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "battle_fake_avg_info")
@Data
@NoArgsConstructor
public class BattleFakeAvgInfoEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    long id;
    long avgId, heroId, heroKey,team;

    long avgDamage, avgDamageNormal, avgDamageDot, avgHpHeal, avgMaxDamageTurn;
    int avgRoundAlive, avgNumAttackNormal, avgNumActive, avgNumPassive1, avgNumPassive2, avgNumPassive3,
            avgNumLostTurn, avgNumStun, avgNumStone, avgNumFreeze, avgNumFear, avgNumWeaken, avgNumExhaust;

    public BattleFakeAvgInfoEntity(long avgId, long heroId, int heroKey, int team) {
        this.avgId = avgId;
        this.heroId = heroId;
        this.heroKey = heroKey;
        this.team = team;
    }

    public List<Long> getInfo() {
        List<Long> aLong = new ArrayList<>();
        aLong.add(heroId);
        aLong.add(heroKey);
        aLong.add(team);
        aLong.add(avgDamage);
        aLong.add(avgDamageNormal);
        aLong.add(avgDamageDot);
        aLong.add(avgHpHeal);
        aLong.add(avgMaxDamageTurn);
        aLong.add((long) avgRoundAlive);
        aLong.add((long) avgNumAttackNormal);
        aLong.add((long) avgNumActive);
        aLong.add((long) avgNumPassive1);
        aLong.add((long) avgNumPassive2);
        aLong.add((long) avgNumPassive3);
        aLong.add((long) avgNumLostTurn);
        aLong.add((long) avgNumStun);
        aLong.add((long) avgNumStone);
        aLong.add((long) avgNumFreeze);
        aLong.add((long) avgNumFear);
        aLong.add((long) avgNumWeaken);
        aLong.add((long) avgNumExhaust);

        return aLong;
    }

}
