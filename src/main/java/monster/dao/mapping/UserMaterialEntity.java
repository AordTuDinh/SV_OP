package monster.dao.mapping;

import lombok.Data;
import monster.config.penum.MaterialType;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;

@Entity
@Table(name = "user_material")
@Data
public class UserMaterialEntity implements Serializable {
    @Id
    int userId, typeId, materialId;
    long number;

    public UserMaterialEntity() {
    }

    public UserMaterialEntity(int userId, MaterialType mType, int number) {
        this.userId = userId;
        this.typeId = mType.type;
        this.materialId = mType.id;
        this.number = number;
    }

    public UserMaterialEntity(int userId, int typeId, int materialId, long number) {
        this.userId = userId;
        this.typeId = typeId;
        this.materialId = materialId;
        this.number = number;
    }

    public void add(long value) {
        number += value;
    }

    public String getKey() {
        return String.format("%s_%s", typeId, materialId);
    }
}
