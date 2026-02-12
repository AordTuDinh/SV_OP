package monster.dao.mapping.main;

import lombok.Data;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;

@Entity
@Table(name = "res_skin")
@Data
public class ResSkinEntity {
    @Id
    int id;
    String points, heroKeys;
}
