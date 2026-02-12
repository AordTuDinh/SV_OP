package monster.dao.mapping;

import lombok.*;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.Transient;
import java.io.Serializable;

@Entity
@Table(name = "user_team")
@NoArgsConstructor
@Data
public class UserTeamEntity implements Serializable {
    @Id
    int userId, teamId;
    int power, serverId;
    String info, data;

    public UserTeamEntity(int userId, int teamId, int serverId) {
        this.userId = userId;
        this.teamId = teamId;
        this.serverId = serverId;
    }

}
