package monster.dao;

import grep.database.DBJPA;
import grep.helper.GUtil;
import grep.helper.LogicUtil;
import grep.helper.StringHelper;
import grep.log.Logs;
import grep.log.slib_Logger;
import monster.config.CfgImpelDown;
import monster.config.CfgInterior;
import monster.dao.mapping.*;
import monster.object.MyUser;
import org.slf4j.Logger;

import javax.persistence.EntityManager;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@SuppressWarnings("unchecked")
public class UserDAO {

    public UserClanEntity dbGetUserClan(int userId, int clanId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            List<UserClanEntity> aUserClan = session.createNativeQuery("select * from user_clan where user_id=" + userId, UserClanEntity.class).getResultList();
            if (aUserClan.isEmpty()) {
                UserClanEntity uClan = new UserClanEntity(userId, clanId);
                session.getTransaction().begin();
                session.persist(uClan);
                session.getTransaction().commit();
                return uClan;
            }
            return aUserClan.get(0);
        } catch (Exception ex) {
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
        return null;
    }

    public UserQuestionEntity dbGetUQuestion(int userId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            List<UserQuestionEntity> aQuestion = session.createNativeQuery("select * from user_question where user_id=" + userId, UserQuestionEntity.class).getResultList();
            if (aQuestion.isEmpty()) {
                UserQuestionEntity uQuestion = new UserQuestionEntity(userId);
                session.getTransaction().begin();
                session.persist(uQuestion);
                session.getTransaction().commit();
                return uQuestion;
            }
            return aQuestion.get(0);
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return null;
    }

