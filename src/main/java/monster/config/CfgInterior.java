package monster.config;

import com.google.gson.Gson;
import grep.database.DBJPA;
import grep.helper.LogicUtil;
import grep.helper.StringHelper;
import lombok.Getter;
import monster.controller.AHandler;
import monster.dao.mapping.UserInteriorItemEntity;
import monster.dao.mapping.UserPetEntity;
import monster.dao.mapping.main.*;

import com.google.common.collect.ImmutableList;
import monster.object.MyUser;

import java.util.*;

public class CfgInterior {
    public static DataConfig config;
    public static List<ResInteriorItemEntity> listResItem = new ArrayList<>();
    public static Map<Integer, ResInteriorItemEntity> mResItem = new HashMap<>();
    public static Map<Integer, ResInteriorImageEntity> mResImage = new HashMap<>();
    public static List<ResInteriorImageEntity> listResImage = new ArrayList<>();
    public static Map<Integer, ResInteriorQuestEntity> mResQuest = new HashMap<>();
    public static Map<Integer, ResInteriorWallpaperEntity> mResWallpaper = new HashMap<>();
    public static Map<Integer, ResInteriorGalleryEntity> mGallery = new HashMap<>();
    public static Map<Integer, ResRulePointEntity> mResRulePoint = new HashMap<>();
    public static Map<Integer, ResInteriorCollectionEntity> mCollection = new HashMap<>();
    public static Set<Integer> sCurrentImage = new HashSet<>();
    public static int maxQuality;

    public static final int ITEM_QUALITY2 = 2;
    public static final int GALLERY = 5;
    public static final int ITEM_CREATE = 1;
    public static final int RED_CARD = 4;
    public static final int YELLOW_CARD = 3;

    public static void loadConfig(String strJson) {
        config = new Gson().fromJson(strJson, DataConfig.class);
        config.init();
    }

    public class DataConfig {
        @Getter
        private long fee;
        @Getter
        private int numberFloor, numberSlot;

        private List<Long> recycle;
        private List<Integer> rate;
        private List<Integer> quality;
        @Getter
        private int numberWishList;
        private List<Integer> levelCreateNumber;
        private List<List<Long>> levelCreateBonus;
        @Getter
        private int maxNumberItem;

        public void init() {
            List<ResInteriorItemEntity> aResItem = DBJPA.getList(CfgServer.DB_MAIN + "res_interior_item", ResInteriorItemEntity.class);
            if (aResItem == null) throw new NullPointerException();
            listResItem = aResItem;
            mResItem.clear();
            for (ResInteriorItemEntity item : aResItem) {
                mResItem.put(item.getId(), item);
                sCurrentImage.add(item.getImageId());
            }

            List<ResInteriorImageEntity> aResImage = DBJPA.getList(CfgServer.DB_MAIN + "res_interior_image", ResInteriorImageEntity.class);
            if (aResImage == null) throw new NullPointerException();
            listResImage = aResImage;
            mResImage.clear();
            for (ResInteriorImageEntity resImage : aResImage) {
                mResImage.put(resImage.getImageId(), resImage);
            }

            List<ResInteriorWallpaperEntity> aResWallpaper = DBJPA.getList(CfgServer.DB_MAIN + "res_interior_wallpaper", ResInteriorWallpaperEntity.class);
            if (aResWallpaper == null) throw new NullPointerException();
            mResWallpaper.clear();
            for (ResInteriorWallpaperEntity wallpaper : aResWallpaper) {
                mResWallpaper.put(wallpaper.getWallpaperId(), wallpaper);
            }

            List<ResRulePointEntity> aResRulePoint = DBJPA.getList(CfgServer.DB_MAIN + "res_rule_point", ResRulePointEntity.class);
            if (aResRulePoint == null) throw new NullPointerException();
            mResRulePoint.clear();
            for (ResRulePointEntity resRulePoint : aResRulePoint) {
                mResRulePoint.put(resRulePoint.getRuleId(), resRulePoint);
            }

            List<ResInteriorGalleryEntity> aGallery = DBJPA.getList(CfgServer.DB_MAIN + "res_interior_gallery", ResInteriorGalleryEntity.class);
            if (aGallery == null) throw new NullPointerException();
            mGallery.clear();
            for (ResInteriorGalleryEntity gallery : aGallery) {
                mGallery.put(gallery.getGalleryId(), gallery);
            }

            List<ResInteriorCollectionEntity> aCollection = DBJPA.getList(CfgServer.DB_MAIN + "res_interior_collection", ResInteriorCollectionEntity.class);
            if (aCollection == null) throw new NullPointerException();
            mCollection.clear();
            for (ResInteriorCollectionEntity collection : aCollection) {
                mCollection.put(collection.getHeroKey(), collection);
            }

            List<ResInteriorQuestEntity> aResQuest = DBJPA.getList(CfgServer.DB_MAIN + "res_interior_quest", ResInteriorQuestEntity.class);
            if (aResQuest == null) throw new NullPointerException();
            mResQuest.clear();
            for (ResInteriorQuestEntity resQuest : aResQuest) {
                mResQuest.put(resQuest.getQuestId(), resQuest);
            }

            maxQuality = LogicUtil.getLast(quality);
        }

