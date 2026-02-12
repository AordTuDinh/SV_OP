package monster.controller;

import com.google.gson.JsonArray;
import grep.database.DBJPA;
import grep.helper.*;
import grep.log.Logs;
import monster.config.*;
import monster.config.lang.Lang;
import monster.config.penum.MaterialType;
import monster.dao.mapping.*;
import monster.object.RankController;
import monster.protocol.CommonProto;
import monster.server.Constans;
import monster.service.monitor.UserOnline;
import monster.service.user.Actions;
import monster.service.user.Bonus;
import protocol.Pbmethod;

import javax.persistence.EntityManager;
import javax.persistence.Query;
import java.text.SimpleDateFormat;
import java.util.*;

public class EventSanjiHandler extends AHandler {
    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(EVENT_SANJI_STATUS, EVENT_SANJI_SEND_DISH, EVENT_SANJI_RANK,
                EVENT_SANJI_ACCUMULATE_STATUS, EVENT_SANJI_ACCUMULATE_RECEIVE, EVENT_SANJI_CHEF, EVENT_SANJI_CHEF_BUY, EVENT_SANJI_BUY_DISH);
        actions.forEach(action -> mHandler.put(action, this));
    }

    @Override
    public AHandler newInstance() {
        return new EventSanjiHandler();
    }

    static final String KEY_DATA = "user_event_sanji";
    public static final String KEY_RANK_CONTROLLER = CfgServer.isTestServer() ? "rank:testEventSanji" : "rank:eventSanji";
    RankController rankController;
    UserEventSanjiEntity uEventSanji;

    @Override
    public void handle(protocol.Pbmethod.ResponseData.Builder response, String session, int actionId, byte[] requestData) {
        super.handle(response, session, actionId, requestData);

        if (!validateSession(session)) {
            addResponse(LOGIN_REQUIRE, null);
            return;
        }
        checkTimeMonitor("s");
        try {
            if (!CfgEventSanji.isOpen()) {
                addErrResponse(getLang(Lang.user_function_closed));
                if (RankController.hasRank(KEY_RANK_CONTROLLER)) {
                    rankController.reset();
                }
                return;
            }

            if (!RankController.hasRank(KEY_RANK_CONTROLLER)) {
                initRank();
            }

            uEventSanji = CfgEventSanji.getUserEventSanji(user.getServer(), user.getId());
            switch (actionId) {
                case EVENT_SANJI_STATUS:
                    status();
                    break;
                case EVENT_SANJI_SEND_DISH:
                    sendDish();
                    break;
                case EVENT_SANJI_RANK:
                    rank();
                    break;
                case EVENT_SANJI_ACCUMULATE_STATUS:
                    levelVuiVe();
                    break;
                case EVENT_SANJI_ACCUMULATE_RECEIVE:
                    getReward();
                    break;
                case EVENT_SANJI_CHEF:
                    itemMarket();
                    break;
                case EVENT_SANJI_CHEF_BUY:
                    buyChef();
                    break;
                case EVENT_SANJI_BUY_DISH:
                    skipCoolDown();
                    break;
            }

        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    //region Handle service
    void status() {
        Pbmethod.ListCommonVector.Builder builder = Pbmethod.ListCommonVector.newBuilder();
        Pbmethod.CommonVector.Builder cmmVectorBuilder = Pbmethod.CommonVector.newBuilder();
        cmmVectorBuilder.addALong(uEventSanji.getPointVuiVe());
        cmmVectorBuilder.addALong(CfgEventSanji.getCountDownToCloseEvent());
        cmmVectorBuilder.addALong(calculateCountdown(uEventSanji.getTimeFreeSend()));
        if (isCoolDown()) {
            CfgEventSanji.DishObject dishObject = CfgEventSanji.mDish.get(uEventSanji.getDishLastSend());
            cmmVectorBuilder.addAllALong(Bonus.viewGem(dishObject.getFeeSkip()));
        }
        builder.addAVector(cmmVectorBuilder);

        for (int i = 0; i < CfgEventSanji.config.dishs.size(); i++) {
            CfgEventSanji.DishObject dish = CfgEventSanji.config.dishs.get(i);
            builder.addAVector(Pbmethod.CommonVector.newBuilder().addALong(dish.getId()).addALong(dish.getNumVuiVe()).addALong(dish.getNumThia())
                    .addALong(dish.getFeeSkip()).addALong(dish.getFeeSend()).addALong(dish.getTimeCountDown()));

        }

        for (CfgEventSanji.BonusTopObject bonusTopObject : CfgEventSanji.config.bonusTop) {
            builder.addAVector(Pbmethod.CommonVector.newBuilder().addALong(bonusTopObject.getTop())
                    .addALong(bonusTopObject.getPoint())
                    .addAllALong(bonusTopObject.getBonus()));
        }

        addResponse(builder.build());
    }

    void sendDish() {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int dishId = aLong.get(0).intValue();
        CfgEventSanji.DishObject dishObject = CfgEventSanji.mDish.get(dishId);
        if (isCoolDown()) {
            addErrResponse("Chưa đến thời gian, hãy tăng tốc");
            return;
        }

        JsonArray arrConvertPrice = GsonUtil.parseFromListLong(Bonus.viewGem(dishObject.getFeeSend()));
        if (!mUser.checkPrice(this, arrConvertPrice)) {
            return;
        }

        arrConvertPrice.addAll(GsonUtil.parseFromListLong(Bonus.viewMaterial(MaterialType.GOLDEN_SPOON, dishObject.getNumThia())));
        List<Long> aBonus = Bonus.receiveListItem(mUser, arrConvertPrice, "event_sanji_send");
        if (aBonus.isEmpty()) {
            addErrResponse();
            return;
        }

        long newNumVuiVe = uEventSanji.getPointVuiVe() + dishObject.getNumVuiVe();
        String newBonusStatus = uEventSanji.getNewBonusStatus(newNumVuiVe);
        Date newTimeFreeSend = DateTime.getSecondOffset(new Date(), dishObject.getTimeCountDown());
        long timeCountDownForClient = calculateCountdown(newTimeFreeSend);

        if (!dbUpdatePointVV(newNumVuiVe, newBonusStatus, newTimeFreeSend, dishId)) {
            arrConvertPrice = GsonUtil.parseFromListLong(Bonus.viewGem(dishObject.getFeeSend()));
            arrConvertPrice.addAll(GsonUtil.parseFromListLong(Bonus.viewMaterial(MaterialType.GOLDEN_SPOON, -dishObject.getNumThia())));
            Bonus.receiveListItem(mUser, arrConvertPrice, "event_sanji_send_fail");
            addErrResponse();
            return;
        }

        //Cache
        rankController.updatePoint(user.getId(), newNumVuiVe);
        uEventSanji.setPointVuiVe(newNumVuiVe);
        uEventSanji.setBonusStatus(newBonusStatus);
        uEventSanji.setTimeFreeSend(newTimeFreeSend);
        uEventSanji.setDishLastSend(dishId);

        Actions.save(user, "event_sanji", "send_dish", "dishId", dishId, "point", newNumVuiVe, "status", newBonusStatus);

        //Client
        Pbmethod.CommonVector.Builder builder = Pbmethod.CommonVector.newBuilder();
        builder.addALong(newNumVuiVe);
        builder.addALong(timeCountDownForClient);
        builder.addAllALong(Bonus.viewGem(dishObject.getFeeSkip()));
        builder.addALong(-1);
        builder.addAllALong(aBonus);
        addResponse(builder.build());
    }

    void rank() {
        Pbmethod.PbListUser.Builder builder = Pbmethod.PbListUser.newBuilder();

        builder.setMyRank(rankController.getRank(user.getId(), RankController.eventSanji));
        Set<String> topUser = rankController.getTop();
        if (topUser == null) {
            addErrResponse();
            return;
        }

        if (topUser.isEmpty()) {
            addResponse(builder.build());
            return;
        }

        List<UserEventSanjiEntity> allTopUserEventSanji = dbGetTopUserEventSanji(topUser);
        if (allTopUserEventSanji == null || allTopUserEventSanji.isEmpty()) {
            addResponse(builder.build());
            return;
        }

        for (UserEventSanjiEntity userEventSanji : allTopUserEventSanji) {
            int userId = userEventSanji.getUserId();
            UserEntity userEntity = UserOnline.getDbUser(userId);
            if (userEntity == null) continue;
            Pbmethod.PbUser.Builder pbUser = userEntity.protoTinyUser();
            pbUser.setInfo(Pbmethod.CommonVector.newBuilder().addALong(userEventSanji.getPointVuiVe()).addAString("S" + (userEntity.getServer() - 3)));
            builder.addAUser(pbUser);
        }

        addResponse(builder.build());
    }

    void levelVuiVe() {
        Pbmethod.ListCommonVector.Builder builder = Pbmethod.ListCommonVector.newBuilder();
        List<Integer> statusBonus = uEventSanji.getStatusBonus();
        for (int i = 0; i < CfgEventSanji.aPointVuiVe.size(); i++) {
            long pointLevel = CfgEventSanji.aPointVuiVe.get(i);
            List<Long> aBonus = CfgEventSanji.mPointLevelVuiVe.get(pointLevel);
            builder.addAVector(Pbmethod.CommonVector.newBuilder().addALong(pointLevel).addALong(statusBonus.get(i)).addAllALong(aBonus));
        }
        addResponse(builder.build());
    }

    void getReward() {
        long pointLevel = CommonProto.parseCommonVector(requestData).getALong(0);

        int status = uEventSanji.getBonusStatus(pointLevel);
        if (status == 2) {
            addErrResponse(getLang(Lang.event_sanji_accomplished));
            return;
        }

        if (status == 0) {
            addErrResponse(getLang(Lang.event_sanji_unqualified));
            return;
        }

        String newBonusStatus = uEventSanji.getReceivedStatusBonusStatus(pointLevel);
        if (!uEventSanji.update(Arrays.asList("bonus_status", newBonusStatus))) {
            addErrResponse();
            return;
        }
        uEventSanji.setBonusStatus(newBonusStatus);

        List<Long> aBonus = Bonus.receiveListItem(mUser, "bonus_level_vui_ve", CfgEventSanji.mPointLevelVuiVe.get(pointLevel));
        if (aBonus.isEmpty()) {
            addErrResponse();
            return;
        }

        Actions.save(user, "event_sanji", "reward", "pointLevel", pointLevel, "status", newBonusStatus);

        addResponse(getCommonVector(aBonus));
    }

    void itemMarket() {
        Pbmethod.ListCommonVector.Builder builder = Pbmethod.ListCommonVector.newBuilder();
        List<Long> aItemInfo = new ArrayList<>();
        List<Long> aChefInfo = new ArrayList<>();
        for (int i = 0; i < CfgEventSanji.config.itemsChef.size(); i++) {
            CfgEventSanji.ItemChef oItemChef = CfgEventSanji.config.itemsChef.get(i);
            aItemInfo.addAll(oItemChef.getItem());
            aItemInfo.addAll(oItemChef.getPrice());
            aChefInfo.add((long) oItemChef.getId());
            aChefInfo.add((long) uEventSanji.getLimitItem(oItemChef.getId()));
        }
        builder.addAVector(Pbmethod.CommonVector.newBuilder().addAllALong(aItemInfo));
        builder.addAVector(Pbmethod.CommonVector.newBuilder().addAllALong(aChefInfo));

        addResponse(builder.build());
    }

    void buyChef() {
        int chefId = (int) CommonProto.parseCommonVector(requestData).getALong(0);
        int num = (int) CommonProto.parseCommonVector(requestData).getALong(1);
        CfgEventSanji.ItemChef oItemChef = CfgEventSanji.config.itemsChef.get(chefId - 1);
        if (oItemChef == null) {
            addErrResponse(getLang(Lang.event_sanji_no_item));
            return;
        }
        int limit = uEventSanji.getLimitItem(chefId);
        if (limit > -1) {
            if (limit == 0) {
                addErrResponse(getLang(Lang.event_sanji_out_of_stock));
                return;
            }

            if (num > limit) {
                addErrResponse(getLang(Lang.event_sanji_not_enough_stock));
                return;
            }
        }

        JsonArray arrConvertPrice = GsonUtil.parseFromListLong(getMultiBonus(oItemChef.getPrice(), num));
        if (!mUser.checkPrice(this, arrConvertPrice)) {
            return;
        }

        List<Long> aBonusFee = Bonus.receiveListItem(mUser, arrConvertPrice, "event_sanji_buy");
        if (aBonusFee.isEmpty()) {
            addErrResponse();
            return;
        }

        int newLimit = limit == -1 ? -1 : limit - num;

        if (!uEventSanji.updateItemData(chefId, newLimit)) {
            arrConvertPrice = GsonUtil.parseFromListLong(getMultiBonus(oItemChef.getPrice(), num));
            Bonus.receiveListItem(mUser, arrConvertPrice, "event_sanji_buy_fail");
            addErrResponse();
            return;
        }

        List<Long> bonusItem;
        if (oItemChef.getItem().get(0) == Bonus.BONUS_HERO) {
            bonusItem = new ArrayList<>();
            for (int i = 1; i <= num; i++) {
                bonusItem.addAll(oItemChef.getItem());
            }
        } else {
            bonusItem = getMultiBonus(oItemChef.getItem(), num);
        }

        List<Long> aBonus = Bonus.receiveListItem(mUser, "event_sanji_buy_success", bonusItem);
        if (aBonus.isEmpty()) {
            addErrResponse();
            return;
        }

        Actions.save(user, "event_sanji", "buy_chef", "chefId", chefId, "number", num, "data", uEventSanji.getItemData());

        aBonus.addAll(aBonusFee);
        addResponse(Pbmethod.CommonVector.newBuilder().addALong(newLimit).addAllALong(aBonus).build());
    }

    void skipCoolDown() {
        if (!isCoolDown()) {
            addErrResponse("Không cần tăng tốc");
            return;
        }

        CfgEventSanji.DishObject dishObject = CfgEventSanji.mDish.get(uEventSanji.getDishLastSend());
        if (dishObject == null) {
            addErrResponse();
            return;
        }

        JsonArray arrConvertPrice = GsonUtil.parseFromListLong(Bonus.viewGem(dishObject.getFeeSkip()));
        if (!mUser.checkPrice(this, arrConvertPrice)) {
            return;
        }

        List<Long> aBonus = Bonus.receiveListItem(mUser, arrConvertPrice, "event_sanji_skip");
        if (aBonus.isEmpty()) {
            addErrResponse();
            return;
        }

        if (!dbUpdateUserWhenSkip()) {
            arrConvertPrice = GsonUtil.parseFromListLong(Bonus.viewGem(dishObject.getFeeSkip()));
            Bonus.receiveListItem(mUser, arrConvertPrice, "event_sanji_skip_fail");
            addErrResponse();
            return;
        }

        uEventSanji.setTimeFreeSend(new Date());
        Actions.save(user, "event_sanji", "skip", "dish", uEventSanji.getDishLastSend(), "time", uEventSanji.getTimeFreeSend());
        Pbmethod.CommonVector.Builder cmmVectorBuilder = Pbmethod.CommonVector.newBuilder();
        cmmVectorBuilder.addALong(calculateCountdown(uEventSanji.getTimeFreeSend()));
        cmmVectorBuilder.addAllALong(aBonus);
        addResponse(cmmVectorBuilder.build());
    }

    //region Logic
    private List<Integer> getAllTopUserId(Set<String> jedisTop) {
        List<Integer> allTopUserId = new ArrayList<>();
        for (String userIdAsString : jedisTop) {
            allTopUserId.add(new Integer(userIdAsString));
        }

        return allTopUserId;
    }

    private boolean isCoolDown() {
        return uEventSanji.getTimeFreeSend().after(new Date());
    }

    public List<Long> getMultiBonus(List<Long> basePrice, int num) {
        List<Long> feeBuyChef = new ArrayList<>(basePrice);
        feeBuyChef.set(feeBuyChef.size() - 1, LogicUtil.getLast(feeBuyChef) * num);
        return feeBuyChef;
    }

    void initRank() {
        String sql = CfgServer.isRealServer() ?
                String.format("select user_id, point_vui_ve from user_event_sanji where point_vui_ve>0 and server_id >= 4 order by point_vui_ve desc limit 0,%s", Constans.numberMaxRank) :
                String.format("select user_id, point_vui_ve from user_event_sanji where point_vui_ve>0 and server_id < 4 order by point_vui_ve desc limit 0,%s", Constans.numberMaxRank);
        rankController = RankController.builder().numberTop(Constans.numberMaxRank).key(KEY_RANK_CONTROLLER)
                .sql(sql).build();
        rankController.init();
    }

    long calculateCountdown(Date timeFreeSend) {
        long timeLeft = (timeFreeSend.getTime() - System.currentTimeMillis()) / 1000;
        return timeLeft > 0 ? timeLeft : 0;
    }
    //endregion

    //region Database Access
    private boolean dbUpdatePointVV(long numberVuiVe, String bonusStatus, Date newTimeFreeSend, int newDishLastSend) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            Query query = session.createNativeQuery("update dson.user_event_sanji set point_vui_ve=:numberVuiVe, bonus_status=:bonusStatus, time_free_send=:newTimeFreeSend, dish_last_send=:newDishLastSend where user_id =:userId");
            query.setParameter("numberVuiVe", numberVuiVe);
            query.setParameter("bonusStatus", bonusStatus);
            query.setParameter("newDishLastSend", newDishLastSend);
            query.setParameter("newTimeFreeSend", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(newTimeFreeSend));
            query.setParameter("userId", user.getId());
            query.executeUpdate();
            session.getTransaction().commit();
            return true;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }
        return false;
    }

    private boolean dbUpdateUserWhenSkip() {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            String timeFreeSend = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
            Query query = session.createNativeQuery("update dson.user_event_sanji set time_free_send=:timeFreeSend where user_id=:userId");
            query.setParameter("timeFreeSend", timeFreeSend);
            query.setParameter("userId", user.getId());
            query.executeUpdate();
            session.getTransaction().commit();
            return true;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }
        return false;
    }

    private List<UserEventSanjiEntity> dbGetTopUserEventSanji(Set<String> topUser) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            return session.createNativeQuery(
                    "select * from dson.user_event_sanji where user_id in " + StringHelper.toDBList(getAllTopUserId(topUser)) + " order by point_vui_ve desc", UserEventSanjiEntity.class).getResultList();
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }
        return null;
    }
    //endregion
}
