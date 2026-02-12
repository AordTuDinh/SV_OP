package monster.object;

import grep.helper.StringHelper;
import monster.config.CfgAbyss;
import monster.config.CfgPot;
import monster.config.CfgServer;
import monster.controller.AHandler;
import monster.dao.UserDAO;
import monster.dao.mapping.*;

import java.io.Serializable;
import java.util.*;
import java.util.stream.Collectors;

public class UserCache implements Serializable {
    Map<String, Object> mCache = new HashMap<String, Object>();
    private static final String KEY_USER_CLAN = "user_clan";
    private static final String KEY_USER_QUESTION = "user_question";
    private static final String KEY_USER_DICE = "user_dice";
    private static final String KEY_USER_INTERIOR_HERO = "user_interior_hero";
    private static final String KEY_USER_INTERIOR_ITEM = "user_interior_item";
    private static final String KEY_USER_INTERIOR_QUEST = "user_interior_quest";
    private static final String KEY_USER_INTERIOR_QUEST_WALLPAPER = "user_interior_wallpaper";
    private static final String KEY_USER_INTERIOR = "user_interior";
    private static final String KEY_USER_INTERIOR_COLLECTION = "user_interior_collection";
    private static final String KEY_USER_INTERIOR_WISHLIST = "user_interior_wishlist";
    private static final String KEY_USER_IMPEL_DOWN = "user_impel_down";
    private static final String KEY_USER_IMPEL_DOWN_FLOOR = "user_impel_down_floor";
    private static final String KEY_USER_MERMAID_ISLAND = "user_mermaid_island";
    private static final String KEY_USER_POT = "user_pot";
    private static final String KEY_USER_ABYSS = "user_abyss";
    private static final String KEY_USER_HERO_TOP = "user_hero_top";
    private static final String KEY_USER_HERO_CLONE = "user_hero_clone";
    private static final String KEY_USER_TOWER2 = "user_tower2";


    public Object get(String key) {
        return mCache.get(key);
    }

    public void set(String key, Object value) {
        mCache.put(key, value);
    }

    public void del(String key) {
        mCache.remove(key);
    }

    public UserClanEntity getUserClan(MyUser mUser) {
        return getUserClan(null, mUser);
    }

    public UserClanEntity getUserClan(AHandler handler, MyUser mUser) {
        UserClanEntity userClan = (UserClanEntity) get(KEY_USER_CLAN);
        if (userClan == null) {
            userClan = new UserDAO().dbGetUserClan(mUser.getUser().getId(), mUser.getUser().getClan());
            if (userClan == null) {
                if (handler != null) handler.addErrResponse();
                return null;
            }
            set(KEY_USER_CLAN, userClan);
        }
        return userClan;
    }

    //Đố vui
    public UserQuestionEntity getUQuestion(AHandler handler, MyUser myUser) {
        UserQuestionEntity uQuestion = (UserQuestionEntity) get(KEY_USER_QUESTION);
        if (uQuestion == null) {
            uQuestion = new UserDAO().dbGetUQuestion(myUser.getUser().getId());
            if (uQuestion == null) {
                if (handler != null) handler.addErrResponse();
                return null;
            }
            set(KEY_USER_QUESTION, uQuestion);
        }

        return uQuestion;
    }

    //Xúc xắc
    public UserDiceEntity getUDice(AHandler handler, MyUser myUser) {
        UserDiceEntity uDice = (UserDiceEntity) get(KEY_USER_DICE);
        if (uDice == null) {
            uDice = new UserDAO().dbGetUDice(myUser);
            if (uDice == null) {
                if (handler != null) handler.addErrResponse();
                return null;
            }
            set(KEY_USER_DICE, uDice);
        }

        return uDice;
    }

    //region Nội thất
    //region hero
    public List<UserInteriorHeroEntity> getUIHero(AHandler handler, MyUser myUser) {
        List<UserInteriorHeroEntity> aUIHero = (List<UserInteriorHeroEntity>) get(KEY_USER_INTERIOR_HERO);
        if (aUIHero == null) {
            aUIHero = new UserDAO().dbGetUIHero(myUser);
            if (aUIHero == null) {
                if (handler != null) handler.addErrResponse();
                return null;
            }
            set(KEY_USER_INTERIOR_HERO, aUIHero);
        }

        return aUIHero;
    }

