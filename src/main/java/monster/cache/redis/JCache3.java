package monster.cache.redis;

import monster.server.AppConfig;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;

/**
 * Dùng cho queue_login báo anh trường là có user login để trả quà hàng ngày .v.v.
 */
public class JCache3 extends IRedis {
    static JCache3 instance;

    public static JCache3 getInstance() {
        if (instance == null) {
            instance = new JCache3();
        }
        return instance;
    }

    public JCache3() {
        this.host = AppConfig.cfg.redis.redis3;
        JedisPoolConfig config = new JedisPoolConfig();
        config.setMaxTotal(20);
        config.setMaxIdle(1);
        pool = new JedisPool(config, this.host);
    }

}