        public ImmutableList<Long> getRecycle() {
            return ImmutableList.copyOf(recycle);
        }

        public ImmutableList<Integer> getRate() {
            return ImmutableList.copyOf(rate);
        }

        public ImmutableList<Integer> getQuality() {
            return ImmutableList.copyOf(quality);
        }

        public ImmutableList<Integer> getLevelCreateNumber() {
            return ImmutableList.copyOf(levelCreateNumber);
        }

        public ImmutableList<ImmutableList<Long>> getLevelCreateBonus() {
            List<ImmutableList<Long>> aImmLong = new ArrayList<>();

            for (List<Long> aLong : levelCreateBonus) {
                aImmLong.add(ImmutableList.copyOf(aLong));
            }

            return ImmutableList.copyOf(aImmLong);
        }
    }

    public static String getDefaultGalleryData() {
        List<List<Integer>> galleryData = new ArrayList<>();
        for (Map.Entry<Integer, ResInteriorGalleryEntity> entry : mGallery.entrySet()) {
            galleryData.add(Collections.singletonList(entry.getKey()));
        }

        return StringHelper.toDBString(galleryData);
    }

//    /**
//     * @param aItemKey list itemKey
//     * @return list ResInteriorItem
//     */
//    public static List<ResInteriorItemEntity> getListResItem(List<Integer> aItemKey) {
//        List<ResInteriorItemEntity> aResItem = new ArrayList<>();
//        for (int itemKey : aItemKey) {
//            aResItem.add(mResItem.get(itemKey));
//        }
//
//        return aResItem;
//    }

//    public static List<Integer> getListPlaceType(List<Integer> aItemKey) {
//        List<ResInteriorItemEntity> aResItem = getListResItem(aItemKey);
//        List<Integer> aPlaceType = new ArrayList<>();
//        for (ResInteriorItemEntity resItem : aResItem) {
//            if (mPlaceType.containsKey(resItem.getImageId())) aPlaceType.add(mPlaceType.get(resItem.getImageId()));
//        }
//
//        return aPlaceType;
//    }
//
//    public static List<ResInteriorItemEntity> getResIItemByQuality(int quality) {
//        List<ResInteriorItemEntity> aResIItem = new ArrayList<>();
//
//        for (Map.Entry<Integer, ResInteriorItemEntity> entry : mResItem.entrySet()) {
//            if (entry.getValue().getQuality() == quality) aResIItem.add(entry.getValue());
//
//        }
//
//        return aResIItem;
//    }

//    public static List<ResInteriorItemEntity> getResIItemByHeroKey(int heroKey, Map<Long, UserInteriorItemEntity> mUIItem) {
//        List<ResInteriorItemEntity> aResIItem = new ArrayList<>();
//
//        for (Map.Entry<Integer, ResInteriorItemEntity> entry : mResItem.entrySet()) {
//            ResInteriorItemEntity resIItem = entry.getValue();
//            if (resIItem.getQuality() != maxQuality) continue;
//
//            //Trùng hero key thì lấy
//            if (resIItem.getHero() == heroKey) aResIItem.add(resIItem);
//        }
//
//        return aResIItem;
//    }

