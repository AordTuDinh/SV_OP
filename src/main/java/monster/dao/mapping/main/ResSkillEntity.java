package monster.dao.mapping.main;

import lombok.Data;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;

@Entity
@Table(name = "res_skill")
@Data
public class ResSkillEntity {
    @Id
    int id;
    int dataId, animation;
    String description, data, changeSkill;
}
