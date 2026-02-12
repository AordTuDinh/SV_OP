package monster.dao.mapping;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import grep.database.DBJPA;
import grep.helper.DateTime;
import grep.helper.StringHelper;
import lombok.Data;
import monster.cache.memcached.MCache;
import monster.config.CfgShopCry;
import monster.config.penum.MarketType;
import monster.dao.mapping.main.MarketDetailEntity;
import monster.dao.mapping.main.MarketEntity;
import monster.dao.mapping.main.ShopNewDetailEntity;
import monster.object.MyUser;
import monster.service.monitor.FileData;
import monster.service.resource.SuperMarket;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.Transient;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

@Entity
@Table(name = "user_market")
@Data
public class UserMarketEntity {
    @Id
    int userId;
    private String shopAltar, shopGuild;
    private String marketplace, shopCasino, shopHt;
    private long marketplaceCountdown, shopCasinoCountdown, shopHtCountdown, shopGuildCountdown;


    public UserMarketEntity() {
    }

    static final String KEY_CACHE_REFRESH_SHOP_NEW = "KEY_CACHE_REFRESH_SHOP_NEW_";

    public UserMarketEntity(int userId) {
        this.userId = userId;
//        shopAltar = new Gson().toJson(SuperMarket.getListShopItem(MarketType.ALTAR.id));
//        shopCasino = new Gson().toJson(SuperMarket.getListShopRandomItem(MarketType.CASINO.id));
        updateShop(MarketType.ALTAR, new Gson().toJson(SuperMarket.getListShopItem(MarketType.ALTAR.id)));
        updateShop(MarketType.CASINO, new Gson().toJson(SuperMarket.getListShopRandomItem(MarketType.CASINO.id)));
        shopCasinoCountdown = System.currentTimeMillis();
        //
//        shopHt = new Gson().toJson(SuperMarket.getListShopItem(MarketType.SHOP_HT.id));
        updateShop(MarketType.SHOP_HT, new Gson().toJson(SuperMarket.getListShopItem(MarketType.SHOP_HT.id)));
        shopHtCountdown = System.currentTimeMillis();
        //
//        shopGuild = new Gson().toJson(SuperMarket.getListShopItem(MarketType.SHOP_GUILD_NEW.id));
        updateShop(MarketType.SHOP_GUILD_NEW, new Gson().toJson(SuperMarket.getListShopItem(MarketType.SHOP_GUILD_NEW.id)));
        shopGuildCountdown = System.currentTimeMillis();
        //
        marketplaceCountdown = new Long(DateTime.getDateyyyyMMdd(new Date()));
        String marketplaceValue = new Gson().toJson(SuperMarket.getListShopItem(MarketType.MARKETPLACE.id));
        List<MarketDetailEntity> details = serializeMarketDetailEntity(marketplaceValue);
        details.forEach(MarketDetailEntity::checkRandomItem);
        //        marketplace = new Gson().toJson(details);
        updateShop(MarketType.MARKETPLACE, new Gson().toJson(details));
    }

    public void checkShopHTError() {
        if (!StringHelper.isEmpty(newShopHt)) {
            List<MarketDetailEntity> aDetails = getShopItem(MarketType.SHOP_HT);
            if (aDetails != null && !aDetails.isEmpty()) {
                MarketDetailEntity marketDetail = aDetails.stream().filter(detail -> detail.getPrice().contains("[2,")).findFirst().orElse(null);
                if (marketDetail != null) {
                    updateShop(MarketType.SHOP_HT, new Gson().toJson(SuperMarket.getListShopItem(MarketType.SHOP_HT.id)));
                }
            }
        }
    }

    public List<MarketDetailEntity> getShopItem(MarketType marketType) {
        String value = null;
        switch (marketType) {
            case ALTAR:
                value = newShopAltar;
                break;
            case GUILD:
            case SHOP_GUILD_NEW:
                value = newShopGuild;
                break;
            case MARKETPLACE:
                value = newMarketplace;
                break;
            case CASINO:
                value = newShopCasino;
                break;
            case SHOP_HT:
                value = newShopHt;
                break;
        }
        return serializeMarketDetailEntity(value);
    }

