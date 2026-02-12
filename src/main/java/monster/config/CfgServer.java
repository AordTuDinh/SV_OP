package monster.config;

import com.google.gson.Gson;
import grep.database.DBJPA;
import grep.helper.StringHelper;
import grep.log.Logs;
import monster.cache.memcached.MCache;
import monster.config.lang.Lang;
import monster.controller.AHandler;
import monster.dao.mapping.UserEntity;
import monster.dao.mapping.main.SystemChatEntity;
import monster.dao.mapping.main.SystemMailEntity;
import monster.dao.mongo.ChatDAO;
import monster.service.Services;
import monster.task.dbcache.MailCreatorCache;
import monster.util.DBHelper;
import net.sf.json.JSONObject;

import java.util.*;

public class CfgServer {
    public static final String REAL = "real";
    public static final String TEST = "test";
    public static final String SIMULATE = "simulate";
    public static final int TEST_SERVER_ID = 0;
    public static DataConfig config;
    public static String DB_MAIN = "dson_main.";
    public static String DB_DSON = "dson.";
    public static int runningPort = 0, serverId;
    public static String serverType;

    public static String getMinVersion() {
        return config.minVersion == null ? "1.1.2" : config.minVersion;
    }

    public static boolean isRealServer() {
        return serverType.equals(REAL);
    }

    public static boolean isTestServer() {
        return serverType.equals(TEST);
    }

    public static boolean isSimulateServer() {
        return serverType.equals(SIMULATE);
    }

    public static boolean maintain(AHandler handler) {
        handler.addErrResponse(handler.getLang(Lang.user_function_maintain));
        return true;
    }

    public static String getCfgTable() {
        if (isTestServer()) return DB_MAIN + "config_dev";
        return DB_MAIN + "config";
    }

    public static String getSkillTable() {
//        if (isTestServer()) return DB_MAIN + "res_skill_test";
        return DB_MAIN + "res_skill";
    }

    public static String addLoginHistory(UserEntity user, boolean first) {
        try {
            if (!StringHelper.isEmpty(user.getName())) {
//                MainUserEntity mainUser = (MainUserEntity) DBJPA.getUnique(CfgServer.DB_MAIN + "user", MainUserEntity.class, "id", user.getMainId());
//                if (mainUser != null) {
//                    EntityManager session = null;
//                    try {
//                        session = DBJPA.getEntityManager();
//                        session.getTransaction().begin();
//                        session.createNativeQuery(String.format("insert into dson_main.user_login_history values(%s,%s,'%s',%s,now()) ON DUPLICATE KEY UPDATE first=0;",
//                                user.getId(), user.getServer(), mainUser.getUdid(), first ? 1 : 0)).executeUpdate();
//                        session.getTransaction().commit();
//                        return mainUser.getLastUdid();
//                    } catch (Exception ex) {
////                        ex.printStackTrace();
////                        Logs.error(GUtil.exToString(ex));
//                    } finally {
//                        DBJPA.closeSession(session);
//                    }
//                }
            }
        } catch (Exception ex) {
//            ex.printStackTrace();
        }
        return "";
    }

    public static int getVipLevel(long gem) {
        return new Random().nextInt(10);
    }

    public static boolean isOpen(int mainId, String cp) {
        if (Arrays.asList(383, 404, 405, 406, 407, 408, 409, 410, 411, 412, 398, 397, 370, 377, 359).contains(mainId))
            return true;
        if (config.unlockCp.isEmpty()) return true;
        if (config.unlockCp.contains(cp)) return true;
        return false;
    }

    //region System Mail
    static List<SystemMailEntity> cacheSystemMail;
    static List<Integer> accTestMail = Arrays.asList(1621199);

    public static void checkSystemMail(UserEntity user) {
        try {
            List<SystemMailEntity> sysMail = cacheSystemMail;
            if (sysMail == null) return;
            for (SystemMailEntity mail : sysMail) {
                if (mail.getServerId() == 0 || mail.getServerId() == user.getServer()) {
                    if (mail.getIsEnabled() == 2 || (mail.getIsEnabled() == 1 && accTestMail.contains(user.getMainId()))) {
                        if (mail.getFromVip() <= user.getVip() && user.getVip() <= mail.getToVip()) {
                            switch (mail.getMailType()) {
                                case 1:
                                    MailCreatorCache.sendSystemMail(user, mail);
                                    break;
                                case 2: // Không gửi thư cho user mới
                                    Calendar ca = Calendar.getInstance();
                                    ca.add(Calendar.YEAR, -1);
                                    if (user.getDateCreated().before(mail.getDateCreated()) && user.getLastLogin().after(ca.getTime())) {
                                        MailCreatorCache.sendSystemMail(user, mail);
                                    }
                                    break;
                            }
                        }
                    }
                }
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    public static void reloadSystemMail() {
        cacheSystemMail = DBJPA.getList(DB_MAIN + "system_mail", new ArrayList<>(), "where is_enabled>0 and now() between date_start and date_end", SystemMailEntity.class);
    }
    //endregion

    //region System Chat
    static void sendSystemChat(UserEntity user, SystemChatEntity mail) {
        if (DBJPA.count("user_system_chat", "user_id", user.getId(), "system_mail_id", mail.getId()) == 0) {
            if (DBJPA.insert("user_system_chat", Arrays.asList("user_id", "system_mail_id"), Arrays.asList(user.getId(), mail.getId())) != -1) {
                new ChatDAO().addAdminChat(user, mail.getMessage());
//                DBJPA.save(UserAdminChatEntity.builder().userId(user.getId()).serverId(user.getServer())
//                        .message(mail.getMessage()).dateCreated(new Date()).isRead(false).isAdmin(true)
//                        .build());
//                new ChatDAO().getAdminChat(user)
            }
        }
    }
    //endregion

    public static long getSlowSQLTime() {
        if (config == null || config.slowSQL < 100) return 1000;
        return config.slowSQL;
    }

    public static void loadConfig(String strJson) {
        config = new Gson().fromJson(strJson, DataConfig.class);

        if (config.slowSQL < 100) config.slowSQL = 1000;

        Services.chatService.reloadSystemChat();
        reloadSystemMail();
    }

    public class DataConfig {
        public String mainLanguage, minVersion;
        public List<String> unlockCp;
        public long slowSQL;
    }
}