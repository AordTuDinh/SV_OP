package monster.controller.logic;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import grep.database.DBJPA;
import grep.helper.GUtil;
import grep.log.Logs;
import monster.dao.mapping.RankTower2Entity;
import monster.dao.mapping.UserEntity;

import javax.persistence.EntityManager;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class Tower2Service {

    private LoadingCache<String, List<RankTower2Entity>> mCacheRank = CacheBuilder.newBuilder().expireAfterAccess(1, TimeUnit.MINUTES).build(new CacheLoader<String, List<RankTower2Entity>>() {
        @Override
        public List<RankTower2Entity> load(String key) {
            String[] tmp = key.split("_");
            int serverId = new Integer(tmp[0]);
            int towerLevel = new Integer(tmp[1]);
            EntityManager session = null;
            try {
                session = DBJPA.getEntityManager();
                return session.createNativeQuery("select id,server_id, tower_level, user_id, name, avatar_type, avatar, avatar2,user_level, null as data " +
                        "from rank_tower2 where server_id=" + serverId + " and tower_level=" + towerLevel + " order by user_level asc limit 3", RankTower2Entity.class).getResultList();
            } catch (Exception ex) {
                Logs.error(GUtil.exToString(ex));
            } finally {
                DBJPA.closeSession(session);
            }
            return null;
        }
    });

    public List<RankTower2Entity> getRank(int serverId, int towerLevel) {
        try {
            return mCacheRank.get(String.format("%s_%s", serverId, towerLevel));
        } catch (Exception ex) {
            Logs.error(ex);
        }
        return null;
    }

    public void checkRank(UserEntity user, int towerLevel, byte[] data) {
        List<RankTower2Entity> aRank = getRank(user.getServer(), towerLevel);
        if (aRank.size() < 3) {
            DBJPA.save(new RankTower2Entity(user, towerLevel, data));

            aRank.add(new RankTower2Entity(user, towerLevel));
            aRank.sort(Comparator.comparingInt(RankTower2Entity::getUserLevel));
        } else if (aRank.get(aRank.size() - 1).getUserLevel() < user.getLevel()) {
            RankTower2Entity rank = aRank.get(aRank.size() - 1);
            rank.update(user, data);
            DBJPA.update(rank);
            mCacheRank.invalidate(getKey(user.getServer(), towerLevel));
        }
    }

    private String getKey(int serverId, int towerLevel) {
        return String.format("%s_%s", serverId, towerLevel);
    }

}
