package monster.dao.mapping.main;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.Entity;
import javax.persistence.Id;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ConfigFunctionEntity {

    @Id
    private int id;
    private String name;
    private int isEnable, isNotify;

}
