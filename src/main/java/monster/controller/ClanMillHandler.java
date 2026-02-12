package monster.controller;

import grep.database.DBJPA;
import grep.log.Logs;
import monster.config.CfgClan;
import monster.config.CfgLimitFunction;
import monster.config.lang.Lang;
import monster.config.penum.EventType;
import monster.config.penum.MaterialType;
import monster.config.penum.TopType;
import monster.dao.mapping.ClanEntity;
import monster.dao.mapping.UserClanEntity;
import monster.protocol.CommonProto;
import monster.service.monitor.ClanMonitor;
import monster.service.monitor.EventMonitor;
import monster.service.monitor.TopMonitor;
import monster.service.user.Actions;
import monster.service.user.Bonus;
import net.sf.json.JSONArray;
import net.sf.json.JSONObject;
import protocol.Pbmethod;

import javax.persistence.EntityManager;
import javax.persistence.Query;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class ClanMillHandler extends AHandler {

    static final String KEY_DATA = "user_clan";
    ClanEntity clan;
    UserClanEntity userClan;

    @Override
    public AHandler newInstance() {
        return new ClanMillHandler();
    }

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(CLAN_MILL_ORDER_PROCESS, CLAN_MILL_ORDER_UPGRADE, CLAN_MILL_ORDER_STATUS, CLAN_MILL_ORDER_GET,
                CLAN_MILL_DONATE, CLAN_MILL_DONATE_RANKING, CLAN_MILL_STATUS);
        actions.forEach(action -> mHandler.put(action, this));
    }

    @Override
    public void handle(Pbmethod.ResponseData.Builder response, String session, int actionId, byte[] requestData) {
        super.handle(response, session, actionId, requestData);

        if (!validateSession(session)) {
            addResponse(LOGIN_REQUIRE, null);
            return;
        }
        checkTimeMonitor("s");

//        if (actionId == CLAN_MILL_DONATE) {
//            addErrResponse("Chức năng đang bảo trì");
//            return;
//        }

        clan = ClanMonitor.getClan(user.getClan());
        if (clan == null) {
            addErrResponse(getLang(Lang.no_permission));
            return;
        }
        if (clan.getLevel() < CfgLimitFunction.config.guildLevel.mission) {
            addErrResponse(getLang(Lang.clan_level_upgrade_required, CfgLimitFunction.config.guildLevel.mission));
            return;
        }
        userClan = mUser.getCache().getUserClan(this, mUser);
        if (userClan == null) return;

        try {
            switch (actionId) {
                case CLAN_MILL_ORDER_GET:
                    orderGet();
                    break;
                case CLAN_MILL_ORDER_STATUS:
                    orderStatus();
                    break;
                case CLAN_MILL_ORDER_PROCESS:
                    orderProcess();
                    break;
                case CLAN_MILL_ORDER_UPGRADE:
                    orderUpgrade();
                    break;
                case CLAN_MILL_DONATE:
                    donate();
                    break;
                case CLAN_MILL_DONATE_RANKING:
                    ranking();
                    break;
                case CLAN_MILL_STATUS:
                    status();
                    break;
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    //region Handle service
    void orderGet() {
        long timeOrderRemain = userClan.getTimeOrder();
        if (timeOrderRemain > 0) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }
        JSONArray arrOrders = JSONArray.fromObject(userClan.getMillOrder());
        if (!arrOrders.isEmpty()) {
            addErrResponse(getLang(Lang.clan_mill_need_finish));
            return;
        }
        int numberOrder = CfgClan.config.mill.getNumberOrder(clan.getMillLevel() - 1);
        for (int i = 0; i < numberOrder; i++) {
            JSONObject obj = new JSONObject();
            obj.put("level", CfgClan.config.order.getStar());
            obj.put("time", -1);
            arrOrders.add(obj);
        }
        if (dbGetOrder(arrOrders.toString())) {
            userClan.setMillOrder(arrOrders.toString());
            userClan.setMillGetOrder(System.currentTimeMillis());
            orderStatus();
        } else addErrResponse();
    }

    void orderProcess() {
        int orderId = (int) CommonProto.parseCommonVector(requestData).getALong(0);
        JSONArray arrOrders = JSONArray.fromObject(userClan.getMillOrder());
        if (arrOrders.size() <= orderId) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }
        JSONObject obj = arrOrders.getJSONObject(orderId);
        int level = obj.getInt("level");
        long startProcess = obj.getLong("time");
        if (startProcess > 0) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }
        obj.put("time", System.currentTimeMillis());
        arrOrders.set(orderId, obj);
        if (dbUpgradeOrder(0, arrOrders.toString())) {
            userClan.setMillOrder(arrOrders.toString());
            orderStatus();
        } else addErrResponse();
    }

    void orderUpgrade() {
        int orderId = (int) CommonProto.parseCommonVector(requestData).getALong(0);
        JSONArray arrOrders = JSONArray.fromObject(userClan.getMillOrder());
        if (arrOrders.size() <= orderId) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }
        JSONObject obj = arrOrders.getJSONObject(orderId);
        int level = obj.getInt("level");
        long startProcess = obj.getLong("time");
        if (level == CfgClan.config.order.feeUpgrade.length || startProcess > 0) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }
        int feeUpgrade = CfgClan.config.order.getFeeUpgrade(level);
        if (user.getGem() < feeUpgrade) {
            addErrResponse(getLang(Lang.err_not_enough_gem));
            return;
        }
        obj.put("level", level + 1);
        arrOrders.set(orderId, obj);
        if (dbUpgradeOrder(feeUpgrade, arrOrders.toString())) {
            userClan.setMillOrder(arrOrders.toString());
            user.addGem(-feeUpgrade);
            addResponse(getCommonVector(user.getGem()));
            Actions.logGem(user, "clan_order_upgrade", -feeUpgrade);
        } else addErrResponse();
    }

    void orderStatus() {
        Pbmethod.ListCommonVector.Builder builder = Pbmethod.ListCommonVector.newBuilder();

        int count5Star = 0;
        int rewardGold = 0, rewardCoin = 0;
        JSONArray arrOrders = JSONArray.fromObject(userClan.getMillOrder());
        for (int i = arrOrders.size() - 1; i >= 0; i--) {
            JSONObject obj = arrOrders.getJSONObject(i);
            Pbmethod.CommonVector.Builder cmm = Pbmethod.CommonVector.newBuilder();
            cmm.addALong(i);
            int level = obj.getInt("level");
            long countdown = CfgClan.config.order.getCountdown(level, obj.getLong("time"));
            if (countdown == 0) {
                rewardGold += CfgClan.getRewardGold(clan.getMillLevel(), level);
                rewardCoin += CfgClan.getRewardCoin(clan.getMillLevel(), level);
                arrOrders.remove(i);
                if (level >= 5) count5Star++;
            } else {
                cmm.addALong(level).addALong(CfgClan.config.order.getFeeUpgrade(level));
                cmm.addALong(countdown).addALong(CfgClan.config.order.getTotalTime(level));
                cmm.addAllALong(Bonus.view(Bonus.BONUS_GOLD, CfgClan.getRewardGold(clan.getMillLevel(), level)));
                cmm.addAllALong(Bonus.viewMaterial(MaterialType.GUILD_COIN, CfgClan.getRewardCoin(clan.getMillLevel(), level)));
                if (mUser.getLang().isVi()) {
                    cmm.addAString(CfgClan.config.order.time[level - 1] + " giờ");
                } else {
                    cmm.addAString(CfgClan.config.order.time[level - 1] + " hour(s)");
                }
                builder.addAVector(cmm);
            }
        }
        Pbmethod.CommonVector.Builder cmm = Pbmethod.CommonVector.newBuilder();
        cmm.addALong(userClan.getTimeOrder());
        if (rewardCoin > 0 || rewardGold > 0) {
            List<Long> aBonus = new ArrayList<>();
            if (rewardGold > 0) aBonus.addAll(Bonus.view(Bonus.BONUS_GOLD, rewardGold));
            if (rewardCoin > 0) aBonus.addAll(Bonus.viewMaterial(MaterialType.GUILD_COIN, rewardCoin));
            if (DBJPA.update("user_clan", Arrays.asList("mill_order", arrOrders.toString()), Arrays.asList("user_id", user.getId()))) {
                userClan.setMillOrder(arrOrders.toString());
                cmm.addAllALong(Bonus.receiveListItem(mUser, "clan_order", aBonus));
                if (count5Star > 0)
                    EventMonitor.getInstance().addDropItem(user.getId(), EventType.CLAN_MILL_ORDER_5STAR, count5Star);
            }
        }
        builder.addAVector(0, cmm);
        addResponse(CLAN_MILL_ORDER_STATUS, builder.build());
    }

    void ranking() {
        addResponse(TopMonitor.getInstance().get(TopType.MILL_DONATE, String.valueOf(user.getClan())));
    }

    void donate() {
        if (clan.getMillLevel() == CfgClan.config.mill.upgradeCost.length) {
            addErrResponse(getLang(Lang.err_not_enough_level));
            return;
        }
        int goldDonate = CfgClan.config.mill.oneDonate * (int) CommonProto.parseCommonVector(requestData).getALong(0);
        if (goldDonate <= 0 || goldDonate > user.getGold()) {
            addErrResponse(getLang(Lang.err_not_enough_gold));
            return;
        }
        if (clan.getMillLevel() == CfgClan.config.mill.upgradeCost.length - 1) {
            int maxDonate = CfgClan.config.mill.getUpgradeCost(clan.getMillLevel()) - clan.getMillDonate();
            if (goldDonate > maxDonate) goldDonate = maxDonate;
        }
        int tmpMillLevel = clan.getMillLevel(), tmpMillDonate = clan.getMillDonate();
        clan.addMillDonate(goldDonate);
        if (dbUpdateDonate(goldDonate)) {
            user.addGold(-goldDonate);
            addResponse(getCommonVector(user.getGold()));
            status();
            Actions.logGold(user, "mill_donate", -goldDonate);
            Actions.save(user, "clan", "mill_donate", "id", clan.getId(), "millLevel", clan.getMillLevel(), "millDoante", clan.getMillDonate());
            TopMonitor.getInstance().clearCache(TopType.MILL_DONATE, String.valueOf(user.getClan()));
        } else {
            clan.setMillDonate(tmpMillDonate);
            clan.setMillLevel(tmpMillLevel);
            addErrResponse();
        }
    }

    void status() {
        int level = clan.getMillLevel();
        addResponse(CLAN_MILL_STATUS, Pbmethod.CommonVector.newBuilder().addALong(level).addALong(clan.getMillDonate())
                .addALong(CfgClan.config.mill.getUpgradeCost(level)).addALong(CfgClan.config.mill.oneDonate)
                .addAString(CfgClan.config.mill.getCurInfo(level, mUser.getLang())).addAString(CfgClan.config.mill.getCurInfo(level + 1, mUser.getLang())).build());
    }
    //endregion

    //region Logic
    //endregion

    //region Database Access
    boolean dbGetOrder(String orderData) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            Query query = session.createNativeQuery("update user_clan set mill_order=:order, mill_get_order=" + System.currentTimeMillis() + "  where user_id=" + user.getId());
            query.setParameter("order", orderData);
            query.executeUpdate();
            session.getTransaction().commit();
            return true;
        } catch (Exception ex) {
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
        return false;
    }

    boolean dbUpgradeOrder(int gem, String orderData) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            if (gem != 0)
                session.createNativeQuery("update user set gem=gem-" + gem + " where id=" + user.getId()).executeUpdate();
            Query query = session.createNativeQuery("update user_clan set mill_order=:order where user_id=" + user.getId());
            query.setParameter("order", orderData);
            query.executeUpdate();
            session.getTransaction().commit();
            return true;
        } catch (Exception ex) {
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
        return false;
    }

    boolean dbUpdateDonate(int goldDonate) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            session.createNativeQuery("update user set gold=gold-" + goldDonate + " where id=" + user.getId()).executeUpdate();
            session.createNativeQuery("update user_clan set mill_donate=mill_donate+" + goldDonate + " where user_id=" + user.getId()).executeUpdate();
            session.createNativeQuery("update clan set mill_level=" + clan.getMillLevel() + ",mill_donate=" + clan.getMillDonate() + " where id=" + clan.getId()).executeUpdate();
            session.getTransaction().commit();
            return true;
        } catch (Exception ex) {
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
        return false;
    }

    UserClanEntity dbGetUserClan() {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            List<UserClanEntity> aUserClan = session.createNativeQuery("select * from user_clan where user_id=" + user.getId(), UserClanEntity.class).getResultList();
            if (aUserClan.isEmpty()) {
                UserClanEntity uClan = new UserClanEntity(user.getId(), user.getClan());
                session.getTransaction().begin();
                session.persist(uClan);
                session.getTransaction().commit();
                return uClan;
            }
            return aUserClan.get(0);
        } catch (Exception ex) {
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
        return null;
    }
    //endregion

}
