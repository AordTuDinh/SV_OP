package monster.dao.mapping.main;

import lombok.Data;
import monster.config.penum.ItemType;

import javax.persistence.*;

@Entity
@Table(name = "res_item")
@Data
public class ResItemEntity {
    @Id
    int id;
    String name, color, pointDesc;
    int forgeCost, type, forgeMaterial, materialNumber, star, sellPrice;
    @Column(name = "class")
    String clazz;

    @Transient
    ItemType colorType, itemType;

    public void init() {
        itemType = ItemType.getByType(type);
        colorType = ItemType.getByColor(color);
    }
}
