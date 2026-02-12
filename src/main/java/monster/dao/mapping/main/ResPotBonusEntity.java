package monster.dao.mapping.main;

import grep.helper.GsonUtil;
import lombok.Getter;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.util.List;

@Entity
@Table(name = "dson_main.res_interior_wallpaper")
@Getter
public class ResPotBonusEntity {
    @Id
    private int bonusId;
    private String bonus;

    public List<Long> getABonus(){
        return GsonUtil.strToListLong(bonus);
    }
}
