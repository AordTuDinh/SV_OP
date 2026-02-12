package monster.dao.mapping.main;

import lombok.Data;
import monster.config.penum.ItemType;

import javax.persistence.*;

@Entity
@Table(name = "res_e_hero_grow")
@Data
public class ResEHeroGrowEntity {
    @Id
    int id;
    float growAtk;
    float growHp;
}
