package monster.controller;

import grep.database.DBJPA;
import grep.helper.DateTime;
import grep.helper.GUtil;
import grep.helper.GsonUtil;
import grep.log.Logs;
import monster.config.CfgBossServer;
import monster.config.CfgServer;
import monster.config.lang.Lang;
import monster.dao.mapping.BossServerEntity;
import monster.dao.mapping.BossServerStatisticEntity;
import monster.dao.mapping.UserBossServerEntity;
import monster.protocol.pbentity.PbJListDamage;
import monster.protocol.pbentity.PbJListVector;
import monster.server.AppConfig;
import monster.service.monitor.BossMonitor;
import monster.service.user.Actions;
import protocol.Pbmethod;

import javax.persistence.EntityManager;
import javax.persistence.Query;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.*;

/**
 * Mỗi sv có 5 con boss
 * Đánh chết con nào thì trao quà theo bảng xếp hạng sát thương
 * Nếu cả 5 con boss cùng chết thì 12h sau sẽ hồi sinh
 * Mỗi user có 10 lượt đánh ban đầu (có thể mua thêm). Qua ngày reset lại lượt đánh.
 */
public class BossServerHandler extends AHandler {
    public BossServerEntity aBossServer;
    public BossServerStatisticEntity statistic;
    public String[] args;

