package monster.dao.mapping;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import monster.config.penum.MaterialType;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.Transient;
import java.io.Serializable;

@Entity
@Table(name = "user_skin")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserSkinEntity implements Serializable {
    @Id
    int userId, skinId;
    int number;

    @Transient
    int numberUsing;

    public boolean isAvailable() {
        return number - numberUsing > 0;
    }

    public void using() {
        numberUsing++;
    }

    public void release() {
        numberUsing--;
    }

    public void add(int value) {
        number += value;
    }

}
