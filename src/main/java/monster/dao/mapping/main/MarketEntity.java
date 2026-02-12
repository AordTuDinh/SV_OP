package monster.dao.mapping.main;

import grep.helper.GsonUtil;
import lombok.Data;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.Transient;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "market")
@Data
public class MarketEntity implements Serializable {
    @Id
    int id;
    int type, showNumber;
    long timeRefresh;
    String priceReset;

    public List<Long> getListPriceReset() {
        if (priceReset.equals("[0,0]")) return new ArrayList<>();
        return GsonUtil.strToListLong(priceReset);
    }
}
