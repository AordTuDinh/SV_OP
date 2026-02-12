package monster.cache.redis;

import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import grep.database.DBJPA;
import grep.helper.GUtil;
import grep.helper.GsonUtil;
import grep.helper.HttpHelper;
import grep.helper.StringHelper;
import grep.log.Logs;
import grep.log.slib_Logger;
import lombok.NoArgsConstructor;
import monster.cache.JedisService;
import monster.config.CfgHero;
import monster.config.CfgServer;
import monster.config.penum.NotifyType;
import monster.dao.UserDAO;
import monster.dao.mapping.UserEntity;
import monster.dao.mapping.main.ConfigEntity;
import monster.object.MyUser;
import monster.protocol.CommonProto;
import monster.server.AppConfig;
import monster.server.IAction;
import monster.server.Main;
import monster.service.monitor.UserOnline;
import monster.service.user.Bonus;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.ByteArrayEntity;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;
import org.slf4j.Logger;
import redis.clients.jedis.JedisPubSub;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * https://api.telegram.org/bot1183017738:AAGIm8dZxjpsXzKWZtqhLLbd7Pk5yyrUmeg/sendMessage
 */
@NoArgsConstructor
public class SubscriberTelegram extends JedisPubSub {
    int serverId;

    @Override
    public void onMessage(String channel, String message) {
        int pos = message.indexOf("@");
        String result = "";
        int service = 0;
        try {
            if (pos > 0) {
                service = Integer.parseInt(message.substring(0, pos));
                message = message.substring(pos + 1);
            } else {
                service = JedisService.TELEGRAM_NOTIFY;
            }

            switch (service) {
                case JedisService.TELEGRAM_NOTIFY:
                    notifyTelegram(message);
                    break;
            }
        } catch (Exception ex) {
            getLogger().error(GUtil.exToString(ex));
        }
        String serviceName = JedisService.serviceName.get(service);
        if (serviceName == null) serviceName = "none";
        if (!serviceName.equals("mail")) {
            if (StringHelper.isEmpty(result)) {
                getLogger().info(String.format("%s -> %s", JedisService.serviceName.get(service), message));
            } else {
                getLogger().info(String.format("%s -> %s -> %s", JedisService.serviceName.get(service), message, result));
            }
        }
    }

    private void notifyTelegram(String message) {
        message = String.format("%s: %s", AppConfig.cfg.telegram.prefix, message);

        String url = String.format("https://api.telegram.org/%s/sendMessage", "bot1183017738:AAGIm8dZxjpsXzKWZtqhLLbd7Pk5yyrUmeg");
        Map<String, String> data = new HashMap<>();
        data.put("chat_id", String.valueOf(-422420629));
        data.put("text", message);

        HttpHelper.getPostContent(url, data);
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