    public void addUInteriorHero(UserInteriorHeroEntity uIHero) {
        List<UserInteriorHeroEntity> aUIHero = (List<UserInteriorHeroEntity>) get(KEY_USER_INTERIOR_HERO);
        if (aUIHero == null) return;
        for (UserInteriorHeroEntity uiHero : aUIHero) {
            if (uiHero.getHeroId() == uIHero.getHeroId()) {
                return;
            }
        }

        aUIHero.add(uIHero);
        set(KEY_USER_INTERIOR_HERO, aUIHero);
    }

    public void removeUIHero(int heroId) {
        List<UserInteriorHeroEntity> aUIHero = (List<UserInteriorHeroEntity>) get(KEY_USER_INTERIOR_HERO);
        if (aUIHero == null) return;
        for (Iterator<UserInteriorHeroEntity> iterator = aUIHero.iterator(); iterator.hasNext(); ) {
            UserInteriorHeroEntity uIHero = iterator.next();
            if (uIHero.getHeroId() == heroId) {
                iterator.remove();
                break;
            }
        }

        set(KEY_USER_INTERIOR_HERO, aUIHero);
    }
    //endregion

    //region item
    public List<UserInteriorItemEntity> getUInteriorItem(MyUser myUser) {
        return getUInteriorItem(null, myUser);
    }

    public List<UserInteriorItemEntity> getUInteriorItem(AHandler handler, MyUser myUser) {
        List<UserInteriorItemEntity> aUIItem = (List<UserInteriorItemEntity>) get(KEY_USER_INTERIOR_ITEM);
        if (aUIItem == null) {
            aUIItem = new UserDAO().dbGetUInteriorItem(myUser);
            if (aUIItem == null) {
                if (handler != null) handler.addErrResponse();
                return null;
            }
            set(KEY_USER_INTERIOR_ITEM, aUIItem);
        }

        return aUIItem;
    }

    public void addUIItem(List<UserInteriorItemEntity> aUIItem) {
        List<UserInteriorItemEntity> inventory = (List<UserInteriorItemEntity>) get(KEY_USER_INTERIOR_ITEM);
        if (inventory == null) return;

        inventory.addAll(aUIItem);

        set(KEY_USER_INTERIOR_ITEM, inventory);
    }

    public void addUIItem(UserInteriorItemEntity newUIItem) {
        addUIItem(Collections.singletonList(newUIItem));
    }

    public void removeUIItem(List<Long> aItemId) {
        List<UserInteriorItemEntity> inventory = (List<UserInteriorItemEntity>) get(KEY_USER_INTERIOR_ITEM);
        if (inventory == null) return;

        for (Long itemId : aItemId) {
            for (Iterator<UserInteriorItemEntity> iterator = inventory.iterator(); iterator.hasNext(); ) {
                UserInteriorItemEntity uIItem = iterator.next();
                if (uIItem.getItemId() == itemId.intValue()) {
                    iterator.remove();
                    break;
                }
            }
        }

        set(KEY_USER_INTERIOR_ITEM, inventory);
    }
    //endregion

    //region quest
    public UserInteriorQuestEntity getUInteriorQuest(AHandler handler, MyUser myUser) {
        UserInteriorQuestEntity uIQuest = (UserInteriorQuestEntity) get(KEY_USER_INTERIOR_QUEST);
        if (uIQuest == null) {
            uIQuest = new UserDAO().dbGetUInteriorQuest(myUser);

            if (uIQuest == null) {
                if (handler != null) handler.addErrResponse();
                return null;
            }

            uIQuest.updateNewQuest();
            set(KEY_USER_INTERIOR_QUEST, uIQuest);
        }

        return uIQuest;
    }

