package monster.dao.mapping.main;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import lombok.Data;
import monster.service.user.Bonus;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.util.List;

@Entity
@Table(name = "res_item_use")
@Data
public class ResItemUseEntity {
    @Id
    private int id;
    private String name;
    private String shortDesc, desc, preview, dropPosition;
    private int sellPrice, type;

    public List<List<Long>> getListBonus() {
        if (type != 3) return null;
        return Bonus.parse(new Gson().fromJson(preview, new TypeToken<List<Long>>() {
        }.getType()));
    }
}