    public long getCountdown(MarketType marketType) {
        MarketEntity market = SuperMarket.getMarket(marketType.id);
        switch (marketType) {
            case MARKETPLACE:
                return calculateCountdown(marketplaceCountdown, market.getTimeRefresh());
            case SHOP_HT:
                return calculateCountdown2(shopHtCountdown, DateTime.DAY_SECOND * 30);
            case SHOP_GUILD_NEW:
                return calculateCountdown2(shopGuildCountdown, DateTime.DAY_SECOND * 14);
            case CASINO:
                return calculateCountdown(shopCasinoCountdown, market.getTimeRefresh());
        }
        return -1;
    }

    private long calculateCountdown(long lastRefresh, long timeWait) {
//        long timePass = (System.currentTimeMillis() - lastRefresh) / 1000;
//        if (timePass > timeWait) return 0;
//        return timeWait - timePass;
        return DateTime.secondsUntilEndDay();
    }

    private long calculateCountdown2(long lastRefresh, long timeWait) {
        long timePass = (System.currentTimeMillis() - lastRefresh) / 1000;
        if (timePass > timeWait) return 0;
        return timeWait - timePass;
    }

    public boolean needRefresh(MarketType marketType) {
        switch (marketType) {
            case MARKETPLACE:
                return new Long(DateTime.getDateyyyyMMdd(new Date())) != marketplaceCountdown;
            case SHOP_HT:
                return System.currentTimeMillis() - shopHtCountdown > DateTime.DAY_MILLI_SECOND * 30;
            case SHOP_GUILD_NEW:
                return System.currentTimeMillis() - shopGuildCountdown > DateTime.DAY_MILLI_SECOND * 14;
            case CASINO:
                return new Long(DateTime.getDateyyyyMMdd(new Date())) != shopCasinoCountdown;
        }
        return false;
    }

    public boolean refreshShop(MarketType marketType, boolean isFree) {
        if (!isFree) {
            if (marketType == MarketType.ALTAR) {
                return updateShop(marketType, new Gson().toJson(SuperMarket.getListShopItem(marketType.id)));
            }
            String value = marketType.type == MarketType.SHOP_TYPE_REFRESH ? new Gson().toJson(SuperMarket.getListShopRandomItem(marketType.id)) :
                    new Gson().toJson(SuperMarket.getListShopItem(marketType.id));
            return updateShop(marketType, value);
        } else if (marketType.type == MarketType.SHOP_TYPE_REFRESH) {
            String value = new Gson().toJson(SuperMarket.getListShopRandomItem(marketType.id));
            if (marketType == MarketType.CASINO) {
                return updateShopRefresh(marketType, value, new Long(DateTime.getDateyyyyMMdd(new Date())));
            }
            return updateShopRefresh(marketType, value, System.currentTimeMillis());
        } else if (marketType.type == MarketType.SHOP_TYPE_REFRESH_DAILY) {
            String value = new Gson().toJson(SuperMarket.getListShopItem(marketType.id));
            List<MarketDetailEntity> details = serializeMarketDetailEntity(value);
            details.forEach(MarketDetailEntity::checkRandomItem);
            return updateShopRefresh(marketType, new Gson().toJson(details), new Long(DateTime.getDateyyyyMMdd(new Date())));
        } else if (marketType.type == MarketType.SHOP_TYPE_REFRESH_MONTH) {
            String value = new Gson().toJson(SuperMarket.getListShopItem(marketType.id));
            List<MarketDetailEntity> details = serializeMarketDetailEntity(value);
            details.forEach(MarketDetailEntity::checkRandomItem);
            return updateShopRefresh(marketType, new Gson().toJson(details), System.currentTimeMillis());
        }
        return false;
    }

    private void setCountdown(MarketType marketType, long refreshTime) {
        switch (marketType) {
            case MARKETPLACE:
                marketplaceCountdown = refreshTime;
                break;
            case CASINO:
                shopCasinoCountdown = refreshTime;
                break;
            case SHOP_HT:
                shopHtCountdown = refreshTime;
                break;
            case SHOP_GUILD_NEW:
                shopGuildCountdown = refreshTime;
                break;
        }
    }

