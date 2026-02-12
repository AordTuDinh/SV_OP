package monster.service.monitor;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import grep.database.DBJPA;
import grep.helper.GUtil;
import grep.log.Logs;
import grep.timer.ITimer;
import grep.timer.TimeCounter;
import grep.timer.TurnInfor;
import monster.config.CfgArenaSwap;
import monster.config.CfgServer;
import monster.config.penum.AvatarType;
import monster.dao.mapping.UserAvatarEntity;
import monster.dao.mapping.main.ResAvatar2Entity;
import monster.object.MyUser;
import monster.object.PointDescArtifactEntity;
import monster.protocol.CommonProto;
import monster.server.IAction;
import monster.service.user.Bonus;

import javax.persistence.EntityManager;
import javax.persistence.Query;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class AvatarTimer implements ITimer {

    Map<String, ResAvatar2Entity> mAvatar2 = new HashMap<>();

    /**
     * String: userId_typeId
     */
    private static LoadingCache<String, UserAvatarEntity> cacheUAvatar = CacheBuilder.newBuilder().maximumSize(10000).expireAfterAccess(60, TimeUnit.MINUTES).build(new CacheLoader<String, UserAvatarEntity>() {
        @Override
        public UserAvatarEntity load(String k) throws Exception {
            EntityManager session = null;
            try {
                String[] tmp = k.split("_");
                session = DBJPA.getEntityManager();
                Query query = session.createNativeQuery(String.format("select * from user_avatar where user_id=%s and type_id=%s and expired_time>" + System.currentTimeMillis() + " order by avatar_id asc", tmp[0], tmp[1]), UserAvatarEntity.class);
                List listResult = query.getResultList();
                if (listResult.isEmpty()) {
                    return UserAvatarEntity.builder().avatarId(-1).build();
                }
                return (UserAvatarEntity) listResult.get(0);
            } catch (Exception ex) {
                Logs.error(GUtil.exToString(ex));
            } finally {
                DBJPA.closeSession(session);
            }
            return null;
        }
    });

    public UserAvatarEntity get(int userId, AvatarType type) {
//        if (type == AvatarType.FRAME) {
//            return UserAvatarEntity.builder().avatarId(new Random().nextInt(11)).build();
//        }
        try {
//            cacheUAvatar.invalidate(String.format("%s_%s", userId, type.value));
            UserAvatarEntity uAvatar = cacheUAvatar.get(String.format("%s_%s", userId, type.value));
            if (uAvatar != null && uAvatar.getExpiredTime() > System.currentTimeMillis()) {
                return uAvatar;
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
        return UserAvatarEntity.builder().avatarId(-1).build();
    }

    public void clear(int userId, AvatarType type) {
        try {
            cacheUAvatar.invalidate(String.format("%s_%s", userId, type.value));
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    public PointDescArtifactEntity getAvatarEffect(AvatarType type, int avatarId) {
        ResAvatar2Entity avatar2 = mAvatar2.get(String.format("%s_%s", type.value, avatarId));
        if (avatar2 != null) return avatar2.getEffect();
        return null;
    }

    public void update(MyUser mUser, int typeId, int avatarId) {
        try {
            clear(mUser.getUser().getId(), AvatarType.get(typeId));

            mUser.getMsgNotify().add(CommonProto.getPbAction(IAction.AVATAR_UPDATE,
                    CommonProto.getCommonIntVectorProto(mUser.getUser().getListAvatar2())));
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    //region Calculate expire time
    public long getExpireTime(int typeId, int avatarId) {
        long time = 0;
        if (typeId == AvatarType.FRAME.value) {
            time = CfgArenaSwap.getCountdown() * 1000;
        }
        return System.currentTimeMillis() + time;
    }
    //endregion

    //region Timer
    @Override
    public void doExpireTurn(int turnId) {
        try {
            if (mAvatar2.isEmpty()) {
                List<ResAvatar2Entity> avatar2 = DBJPA.getList(CfgServer.DB_MAIN + "res_avatar2", ResAvatar2Entity.class);
                for (ResAvatar2Entity avatar : avatar2) {
                    avatar.init();
                    mAvatar2.put(avatar.getK(), avatar);
                }
            }
        } catch (Exception ex) {
        }
        addTimer();
    }

    public void addTimer() {
        TimeCounter.getInstance().addQueue(new TurnInfor(this, 1, 60));
    }

    private static AvatarTimer instance;

    public static AvatarTimer getInstance() {
        if (instance == null) instance = new AvatarTimer();
        return instance;
    }
    //endregion

    public static boolean isFakeFrame() {
        return true;
    }

    public static void addHeroAvatar(MyUser mUser, int heroId) {
        try {
            Bonus.receiveListItem(mUser, "add", Bonus.viewHeroAvatar(heroId));
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }
}
