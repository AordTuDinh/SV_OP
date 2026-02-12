/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package monster.service;

import com.google.gson.Gson;
import grep.helper.GUtil;
import grep.helper.HttpHelper;
import grep.log.Logs;
import grep.log.slib_Logger;
import monster.cache.redis.JCache3;
import monster.config.CfgCluster;
import monster.config.lang.Lang;
import monster.dao.mapping.UserEntity;
import monster.service.event.DayInWeekEvent;
import monster.service.event.MinuteInDayEvent;
import net.sf.json.JSONObject;
import org.slf4j.Logger;

import javax.net.ssl.HttpsURLConnection;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;

/**
 * @author Hanv86
 */
@SuppressWarnings({"unused", "deprecation"})
public class ApiServer {

    public static final String CODE = "code";
    public static final String USER = "user";
    public static DataConfig config;
    static Map<String, String> issuer = new HashMap<String, String>();
    static String URL_LOGIN_FACEBOOK = "https://graph.facebook.com/me?access_token=%s";

    public static void loginNotify(int userId) {
        if (Lang.instance().isVi())
            JCache3.getInstance().sadd("queue_login", String.valueOf(userId));
        if (Lang.instance().isEn()) {
            String url = String.format(config.loginNotify, userId);
            String result = "";
            try {
                long l = System.currentTimeMillis();
                result = getHttpContent(url); // {"id":810,"status":1,"desc":null}
                getLogger().info(url + " -> " + (System.currentTimeMillis() - l));
            } catch (Exception ex) {
                getLogger().error(url + " -> " + result + " -> " + GUtil.exToString(ex));
            }
        }
    }

    public static JSONObject getGiftCode(UserEntity user, String giftcode) {
        giftcode = giftcode.trim();
        String url = String.format(config.giftCode, String.valueOf(user.getId()), giftcode, String.valueOf(user.getServer()));
        String result = "";
        try {
            long l = System.currentTimeMillis();
            result = getHttpContent(url);
            getLogger().info(url + " -> " + (System.currentTimeMillis() - l));
            return JSONObject.fromObject(result);
        } catch (Exception ex) {
            getLogger().error(url + " -> " + result + " -> " + GUtil.exToString(ex));
        }
        return null;
    }

    // http://local.api/iap/iap_verify.php?receipt=%s&username=%s&cp=%s&os=%s&serverId=%s
    public static String verifyIap(UserEntity user, String token, String os, String data) {
        String url = String.format(config.verifyIap, "", CfgCluster.getRealUsername(user.getUsername()), user.getFullCp(), os, String.valueOf(user.getServer()));

        try {
            Map<String, String> mParam = new HashMap<String, String>();
            mParam.put("receipt", token);
            mParam.put("data", data);
            long l = System.currentTimeMillis();
            String result = getPostContent(url, mParam, true);
            getLogger().info(String.format("%s -> %s -> %s", url, result, System.currentTimeMillis() - l));
            return result;
        } catch (Exception ex) {
            getLogger().error(url + " -> " + GUtil.exToString(ex));
        }
        return Lang.instance().get(Lang.err_system_down);
    }

    public static String getTopup(UserEntity user, String issuer, String cardcode, String serial) {
        String url = String.format(config.topUp, issuer, cardcode, serial, CfgCluster.getRealUsername(user.getUsername()), user.getFullCp(), String.valueOf(user.getServer()));
        try {
            long l = System.currentTimeMillis();
            String result = getHttpContent(url);
            getLogger().info(url + " -> " + (System.currentTimeMillis() - l));
            result = result == null || result.length() == 0 ? "Kết nối không thành công. Bạn hãy thử lại sau." : result;
            return result;
        } catch (Exception ex) {
            getLogger().error(url + " -> " + GUtil.exToString(ex));
        }
        return Lang.instance().get(Lang.err_system_down);
    }

    public static JSONObject getSmsSystax(UserEntity user) {
        String url = String.format(config.sms, user.getFullCp());
        try {
            long l = System.currentTimeMillis();
            String result = getHttpContent(url);
            getLogger().info(url + " -> " + (System.currentTimeMillis() - l));
            JSONObject obj = JSONObject.fromObject(result);
            if (obj.containsKey("card_exchange_rates")) {
                return obj;
            }
        } catch (Exception ex) {
            getLogger().error(url + " -> " + GUtil.exToString(ex));
        }
        return null;
    }

    public static JSONObject userInfor(int serverId, String username) {
        String url = String.format(config.userInfo, username, String.valueOf(serverId));
        try {
            long l = System.currentTimeMillis();
            String result = getHttpContent(url);
            getLogger().info(url + " -> " + (System.currentTimeMillis() - l));
            JSONObject obj = JSONObject.fromObject(result);
            if (obj.containsKey("userId")) {
                return obj;
            }
        } catch (Exception ex) {
            getLogger().error(url + " -> " + GUtil.exToString(ex));
        }
        return null;
    }

    public static String facebookLogin(String fbId, String token) {
        String url = String.format(URL_LOGIN_FACEBOOK, token);
        try {
            long l = System.currentTimeMillis();
            String result = getHttpContent(url);
            getLogger().info(url + " -> " + (System.currentTimeMillis() - l));
            JSONObject obj = JSONObject.fromObject(result);
            if (obj.containsKey("id")) {
                if (obj.getString("id").equals(fbId)) {
                    return result;
                } else {
                    return "1Sai thông tin đăng nhập";
                }
            } else {
                return "1Bạn chưa đăng nhập facebook";
            }
        } catch (Exception ex) {
            getLogger().error(url + " -> " + GUtil.exToString(ex));
        }
        return "1Đăng nhập Facebook thất bại. Hãy thử lại sau";
    }

    public static String getHttpContent(String address) {
        return HttpHelper.getContent(address);
    }

    public static String getPostContent(String url, Map<String, String> params, boolean isPost) {
        return HttpHelper.getPostContent(url, params);
    }

    static Logger getLogger() {
        return slib_Logger.api();
    }

    public static void loadConfig(String strJson) {
        config = new Gson().fromJson(strJson, DataConfig.class);
    }

    public class DataConfig {
        public String loginNotify, verifyIap;
        public String giftCode, userInfo, topUp, sms;
    }

    public static void main(String[] args) {
        DayInWeekEvent day = new DayInWeekEvent();
        String value = new Gson().toJson(day);
        System.out.println("value = " + value);
        MinuteInDayEvent abc = new Gson().fromJson(value, MinuteInDayEvent.class);
        System.out.println(abc.lastEventId());
    }
}
