package monster.dao;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import grep.database.DBJPA;
import grep.helper.GUtil;
import grep.log.Logs;
import grep.log.slib_Logger;
import monster.config.CfgArenaSwap;
import monster.config.penum.MaterialType;
import monster.dao.mapping.UserArenaCrystalEntity;
import monster.dao.mapping.UserArenaSwapBetEntity;
import monster.dao.mapping.UserArenaSwapCacheEntity;
import monster.dao.mapping.UserArenaSwapEntity;
import monster.util.DBHelper;
import org.hibernate.Session;
import org.slf4j.Logger;

import javax.persistence.EntityManager;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@SuppressWarnings("unchecked")
public class ArenaDAO {

    //region arena swap
//    public boolean saveSwapBet(UserArenaSwapBetEntity userBet) {
//        EntityManager session = null;
//        try {
//            session = DBJPA.getEntityManager();
//            session.getTransaction().begin();
//            session.createNativeQuery(DBHelper.sqlUpdateMaterial(userBet.getUserId(), MaterialType.GUILD_COIN, -1000)).executeUpdate();
//            session.persist(userBet);
//            session.getTransaction().commit();
//            return true;
//        } catch (Exception ex) {
//            Logs.error(ex);
//        } finally {
//            closeSession(session);
//        }
//        return false;
//    }

    public List<Integer> getListCluster(int eventId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            return session.createNativeQuery("select distinct(cluster) from user_arena_swap where event_id=" + eventId).getResultList();
        } catch (Exception ex) {
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
        return null;
    }

    static LoadingCache<String, List<UserArenaSwapEntity>> cacheTop = CacheBuilder.newBuilder().maximumSize(3000).expireAfterAccess(3, TimeUnit.MINUTES).build(new CacheLoader<String, List<UserArenaSwapEntity>>() {
        @Override
        public List<UserArenaSwapEntity> load(String key) throws Exception {
            String[] tmp = key.split("_");
            if (tmp[0].equals("1")) {
                return DBJPA.getList("user_arena_swap", Arrays.asList("event_id", tmp[1], "cluster", CfgArenaSwap.getCluster(new Integer(tmp[2]))),
                        "order by `user_rank` asc limit 50", UserArenaSwapEntity.class);
            }
            return DBJPA.getList("user_arena_swap", Arrays.asList("event_id", tmp[1], "cluster", CfgArenaSwap.getCluster(new Integer(tmp[2]))),
                    "order by point desc, `user_rank` asc limit 50", UserArenaSwapEntity.class);
        }
    });

    public List<UserArenaSwapEntity> topSwapRank(int eventId, int serverId) {
        if (true) {
            return DBJPA.getList("user_arena_swap", Arrays.asList("event_id", eventId, "cluster", CfgArenaSwap.getCluster(serverId)),
                    "order by `user_rank` asc limit 50", UserArenaSwapEntity.class);
        }
        try {
            return cacheTop.get(String.format("1_%s_%s", eventId, serverId));
        } catch (Exception ex) {
            Logs.error(ex);
        }
        return null;
    }

    public List<UserArenaSwapEntity> topSwapPoint(int eventId, int serverId) {
        if (true) {
            return DBJPA.getList("user_arena_swap", Arrays.asList("event_id", eventId, "cluster", CfgArenaSwap.getCluster(serverId)),
                    "order by point desc, `user_rank` asc limit 50", UserArenaSwapEntity.class);
        }
        try {
            return cacheTop.get(String.format("2_%s_%s", eventId, serverId));
        } catch (Exception ex) {
            Logs.error(ex);
        }
        return null;
    }

    public boolean updateRankPoint(List<UserArenaSwapCacheEntity> aCache) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            for (UserArenaSwapCacheEntity cache : aCache) {
                cache.setReceive(1);
                session.unwrap(Session.class).update(cache);
                session.createNativeQuery(String.format("update user_arena_swap set point=point+%s where user_id=%s and event_id=%s", CfgArenaSwap.getPointRank(cache.getRank()), cache.getUserId(), cache.getEventId())).executeUpdate();
            }
            session.getTransaction().commit();
            return true;
        } catch (Exception ex) {
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
        return false;
    }

    public List<UserArenaSwapCacheEntity> getListSwapCache(String strClusterIds) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            return session.createNativeQuery("select * from user_arena_swap_cache where receive=0 and cluster in (" + strClusterIds + ")  limit 20", UserArenaSwapCacheEntity.class).getResultList();
        } catch (Exception ex) {
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
        return null;
    }

    public UserArenaSwapCacheEntity getASwapCache() {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            List<UserArenaSwapCacheEntity> aList = session.createNativeQuery("select * from user_arena_swap_cache where receive=0 limit 1", UserArenaSwapCacheEntity.class).getResultList();
            if (aList.isEmpty()) return null;
            return aList.get(0);
        } catch (Exception ex) {
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
        return null;
    }

    public List<UserArenaSwapCacheEntity> getListUserSwapCache(int userId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            return session.createNativeQuery("select * from user_arena_swap_cache where receive=0 and user_id=" + userId, UserArenaSwapCacheEntity.class).getResultList();
        } catch (Exception ex) {
            Logs.error(ex);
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