    public static List<ResInteriorItemEntity> getAllResItemNotMaxQualityByClazzFaction(int clazz, int faction) {
        List<ResInteriorItemEntity> aResIItem = new ArrayList<>();

        for (Map.Entry<Integer, ResInteriorItemEntity> entry : mResItem.entrySet()) {
            ResInteriorItemEntity resIItem = entry.getValue();
            if (resIItem.getQuality() == maxQuality) continue;

            //Trùng clazz & faction thì lấy
            if (resIItem.getClazz() == clazz && resIItem.getFaction() == faction)
                aResIItem.add(resIItem);
        }

        return aResIItem;
    }

    public static List<Integer> getAllHeroKey() {
        List<Integer> allHeroKey = new ArrayList<>();
        mCollection.forEach((k, v) -> {
            allHeroKey.add(k);
        });

        return allHeroKey;
    }

    public static String getDefaultWallpaperData(MyUser mUser) {
        List<Integer> wallPaperData = new ArrayList<>();
        Map<Integer, UserPetEntity> mPet = mUser.getResources().getMPet();

        for (Map.Entry<Integer, UserPetEntity> entry : mPet.entrySet()) {
            UserPetEntity uPet = entry.getValue();
            if (!uPet.isMaxAllRune()) continue;
            for (int i = 0; i < config.getNumberFloor(); i++) {
                wallPaperData.add(uPet.getPetId());
                wallPaperData.add(i);
                wallPaperData.add(1);
            }
        }

        return wallPaperData.toString();
    }

    public static String getDefaultQuestData() {
        List<List<Long>> newData = new ArrayList<>();
        for (Map.Entry<Integer, ResInteriorQuestEntity> entry : mResQuest.entrySet()) {
            ResInteriorQuestEntity resQuest = entry.getValue();
            List<Long> aLong = new ArrayList<>();
            aLong.add((long) entry.getKey());

            //Quest cộng dồn
            if (resQuest.isPlusType()) {
                aLong.add(0L);
                aLong.add(resQuest.getANumber().get(0));
                newData.add(aLong);
                continue;
            }

            //Quest thể loại
            List<Long> aType = resQuest.getAType();
            for (Long type : aType) {
                aLong.add(0L);
                aLong.add(type);
            }

            newData.add(aLong);
        }

        return StringHelper.toDBString(newData);
    }

    public static String getDefaultQuestReceive() {
        List<List<Long>> newReceive = new ArrayList<>();
        for (Map.Entry<Integer, ResInteriorQuestEntity> entry : mResQuest.entrySet()) {
            ResInteriorQuestEntity resQuest = entry.getValue();
            List<Long> aLong = new ArrayList<>();
            aLong.add((long) entry.getKey());

            //Quest cộng dồn
            if (resQuest.isPlusType()) {
                aLong.add(0L);
                newReceive.add(aLong);
                continue;
            }

            //Quest thể loại
            List<Long> aType = resQuest.getAType();
            for (Long type : aType) {
                aLong.add(0L);
                aLong.add(type);
            }

            newReceive.add(aLong);
        }

        return StringHelper.toDBString(newReceive);
    }

    public static List<Long> getBonusCard(int numberCreate, int oldLastReceive) {
        List<Integer> aInt = new ArrayList<>(config.getLevelCreateNumber());
        Collections.sort(aInt);
        ImmutableList<ImmutableList<Long>> aIImmLong = config.getLevelCreateBonus();

        for (int i = aInt.size() - 1; i >= 0; i--) {
            if (aInt.get(i) == oldLastReceive) return new ArrayList<>();
            if (numberCreate >= aInt.get(i)) return aIImmLong.get(i);
        }

        return new ArrayList<>();
    }

