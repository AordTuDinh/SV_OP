package monster.dao.mapping.main;

import com.google.gson.Gson;
import lombok.Data;
import monster.object.PointDescArtifactEntity;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.Transient;

@Entity
@Table(name = "res_avatar2")
@Data
public class ResAvatar2Entity {
    @Id
    private int id;
    private String name, description;
    private int avatarType, avatarId;
    private String buffPoint;

    @Transient
    PointDescArtifactEntity effect;

    public void init() {
        effect = new Gson().fromJson(buffPoint, PointDescArtifactEntity.class);
    }

    public String getK() {
        return String.format("%s_%s", avatarType, avatarId);
    }

}
