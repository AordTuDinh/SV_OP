package monster.cache.redis;

import monster.server.AppConfig;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;

/**
 * Dùng cho dữ liệu sự kiện
 * event_master
 */
public class JCacheEvent extends IRedis {
    static JCacheEvent instance;

    public static JCacheEvent getInstance() {
        if (instance == null) {
            instance = new JCacheEvent();
        }
        return instance;
    }

    public JCacheEvent() {
        this.host = AppConfig.cfg.redis.redisEvent;
        JedisPoolConfig config = new JedisPoolConfig();
        config.setMaxTotal(10);
        config.setMaxIdle(1);
        pool = new JedisPool(config, this.host);
    }

}
