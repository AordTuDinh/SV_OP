package monster.cache.redis;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import grep.database.DBJPA;
import grep.helper.GUtil;
import grep.helper.GsonUtil;
import grep.helper.StringHelper;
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
import monster.server.IAction;
import monster.server.Main;
import monster.service.monitor.UserOnline;
import monster.service.user.Bonus;
import org.slf4j.Logger;
import redis.clients.jedis.JedisPubSub;

import java.util.Arrays;

@NoArgsConstructor
public class Subscriber extends JedisPubSub {

    @Override
    public void onMessage(String channel, String message) {
        int pos = message.indexOf("@");
        String result = "";
        int service = 0;
        try {
            service = Integer.parseInt(message.substring(0, pos));
            message = message.substring(pos + 1);

            switch (service) {
                case JedisService.NAP_NOTIFY:
                    napSMS(message);
                    break;
                case JedisService.MAIL_NOTIFY:
                    mailNotify(message);
                    break;
                case JedisService.SALE_NOTIFY:
                    saleNotify(message);
                    break;
                case JedisService.CONFIG_RELOAD_KEY:
                    result = reloadConfigByKey(message);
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

    /**
     * @param data@message
     */

    void saleNotify(String data) {
        String[] values = data.split("@");
        UserEntity user = UserOnline.getDbUser(new Integer(values[0]));
        if (user != null) {
            MyUser mUser = UserOnline.getMyUserFromUsername(user.getUsername());
            if (mUser != null) {
                mUser.getMsgNotify().add(CommonProto.getPbAction(IAction.SHOPPING_NOTIFY, CommonProto.getErrorMsg(values[1])));
            }
        }
    }

    /**
     * @param userId
     */
    void mailNotify(String userId) {
        UserEntity user = UserOnline.getDbUser(new Integer(userId));
        if (user != null) {
            MyUser mUser = UserOnline.getMyUser(user.getUsername());
            if (mUser != null) {
                mUser.getSetNotify().add(NotifyType.MAIL.value);
            }
        }
    }

    /**
     * @type: GOSU_GOLD(1),
     * IAP_GOLD(2),
     * GOSU_PACK(3),
     * IAP_PACK(4),
     * GOSU_MONCARD(5),
     * IAP_MONCARD(6);
     * {
     * "type":101,"userId":1620923,"username":"buavao14",
     * "message":"Bạn đã mua thẻ tháng [100000 VNĐ] thành công.",
     * "money":100000,"gold":250,"goldInit":250,"totalGold":0,
     * "totalGoldInit":0,"cp":"TEST","firstNap":false
     * }
     */
    void napSMS(String message) {
//        JsonObject obj = GsonUtil.parseJsonObject(message);
//        if (!obj.get("username").isJsonNull()) {
//            String username = obj.get("username").getAsString();
//            int type = obj.get("type").getAsInt();
//            MyUser mUser = UserOnline.getMyUserFromUsername(0 + "_" + username);
//            if (mUser != null) {
////            if (type != 2 && type != 4 && type != 6)
//                mUser.getMsgNotify().add(CommonProto.getPbAction(IAction.MSG_POPUP,
//                        CommonProto.getCommonIntVectorProto(null, Arrays.asList(obj.get("message").getAsString()))));
//                UserEntity user = new UserDAO().getUser(mUser.getUser().getId());
//                if (user != null && mUser.getUser().getVipExp() != user.getVipExp()) {
//                    mUser.getUser().setGem(user.getGem());
//                    mUser.getUser().setVipExp(user.getVipExp());
//                    mUser.getABonus().addAll(Arrays.asList((long) Bonus.BONUS_VIP_EXP, (long) mUser.getUser().getVip(), (long) mUser.getUser().getVipExp(), 0l));
//                    mUser.getABonus().addAll(Arrays.asList((long) Bonus.BONUS_GEM, user.getGem(), 0l));
//                    mUser.getMsgNotify().add(CommonProto.getPbAction(IAction.UPDATE_NUMBER_HERO_SLOT, CommonProto.getCommonIntVectorProto(CfgHero.getMaxHeroSlot(mUser))));
//                }
//            }
//        }
    }

    /**
     * @param message
     * @return
     */
    String reloadConfigByKey(String message) {
        JsonObject obj = GsonUtil.parseJsonObject(message);
        ConfigEntity cfg = (ConfigEntity) DBJPA.getUnique(CfgServer.getCfgTable(), ConfigEntity.class, "k", obj.get("k").getAsString());
        if (cfg != null) {
            Main.setConfig(cfg.getK(), cfg.getV());
            return "success";
        }
        return "false";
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
