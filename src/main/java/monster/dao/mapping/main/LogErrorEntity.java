package monster.dao.mapping.main;

import lombok.Data;

import javax.persistence.Entity;
import javax.persistence.Id;
import java.util.Date;

/**
 * Created by vieth_000 on 6/19/2017.
 */
@Entity
@Data
public class LogErrorEntity {

    @Id
    private int id;
    private String message;
    private boolean notify;
    private Date dateCreated;

    public LogErrorEntity() {
    }

    public LogErrorEntity(String msg) {
        this.message = msg;
        this.dateCreated = new Date();
    }

}
