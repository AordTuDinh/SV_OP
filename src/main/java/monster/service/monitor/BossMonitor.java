package monster.service.monitor;

import grep.helper.DateTime;
import monster.dao.mapping.BossServerEntity;
import monster.dao.mapping.BossServerStatisticEntity;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class BossMonitor {
    public static Map<Integer, BossSync> mBossSync = new HashMap<>();

    private static synchronized BossSync getBossSync(int server) {
        if (!mBossSync.containsKey(server)) {
            mBossSync.put(server, new BossSync(server));
        }

        return mBossSync.get(server);
    }

    public static BossServerEntity getABossServer(int server) {
        return getBossSync(server).getABossServer(server);
    }

    public static BossServerStatisticEntity getStatistic(int server, Date date) {
        return getBossSync(server).getStatistic(server, DateTime.getStartOfDay(date));
    }
}
