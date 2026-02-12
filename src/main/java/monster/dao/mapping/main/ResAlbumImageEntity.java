package monster.dao.mapping.main;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import monster.object.PointDescHeroEntity;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.Transient;
import java.io.Serializable;

@Entity
@Table(name = "res_album_image")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ResAlbumImageEntity implements Serializable {
    @Id
    public int albumId, imageId;
    public int splitRow, splitCol;
    public int requiredLevel, requiredImageId, isRelease;
    public String buffData;

    @Transient
    public int numberFragment;
    @Transient
    PointDescHeroEntity[] buffEffect;

    public boolean isRelease() {
        return isRelease == 1;
    }

    public String key() {
        return String.format("%s_%s", albumId, imageId);
    }

    public PointDescHeroEntity[] getBuffEffect() {
        if (buffEffect == null) {
            buffEffect = new Gson().fromJson(buffData, new TypeToken<PointDescHeroEntity[]>() {
            }.getType());
        }
        return buffEffect;
    }

}
