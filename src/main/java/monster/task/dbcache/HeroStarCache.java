package monster.task.dbcache;

import lombok.NoArgsConstructor;
import monster.cache.redis.JCache;

@NoArgsConstructor
public class HeroStarCache {
    static final HeroStarCache INSTANCE = new HeroStarCache();

    public static HeroStarCache getInstance() {
        return INSTANCE;
    }

    public static final String key = "hero_star", queueKey = "queue_hero_star";

    public void addValue(int userId, int heroId, int star) {
        JCache.getInstance().sadd(queueKey, String.format("%s_%s_%s", userId, heroId, star));
    }

}