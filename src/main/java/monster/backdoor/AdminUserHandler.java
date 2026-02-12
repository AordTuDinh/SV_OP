package monster.backdoor;

import com.google.gson.Gson;
import grep.helper.*;
import grep.log.Logs;
import grep.log.slib_Logger;
import io.undertow.server.HttpHandler;
import io.undertow.server.HttpServerExchange;
import io.undertow.util.Headers;
import monster.cache.CacheStoreBeans;
import monster.cache.memcached.MCache;
import monster.config.*;
import monster.config.lang.Lang;
import monster.config.penum.MaterialType;
import monster.dao.mapping.UserEntity;
import monster.object.EventBonus;
import monster.object.MyUser;
import monster.service.monitor.UserOnline;
import monster.service.user.Bonus;
import org.slf4j.Logger;

import java.util.List;

public class AdminUserHandler implements HttpHandler {

    @Override
    public void handleRequest(HttpServerExchange serverExchange) throws Exception {
        serverExchange.getRequestReceiver().receiveFullBytes((exchange, inputByte) -> {
            long curTime = System.currentTimeMillis();
            HttpRequestData requestData = new HttpRequestData(exchange, inputByte);
            String output = "";
            try {
                output = process(requestData);

                exchange.getResponseHeaders().put(Headers.CONTENT_TYPE, "application/json");
                exchange.getResponseSender().send(output);

            } catch (Exception ex) {
                Logs.error(ex);
                output = ex.toString();
            }

            getLogger().info(String.format("%s %s -> %s -> input=<%s>, output=<%s>", System.currentTimeMillis() - curTime, requestData.getIp(), requestData.getUri(), requestData.getInputStr(), output));
        }, (exchange, ex) -> {
            Logs.error(ex);
        });
    }

    private String process(HttpRequestData requestData) {
        String args[] = requestData.getArgs();
        try {
            switch (args[1]) {
                case "bonus":
                    bonusUser(requestData, requestData.getInputStr());
                    break;
                case "addInventory":
                    addInventory(requestData, new Integer(args[2]), new Integer(args[3]), new Integer(args[4]), args[5]);
                    break;
                case "getGold":
                    getGem(requestData, new Integer(args[2]));
                    break;
                case "getSilver":
                    getGold(requestData, new Integer(args[2]));
                    break;
                case "block":
                    block(requestData, new Integer(args[2]));
                    break;
                case "kick":
                    UserEntity user = UserOnline.getDbUser(new Integer(args[2]));
                    if (user != null)
                        MCache.getInstance().deleteNormal("s:" + CfgCluster.getRealUsername(user.getUsername()));
                    return "kick thành công";
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
        return requestData.getResult().toString();
    }

    //region Handler service
    private String block(HttpRequestData requestData, int userId) {
        return "ok";
    }

    private void getGem(HttpRequestData requestData, int userId) {
        UserEntity user = UserOnline.getDbUser(userId);
        if (user == null)
            requestData.getResult().error(Lang.instance().isVi() ? "User không tồn tại" : "User does not exist");
        else {
            MyUser mUser = UserOnline.getMyUserFromUsername(user.getUsername());
            if (mUser != null) {
                if (mUser.getUser().getId() != user.getId()) {
                    requestData.getResult().error(Lang.instance().isVi() ? "User không online" : "User is not online");
                } else {
                    requestData.getResult().setBonus(String.valueOf(mUser.getUser().getGem()));
                }
            } else requestData.getResult().error(Lang.instance().isVi() ? "User không online" : "User is not online");
        }
    }

    private void getGold(HttpRequestData requestData, int userId) {
        UserEntity user = UserOnline.getDbUser(userId);
        if (user == null)
            requestData.getResult().error(Lang.instance().isVi() ? "User không tồn tại" : "User does not exist");
        else {
            MyUser mUser = UserOnline.getMyUserFromUsername(user.getUsername());
            if (mUser != null) {
                if (mUser.getUser().getId() != user.getId()) {
                    requestData.getResult().error(Lang.instance().isVi() ? "User không online" : "User is not online");
                } else {
                    requestData.getResult().setBonus(String.valueOf(mUser.getUser().getGold()));
                }
            } else requestData.getResult().error(Lang.instance().isVi() ? "User không online" : "User is not online");
        }
    }

    private void bonusUser(HttpRequestData requestData, String data) {
        EventBonus bonus = new Gson().fromJson(data, EventBonus.class);
        UserEntity user = UserOnline.getDbUser(bonus.userId);
        if (user == null)
            requestData.getResult().error(Lang.instance().isVi() ? "User không tồn tại" : "User does not exist");
        else {
            MyUser mUser = UserOnline.getMyUserFromUsername(user.getUsername());
            if (mUser == null) {
                requestData.getResult().error(Lang.instance().isVi() ? "User không online" : "User is not online");
            } else if (mUser.getUser().getId() != user.getId()) {
                requestData.getResult().error(Lang.instance().isVi() ? "User không online" : "User is not online");
            } else {
                String key = "bonus:" + bonus.userId;
                synchronized (mUser) {
                    if (CacheStoreBeans.syncCache.get(key) != null) {
                        requestData.getResult().error("Hệ thống đang xử lý");
                    } else {
                        CacheStoreBeans.syncCache.add(key, 1);
                    }
                }
                if (StringHelper.isEmpty(requestData.getResult().getMessage())) {
                    try {
                        bonus.process(mUser);
                        if (StringHelper.isEmpty(bonus.strError)) {
                            if (bonus.removeRequiredHero(requestData, null, mUser)) {
                                List<Long> aLong = Bonus.receiveListItem(mUser, bonus.keyLog, bonus.aBonus);
                                requestData.getResult().success(aLong.toString());
                            } else requestData.getResult().error(bonus.strError);
                        } else {
                            requestData.getResult().error(bonus.strError);
                        }
                    } catch (Exception ex) {
                        Logs.error(ex);
                    }
                    try {
                        CacheStoreBeans.syncCache.remove(key);
                    } catch (Exception ex) {
                        Logs.error(ex);
                    }
                }
            }
        }
    }

    private void addInventory(HttpRequestData requestData, int userId, int materialId, int number, String keyLog) {
        UserEntity user = UserOnline.getDbUser(userId);
        if (user == null)
            requestData.getResult().error(Lang.instance().isVi() ? "User không tồn tại" : "User does not exist");
        else {
            MyUser mUser = UserOnline.getMyUserFromUsername(user.getUsername());
            if (mUser != null) {
                if (mUser.getUser().getId() != user.getId()) {
                    requestData.getResult().error(Lang.instance().isVi() ? "User không online" : "User is not online");
                } else {
                    List<Long> aBonus = Bonus.viewMaterial(MaterialType.getUsedItem(materialId), number);
                    aBonus = Bonus.receiveListItem(mUser, StringHelper.isEmpty(keyLog) ? "admin" : keyLog, aBonus);
                    if (aBonus.isEmpty())
                        requestData.getResult().error(Lang.instance().isVi() ? "Lỗi hệ thống" : "System error");
//                    else requestData.getResult().setBonus(aBonus.toString());
                }
            } else requestData.getResult().error(Lang.instance().isVi() ? "User không online" : "User is not online");
        }
    }

    //endregion
    private Logger getLogger() {
        return slib_Logger.access();
    }

}
