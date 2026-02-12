package monster.dao.mapping.main;

import grep.helper.GsonUtil;
import lombok.Data;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.util.*;

@Entity
@Table(name = "dson_main.res_boss_server")
@Data
public class ResBossServerEntity {
    @Id
    int id;
    long power;
    String level, team, bonus;
    int avatarShow;

    public List<Integer> getALevel() {
        return GsonUtil.strToListInt(level);
    }

    public List<Integer> getAHero() {
        return GsonUtil.strToListInt(team);
    }
}
