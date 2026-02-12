package monster.dao.mapping;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import monster.config.CfgCluster;
import monster.service.monitor.ClanMonitor;
import monster.service.monitor.UserOnline;
import protocol.Pbmethod;

import javax.persistence.*;
import java.util.Date;

@Entity
@Table(name = "user_arena_swap_bet")
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Data
public class UserArenaSwapBetEntity implements java.io.Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    private int eventId, userId, clusterId;
    private int matchIndex, betNumber, result;
    @Builder.Default
    private Date dateCreated = new Date();

}
