package monster.dao.mapping;

import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;

@Entity
@Table(name = "event_reward")
@Data
@NoArgsConstructor
public class EventRewardEntity implements Serializable {
    @Id
    int serverId, eventId;
    @Id
    String eventKey;
    String logs;

    public EventRewardEntity(int serverId, int eventId, String eventKey) {
        this.serverId = serverId;
        this.eventId = eventId;
        this.eventKey = eventKey;
        this.logs = "";
    }
}
