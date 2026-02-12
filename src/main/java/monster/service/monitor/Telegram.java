package monster.service.monitor;

import monster.cache.redis.JCachePubSub;
import monster.server.AppConfig;

public class Telegram {

    public static void sendError(String message) {

    }

    // type@message
    public static void sendNotify(String message) {
        System.out.println(message);
        JCachePubSub.getInstance().publish(AppConfig.cfg.telegram.redisChannel, message);
    }
}
