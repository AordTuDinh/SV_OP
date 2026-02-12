package monster.cache.redis;

import grep.helper.GUtil;
import grep.log.slib_Logger;
import monster.cache.JedisService;
import org.slf4j.Logger;
import redis.clients.jedis.JedisPubSub;

public class ChatSubscriber extends JedisPubSub {
    int serverId;

    public ChatSubscriber(int serverId) {
        this.serverId = serverId;
    }

    @Override
    public void onMessage(String channel, String message) {
        int pos = message.indexOf("@");
        try {
            int service = Integer.parseInt(message.substring(0, pos));
            message = message.substring(pos + 1);

            getLogger().info(String.format("%s -> %s", JedisService.serviceName.get(service), message));
            switch (service) {
            }
        } catch (Exception ex) {
            getLogger().error(GUtil.exToString(ex));
        }
    }

    @Override
    public void onPMessage(String pattern, String channel, String message) {

    }

    @Override
    public void onSubscribe(String channel, int subscribedChannels) {

    }

    @Override
    public void onUnsubscribe(String channel, int subscribedChannels) {

    }

    @Override
    public void onPUnsubscribe(String pattern, int subscribedChannels) {

    }

    @Override
    public void onPSubscribe(String pattern, int subscribedChannels) {

    }

    public Logger getLogger() {
        return slib_Logger.redis();
    }

}