    public void setShopValue(MarketType marketType, String value) {
        switch (marketType) {
            case ALTAR:
                newShopAltar = value;
                break;
            case GUILD:
            case SHOP_GUILD_NEW:
                newShopGuild = value;
                break;
            case MARKETPLACE:
                newMarketplace = value;
                break;
            case CASINO:
                newShopCasino = value;
                break;
            case SHOP_HT:
                newShopHt = value;
                break;
        }
    }

    public String refreshShopCry(int levelShopNew) {
        String value = new Gson().toJson(SuperMarket.getListShopCry(levelShopNew));
        boolean checkRefresh = FileData.writeFile(userId, "market", MarketType.SHOP_CRY.key, value);
        if (checkRefresh) {
            newShopCry = value;
            return value;
        }
        return "";
    }

    public boolean updateShopCry(String value) {
        if (FileData.writeFile(userId, "market", MarketType.SHOP_CRY.key, value)) {
            newShopCry = value;
            return true;
        }
        return false;
    }

    public boolean updateShop(MarketType marketType, String value) {
        if (FileData.writeFile(userId, "market", marketType.key, value)) {
            setShopValue(marketType, value);
            return true;
        }
        return false;
//        if (DBJPA.update("user_market", Arrays.asList(marketType.key, value), Arrays.asList("user_id", userId))) {
//            setShopValue(marketType, value);
//            return true;
//        }
//        return false;
    }


    public boolean update(List<Object> updateData) {
        return DBJPA.update("user_market", updateData, Arrays.asList("user_id", userId));
    }

    public boolean updateShopRefresh(MarketType marketType, String value, long refreshTime) {
        if (DBJPA.update("user_market", Arrays.asList(marketType.key + "_countdown", refreshTime), Arrays.asList("user_id", userId))
                && FileData.writeFile(userId, "market", marketType.key, value)) {
            setCountdown(marketType, refreshTime);
            setShopValue(marketType, value);
            return true;
        }
        return false;
    }

    public static void updateUserShopCry(MyUser myUser) {
        int maxLevel = CfgShopCry.config.levelShops.size();
        int levelShopCry = myUser.getUData().getLevelShopCry() == 0 ? 1 : myUser.getUData().getLevelShopCry();
        int numOpenLevel = myUser.getUData().getCheckLevelShopCry();
        for (int i = levelShopCry; i <= maxLevel; i++) {
            int starOpen = CfgShopCry.mShopCry.get(i).star;
            int soLuongOpen = CfgShopCry.mShopCry.get(i).soLuong;
            if (starOpen > 15) {
                int levelGemar = starOpen - 15;
                int count = (int) myUser.getResources().getHeroes().stream().filter(hero -> hero.getIntVoidLevel() >= levelGemar).count();
                if (count >= soLuongOpen && levelShopCry < maxLevel) {
                    levelShopCry = i;
                    numOpenLevel = 0;
                } else {
                    numOpenLevel = count;
                }
            } else {
                int count = (int) myUser.getResources().getHeroes().stream().filter(hero -> hero.getStar() == starOpen).count();
                if (count >= soLuongOpen && levelShopCry < maxLevel) {
                    levelShopCry = i;
                } else {
                    numOpenLevel = count;
                }
            }
        }
        if (numOpenLevel != myUser.getUData().getCheckLevelShopCry() || levelShopCry != myUser.getUData().getLevelShopCry()) {
            myUser.getUData().updateCheckLevelShopCry(numOpenLevel, levelShopCry);
        }
    }

    public static boolean hasBuyItemSpecial(MyUser mUser, int levelSpecial) {
        CfgShopCry.LevelShopCry shop = CfgShopCry.mShopSpecial.get(levelSpecial);
        if (shop == null) return false;
        if (shop.star > 15) {
            int levelGemar = shop.star - 15;
            int count = (int) mUser.getResources().getHeroes().stream().filter(hero -> hero.getIntVoidLevel() >= levelGemar).count();
            if (count >= shop.soLuong) {
                return true;
            }
        } else {
            int count = (int) mUser.getResources().getHeroes().stream().filter(hero -> hero.getStar() == shop.star).count();
            if (count >= shop.soLuong) {
                return true;
            }
        }
        return false;
    }


