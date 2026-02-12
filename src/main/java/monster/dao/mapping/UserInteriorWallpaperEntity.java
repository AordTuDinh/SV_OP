package monster.dao.mapping;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import monster.object.MyUser;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;

@Entity
@Table(name = "user_interior_wallpaper")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserInteriorWallpaperEntity implements Serializable {
    @Id
    int userId, wallpaperId;

//    public UserInteriorWallpaperEntity(int userId) {
//        this.userId = userId;
//        wishlist = "[]";
//    }
//
//    public Set<Integer> getWishlist() {
//        if (!StringHelper.isEmpty(wishlist)) {
//            Set<Integer> aSet = new HashSet<>();
//            List<Integer> aHeroId = GsonUtil.strToListInt(wishlist);
//            for (Integer integer : aHeroId) {
//                if (integer >= 1) aSet.add(integer);
//            }
//
//            return aSet;
//        }
//
//        return new HashSet<>();
//    }

}
