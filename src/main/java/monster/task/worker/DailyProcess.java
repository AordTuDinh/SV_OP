package monster.task.worker;

import com.google.gson.Gson;
import grep.database.DBJPA;
import grep.helper.DateTime;
import grep.helper.GUtil;
import grep.helper.StringHelper;
import grep.log.Logs;
import grep.log.slib_Logger;
import monster.cache.redis.JCache;
import monster.config.CfgDice;
import monster.config.CfgEventSanji;
import monster.config.CfgServer;
import monster.controller.EventSanjiHandler;
import monster.dao.mapping.UserEventSanjiEntity;
import monster.dao.mapping.main.ConfigEntity;
import monster.object.RankController;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.Job;
import org.slf4j.Logger;

import javax.persistence.EntityManager;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@DisallowConcurrentExecution
public class DailyProcess extends JobCounter implements Job {

    @Override
    protected void executeJob() {
        getLogger().warn("DailyProcess = " + new Date());
        dice();
        sanji();
        maxServerCCU();
    }

    private void maxServerCCU() {
        getLogger().warn("max server CCU");
        List<Integer> aMaxValue = new ArrayList<>();
        ConfigEntity cfg = (ConfigEntity) DBJPA.getUnique("dson_main.config_api", ConfigEntity.class, "k", "server_list_count");
        int numberServer = new Integer(cfg.getV());
        for (int idServer = 1; idServer < numberServer; idServer++) {
            String sql = "select max(online) from dson_main.cache_ccu where date_created >= date_sub(now(), INTERVAL 14 DAY) and server_id=" + idServer;
            Long maxValue = DBJPA.getNumber(sql);
            if (maxValue == null) maxValue = 0L;
            aMaxValue.add(maxValue.intValue());
        }
        String sql = "INSERT INTO dson_main.cache_ccu_max (server_id, online) VALUES %s ON DUPLICATE KEY UPDATE online=VALUES(online);";
        List<String> sqlData = new ArrayList<>();
        for (int i = 0; i < aMaxValue.size(); i++) {
            sqlData.add(String.format("(%s,%s)", i + 1, aMaxValue.get(i)));
        }
        sql = String.format(sql, sqlData.stream().collect(Collectors.joining(",")));
        DBJPA.rawSQL(sql);
    }

    /**
     * Backup and clear data for event Dice
     */
    private void dice() {
        getLogger().warn("backup event dice");
        ConfigEntity cfg = (ConfigEntity) DBJPA.getUnique("dson_main.config", ConfigEntity.class, "k", "config_dice");
        CfgDice.DataConfig config = new Gson().fromJson(cfg.getV(), CfgDice.DataConfig.class);
        EntityManager session = null;
        try {
            Date openDate = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(config.getOpen());
            Date closeDate = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(config.getClose());
            boolean isClose = new Date().after(closeDate) || new Date().before(openDate);
            if (isClose) {
                session = DBJPA.getEntityManager();
                session.getTransaction().begin();
                String sql = "delete from dson.user_dice_backup";
                session.createNativeQuery(sql).executeUpdate();
                sql = "insert into dson.user_dice_backup select * from dson.user_dice";
                session.createNativeQuery(sql).executeUpdate();
                sql = "delete from dson.user_dice";
                session.createNativeQuery(sql).executeUpdate();
                session.getTransaction().commit();
            }
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }
    }

    /**
     * Backup and clear data for event sanji
     */
    private void sanji() {
        getLogger().warn("backup event sanji");
        ConfigEntity cfg = (ConfigEntity) DBJPA.getUnique("dson_main.config", ConfigEntity.class, "k", "config_eventSanji");
        CfgEventSanji.DataConfig config = new Gson().fromJson(cfg.getV(), CfgEventSanji.DataConfig.class);
        EntityManager session = null;
        try {
            boolean isClose = !(DateTime.afterDate(config.timeOpenEvent) && DateTime.beforeDate(config.timeEndEvent));
            if (isClose) {
                session = DBJPA.getEntityManager();
                session.getTransaction().begin();
                List<UserEventSanjiEntity> aUserEventSanji = session.createNativeQuery("select * from dson.user_event_sanji where server_id >= 4 limit 1", UserEventSanjiEntity.class).getResultList();
                if (!aUserEventSanji.isEmpty()){
                    CfgEventSanji.sendRewardForTop();
                    String sql = "truncate dson.user_event_sanji_backup";
                    session.createNativeQuery(sql).executeUpdate();
                    sql = "insert into dson.user_event_sanji_backup select * from dson.user_event_sanji";
                    session.createNativeQuery(sql).executeUpdate();
                    sql = "truncate dson.user_event_sanji";
                    session.createNativeQuery(sql).executeUpdate();
                }
                session.getTransaction().commit();
            }
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }
    }

    public static Logger getLogger() {
        return slib_Logger.root();
    }
}
