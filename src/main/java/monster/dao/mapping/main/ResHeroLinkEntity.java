package monster.dao.mapping.main;

import lombok.Data;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;

@Entity
@Table(name = "res_hero_link")
@Data
public class ResHeroLinkEntity {
    @Id
    private int id;
    private int id_5star, id_6star, id_10star, id_4star;
}
