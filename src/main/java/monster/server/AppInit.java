package monster.server;

import grep.database.DBJPA;
import grep.database.DBJPA2;
import grep.log.Config;
import monster.config.CfgServer;
import monster.service.db.DBResource;
import org.apache.logging.log4j.core.config.ConfigurationSource;
import org.apache.logging.log4j.core.config.Configurator;

import java.io.FileInputStream;
import java.io.InputStream;

public class AppInit {

    public static void initAll() throws Exception {
        initLogs();
        initConfig();
        initDb();
    }

    public static void initLogs() {
        try {
            InputStream inputStream = new FileInputStream("log4j2.xml");
            ConfigurationSource source = new ConfigurationSource(inputStream);
            Configurator.initialize(null, source);
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    private static void initConfig() throws Exception {
        AppConfig.load("config.json");
        Config.load("config.xml");
        CfgServer.serverId = Config.getInt("config.server.id");
        CfgServer.runningPort = Config.getInt("config.server.port");
        CfgServer.serverType = Config.getString("config.server.type");
    }

    private static void initDb() {
        if (!CfgServer.serverType.equals("event")) {
            if (CfgServer.isTestServer()) {
                DBJPA.init(AppConfig.cfg.db.entity1);
                DBJPA2.init(AppConfig.cfg.db.entity2);
                DBResource.getInstance().init("resource");
            } else if (CfgServer.isSimulateServer()) {
                DBJPA.init("grepjob1");
                DBJPA2.init("grepjob2");
                DBResource.getInstance().init("resource");
            } else {
                if (AppConfig.cfg.db.entity1.contains("hikari")) {
                    DBJPA.init2(AppConfig.cfg.db.entity1, AppConfig.cfg.db.mysqlUsername);
                } else DBJPA.init(AppConfig.cfg.db.entity1);

                DBJPA2.init(AppConfig.cfg.db.entity2);
                DBResource.getInstance().init("resource");
            }
        }
    }
}