    @Override
    public AHandler newInstance() {
        return new BossServerHandler();
    }

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(BOSS_SERVER_TOP, BOSS_SERVER_STATUS, BOSS_SERVER_ATTACK, BOSS_SERVER_BUY_TURN);
        actions.forEach(action -> mHandler.put(action, this));
    }

    @Override
    public String handleText(SocketAddress address, String uri, byte[] requestData) {
        super.handleText(address, uri, requestData);
        String ip = ((InetSocketAddress) address).getAddress().toString();
        if (ip.startsWith("/")) ip = ip.substring(1);
        String input = new String(requestData);
        Logs.info(String.format("%s -> %s -> input=[%s], output=[%s]", ip, uri, input, result.toString()));
        try {
            args = uri.split("/");
            if (args[1].equals("boss")) {
                String sessionId = args[2];

                if (!validateSession(sessionId)) {
                    result.error("Session không hợp lệ");
                    return result.toString();
                } else {
//                    if (CfgServer.isTestServer() && !AppConfig.cfg.name.equals("ServerTuTest") && !AppConfig.isServerRealTest()) {
//                        result.error("Vào sv test sự kiện để test nhé");
//                        return result.toString();
//                    }

//                    if (CfgServer.isRealServer() && !AppConfig.isServerRealTest()) {
//                        result.error("Tính năng đang bảo trì!");
//                        return result.toString();
//                    }

                    aBossServer = BossMonitor.getABossServer(user.getServer());
                    statistic = BossMonitor.getStatistic(user.getServer(), new Date());

                    switch (args[3]) {
                        case "status": {
                            result.setServiceId(BOSS_SERVER_STATUS); //Set serviceId
                            status();
                            break;
                        }
                        case "statusDetail": {
                            result.setServiceId(BOSS_SERVER_STATUS_DETAIL); //Set serviceId
                            statusDetail();
                            break;
                        }
//                        case "buyTurn": {
//                            result.setServiceId(BOSS_SERVER_BUY_TURN); //Set serviceId
//                            buyTurn();
//                            break;
//                        }
                        case "attack": {
                            result.setServiceId(BOSS_SERVER_ATTACK); //Set serviceId
                            actionId = BOSS_SERVER_ATTACK;
                            attack();
                            return null;
                        }
                        case "top": {
                            result.setServiceId(BOSS_SERVER_TOP); //Set serviceId
                            top();
                            break;
                        }
                    }
                }
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            Logs.error(String.format("%s -> %s -> %s -> %s", ip, uri, input, GUtil.exToString(ex)));
        }
        return result.toString();
    }

    @Override
    public void handle(Pbmethod.ResponseData.Builder response, String session, int actionId, byte[] requestData) {
        super.handle(response, session, actionId, requestData);
        if (!validateSession(session)) {
            addResponse(LOGIN_REQUIRE, null);
            return;
        }

        aBossServer = BossMonitor.getABossServer(user.getServer());

        try {
            switch (actionId) {
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    //region Handle service
    void status() {
        //Declare
        UserBossServerEntity uBoss = CfgBossServer.getUserBoss(user.getServer(), user.getId());

        //Check null
        if (aBossServer == null || uBoss == null) {
            addErrResponse(true);
            return;
        }

        //Check level
        if (user.getLevel() < CfgBossServer.config.getLevelRequireUser()) {
            addErrResponse(true, String.format(getLang(Lang.user_function_level_required), CfgBossServer.config.getLevelRequireUser()));
            return;
        }

        //Qua ngày mới thì hồi lại lượt đánh và reset tướng đã đánh
        if (DateTime.getDayDiff(uBoss.getLastTime(), new Date()) >= 1) {
            if (!dbUpdateUBossNewDay(uBoss)) { //Update db
                addErrResponse(true);
                return;
            }
            uBoss.setNewDay(); //cache

            Actions.save(user.getServer(), user.getId(), "boss_server", "new_day", "turn", uBoss.getNumberTurn(), "turn_free", uBoss.getNumberTurnFree(), "buy", uBoss.getNumberBuyDaily());
        }

        //Thống kê
//        BossServerStatisticEntity statistic = BossMonitor.getStatistic(user.getServer(), new Date());
//        if (!statistic.userStatus.contains(user.getId())) {
//            if (DBJPA.update("boss_server_statistic", Arrays.asList("number_user_status", statistic.getNumberUserStatus() + 1),
//                    Arrays.asList("server_id", user.getServer(), "date_statistic", DateTime.getStartOfDay(new Date())))) {
//                statistic.setNumberUserStatus(statistic.getNumberUserStatus() + 1);
//                statistic.userStatus.add(user.getId());
//            }
//        }

        //Client
        PbJListVector aJListVector = getPbListVector().addAPbVector(getPbVector().addAllALong(GsonUtil.strToListLong(aBossServer.getBosses())))
                .addAPbVector(getPbVector().addAllALong(GsonUtil.strToListLong(aBossServer.getPercentHp())))
                .addAPbVector(getPbVector().addALong(uBoss.getNumberTurn()).addALong(uBoss.getNumberTurn()).addALong(CfgBossServer.getMaxNumberBuy(mUser) - uBoss.getNumberBuyDaily()))
                .addAPbVector(getPbVector().addAllALong(CfgBossServer.getFeeBuyTurn(uBoss, 1)))
                .addAPbVector(getPbVector().addAllAInt(aBossServer.getAHeroKey()));
        for (int i = 0; i < CfgBossServer.config.getNumberBoss(); i++) {
            CfgBossServer.getAllRankBonus(i).forEach(bonus -> aJListVector.addAPbVector(getPbVector().addAllALong(bonus)));
        }

        aJListVector.addAPbVector(getPbVector().addALong(aBossServer.isStarted() ? 1 : 0).addALong(aBossServer.getTimeForClient()));
        aJListVector.addAPbVector(getPbVector().addALong(CfgBossServer.config.getLevelRequireHero()));
        result.success(aJListVector);
    }

    void statusDetail() {
        //Declare
        UserBossServerEntity uBoss = CfgBossServer.getUserBoss(user.getServer(), user.getId());
        int bossIndex;

        //Check null
        if (aBossServer == null || uBoss == null) {
            addErrResponse(true);
            return;
        }

        //Check level
        if (user.getLevel() < CfgBossServer.config.getLevelRequireUser()) {
            addErrResponse(true, String.format(getLang(Lang.user_function_level_required), CfgBossServer.config.getLevelRequireUser()));
            return;
        }

//        //Check time
//        if (aBossServer.isAllDead()) {
//            addErrResponse(true, getLang(Lang.boss_server_time_respawn));
//            return;
//        }

        //Check json
        if (args.length <= 4) { //Check args
            addErrResponse(true, getLang(Lang.err_params));
            return;
        }
        bossIndex = Integer.parseInt(args[4]);
        int countHeroGerma = (int) mUser.getResources().getHeroes().stream().filter(hero -> hero.getIntVoidLevel() >= 1).count();


        result.success(getPbListVector().addAPbVector(getPbVector().addALong(1).addALong(1))
                .addAPbVector(getPbVector().addALong(aBossServer.getURank(bossIndex, uBoss)))
                .addAPbVector(getPbVector().addALong(uBoss.getDamage(bossIndex)))
                .addAPbVector(getPbVector().addAllALong(CfgBossServer.getURankBonus(bossIndex, aBossServer.getURank(bossIndex, uBoss), 0, countHeroGerma)))
                .addAPbVector(aBossServer.getSkillInfo(bossIndex)));
    }

    void attack() {
        //Declare
        UserBossServerEntity uBoss = CfgBossServer.getUserBoss(user.getServer(), user.getId());

        //Check null
        if (aBossServer == null || uBoss == null) {
            addErrResponse();
            return;
        }

        //Check level
        if (user.getLevel() < CfgBossServer.config.getLevelRequireUser()) {
            addErrResponse(String.format(getLang(Lang.user_function_level_required), CfgBossServer.config.getLevelRequireUser()));
            return;
        }

        //Check time
        if (!aBossServer.isStarted()) {
            addErrResponse(getLang(Lang.boss_server_time_respawn));
            return;
        }

        //Check args
        if (args.length <= 4) { //Check args
            addErrResponse(getLang(Lang.err_params));
            return;
        }

        if (aBossServer.isAllDead()) {
            addErrResponse(true, getLang(Lang.boss_was_killed));
            return;
        }

        aBossServer.attack(this, uBoss, null, args, statistic);
    }

    void top() {
        //Declare
        int bossIndex;

        //Check null
        if (aBossServer == null) {
            addErrResponse(true);
            return;
        }

        //Check level
        if (user.getLevel() < CfgBossServer.config.getLevelRequireUser()) {
            addErrResponse(true, String.format(getLang(Lang.user_function_level_required), CfgBossServer.config.getLevelRequireUser()));
            return;
        }

        //Check json
        if (args.length <= 4) { //Check args
            addErrResponse(true, getLang(Lang.err_params));
            return;
        }
        bossIndex = Integer.parseInt(args[4]);


        //Check json
        PbJListDamage topDamage = aBossServer.getJTopDamage(bossIndex);
        if (topDamage == null) {
            result.noneData();
            return;
        }
        result.success(topDamage);
    }

//    void buyTurn() {
//        //Declare
//        UserBossServerEntity uBoss = CfgBossServer.getUserBoss(user.getServer(), user.getId());
//        int numberBuy;
//        if (args.length <= 4) {
//            addErrResponse(true, getLang(Lang.err_params));
//            return;
//        }
//        numberBuy = Integer.parseInt(args[4]);
//
//        //Check null
//        if (uBoss == null) {
//            addErrResponse();
//            return;
//        }
//
//        //Check input
//        if (numberBuy <= 0) {
//            addErrResponse(getLang(Lang.err_params));
//            return;
//        }
//
//        //Check number buy
//        if (uBoss.getNumberBuyDaily() >= CfgBossServer.getMaxNumberBuy(mUser)) {
//            addErrResponse(getLang(Lang.boss_server_buy_turn));
//            return;
//        }
//
//        //Check fee
//        JsonArray arrConvertPrice = GsonUtil.parseFromListLong(CfgBossServer.getFeeBuyTurn(uBoss, numberBuy));
//        if (!mUser.checkPrice(this, arrConvertPrice)) {
//            addErrResponse(getLang(Lang.err_not_enough_gem));
//            return;
//        }
//
//        List<Long> aBonus = Bonus.receiveListItem(mUser, arrConvertPrice, "buy_turn");
//        if (aBonus.isEmpty()) {
//            addErrResponse();
//            return;
//        }
//
//        //Update db + cache
//        if (!DBJPA.update("user_boss_server",
//                Arrays.asList("number_turn", uBoss.getNumberTurn() + numberBuy, "number_buy_daily", uBoss.getNumberBuyDaily() + numberBuy),
//                Arrays.asList("user_id", user.getId()))) {
//            //Trả lại bonus
//            arrConvertPrice = GsonUtil.parseFromListLong(CfgBossServer.getFeeBuyTurn(uBoss, numberBuy));
//            Bonus.receiveListItem(mUser, arrConvertPrice, "buy_turn_fail");
//
//            addErrResponse();
//            return;
//        }
//
//        uBoss.setNumberTurn(uBoss.getNumberTurn() + numberBuy);
//        uBoss.setNumberBuyDaily(uBoss.getNumberBuyDaily() + numberBuy);
//
//        //Client
//        result.success(getPbListVector().addAPbVector(getPbVector().addAllALong(aBonus))
//                        .addAPbVector(getPbVector().addALong((long) uBoss.getNumberTurn()))
//                /*.addAPbVector(getPbVector().addAllALong(CfgBossServer.getFeeBuyTurn(uBoss)))*/);
//
//        Actions.save(user, "boss_server", "buy_turn", "id", user.getId(), "number_turn", uBoss.getNumberTurn());
//    }
    //endregion

    //region Logic
    //endregion

    //region Database Access
    boolean dbUpdateUBossNewDay(UserBossServerEntity uBoss) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            Query query = session.createNativeQuery("update user_boss_server set last_time=:value1 , " +
                    "number_turn=:value2 , number_turn_free =:value3, number_buy_daily=0 where user_id=:value4");
            query.setParameter("value1", DateTime.getFullDate());
            query.setParameter("value2", uBoss.getNumberTurn() + CfgBossServer.config.getBaseMaxTurn() - uBoss.getNumberTurnFree());
            query.setParameter("value3", CfgBossServer.config.getBaseMaxTurn());
            query.setParameter("value4", uBoss.getUserId());
            query.executeUpdate();
            session.getTransaction().commit();

            return true;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }

        return false;
    }
    //endregion

//    public static void main(String[] args) {
//        DBJPA.init("localtest");
//        List<List<Long>> aLLong = new ArrayList<>();
//        EntityManager session = null;
//        try {
//            session = DBJPA.getEntityManager();
//            for (int i = 4; i < 103; i++) {
//                String sql = "select power from user where server = " + i + " and LEVEL>70 and date(last_login)>='2020-11-23' and number_friend > 1 and power > 0 and real_power > 0 order by power desc limit 300";
//                aLLong.add(session.createNativeQuery(sql).getResultList());
//                System.out.println(aLLong);
//            }
//        } catch (Exception ex) {
//            Logs.error(GUtil.exToString(ex));
//            ex.printStackTrace();
//        } finally {
//            DBJPA.closeSession(session);
//        }
//
//        List<Long> totalPower = new ArrayList<>();
//        for (List<Long> aLong : aLLong) {
//            Long total = 0L;
//            for (Long power : aLong) {
//                total += power;
//            }
//            totalPower.add(total);
//        }
//
////        System.out.println(totalPower);
//    }
//
//    class classLong {
//        Long a;
//    }
}
