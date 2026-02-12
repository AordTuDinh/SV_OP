package monster.dao.mapping.main;

import grep.helper.GsonUtil;
import lombok.Getter;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "dson_main.res_abyss_reward")
@NoArgsConstructor
public class ResAbyssRewardEntity {
    @Getter
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    int id;
    @Getter
    String nameKey;
    @Getter
    String content;
    String reward;
    @Getter
    int target;

    public List<Long> getAllReward() {
        List<Long> result = new ArrayList<>();
        List<List<Long>> listBonus = GsonUtil.strTo2ListLong(reward);
        for (int i = 0; i < listBonus.size(); i++) {
            if (i != 0) result.add(-1L);
            result.addAll(listBonus.get(i));
        }
        return result;
    }
}