    //endregion
    //region wallpaper
    public List<UserInteriorWallpaperEntity> getUInteriorWallpaper(AHandler handler, MyUser myUser) {
        List<UserInteriorWallpaperEntity> aUIItem = (List<UserInteriorWallpaperEntity>) get(KEY_USER_INTERIOR_QUEST_WALLPAPER);
        if (aUIItem == null) {
            aUIItem = new UserDAO().dbGetUInteriorWallpaper(myUser);
            if (aUIItem == null) {
                if (handler != null) handler.addErrResponse();
                return null;
            }
            set(KEY_USER_INTERIOR_QUEST_WALLPAPER, aUIItem);
        }

        return aUIItem;
    }

    public void addUIWallpaper(List<UserInteriorWallpaperEntity> aNewWallpaper) {
        List<UserInteriorWallpaperEntity> aWallpaper = (List<UserInteriorWallpaperEntity>) get(KEY_USER_INTERIOR_QUEST_WALLPAPER);
        if (aWallpaper == null) return;

        for (UserInteriorWallpaperEntity newWallpaper : aNewWallpaper) {
            aWallpaper.add(newWallpaper);
        }

        set(KEY_USER_INTERIOR_QUEST_WALLPAPER, aWallpaper);
    }

    public UserInteriorEntity getUInterior(AHandler handler, MyUser myUser) {
        UserInteriorEntity uInterior = (UserInteriorEntity) get(KEY_USER_INTERIOR);
        if (uInterior == null) {
            uInterior = new UserDAO().dbGetUInterior(myUser);
            if (uInterior == null) {
                if (handler != null) handler.addErrResponse();
                return null;
            }
            set(KEY_USER_INTERIOR, uInterior);
        }

        return uInterior;
    }

    public List<UserInteriorCollectionEntity> getAllUInteriorCollection(AHandler handler, MyUser myUser) {
        List<UserInteriorCollectionEntity> uInteriorCollection = (List<UserInteriorCollectionEntity>) get(KEY_USER_INTERIOR_COLLECTION);
        if (uInteriorCollection == null) {
            uInteriorCollection = new UserDAO().dbGetUInteriorCollection(myUser);
            if (uInteriorCollection == null) {
                if (handler != null) handler.addErrResponse();
                return null;
            }
            set(KEY_USER_INTERIOR_COLLECTION, uInteriorCollection);
        }

        return uInteriorCollection;
    }

    public UserInteriorWishlistEntity getUInteriorWishlist(AHandler handler, MyUser myUser) {
        UserInteriorWishlistEntity uInterior = (UserInteriorWishlistEntity) get(KEY_USER_INTERIOR_WISHLIST);
        if (uInterior == null) {
            uInterior = new UserDAO().dbGetUIWishlist(myUser);
            if (uInterior == null) {
                if (handler != null) handler.addErrResponse();
                return null;
            }
            set(KEY_USER_INTERIOR_WISHLIST, uInterior);
        }

        return uInterior;
    }
    //endregion
    //endregion

    //region Event Impel Down
    public UserImpelDownEntity getUImpelDown(AHandler handler, MyUser myUser) {
        UserImpelDownEntity userImpelDown = (UserImpelDownEntity) get(KEY_USER_IMPEL_DOWN);
        if (CfgServer.isTestServer()) userImpelDown = null;
        if (userImpelDown == null) {
            userImpelDown = new UserDAO().dbGetUImpelDown(myUser.getUser().getId());
            if (userImpelDown == null) {
                if (handler != null) handler.addErrResponse();
                return null;
            }
            set(KEY_USER_IMPEL_DOWN, userImpelDown);
        }

        return userImpelDown;
    }

    public List<UserImpelDownFloorEntity> getListUserImpelDownFloor(AHandler handler, MyUser myUser) {
        List<UserImpelDownFloorEntity> listUserImpelDownFloor = (List<UserImpelDownFloorEntity>) get(KEY_USER_IMPEL_DOWN_FLOOR);
        if (CfgServer.isTestServer()) listUserImpelDownFloor = null;
        if (listUserImpelDownFloor == null) {
            listUserImpelDownFloor = new UserDAO().dbGetUImpelDownFloor(myUser);
            if (listUserImpelDownFloor == null) {
                if (handler != null) handler.addErrResponse();
                return null;
            }
            set(KEY_USER_IMPEL_DOWN_FLOOR, listUserImpelDownFloor);
        }

        return listUserImpelDownFloor;
    }
    //endregion

