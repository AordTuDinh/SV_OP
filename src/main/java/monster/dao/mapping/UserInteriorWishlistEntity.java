package monster.dao.mapping;

import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;

@Entity
@Table(name = "user_interior_wishlist")
@Data
@NoArgsConstructor
public class UserInteriorWishlistEntity {
    @Id
    int userId;
    String wishlist;

    public UserInteriorWishlistEntity(int userId) {
        this.userId = userId;
        wishlist = "[]";
    }
}
