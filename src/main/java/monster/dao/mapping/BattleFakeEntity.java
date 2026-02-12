package monster.dao.mapping;

import lombok.Data;

import javax.persistence.*;

@Entity
@Table(name = "battle_fake")
@Data
public class BattleFakeEntity {
    @Id
    long battleId;
    long avgId;
    int isWin, roundEnd;

    public void setBattleFake(long avgId, long battleId, int isWin, int roundEnd) {
        this.battleId = battleId;
        this.avgId = avgId;
        this.isWin = isWin;
        this.roundEnd = roundEnd;
    }
}
