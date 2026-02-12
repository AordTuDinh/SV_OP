package monster.task.worker;

import grep.database.DBJPA;
import grep.log.Logs;
import monster.cache.redis.JCache;
import monster.task.dbcache.CCUCache;
import org.quartz.DisallowConcurrentExecution;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@DisallowConcurrentExecution
public class LastActionProcess extends JobCounter {

    private static final int numberPop = 20;

    @Override
    public void executeJob() {
        int counter = 0, numberUpdate = 0;
        try {
            Set<String> values = getQueue();
            while (values != null && !values.isEmpty()) {
                counter++;
                if (counter % 1000 == 0) getLogger().warn("lastActionProcess continue=" + counter);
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
            getLogger().warn(String.format("lastActionProcess summary count=%s, update=%s", counter, numberUpdate));
    }

    private Set<String> getQueue() {
        return JCache.getInstance().spop(CCUCache.queueLastAction, numberPop);
    }

    private boolean dbUpdate(Set<String> values) {
        String sql = "INSERT INTO dson.user (id, name, last_login, last_action) VALUES %s ON DUPLICATE KEY UPDATE last_action=VALUES(last_action)";
        List<String> sqlData = new ArrayList<>();
        for (String value : values) {
            String[] tmp = value.split("_");
            sqlData.add(String.format("(%s,'',now(),%s)", tmp[0], tmp[1]));
        }
        sql = String.format(sql, sqlData.stream().collect(Collectors.joining(",")));
        if (DBJPA.rawSQL(sql)) {
            return true;
        }
        return false;
    }

}
