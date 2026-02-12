package monster.dao.mapping;

import grep.helper.GsonUtil;
import grep.helper.StringHelper;
import lombok.Data;
import lombok.NoArgsConstructor;
import monster.config.CfgInterior;
import monster.dao.mapping.main.ResInteriorCollectionEntity;
import monster.dao.mapping.main.ResInteriorItemEntity;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;
import java.util.List;

@Entity
@Table(name = "user_interior_collection")
@Data
@NoArgsConstructor
public class UserInteriorCollectionEntity implements Serializable {
    @Id
    int userId, heroKey;
    String dataCreated;

    public UserInteriorCollectionEntity(int userId, int heroKey) {
        this.userId = userId;
        this.heroKey = heroKey;
        this.dataCreated = "[]";
    }

    public List<Integer> getNewDataCreated(List<Integer> allNewItemKeyForHero) {
        List<Integer> dataCreatedAsList = GsonUtil.strToListInt(dataCreated);
        for (int newItemKey : allNewItemKeyForHero) {
            ResInteriorItemEntity resItem = CfgInterior.mResItem.get(newItemKey);
            dataCreatedAsList.add(resItem.getId());
            if (dataCreatedAsList.size() == CfgInterior.mCollection.get(heroKey).getACollection().size()) dataCreatedAsList.clear();
        }

        return dataCreatedAsList;
    }

    public List<Integer> getDataCreated() {
        return GsonUtil.strToListInt(dataCreated);
    }
}
