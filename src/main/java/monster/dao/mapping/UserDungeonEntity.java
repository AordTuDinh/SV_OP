package monster.dao.mapping;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import grep.helper.StringHelper;
import lombok.Data;
import monster.config.CfgDungeon;
import monster.dao.mapping.main.ResMonsterEntity;
import monster.service.battle.common.entity.HeroInfoEntity;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.Transient;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "user_dungeon")
@Data
public class UserDungeonEntity implements Serializable {
    @Id
    int userId, eventId;
    int serverId;
    int level, selectedHero;
    String dataHero, dataHeroBase, dataOpponent;
    String dataShop, dataHiddenShop, dataItem;

    public UserDungeonEntity() {
    }

    public UserDungeonEntity(UserEntity user, int eventId) {
        this.userId = user.getId();
        this.serverId = user.getServer();
        this.eventId = eventId;
        this.dataItem = "[0,0,0,0,0,0]";
        this.level = 1;
        this.dataOpponent = new Gson().toJson(CfgDungeon.getMonster(level));
    }

    public void setDataOpponent(String dataOpponent) {
        aOppHero = null;
        this.dataOpponent = dataOpponent;
    }

    @Transient
    List<HeroInfoEntity> aMyHero;
    @Transient
    ResMonsterEntity[] aOppHero;
    @Transient
    ItemInfo itemInfo;

    public boolean hasShop() {
        return !StringHelper.isEmpty(dataShop);
    }

    public ResMonsterEntity[] getOppHero() {
        if (aOppHero == null) aOppHero = new Gson().fromJson(dataOpponent, ResMonsterEntity[].class);
        if (aOppHero != null) {
            for (ResMonsterEntity oppHero : aOppHero) {
                if (oppHero != null) oppHero.getPoint().setStartHp(-1);
            }
        }
        return aOppHero;
    }

    public List<HeroInfoEntity> getMyHero() {
        if (aMyHero == null) aMyHero = new Gson().fromJson(dataHero, new TypeToken<ArrayList<HeroInfoEntity>>() {
        }.getType());
        return aMyHero;
    }

    public ItemInfo getItemInfo() {
        if (itemInfo == null) itemInfo = new Gson().fromJson(dataShop, ItemInfo.class);
        return itemInfo;
    }

    public class ItemInfo {
        public int merchantId;
        public List<Long> price, item;

        public ItemInfo(int merchantId, List<Long> price, List<Long> item) {
            this.merchantId = merchantId;
            this.price = price;
            this.item = item;
        }
    }
}
