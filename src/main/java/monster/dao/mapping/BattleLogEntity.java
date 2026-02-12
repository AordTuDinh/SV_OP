package monster.dao.mapping;

import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.io.Serializable;
import java.util.Date;

@Entity
@Table(name = "battle_log")
@Data
@NoArgsConstructor
public class BattleLogEntity implements Serializable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    int id;
    String title;
    int battleType;
    Date dateCreated;

    public BattleLogEntity(String title, int battleType) {
        this.title = title;
        this.battleType = battleType;
        this.dateCreated = new Date();
    }
}
