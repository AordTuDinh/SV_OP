package monster.dao.mapping.main;

import grep.helper.GsonUtil;
import grep.helper.LogicUtil;
import lombok.Getter;
import monster.config.CfgInterior;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;

@Entity
@Table(name = "dson_main.res_interior_hero")
@Getter
public class ResInteriorHeroEntity {
    @Id
    int heroKey;
    String heroName;
    String images;
    int status;
    int release;

    public List<Integer> getAImage() {
        List<Integer> aImageId = GsonUtil.strToListInt(images);

        while (aImageId.size() > CfgInterior.config.getNumberSlot()) {
            aImageId.remove(aImageId.size() - 1);
        }
        return aImageId;
    }

    public List<Integer> getFullData(){
        return GsonUtil.strToListInt(images);
    }

    public int getWallpaper() {
        return LogicUtil.getLast(getFullData());
    }

    public boolean isCompleted() {
        return status == 1;
    }

    public boolean isDataError(){
        List<Integer> aImageId = GsonUtil.strToListInt(images);
        return aImageId.size() != 19;
    }
}
