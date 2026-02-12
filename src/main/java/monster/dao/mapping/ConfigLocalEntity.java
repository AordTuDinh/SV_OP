package monster.dao.mapping;

import lombok.Data;

import javax.persistence.Entity;
import javax.persistence.Id;

@Entity
@Data
public class ConfigLocalEntity {
    @Id
    private String k;
    private String v;
}
