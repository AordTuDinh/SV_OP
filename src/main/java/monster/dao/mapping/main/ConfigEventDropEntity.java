package monster.dao.mapping.main;

import lombok.Data;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;
import java.util.Date;

@Entity
@Table(name = "config_event_drop")
@Data
public class ConfigEventDropEntity implements Serializable {
    @Id
    int id;
    Date startDate, endDate;
    int numberOfDrop, maxNumberDrop, itemId;
    String bonus;
    float rate;
}
