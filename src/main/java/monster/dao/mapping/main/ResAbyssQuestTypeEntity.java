package monster.dao.mapping.main;

import grep.helper.GsonUtil;
import grep.helper.StringHelper;
import lombok.Getter;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.util.List;

@Entity
@Table(name = "dson_main.res_abyss_quest_type")
public class ResAbyssQuestTypeEntity {
    @Getter
    @Id
    private int typeId;
    @Getter
    private String title;
    private String style;
    private String typeData;

    public List<Integer> getStyle() {
        return GsonUtil.strToListInt(style);
    }

    public List<List<Integer>> getTypeData() {
        return GsonUtil.strTo2ListInt(typeData);
    }

    public int getCountDim(List<Integer> listStyle) {
        return listStyle.size();
    }

    public boolean isSpecial(){
        return StringHelper.isEmpty(style) || StringHelper.isEmpty(typeData);
    }
}
