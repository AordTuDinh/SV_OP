package monster.dao.mapping.main;

import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;

@Entity
@Table(name = "res_labyrinth_map")
@NoArgsConstructor
@Data
public class ResLabyrinthMapEntity {
    @Id
    private int id;
    private int level, mapType;
    private String data;

    public String getK() {
        return level + "_" + mapType;
    }
}
