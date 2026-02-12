package monster.object;

import grep.database.DBJPA;
import lombok.Builder;
import lombok.Data;
import monster.cache.redis.JCache;
import monster.config.CfgArenaCrystal;
import monster.config.CfgBossServer;
import redis.clients.jedis.Jedis;

import java.util.*;

@Builder
@Data
public class RankController {
    private int serverId, numberTop;
    private String key, sql;

    public static final int arenaCrystal = 1;
    public static final int bossServer = 2;
    public static final int eventSanji = 3;
    public static final int arenaTrial = 4;

    public boolean init() {
        JCache.getInstance().removeValue(key);
        //
        Map<String, Double> scoreMembers = new HashMap<>();
        List aUser = DBJPA.getList(sql);
        for (int i = 0; i < aUser.size(); i++) {
            Object[] values = (Object[]) aUser.get(i);
            scoreMembers.put(values[0].toString(), new Double(values[1].toString()));
        }
        if (scoreMembers.isEmpty()) return true;
        return JCache.getInstance().zadd(key, scoreMembers);
    }

    public int getRank(int userId, int type) {
        Long rank = JCache.getInstance().zrevrank(key, String.valueOf(userId));
        switch (type) {
            case arenaCrystal:
            case arenaTrial:
                return rank != null && rank >= 0 ? rank.intValue() + 1 : CfgArenaCrystal.config.maxRank + 1;
            case bossServer:
                return rank != null && rank >= 0 ? rank.intValue() + 1 : CfgBossServer.config.getNumberTop() + 1;
            case eventSanji:
                return rank != null && rank >= 0 ? rank.intValue() + 1 : -1;
        }

        return -1;
    }


    public void updatePoint(Object... values) {
        Map<String, Double> scoreMembers = new HashMap<>();
        for (int i = 0; i < values.length; i += 2) {
            scoreMembers.put(values[i].toString(), new Double(values[i + 1].toString()));
        }
        JCache.getInstance().zadd(key, scoreMembers);
    }

    public List<String> getListTop() {
        return new ArrayList<>(getTop());
    }

    public Set<String> getTop() {
        return JCache.getInstance().zrevrange(key, 0, numberTop - 1);
    }

    public Set<String> getTop(int limit) {
        return JCache.getInstance().zrevrange(key, 0, limit - 1);
    }

    public void reset() {
        JCache.getInstance().removeValue(key);
    }

    public static boolean hasRank(String mKey) {
        return JCache.getInstance().getValue(mKey) != null;
    }
}