    public static int getNewLastReceive(int numberCreate, int oldLastReceive) {
        List<Integer> aInt = new ArrayList<>(config.getLevelCreateNumber());
        Collections.sort(aInt);

        if (numberCreate >= LogicUtil.getLast(aInt)) return 0;

        for (int i = aInt.size() - 2; i >= 0; i--) {
            if (numberCreate >= aInt.get(i)) return aInt.get(i);
        }

        return oldLastReceive;
    }

    public static int getMaxLevelCreateNumber() {
        List<Integer> aInt = new ArrayList<>(config.getLevelCreateNumber());
        aInt.sort(Collections.reverseOrder());

        return aInt.get(0);
    }

    public static int getCountUsedItemByQuality(List<UserInteriorItemEntity> inventory, List<Integer> quality) {
        int count = 0;
        for (UserInteriorItemEntity uIItem : inventory) {
            if (uIItem.isFree()) continue;
            ResInteriorItemEntity resItem = mResItem.get(uIItem.getItemKey());
            if (quality.contains(resItem.getQuality())) count++;
        }

        return count;
    }

    public static Set<Integer> getSQuality(int imageId) {
        Set<Integer> sQuality = new HashSet<>();
        for (ResInteriorItemEntity resItem : listResItem) {
            if (resItem.getImageId() == imageId) sQuality.add(resItem.getQuality());
        }

        return sQuality;
    }

    public static Set<Integer> getSHero(int imageId) {
        Set<Integer> sQuality = new HashSet<>();
        for (ResInteriorItemEntity resItem : listResItem) {
            if (resItem.getImageId() == imageId) sQuality.add(resItem.getHero());
        }

        return sQuality;
    }

    public static List<ResInteriorItemEntity> getResItemByHero(int imageId, int heroKey) {
        List<ResInteriorItemEntity> aResItemByHero = new ArrayList<>();
        for (ResInteriorItemEntity resItem : listResItem) {
            if (resItem.getQuality() == 3 && resItem.getHero() == heroKey && resItem.getImageId() == imageId)
                aResItemByHero.add(resItem);
        }

        return aResItemByHero;
    }

    public static List<ResInteriorItemEntity> getResItemByClazzFaction(int imageId, int clazz, int faction) {
        List<ResInteriorItemEntity> aResItemByHero = new ArrayList<>();
        for (ResInteriorItemEntity resItem : listResItem) {
            if (resItem.getQuality() == 2 && resItem.getClazz() == clazz && resItem.getFaction() == faction && resItem.getImageId() == imageId)
                aResItemByHero.add(resItem);
        }

        return aResItemByHero;
    }

    public static List<ResInteriorItemEntity> getResItemByFaction(int imageId, int faction) {
        List<ResInteriorItemEntity> aResItemByHero = new ArrayList<>();
        for (ResInteriorItemEntity resItem : listResItem) {
            if (resItem.getQuality() == 1 && resItem.getFaction() == faction && resItem.getClazz() == 0 && resItem.getImageId() == imageId)
                aResItemByHero.add(resItem);
        }

        return aResItemByHero;
    }

    public static List<Integer> getAllQuestId() {
        List<Integer> allQuestId = new ArrayList<>();
        mResQuest.forEach((k, v) -> {
            allQuestId.add(k);
        });

        return allQuestId;
    }

    public static List<UserInteriorItemEntity> getAllUserInteriorItemByHeroKey(List<UserInteriorItemEntity> interiorInventory, int heroKey) {
        List<UserInteriorItemEntity> allUserInteriorItemByHeroKey = new ArrayList<>();
        for (UserInteriorItemEntity userInteriorItem : interiorInventory) {
            ResInteriorItemEntity resInteriorItem = mResItem.get(userInteriorItem.getItemKey());
            if (resInteriorItem == null || resInteriorItem.getQuality() != maxQuality || resInteriorItem.getHero() != heroKey) continue;

            allUserInteriorItemByHeroKey.add(userInteriorItem);
        }

        return allUserInteriorItemByHeroKey;
    }
}
