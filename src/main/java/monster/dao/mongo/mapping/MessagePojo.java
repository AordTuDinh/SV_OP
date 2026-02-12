package monster.dao.mongo.mapping;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@NoArgsConstructor
public class MessagePojo {
    private String message;
    private Date dateCreated = new Date();

    public MessagePojo(String message) {
        this.message = message;
    }
}