    public UserDiceEntity dbGetUDice(MyUser myUser) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            List<UserDiceEntity> aDice = session.createNativeQuery("select * from user_dice where user_id=" + myUser.getUser().getId(), UserDiceEntity.class).getResultList();
            if (aDice.isEmpty()) {
                UserDiceEntity uDice = new UserDiceEntity(myUser.getUser().getId(), myUser.getUser().getServer());
                session.getTransaction().begin();
                session.persist(uDice);
                session.getTransaction().commit();
                return uDice;
            }
            return aDice.get(0);
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return null;
    }

    public List<UserInteriorHeroEntity> dbGetUIHero(MyUser mUser) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            List<UserInteriorHeroEntity> aUIHero = session.createNativeQuery("select * from user_interior_hero where user_id=" + mUser.getUser().getId(), UserInteriorHeroEntity.class).getResultList();
            return aUIHero;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return null;
    }

    public List<UserInteriorItemEntity> dbGetUInteriorItem(MyUser myUser) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            List<UserInteriorItemEntity> listItem = session.createNativeQuery("select * from dson.user_interior_item where user_id=" + myUser.getUser().getId(), UserInteriorItemEntity.class).getResultList();
            return listItem;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }
        return null;
    }

    public UserInteriorQuestEntity dbGetUInteriorQuest(MyUser myUser) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            int userId = myUser.getUser().getId();
            List<UserInteriorQuestEntity> listQuest = session.createNativeQuery("select * from dson.user_interior_quest where user_id=" + userId, UserInteriorQuestEntity.class).getResultList();
            if (listQuest == null || listQuest.isEmpty()) {
                UserInteriorQuestEntity uIQuest = new UserInteriorQuestEntity(userId);
                session.getTransaction().begin();
                session.persist(uIQuest);
                session.getTransaction().commit();
                return uIQuest;
            }

            return listQuest.get(0);
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }
        return null;
    }

    public List<UserInteriorWallpaperEntity> dbGetUInteriorWallpaper(MyUser myUser) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            int userId = myUser.getUser().getId();
            List<UserInteriorWallpaperEntity> listWallpaper = session.createNativeQuery("select * from dson.user_interior_wallpaper where user_id=" + userId, UserInteriorWallpaperEntity.class).getResultList();
            if (listWallpaper == null || listWallpaper.isEmpty()) {
                UserInteriorWallpaperEntity uIWallpaper = new UserInteriorWallpaperEntity(userId, 1);
                session.getTransaction().begin();
                session.persist(uIWallpaper);
                session.getTransaction().commit();
                return Collections.singletonList(uIWallpaper);
            }
            return listWallpaper;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }
        return null;
    }

    public UserInteriorEntity dbGetUInterior(MyUser myUser) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            List<UserInteriorEntity> aUInterior = session.createNativeQuery("select * from dson.user_interior where user_id=" + myUser.getUser().getId(), UserInteriorEntity.class).getResultList();
            if (aUInterior == null || aUInterior.isEmpty()) {
                UserInteriorEntity uInterior = new UserInteriorEntity(myUser);
                session.getTransaction().begin();
                session.persist(uInterior);
                session.getTransaction().commit();
                return uInterior;
            }
            return aUInterior.get(0);
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }
        return null;
    }

    public List<UserInteriorCollectionEntity> dbGetUInteriorCollection(MyUser myUser) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            List<UserInteriorCollectionEntity> allOldUICollection = session.createNativeQuery("select * from dson.user_interior_collection where user_id=" + myUser.getUser().getId(), UserInteriorCollectionEntity.class).getResultList();
            List<Integer> allOldHeroKey = CfgInterior.getAllHeroKey();
            List<Integer> allHeroKeyInOldCollections = new ArrayList<>();
            for (UserInteriorCollectionEntity uICollection : allOldUICollection) {
                allHeroKeyInOldCollections.add(uICollection.getHeroKey());
            }


            List<Integer> allNewHeroKey = LogicUtil.getAllValueNotExist(allHeroKeyInOldCollections, allOldHeroKey);
            if (allNewHeroKey.isEmpty()) return allOldUICollection;
            List<UserInteriorCollectionEntity> allNewUICollection = new ArrayList<>();

            String sql = "insert into user_interior_collection (user_id,hero_key) values ";
            for (int i = 0; i < allNewHeroKey.size(); i++) {
                UserInteriorCollectionEntity newUICollection = new UserInteriorCollectionEntity(myUser.getUser().getId(), allNewHeroKey.get(i));
                allNewUICollection.add(newUICollection);
                if (i == 0) {
                    sql += "(" + newUICollection.getUserId() + "," + newUICollection.getHeroKey() + ") ";
                    continue;
                }
                sql += ", (" + newUICollection.getUserId() + "," + newUICollection.getHeroKey() + ") ";
            }

            session.getTransaction().begin();
            session.createNativeQuery(sql).executeUpdate();
            session.getTransaction().commit();
            allOldUICollection.addAll(allNewUICollection);

            return allOldUICollection;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }
        return null;
    }

    public UserInteriorWishlistEntity dbGetUIWishlist(MyUser myUser) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            List<UserInteriorWishlistEntity> aBoss = session.createNativeQuery(
                    "select * from user_interior_wishlist where user_id=" + myUser.getUser().getId(), UserInteriorWishlistEntity.class).getResultList();
            if (aBoss.isEmpty()) {
                UserInteriorWishlistEntity uIWishlist = new UserInteriorWishlistEntity(myUser.getUser().getId());
                session.getTransaction().begin();
                session.persist(uIWishlist);
                session.getTransaction().commit();
                return uIWishlist;
            }
            return aBoss.get(0);
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }
        return null;
    }

    public UserImpelDownEntity dbGetUImpelDown(int userId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();

            List<UserImpelDownEntity> aUImpelDown = session.createNativeQuery("select * from dson.user_impel_down where user_id=" + userId, UserImpelDownEntity.class).getResultList();
            if (aUImpelDown == null || aUImpelDown.isEmpty()) {
                UserImpelDownEntity userImpelDown = new UserImpelDownEntity(userId);
                session.getTransaction().begin();
                session.persist(userImpelDown);
                session.getTransaction().commit();
                return userImpelDown;
            }

            return aUImpelDown.get(0);
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }
        return null;
    }

    public List<UserImpelDownFloorEntity> dbGetUImpelDownFloor(MyUser myUser) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            List<UserImpelDownFloorEntity> listUserImpelDownFloor = session.createNativeQuery("select * from dson.user_impel_down_floor where user_id=" + myUser.getUser().getId(), UserImpelDownFloorEntity.class).getResultList();
            if (listUserImpelDownFloor == null || listUserImpelDownFloor.isEmpty()) {
                session.getTransaction().begin();
                int userId = myUser.getUser().getId();
                listUserImpelDownFloor = CfgImpelDown.getDefaultImpelDownFloor(myUser);
                String sql = "insert into user_impel_down_floor (user_id,floor,status,status_number) values ";
                for (int i = 0; i < listUserImpelDownFloor.size(); i++) {
                    UserImpelDownFloorEntity userImpelDownFloor = listUserImpelDownFloor.get(i);
                    if (i == 0) {
                        sql += "(" + userId + "," + (i + 1) + ",'" + userImpelDownFloor.getStatus() + "','" + userImpelDownFloor.getStatusNumber() + "') ";
                        continue;
                    }
                    sql += ", (" + userId + "," + (i + 1) + ",'" + userImpelDownFloor.getStatus() + "','" + userImpelDownFloor.getStatusNumber() + "') ";
                }
                session.createNativeQuery(sql).executeUpdate();
                session.getTransaction().commit();
            }
            return listUserImpelDownFloor;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }
        return null;
    }

    public UserMermaidIslandEntity dbGetUMermaidIsland(MyUser myUser) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            int userId = myUser.getUser().getId();
            List<UserMermaidIslandEntity> aUMermaidIsland = session.createNativeQuery("select * from dson.user_mermaid_island where user_id=" + userId, UserMermaidIslandEntity.class).getResultList();
            if (aUMermaidIsland == null || aUMermaidIsland.isEmpty()) {
                session.getTransaction().begin();
                UserMermaidIslandEntity uMermaidIsland = new UserMermaidIslandEntity(userId);
                session.persist(uMermaidIsland);
                session.getTransaction().commit();
                return uMermaidIsland;
            }

            return aUMermaidIsland.get(0);
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }
        return null;
    }

    public UserAbyssEntity dbGetUAbyss(MyUser myUser) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            int userId = myUser.getUser().getId();
            List<UserAbyssEntity> aUAbyss = session.createNativeQuery("select * from dson.user_abyss where user_id=" + userId, UserAbyssEntity.class).getResultList();
            if (aUAbyss == null || aUAbyss.isEmpty()) {
                session.getTransaction().begin();
                UserAbyssEntity uAbyss = new UserAbyssEntity(myUser);
                session.persist(uAbyss);
                session.getTransaction().commit();
                return uAbyss;
            }

            return aUAbyss.get(0);
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }
        return null;
    }

    public List<UserPotMapEntity> dbGetUPot(MyUser myUser, List<Integer> aMapId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            String str = aMapId.toString();
            str = "(" + str.substring(1, str.length() - 1) + ")";
            int userId = myUser.getUser().getId();
            List<UserPotMapEntity> aUMap = session.createNativeQuery("select * from user_pot_map where user_id=" + userId + " and map_id in " + str, UserPotMapEntity.class).getResultList();

            List<UserPotMapEntity> aNewUMap = new ArrayList<>();
            String sql = "insert into user_pot_map (user_id,map_id,changed_objects,current_position,is_completed) values ";

            for (int mapId : aMapId) {
                boolean isNew = true;
                for (UserPotMapEntity uMap : aUMap) {
                    if (uMap.getMapId() == mapId) continue;
                    isNew = false;
                }

                if (isNew) {
                    aNewUMap.add(new UserPotMapEntity(userId, mapId));
                }
            }

            for (int i = 0; i < aNewUMap.size(); i++) {
                UserPotMapEntity newMap = aNewUMap.get(i);
                if (i == 0) {
                    sql += "(" + userId + "," + newMap.getMapId() + ",'" + newMap.getChangedObjects() + "','" + newMap.getCurrentPosition() + "'," + newMap.getIsCompleted() + ") ";
                    continue;
                }
                sql += ", (" + userId + "," + newMap.getMapId() + ",'" + newMap.getChangedObjects() + "','" + newMap.getCurrentPosition() + "'," + newMap.getIsCompleted() + ") ";
            }

            if (!aNewUMap.isEmpty()) {
                session.getTransaction().begin();
                session.createNativeQuery(sql).executeUpdate();
                session.getTransaction().commit();
                aUMap.addAll(aNewUMap);
            }

            return aUMap;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }
        return null;
    }

    public List<UserHeroTopEntity> dbGetHeroTop(MyUser myUser) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            return (List<UserHeroTopEntity>) session.createNativeQuery("select * from user_hero_top where user_id=:userId", UserHeroTopEntity.class).setParameter("userId", myUser.getUser().getId()).getResultList();
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }

        return null;
    }

    public List<UserHeroCloneEntity> dbGetHeroClone(MyUser myUser) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            return (List<UserHeroCloneEntity>) session.createNativeQuery("select * from user_hero_clone where user_id=:userId", UserHeroCloneEntity.class).setParameter("userId", myUser.getUser().getId()).getResultList();
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }

        return null;
    }

    public UserEntity getUser(int userId) {
        return (UserEntity) DBJPA.getUnique("user", UserEntity.class, "id", userId);
    }

    public UserEntity getUser(String username) {
        return (UserEntity) DBJPA.getUnique("user", UserEntity.class, "username", username);
    }

    public List<UserEntity> getListUser(List<Integer> aUserId) {
        return getListUser(aUserId.stream().map(value -> String.valueOf(value)).collect(Collectors.joining(",")));
    }

    public List<UserEntity> getListUser(String ids) {
        if (ids.length() == 0) return new ArrayList<>();
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            return session.createNativeQuery("select * from user where id in (" + ids + ")", UserEntity.class).getResultList();
        } catch (Exception ex) {
            ex.printStackTrace();
            getLogger().error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return new ArrayList<>();
    }

    public UserQuestEntity getQuest(int userId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            List<UserQuestEntity> aQuest = session.createNativeQuery("select * from user_quest where user_id=" + userId, UserQuestEntity.class).getResultList();
            if (aQuest.isEmpty()) {
                UserQuestEntity quest = new UserQuestEntity(userId);
                session.getTransaction().begin();
                session.persist(quest);
                session.getTransaction().commit();
                return quest;
            }
            return aQuest.get(0);
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return null;
    }

    public UserTower2Entity dbGetUserTower2(UserEntity user) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            List<UserTower2Entity> aUserTower = session.createNativeQuery("select * from user_tower2 where user_id=" + user.getId(), UserTower2Entity.class).getResultList();
            if (aUserTower.isEmpty()) {
                UserTower2Entity uTower = new UserTower2Entity(user);
                session.getTransaction().begin();
                session.persist(uTower);
                session.getTransaction().commit();
                return uTower;
            }
            return aUserTower.get(0);
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return null;
    }
    //endregion

    private void closeSession(EntityManager session) {
        DBJPA.closeSession(session);
    }

    public static Logger getLogger() {
        return slib_Logger.root();
    }
}