    //region Mermaid Island
    public UserMermaidIslandEntity getUMermaidIsland(AHandler handler, MyUser myUser) {
        UserMermaidIslandEntity uMermaidIsland = (UserMermaidIslandEntity) get(KEY_USER_MERMAID_ISLAND);
        if (uMermaidIsland == null) {
            uMermaidIsland = new UserDAO().dbGetUMermaidIsland(myUser);
            if (uMermaidIsland == null) {
                if (handler != null) handler.addErrResponse();
                return null;
            }
            uMermaidIsland.updateNewDay(handler);

            set(KEY_USER_MERMAID_ISLAND, uMermaidIsland);
        }


        return uMermaidIsland;
    }
    //endregion

    //region Peak of time
    public Map<Integer, UserPotMapEntity> getAUPot(AHandler handler, MyUser myUser) {
        Map<Integer, UserPotMapEntity> mUPotMap = (Map<Integer, UserPotMapEntity>) get(KEY_USER_POT);
        if (mUPotMap == null) {
            mUPotMap = new HashMap<>();
            List<UserPotMapEntity> aUPot = new UserDAO().dbGetUPot(myUser, CfgPot.aMapId);
            if (aUPot == null) {
                if (handler != null) handler.addErrResponse();
                return null;
            }
            for (UserPotMapEntity uMap : aUPot) {
                mUPotMap.put(uMap.getMapId(), uMap);
            }
        }

        set(KEY_USER_POT, mUPotMap);

        return mUPotMap;
    }
    //endregion

    //region Abyss
    public UserAbyssEntity getUAbyss(AHandler handler, MyUser myUser) {
        UserAbyssEntity uAbyss = (UserAbyssEntity) get(KEY_USER_ABYSS);
        if (CfgServer.isTestServer()) uAbyss = null; //Test, nhớ bỏ đi
        if (uAbyss == null) {
            uAbyss = new UserDAO().dbGetUAbyss(myUser);
            if (uAbyss == null) {
                if (handler != null) handler.addErrResponse();
                return null;
            }

            set(KEY_USER_ABYSS, uAbyss);
        }

        return uAbyss;
    }

    public List<UserHeroCloneEntity> getAllHeroClone(AHandler handler, MyUser myUser) {
        List<UserHeroCloneEntity> allHeroClone = (List<UserHeroCloneEntity>) get(KEY_USER_HERO_CLONE);
        if (allHeroClone == null) {
            allHeroClone = new UserDAO().dbGetHeroClone(myUser);
            if (allHeroClone == null) {
                if (handler != null) handler.addErrResponse();
                return null;
            }

            for (UserHeroCloneEntity heroClone:  allHeroClone){
                heroClone.calculatePointHeroClone(myUser);
            }

            set(KEY_USER_HERO_CLONE, allHeroClone);
        }

        return allHeroClone;
    }

    public List<UserHeroTopEntity> getUserHeroTop(AHandler handler, MyUser myUser) {
        List<UserHeroTopEntity> uAbyss = (List<UserHeroTopEntity>) get(KEY_USER_HERO_TOP);
        if (uAbyss == null) {
            uAbyss = new UserDAO().dbGetHeroTop(myUser);
            if (uAbyss == null) {
                if (handler != null) handler.addErrResponse();
                return null;
            }

            set(KEY_USER_HERO_TOP, uAbyss);
        }

        return uAbyss;
    }

    //Tower2
    public UserTower2Entity getUserTower2(AHandler handler, MyUser mUser) {
        UserTower2Entity userTower = (UserTower2Entity) mUser.getCache().get(KEY_USER_TOWER2);
        if (userTower == null) {
            userTower = new UserDAO().dbGetUserTower2(mUser.getUser());
            if (userTower == null) {
                handler.addErrResponse();
                return null;
            }
            mUser.getCache().set(KEY_USER_TOWER2, userTower);
        }
        userTower.checkCountdown();
        return userTower;
    }
    //endregion

}
