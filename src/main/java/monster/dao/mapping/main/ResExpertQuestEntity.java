package monster.dao.mapping.main;

import com.google.gson.JsonArray;
import grep.helper.GsonUtil;
import lombok.Data;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.util.List;

@Entity
@Table(name = "res_expert_quest")
@Data
public class ResExpertQuestEntity {
    @Id
    private int id;
    private Integer questType, point;
    private String questData, bonusFree;

    public List<Long> getBonus() {
        return GsonUtil.strToListLong(bonusFree);
    }

    public long getValue() {
        JsonArray arr = GsonUtil.parseJsonArray(questData);
        if (arr.size() == 0) return 0;
        return arr.get(0).getAsLong();
    }

    public long getValue2() {
        JsonArray arr = GsonUtil.parseJsonArray(questData);
        if (arr.size() < 2) return 0;
        return arr.get(1).getAsLong();
    }
}
