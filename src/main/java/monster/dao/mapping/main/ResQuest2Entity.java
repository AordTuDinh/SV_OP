package monster.dao.mapping.main;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.reflect.TypeToken;
import grep.helper.GsonUtil;
import lombok.Data;
import monster.config.penum.MaterialType;
import monster.config.penum.MonsterType;
import monster.service.battle.common.entity.HeroInfoEntity;
import monster.service.resource.ResMonster;
import monster.service.user.Bonus;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.Transient;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "res_quest2")
@Data
public class ResQuest2Entity {
    @Id
    private int id;
    private int questType;
    private String data, bonus, title;

    public List<Long> getBonus() {
        return new Gson().fromJson(bonus, new TypeToken<ArrayList<Long>>() {
        }.getType());
    }

    public int getValue1() {
        return GsonUtil.parseJsonArray(data).get(0).getAsInt();
    }

    public int getValue2() {
        return GsonUtil.parseJsonArray(data).get(1).getAsInt();
    }
}
