package monster.dao.mapping;

import lombok.Data;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;

@Entity
@Table(name = "config_event")
@Data
public class ConfigEvent {
    @Id
    int id;
    String metadata;

    public ConfigEvent() {
    }
}
