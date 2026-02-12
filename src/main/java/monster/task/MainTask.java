package monster.task;

import grep.database.DBJPA;
import grep.database.DBJPA2;
import grep.log.Config;
import grep.log.Logs;
import grep.log.slib_Logger;
import monster.cache.redis.JCache;
import monster.cache.redis.JCachePubSub;
import monster.config.CfgServer;
import monster.server.AppConfig;
import monster.server.AppInit;
import monster.task.worker.*;
import org.quartz.Scheduler;
import org.quartz.impl.StdSchedulerFactory;
import org.slf4j.Logger;

import java.util.TimeZone;
import java.util.concurrent.atomic.AtomicInteger;

public class MainTask {

    public static boolean isShutdown = false;
    public static AtomicInteger jobCounter = new AtomicInteger(0);
    Scheduler scheduler;

    public static void main(String[] args) throws Exception {
        TimeZone.setDefault(TimeZone.getTimeZone("GMT+07:00"));
        new MainTask().start();
    }

    public void start() throws Exception {
//        DOMConfigurator.configure("log4j.xml");
        AppInit.initLogs();
        AppConfig.load("config.json");
        Config.load("config.xml");
        CfgServer.serverId = Config.getInt("config.server.id");
        CfgServer.runningPort = Config.getInt("config.server.port");
        CfgServer.serverType = Config.getString("config.server.type");
        DBJPA.init(AppConfig.cfg.db.entity1);
        DBJPA2.init(AppConfig.cfg.db.entity2);
        JCache.getInstance();
        JCachePubSub.getInstance().subscriberTelegram();

        Runtime.getRuntime().addShutdownHook(new Thread(new ShutdownHook()));

        if (true) {
//            new MaterialProcess().start();
            try {
                // Grab the Scheduler instance from the Factory
                this.scheduler = StdSchedulerFactory.getDefaultScheduler();
                scheduler.start();

//                scheduler.scheduleJob(QuartzUtil.getJob(MaterialProcess.class, "material"), QuartzUtil.getTrigger1Second("material"));
                scheduler.scheduleJob(QuartzUtil.getJob(HeroStarProcess.class, "heroStar"), QuartzUtil.getTrigger1Second("heroStar"));
                scheduler.scheduleJob(QuartzUtil.getJob(MailCreator.class, "mailCreator"), QuartzUtil.getTrigger1Second("mailCreator"));
                scheduler.scheduleJob(QuartzUtil.getJob(CCUProcess.class, "ccu"), QuartzUtil.getTrigger1Second("ccu"));
                scheduler.scheduleJob(QuartzUtil.getJob(LastActionProcess.class, "lastAction"), QuartzUtil.getTrigger1Second("lastAction"));
//                scheduler.scheduleJob(QuartzUtil.getJob(MailCleaner.class, "mailCleaner"), QuartzUtil.getTrigger1Second("mailCleaner"));

                scheduler.scheduleJob(QuartzUtil.getJob(DailyProcess.class, "dailyTask"), QuartzUtil.getTriggerDaily("dailyTask", 1, 0));
                scheduler.scheduleJob(QuartzUtil.getJob(CleanMaterialProcess.class, "CleanMaterial"), QuartzUtil.getTriggerDaily("CleanMaterial", 1, 0));

//                scheduler.shutdown();
            } catch (Exception se) {
                se.printStackTrace();
            }

            System.out.println("Gamestask Starting ...");

            return;
        }
    }

    public static Logger getLogger() {
        return slib_Logger.root();
    }

    public static void initDB() {
        if (CfgServer.isTestServer() || CfgServer.isSimulateServer()) DBJPA.init("greptest");
        else if (Config.getServerId() == 0) DBJPA.init("localtest");
        else DBJPA.init(DBJPA.MANAGER_NAME);
//        String user = Config.getString("config.server.user");
//        String pass = Config.getString("config.server.pass");
//        String db = Config.getString("config.server.db");
//        String dbMain = Config.getString("config.server.dbMain");
//        String host = Config.getString("config.server.host");
//        HibernateUtil.init(user, pass, db, dbMain, host);
    }

    private static void listenRedisChannel() {

    }

    public class ShutdownHook implements Runnable {

        @Override
        public void run() {
            getLogger().info("Starting Shutdown hook");
            isShutdown = true;
            try {
                while (jobCounter.get() > 0) Thread.sleep(1000);
            } catch (Exception ex) {
                Logs.error(ex);
            }
            getLogger().info("End Shutdown hook");
        }
    }
}
