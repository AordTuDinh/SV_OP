package monster.dao.mapping.main;

import grep.helper.GsonUtil;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import monster.config.penum.MarketType;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "shop_new_detail")
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Data
public class ShopNewDetailEntity implements Serializable {
    @Id
    int id;
    int marketLevel, show, limit, special;
    String price, item;

    public boolean isShow() {
        return show == 1;
    }

}