    private List<MarketDetailEntity> serializeMarketDetailEntity(String value) {
        return new Gson().fromJson(value, new TypeToken<List<MarketDetailEntity>>() {
        }.getType());
    }

    public List<ShopNewDetailEntity> checkInstanceShopCry(int time, int levelShopCry) {
        if (MCache.getInstance().get(KEY_CACHE_REFRESH_SHOP_NEW + userId) == null || StringHelper.isEmpty(newShopCry)) {  // Refresh shop
            String value = refreshShopCry(levelShopCry);
            MCache.getInstance().set(KEY_CACHE_REFRESH_SHOP_NEW + userId, 1, time);
            return new Gson().fromJson(value, new TypeToken<List<ShopNewDetailEntity>>() {
            }.getType());
        } else {
            return new Gson().fromJson(newShopCry, new TypeToken<List<ShopNewDetailEntity>>() {
            }.getType());
        }
    }

    public ShopNewDetailEntity getShopCryById(int id, int time, int levelShopCry) {
        List<ShopNewDetailEntity> lstItem = checkInstanceShopCry(time, levelShopCry);
        return lstItem.stream().filter(item -> item.getId() == id).findFirst().orElse(null);
    }

    public List<ShopNewDetailEntity> updateShopNewDetail(List<ShopNewDetailEntity> lstItem, ShopNewDetailEntity item) {
        for (int i = 0; i < lstItem.size(); i++) {
            if (lstItem.get(i).getId() == item.getId()) {
                lstItem.set(i, item);
            }
        }
        return lstItem;
    }


    //region File Data
    @Transient
    private String newShopAltar, newShopGuild, newShopCry;
    @Transient
    private String newMarketplace, newShopCasino, newShopHt;

    public void checkData() {
        if (StringHelper.isEmpty(newShopAltar))
            updateShop(MarketType.ALTAR, new Gson().toJson(SuperMarket.getListShopItem(MarketType.ALTAR.id)));

        if (StringHelper.isEmpty(newShopCasino))
            updateShop(MarketType.CASINO, new Gson().toJson(SuperMarket.getListShopRandomItem(MarketType.CASINO.id)));

        if (StringHelper.isEmpty(newShopHt))
            updateShop(MarketType.SHOP_HT, new Gson().toJson(SuperMarket.getListShopItem(MarketType.SHOP_HT.id)));

        if (StringHelper.isEmpty(newShopGuild))
            updateShop(MarketType.SHOP_GUILD_NEW, new Gson().toJson(SuperMarket.getListShopItem(MarketType.SHOP_GUILD_NEW.id)));

        if (StringHelper.isEmpty(newMarketplace)) {
            String marketplaceValue = new Gson().toJson(SuperMarket.getListShopItem(MarketType.MARKETPLACE.id));
            List<MarketDetailEntity> details = serializeMarketDetailEntity(marketplaceValue);
            details.forEach(MarketDetailEntity::checkRandomItem);
            updateShop(MarketType.MARKETPLACE, new Gson().toJson(details));
        }
    }

    public boolean getFileData() {
        newShopAltar = FileData.readFile(userId, "market", MarketType.ALTAR.key);
        newShopGuild = FileData.readFile(userId, "market", MarketType.GUILD.key);
        newMarketplace = FileData.readFile(userId, "market", MarketType.MARKETPLACE.key);
        newShopCasino = FileData.readFile(userId, "market", MarketType.CASINO.key);
        newShopHt = FileData.readFile(userId, "market", MarketType.SHOP_HT.key);
        newShopCry = FileData.readFile(userId, "market", MarketType.SHOP_CRY.key);
        return newShopAltar != null && newShopGuild != null && newMarketplace != null && newShopCasino != null && newShopHt != null;
    }
    //endregion
}
