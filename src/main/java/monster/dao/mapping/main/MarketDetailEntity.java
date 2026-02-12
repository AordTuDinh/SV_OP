package monster.dao.mapping.main;

import grep.helper.GsonUtil;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import monster.config.penum.MarketType;
import monster.service.resource.ResHero;
import protocol.Pbmethod;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;

@Entity
@Table(name = "market")
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Data
public class MarketDetailEntity implements Serializable {
    @Id
    int id;
    int marketId, show, stock, itemOrder;
    int typeHard;
    String price, item;
    float percent;

    public boolean isShow() {
        return show == 1;
    }

    public void checkRandomItem() {
        if (item.equals("[3,2,-1,20]")) {
            item = String.format("[3,2,%s,20]", ResHero.getRandomHeroSameStar(3).id);
        }
    }

    public Pbmethod.CommonVector.Builder toProtoUnlimitedNew() {
        Pbmethod.CommonVector.Builder builder = Pbmethod.CommonVector.newBuilder();
        builder.addALong(id).addALong(100);
        builder.addAllALong(GsonUtil.strToListLong(price));
        builder.addALong(-1);
        builder.addAllALong(GsonUtil.strToListLong(item));
        return builder;
    }

    public Pbmethod.CommonVector.Builder toProtoUnlimited() {
        Pbmethod.CommonVector.Builder builder = Pbmethod.CommonVector.newBuilder();
        builder.addALong(id).addALong(MarketType.ITEM_AVAILABLE);
        builder.addAllALong(GsonUtil.strToListLong(price));
        builder.addALong(-1);
        builder.addAllALong(GsonUtil.strToListLong(item));
        return builder;
    }

    public Pbmethod.CommonVector.Builder toProtoStock(int index) {
        Pbmethod.CommonVector.Builder builder = Pbmethod.CommonVector.newBuilder();
        builder.addALong(index).addALong(stock <= 0 ? MarketType.ITEM_OUT_OF_STOCK : MarketType.ITEM_AVAILABLE);
        builder.addAllALong(GsonUtil.strToListLong(price));
        builder.addALong(-1);
        builder.addAllALong(GsonUtil.strToListLong(item));
        return builder;
    }
}
