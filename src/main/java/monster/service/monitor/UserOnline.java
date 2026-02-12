package monster.service.monitor;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.google.gson.JsonObject;
import grep.database.DBJPA;
import grep.log.Logs;
import monster.cache.memcached.MCache;
import monster.config.CfgCluster;
import monster.dao.mapping.UserEntity;
import monster.object.MyUser;
import monster.service.user.UserTeam;

import java.util.concurrent.TimeUnit;

public class UserOnline {

    // size of cacheMyUser has to bigger than CCU
    static LoadingCache<String, MyUser> cacheMyUser = CacheBuilder.newBuilder().maximumSize(10000).expireAfterAccess(10, TimeUnit.MINUTES).build(new CacheLoader<String, MyUser>() {
        @Override
        public MyUser load(String k) throws Exception {
            return null;
        }
    });

    static LoadingCache<Integer, UserEntity> cacheDbUser = CacheBuilder.newBuilder().maximumSize(8000).expireAfterAccess(10, TimeUnit.MINUTES).build(new CacheLoader<Integer, UserEntity>() {
        @Override
        public UserEntity load(Integer k) {
            return (UserEntity) DBJPA.getUnique("user", UserEntity.class, "id", k);
        }
    });

    public static String getSession(String username) {
        long curTime = System.currentTimeMillis();
        String value = (String) MCache.getInstance().getNormal("s:" + username);
        long timePass = System.currentTimeMillis() - curTime;
        if (timePass >= 1000) {
            Logs.slow(String.format("%s -> %s", "MCACHE session", timePass));
        }
        return value;
    }

    public static MyUser getMyUser(String session) {
        return cacheMyUser.getIfPresent(session);
    }

    public static UserEntity getDbUser(int userId) {
        try {
            return cacheDbUser.get(userId);
        } catch (Exception ex) {
        }
        return null;
    }

    public static void invalidateSession(String session) {
        cacheMyUser.invalidate(session);
    }

    public static boolean validateSession(String session, String username) {
        if (!session.equals(getSession(CfgCluster.getRealUsername(username)))) {
            cacheMyUser.invalidate(session);
            return false;
        }
        return true;
    }

    public static void saveUser(MyUser mUser) {
        cacheMyUser.put(mUser.getSession(), mUser);
        cacheDbUser.put(mUser.getUser().getId(), mUser.getUser());
    }

    public static MyUser getMyUserFromUsername(String username) {
        String session = getSession(CfgCluster.getRealUsername(username));
        if (session != null) return getMyUser(session);
        return null;
    }


    public static JsonObject getInfo() {
        JsonObject info = new JsonObject();
        info.addProperty("myUser", cacheMyUser.size());
        info.addProperty("dbUser", cacheDbUser.size());
        info.addProperty("team", UserTeam.getSize());
        return info;
    }
}
