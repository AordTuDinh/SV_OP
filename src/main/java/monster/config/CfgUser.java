package monster.config;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import grep.helper.DateTime;
import grep.helper.GUtil;
import grep.helper.GsonUtil;
import grep.helper.StringHelper;
import grep.log.Logs;
import monster.cache.redis.JCachePubSub;
import monster.config.lang.Lang;
import monster.controller.AHandler;
import monster.object.MyUser;
import monster.object.UserInt;
import monster.protocol.CommonProto;
import monster.server.IAction;

import java.util.ArrayList;
import java.util.List;

@SuppressWarnings({"rawtypes", "unchecked"})
public class CfgUser {
    public static DataConfig config;

    public static void removeBonusGift(int userId) {
        JCachePubSub.getInstance().lpop("popup:" + userId);
    }

    public static void checkBonusGift(AHandler handler, MyUser mUser) {
        List<String> values = JCachePubSub.getInstance().lrange("popup:" + mUser.getUser().getId(), 0, 0);
        if (!values.isEmpty()) { // "{\"when\":null,\"form\":{\"image\":\"Event/event_42\",\"items\":\"[3,1,16,10,3,1,15,20,9,500]\",\"eventType\":0,\"eventId\":7479},\"expire\":1604486619049}"
            try {
                JsonObject obj = GsonUtil.parseJsonObject(values.get(0));
                if (obj.has("expire") && obj.get("expire").getAsLong() > System.currentTimeMillis()) {
//                    Logs.warn(String.format("bonusGift %s -> %s", mUser.getUser().getId(), values.get(0)));
                    handler.addResponse(IAction.SHOPPING_NOTIFY, CommonProto.getErrorMsg(obj.get("form").getAsJsonObject().toString()));
                    if (StringHelper.convertVersion2Int("1.0.1") >= StringHelper.convertVersion2Int(mUser.getVersion())) {
                        removeBonusGift(mUser.getUser().getId());
                    }
                } else {
                    removeBonusGift(mUser.getUser().getId());
                }
            } catch (Exception ex) {
                Logs.error(values + " -> " + GUtil.exToString(ex));
            }
        }
    }

    public static int getVip(int exp) {
        for (int i = 0; i < config.vip.length; i++) {
            if (exp < config.vip[i]) return i;
        }
        return config.vip.length;
    }

    public static boolean isRegisterAccount(String username) {
        return !(username.matches("fb[0-9]+") || username.matches("dtq_[0-9]+"));
    }

    public static long countdownHandOfMidas(MyUser mUser) {
        int lastReceive = mUser.getUData().getUInt().getValue(UserInt.MIDAS_1_TIME);
        int timePassed = (int) ((System.currentTimeMillis() / 1000) - lastReceive);
        int timeRequired = (int) DateTime.HOUR_SECOND * 8;
        if (timePassed >= timeRequired) return 0;
        return timeRequired - timePassed;
    }

    public static boolean enoughHeroSlot(AHandler handler, MyUser mUser, int number) {
        if (mUser.getResources().heroes.size() + number <= CfgHero.getMaxHeroSlot(mUser)) {
            return true;
        }
        handler.addErrResponse(handler.getLang(Lang.user_max_hero_slot));
        return false;
    }

    public static List<Long> getDailyBonus(int vip) {
        if (vip >= 1)
            return config.vipBenefit.dailyBonus.get(vip - 1);
        return new ArrayList<>();
    }

    public static float getVipMidas(int vip) {
        return vip == 0 ? 1f : config.vipBenefit.handOfMidas[vip - 1];
    }

    public static int getVipAutoCampaign(int vip) {
        return vip == 0 ? 1 : config.vipBenefit.autoCampaign[vip - 1];
    }

    public static int getVipTavern(int vip) {
        return vip == 0 ? 5 : config.vipBenefit.tavernQuest[vip - 1];
    }

    public static int getNumberBuyEventRaid(int vip) {
        return vip == 0 ? 0 : config.vipBenefit.eventRaid[vip - 1];
    }

    public static float getGoldFree() {
        return config.vipBenefit.goldMidas[0];
    }

    public static float getGoldX2() {
        return config.vipBenefit.goldMidas[1];
    }

    public static float getGoldX5() {
        return config.vipBenefit.goldMidas[2];
    }

    public static int getVipHeroSlot(int vip) {
        return vip == 0 ? 0 : config.vipBenefit.heroSlot[vip - 1];
    }

    public static void loadConfig(String strJson) {
        config = new Gson().fromJson(strJson, DataConfig.class);
    }

    public class DataConfig {
        public long[] exp;
        public int[] vip;
        public VipBenefit vipBenefit;
        public int numberDayVipPrivilege;
    }

    public class VipBenefit {
        public List<List<Long>> dailyBonus;
        public int[] autoCampaign, heroSlot, tavernQuest, eventRaid;
        public float[] handOfMidas, goldMidas;
    }

}
