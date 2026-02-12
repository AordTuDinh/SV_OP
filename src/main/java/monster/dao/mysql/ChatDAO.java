package monster.dao.mysql;

import grep.database.DBJPA;
import grep.helper.GUtil;
import grep.log.Logs;
import grep.log.slib_Logger;
import monster.config.CfgServer;
import monster.dao.mapping.UserAdminChatEntity;
import monster.service.aop.CacheRedis;
import org.slf4j.Logger;

import javax.persistence.EntityManager;
import java.util.List;

@SuppressWarnings("unchecked")
public class ChatDAO {

    public boolean hasNewChat(int userId) {
        return DBJPA.count("user_admin_chat", "user_id", userId, "is_admin", 1, "is_read", 0) > 0;
    }

    /**
     * lấy 2 block chat mới nhất
     * @param mainId
     * @param udid
     * @return
     */
    public List getListBLockChat(int mainId, String udid) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            return session.createNativeQuery("select user_id, udid, block_reason from " + CfgServer.DB_MAIN + "auth_user_chat " +
                    "where (user_id='" + mainId + "' or udid='" + udid + "') and now()<block_until order by id desc limit 1").getResultList();
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }
        return null;
    }

    public String getBockChatMsgByUdid(String udid) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            List list = session.createNativeQuery("select block_reason from " + CfgServer.DB_MAIN + "auth_user_chat where udid='" + udid + "' and now()<block_until limit 1").getResultList();
            if (list.isEmpty()) return "";
            return list.get(0).toString();
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }
        return "";
    }

    public String getBlockChatMsg(int mainId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            List list = session.createNativeQuery("select block_reason from " + CfgServer.DB_MAIN + "auth_user_chat where user_id=" + mainId + " and now()<block_until limit 1").getResultList();
            if (list.isEmpty()) return "";
            return list.get(0).toString();
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }
        return "";
    }

    @CacheRedis
    public List<UserAdminChatEntity> getAdminChat(int userId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            return session.createNativeQuery(String.format("select * from user_admin_chat where user_id=%s order by id desc limit 10", userId),
                    UserAdminChatEntity.class).getResultList();
        } catch (Exception ex) {
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
        return null;
    }

    @CacheRedis
    public List<UserAdminChatEntity> getAdminChat(int userId, long lastId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            return session.createNativeQuery(String.format("select * from user_admin_chat where user_id=%s and id > %s order by id desc", userId, lastId),
                    UserAdminChatEntity.class).getResultList();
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
