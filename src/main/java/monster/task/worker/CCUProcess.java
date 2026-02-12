package monster.task.worker;

import grep.database.DBJPA;
import grep.log.Logs;
import monster.cache.redis.JCache;
import monster.task.dbcache.CCUCache;
import monster.task.dbcache.HeroStarCache;
import org.quartz.DisallowConcurrentExecution;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@DisallowConcurrentExecution
public class CCUProcess extends JobCounter {

    private static final int numberPop = 20;

    @Override
    public void executeJob() {
        int counter = 0, numberUpdate = 0;
        try {
            Set<String> values = getQueue();
            while (values != null && !values.isEmpty()) {
                counter++;
                if (counter % 1000 == 0) getLogger().warn("ccuProcess continue=" + counter);
                numberUpdate += values.size();
                if (!dbUpdate(values)) {
                    for (String value : values) {
                        getFailLogger().info(value);
                    }
                }
                values = getQueue();
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
        if (counter > 0)
            getLogger().warn(String.format("ccuProcess summary count=%s, update=%s", counter, numberUpdate));
    }

    private Set<String> getQueue() {
        return JCache.getInstance().spop(CCUCache.queueCCUKey, numberPop);
    }

    private boolean dbUpdate(Set<String> values) {
        String sql = "INSERT INTO dson_main.cache_ccu (server_id, date_created, hours, online) VALUES %s ON DUPLICATE KEY UPDATE online=VALUES(online)";
        List<String> sqlData = new ArrayList<>();
        for (String value : values) {
            String[] tmp = value.split("_");
            sqlData.add(String.format("(%s,'%s','%s',%s)", tmp[0], tmp[1], tmp[2], tmp[3]));
        }
        sql = String.format(sql, sqlData.stream().collect(Collectors.joining(",")));
        if (DBJPA.rawSQL(sql)) {
            return true;
        }
        return false;
    }

}
