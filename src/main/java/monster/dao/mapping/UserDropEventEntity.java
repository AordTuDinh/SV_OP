package monster.dao.mapping;

import grep.database.DBJPA;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;

@Entity
@Table(name = "user_drop_event")
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Data
public class UserDropEventEntity implements Serializable {
    @Id
    int userId;
    @Id
    String k;
    int numberCheck, numberDrop;

    public void update(int numberCheck, int numberDrop) {
        this.numberCheck = numberCheck;
        this.numberDrop = numberDrop;
        DBJPA.update(this);
    }
}
