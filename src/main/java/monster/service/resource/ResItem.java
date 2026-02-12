package monster.service.resource;

import grep.helper.StringHelper;
import monster.config.CfgServer;
import monster.dao.mapping.main.ResItemEntity;
import monster.dao.mapping.main.ResItemUseEntity;
import monster.service.db.DBConfig;
import monster.service.db.DBResource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ResItem {
    static Map<Integer, ResItemUseEntity> mItemUsed = new HashMap<>();
    static Map<Integer, ResItemEntity> mItem = new HashMap<>();
    static List<ResItemEntity> aItem = new ArrayList<>();

    public static ResItemUseEntity getItemUsed(int itemId) {
        return mItemUsed.get(itemId);
    }

    public static ResItemEntity getItem(int itemId) {
        return mItem.get(itemId);
    }

    public static List<ResItemEntity> getListItemByColorAndStar(int indexColor, int star) {
        List<ResItemEntity> lstResItem = new ArrayList<ResItemEntity>();
        for (ResItemEntity item : mItem.values()) {
            if (indexColor == item.getColorType().value && star == item.getStar()) {
                lstResItem.add(item);
            }
        }

        return lstResItem;
    }

    public static ResItemEntity getItem(ResItemEntity oldResItem, String clazz) {
        if (StringHelper.isEmpty(oldResItem.getClazz())) return oldResItem;
        for (ResItemEntity resItem : aItem) {
            if (!(resItem.getClazz().equals(clazz) &&
                    resItem.getType() == oldResItem.getType())) continue;
            return resItem;
        }

        return null;
    }

    public static void init() {
        aItem = DBResource.getInstance().getListItem();
        mItem.clear();
        aItem.forEach(item -> {
            item.init();
            mItem.put(item.getId(), item);
        });

        mItemUsed = new HashMap<>();
        List<ResItemUseEntity> itemUsed = DBConfig.getInstance().getListItemUse();
        itemUsed.forEach(item -> mItemUsed.put(item.getId(), item));
    }
}
