package monster.controller;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import grep.database.DBJPA;
import grep.helper.GUtil;
import grep.helper.GsonUtil;
import grep.log.Logs;
import monster.cache.memcached.MCache;
import monster.config.*;
import monster.config.lang.Lang;
import monster.config.penum.*;
import monster.dao.mapping.UserCasinoEntity;
import monster.dao.mapping.UserMaterialEntity;
import monster.dao.mapping.main.ResHeroEntity;
import monster.protocol.CommonProto;
import monster.service.monitor.EventMonitor;
import monster.service.resource.ResHero;
import monster.service.user.Bonus;
import protocol.Pbmethod.CommonVector;
import protocol.Pbmethod.ListCommonVector;
import protocol.Pbmethod.ResponseData;

import javax.persistence.EntityManager;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Mail and Friend
 */
public class CasinoHandler extends AHandler {

    final String KEY_DATA = "casino";
    final String KEY_CACHE_RECORD = "RECORD_CASINO";

    final int INDEX_FEE_CASINO_1_TIMES = 0;
    final int INDEX_FEE_CASINO_10_TIMES = 1;
    final int INDEX_FEE_CASINO_100_TIMES = 4;
    UserCasinoEntity casino;

    @Override
    public AHandler newInstance() {
        return new CasinoHandler();
    }

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(CASINO_STATUS, CASINO_REFRESH, CASINO_ROTATE, CASINO_RECORD, CASINO_BUY_CHIP);
        actions.forEach(action -> mHandler.put(action, this));
    }

    @Override
    public void handle(ResponseData.Builder response, String session, int actionId, byte[] requestData) {
        super.handle(response, session, actionId, requestData);

        if (!validateSession(session)) {
            addResponse(LOGIN_REQUIRE, null);
            return;
        }
        checkTimeMonitor("s");

        UserCasinoEntity casino = getUserCasino();
        if (casino != null) {
            this.casino = casino;
            try {
                switch (actionId) {
                    case CASINO_STATUS:
                        status();
                        break;
                    case CASINO_REFRESH:
                        refresh();
                        break;
                    case CASINO_ROTATE:
                        rotate();
                        break;
                    case CASINO_RECORD:
                        record();
                        break;
                    case CASINO_BUY_CHIP:
                        buyChip();
                        break;
               /* case CASINO_SUPER_STATUS:
                    statusSuper();
                    break;
                case CASINO_SUPER_REFRESH:
                    refreshSuper();
                    break;
                case CASINO_SUPER_ROTATE:
                    superRotate();
                    break;
                case CASINO_SUPER_RECORD:
                    recordSuper();
                    break; */
                }
            } catch (Exception ex) {
                Logs.error(ex);
            }
        }
    }

    //region Handle service
    //region casino
    void status() {
        ListCommonVector.Builder builder = ListCommonVector.newBuilder();
        {
            int feeRefresh = casino.checkFreeRefresh() ? 0 : CfgCasino.config.feeRefresh[0];
            //
            builder.addAVector(CommonVector.newBuilder().addALong((long) CfgCasino.config.feeRotate[INDEX_FEE_CASINO_1_TIMES]).addAString("1 " + getLang(Lang.label_spin)).addALong((long) CfgCasino.config.feeRotate[INDEX_FEE_CASINO_10_TIMES])
                    .addAString("10 " + getLang(Lang.label_spin)).addALong(casino.casinoCountdown()).addALong(feeRefresh).addALong(CfgCasino.config.priceChip)
                    .addALong(CfgCasino.config.feeRotate[INDEX_FEE_CASINO_100_TIMES]).addAString("100 " + getLang(Lang.label_spin)));
        }

        {
            if (casino.checkRefresh()) {
                casino.setCasinoBonus(CfgCasino.getCasinoBonusShow(user.getLevel()).toString());
                casino.update();
            }

            builder.addAVector(CommonProto.getCommonVectorProto(parseListBonusCasino(casino.getCasinoBonus())));
            builder.addAVector(CommonProto.getCommonVectorProto(casino.getListCasinoEnable()));
            builder.addAVector(CfgCasino.protoRate());
        }

        addResponse(CASINO_STATUS, builder.build());
    }

    void rotate() {
        ListCommonVector.Builder builder = ListCommonVector.newBuilder();
        int numberRotate = (int) CommonProto.parseCommonVector(requestData).getALong(0);

        if (numberRotate == 100 && !FunctionType.VIP_PRIVILEGE_CARD.isEnable() && !CfgServer.isTestServer()) {
            addErrResponse(getLang(Lang.user_function_not_open));
            return;
        }

        if (numberRotate != 1 && numberRotate != 10 && numberRotate != 100) numberRotate = 1;
        int indexResult = 0;
        //
        int feeRotate = 0;
        if (numberRotate == 1) {
            feeRotate = CfgCasino.config.feeRotate[INDEX_FEE_CASINO_1_TIMES];
        } else if (numberRotate == 10) {
            feeRotate = CfgCasino.config.feeRotate[INDEX_FEE_CASINO_10_TIMES];

            if (!(user.getLevel() >= CfgLimitFunction.config.level.casinoX10 || user.getVip() >= CfgLimitFunction.config.vip.casinoX10)) {
                addErrResponse(String.format(getLang(Lang.user_function_level_or_vip_required), CfgLimitFunction.config.level.casinoX10, CfgLimitFunction.config.vip.casinoX10));
                return;
            }
        } else if (numberRotate == 100) {
            feeRotate = CfgCasino.config.feeRotate[INDEX_FEE_CASINO_100_TIMES];

            if (!mUser.getUData().hasVipPrivilege()) {
                addErrResponse(getLang(Lang.require_free_hand_card));
                return;
            }

            if (!(user.getLevel() >= CfgLimitFunction.config.level.casinoX10 || user.getVip() >= CfgLimitFunction.config.vip.casinoX10)) {
                addErrResponse(String.format(getLang(Lang.user_function_level_or_vip_required), CfgLimitFunction.config.level.casinoX10, CfgLimitFunction.config.vip.casinoX10));
                return;
            }
        }

        UserMaterialEntity uMaterial = mUser.getResources().getMaterial(MaterialType.CHIP);
        if (uMaterial == null || uMaterial.getNumber() < feeRotate) {
            addErrResponse(getLang(Lang.not_enough_chip));
            return;
        }
        List<Long> results = Bonus.receiveListItem(mUser, "casino_rotate", Bonus.viewMaterial(MaterialType.CHIP, -feeRotate));
        if (results.isEmpty()) {
            addErrResponse();
            return;
        }
        //add lucky coin
        List<Long> addLuckyCoin = Bonus.receiveListItem(mUser, "lucky_coin", Bonus.viewMaterial(MaterialType.LUCKY_COIN, (numberRotate * 10)));
        if (addLuckyCoin.isEmpty()) {
            addErrResponse();
            return;
        }
        //
        JsonArray bonus = new JsonArray();
        JsonArray arrBonusCasino = GsonUtil.parseJsonArray(casino.getCasinoBonus());
        //
        List<Long> lstEnable = casino.getListCasinoEnable();
        //
        boolean has5StarHero = false;
        for (int i = 0; i < numberRotate; i++) {
            indexResult = CfgCasino.getRandomIndex();
            //
            while (lstEnable.get(indexResult) != 1) {
                indexResult = CfgCasino.getRandomIndex();
            }
//            debug("\nIndexSlot===>" + indexResult);
            //
            bonus.addAll(arrBonusCasino.get(indexResult).getAsJsonArray());
            if (indexResult == 6 || indexResult == 7) {
                int heroKey = arrBonusCasino.get(indexResult).getAsJsonArray().get(2).getAsInt();
                ResHeroEntity resHero = ResHero.getHero(heroKey);
                if (resHero != null && resHero.getStar() == 5) has5StarHero = true;
            }
            // luu thong tin
//            if (indexResult >= 4) { // bonus is equip or hero shard
//                if (indexResult == 4 || indexResult == 5) {
//                    int itemKey = arrBonusCasino.get(indexResult).getAsJsonArray().get(1).getAsInt();
//                    String nameItem = ResItem.getItem(itemKey).getName();
//                    String value = user.getName() + " nhận được " + nameItem;
//                    setCacheRecordCasino(value);
//                } else if (indexResult == 6 || indexResult == 7) {
//                    int heroKey = arrBonusCasino.get(indexResult).getAsJsonArray().get(2).getAsInt();
//                    int number = arrBonusCasino.get(indexResult).getAsJsonArray().get(3).getAsInt();
//                    String nameHero = ResHero.getHero(heroKey).getName();
//                    int star = ResHero.getHero(heroKey).getStar();
//                    if (star == 5) has5StarHero = true;
//                    String value = user.getName() + " nhận được mảnh " + star + " sao " + nameHero + " x " + number;
//                    setCacheRecordCasino(value);
//                }
//                //
//
//            }
            //
            if (indexResult >= 4)
                lstEnable.set(indexResult, 0L);
        }
        //
        results.add(0, (long) indexResult);
        casino.setCasinoEnable(new Gson().toJson(lstEnable));
        boolean isOk = casino.updateCasinoEnable();
        if (isOk) {
            //
            List<Long> retBonus = Bonus.receiveListItem(mUser, bonus, "casino_rotate");
            if (retBonus.isEmpty()) {
                addErrResponse();
                return;
            }
            if (has5StarHero) CfgChallenge.addChallenge(mUser, ChallengeType.GET_HERO_5STAR_IN_CASINO);
            //
            debug("\nnumberRotate=====>" + numberRotate + "\nResult_Rotate=====>" + results.toString());
            results.addAll(retBonus);
            builder.addAVector(CommonProto.getCommonVectorProto(results)).addAVector(CommonVector.newBuilder().addAllALong(addLuckyCoin));
            addResponse(builder.build());

            CfgDailyQuest.addQuest(mUser, QuestType.CASINO, numberRotate);
            EventMonitor.getInstance().addDropItem(user.getId(), EventType.CASINO, numberRotate);
        } else {
            Bonus.receiveListItem(mUser, "casino_rotate_fail", Bonus.viewMaterial(MaterialType.CHIP, feeRotate));
            addErrResponse();
        }
    }

    void record() {
        addResponse(CommonProto.getCommonVectorProto(null, Arrays.asList("record")));
    }

    void refresh() {
        int feeRefresh = casino.checkFreeRefresh() ? 0 : CfgCasino.config.feeRefresh[0];

        if (mUser.getUser().getGem() < feeRefresh) {
            addErrResponse(getLang(Lang.err_not_enough_gem));
            return;
        }

        if (casino.checkFreeRefresh())
            casino.setTimeFreeRefresh(System.currentTimeMillis());
        casino.refreshCasino();
        casino.setCasinoBonus(CfgCasino.getCasinoBonusShow(user.getLevel()).toString());

        boolean isOk = casino.update();
        if (isOk) {
            JsonArray bonus = GsonUtil.parseFromListLong(Bonus.view(Bonus.BONUS_GEM, -feeRefresh));
            List<Long> lstResult = Bonus.receiveListItem(mUser, bonus, "casino_refresh");
            if (lstResult.isEmpty()) {
                addErrResponse();
                return;
            }
            addResponse(CommonProto.getCommonVectorProto(Arrays.asList(mUser.getUser().getGem())));
            status();
        } else addErrResponse();
    }

    void buyChip() {
        protocol.Pbmethod.CommonVector comm = CommonProto.parseCommonVector(requestData);
        if (comm.getALongCount() <= 0) {
            addErrResponse();
            return;
        }

        int numberChip = (int) comm.getALong(0);
        if (numberChip == 0) numberChip = 1;

        if (mUser.getUser().getGem() < (numberChip * CfgCasino.config.priceChip)) {
            addErrResponse(getLang(Lang.err_not_enough_gem));
            return;
        }

        List<Long> bonus = new ArrayList<>();
        bonus.addAll(Bonus.viewMaterial(MaterialType.CHIP, numberChip));
        bonus.addAll(Bonus.view(Bonus.BONUS_GEM, -(numberChip * CfgCasino.config.priceChip)));
        //
        List<Long> retBonus = Bonus.receiveListItem(mUser, "buy_chip", bonus);
        if (retBonus.isEmpty()) {
            addErrResponse();
            return;
        }

        CommonVector.Builder builder = CommonVector.newBuilder();
        builder.addAllALong(retBonus);
        addResponse(CASINO_BUY_CHIP, builder.build());
    }
    //end region casino

    //region Logic
    UserCasinoEntity getUserCasino() {
        UserCasinoEntity casino = (UserCasinoEntity) mUser.getCache().get(KEY_DATA);
        if (casino == null) {
            casino = dbGetUserCasino();
            if (casino == null) {
                addErrResponse();
                return null;
            }
            mUser.getCache().set(KEY_DATA, casino);
        }
//        if (casino != null) {
//            casino.checkRefresh();
//        }
        return casino;
    }

    List<Long> parseListBonusCasino(String listBonus) {
        JsonArray arrBonus = GsonUtil.parseJsonArray(listBonus);
        List<Long> lstLong = new ArrayList<>();

        for (int i = 0; i < arrBonus.size(); i++) {
            for (int j = 0; j < arrBonus.get(i).getAsJsonArray().size(); j++) {
                lstLong.add(arrBonus.get(i).getAsJsonArray().get(j).getAsLong());
            }
        }
        return lstLong;
    }

    List<String> getCacheRecordCasino() {
        List<String> result = new ArrayList<>();
        JsonArray arrRecord = new JsonArray();
        Object objCache = MCache.getInstance().get(KEY_CACHE_RECORD);
        if (objCache != null) {
            arrRecord = GsonUtil.parseJsonArray(objCache.toString());
            for (int i = arrRecord.size() - 1; i >= 0; i++) {
                result.add(arrRecord.get(i).getAsString());
                if (result.size() == 10)
                    break;
            }
        }

        return result;
    }

    void setCacheRecordCasino(String value) {
        JsonArray cache = new JsonArray();
        Object objCache = MCache.getInstance().get(KEY_CACHE_RECORD);
        if (objCache == null) {
            cache.add(value);
        } else {
            cache = GsonUtil.parseJsonArray(objCache.toString());
            cache.add(value);
        }
        MCache.getInstance().set(KEY_CACHE_RECORD, cache.toString());
    }
    //endregion

    //region Database
    UserCasinoEntity dbGetUserCasino() {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            List<UserCasinoEntity> aCasino = session.createNativeQuery("select * from user_casino where user_id=" + user.getId(), UserCasinoEntity.class).getResultList();
            if (aCasino.isEmpty()) {
                UserCasinoEntity userCasino = new UserCasinoEntity(user.getId());
                session.getTransaction().begin();
                session.persist(userCasino);
                session.getTransaction().commit();
                return userCasino;
            }
            return aCasino.get(0);
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return null;
    }
    //endregion

}
