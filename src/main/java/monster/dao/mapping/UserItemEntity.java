package monster.dao.mapping;

import lombok.Data;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.Transient;
import java.io.Serializable;

@Entity
@Table(name = "user_item")
@Data
public class UserItemEntity implements Serializable {
    @Id
    int userId, itemId;
    int number;

    @Transient
    int numberUsing;

    public UserItemEntity() {
    }

    public UserItemEntity(int userId, int itemId, int number) {
        this.userId = userId;
        this.itemId = itemId;
        this.number = number;
    }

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
        this.number += value;
    }
}
