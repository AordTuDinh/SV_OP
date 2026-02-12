package monster.dao.mapping.main;

import grep.helper.GsonUtil;
import lombok.Data;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "dson_main.res_interior_gallery")
@Data
public class ResInteriorGalleryEntity {
    @Id
    int galleryId;
    String name;
    String itemSet;

    public Set<Integer> getItemSet(){
        return new HashSet<>(GsonUtil.strToListInt(itemSet));
    }
}
