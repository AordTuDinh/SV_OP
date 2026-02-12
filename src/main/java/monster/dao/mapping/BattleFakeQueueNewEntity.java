package monster.dao.mapping;

import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;

@Entity
@Table(name = "battle_fake_queue_new")
@Data
@NoArgsConstructor
public class BattleFakeQueueNewEntity {
    @Id
    long userBattleFakeId;

    public BattleFakeQueueNewEntity(long userBattleFakeId){
        this.userBattleFakeId = userBattleFakeId;
    }
}
