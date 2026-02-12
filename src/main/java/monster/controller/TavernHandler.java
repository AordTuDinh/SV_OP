package monster.controller;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import grep.database.DBJPA;
import grep.helper.DateTime;
import grep.helper.GUtil;
import grep.helper.GsonUtil;
import grep.helper.StringHelper;
import grep.log.Logs;
import monster.config.*;
import monster.config.lang.Lang;
import monster.config.penum.*;
import monster.dao.mapping.UserHeroEntity;
import monster.dao.mapping.UserMaterialEntity;
import monster.dao.mapping.UserTavernEntity;
import monster.dao.mapping.main.ResHeroEntity;
import monster.object.UserInt;
import monster.protocol.CommonProto;
import monster.service.monitor.EventMonitor;
import monster.service.resource.ResHero;
import monster.service.user.Actions;
import monster.service.user.Bonus;
import net.k2.grpc.CommonVector;
import net.k2.grpc.ListCommonVector;
import net.sf.json.JSONArray;
import protocol.Pbmethod;

import javax.persistence.EntityManager;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Tavern
 */
public class TavernHandler extends AHandler {
    final String KEY_DATA = "tavern";

    final int TAVERN_UNLOCK = 0;
    final int TAVERN_LOCK = 1;

    final int TAVERN_STATUS_PROCESSING = 1;
    final int TAVERN_STATUS_COMPLETE = 2;

    private Map<Integer, UserTavernEntity> mapTavern = new HashMap<>();
    private List<UserTavernEntity> aUserTavern;

    @Override
    public AHandler newInstance() {
        return new TavernHandler();
    }

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(TAVERN_STATUS, TAVERN_USE_ITEM, TAVERN_REFRESH,
                TAVERN_SPEED_UP, TAVERN_LOCK_UNLOCK, TAVERN_START, TAVERN_RECEIVE, TAVERN_CANCEL);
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

        if (user.getLevel() < CfgLimitFunction.config.level.tavern) {
            addErrResponse(String.format(getLang(Lang.user_function_level_required), CfgLimitFunction.config.level.tavern));
            return;
        }

        aUserTavern = getUserTavern();
        if (aUserTavern != null) {
            for (int i = 0; i < aUserTavern.size(); i++) {
                mapTavern.put(aUserTavern.get(i).getTavernId(), aUserTavern.get(i));
            }

            try {
                switch (actionId) {
                    case TAVERN_STATUS:
                        status();
                        break;
                    case TAVERN_USE_ITEM:
                        useItem();
                        break;
                    case TAVERN_REFRESH:
                        refreshTavern();
                        break;
                    case TAVERN_SPEED_UP:
                        speedUpTavern();
                        break;
                    case TAVERN_LOCK_UNLOCK:
                        lockAndUnlockTavern();
                        break;
                    case TAVERN_START:
                        startTavern();
                        break;
                    case TAVERN_RECEIVE:
                        receiveTavern();
                        break;
                    case TAVERN_CANCEL:
                        cancelTavern();
                        break;
                }
            } catch (Exception ex) {
                Logs.error(ex);
            }
        }
    }

    //region Handle service
    void status() {
        ListCommonVector.Builder builder = ListCommonVector.newBuilder();

        // check tavern complete
        checkCompleteTavern(aUserTavern);
//        for (Map.Entry<Integer, UserTavernEntity> quest : mapTavern.entrySet()) {
//            UserTavernEntity tavernEntity = quest.getValue();
//            //
//            if (tavernEntity.getTavernStatus() == TAVERN_STATUS_PROCESSING && tavernEntity.getTavernCoundown() == 0) {
//                tavernEntity.setTavernStatus(TAVERN_STATUS_COMPLETE);
//                boolean isUpdate = tavernEntity.updateTavernStatus();
//                if (!isUpdate) {
//                    tavernEntity.setTavernStatus(TAVERN_STATUS_PROCESSING);
//                    addErrResponse();
//                    return;
//                }
//            }
//        }

        // add info
        builder.addAVector(CommonVector.newBuilder().addALong(CfgTavern.config.feeBasicQuestScroll).addALong(CfgTavern.config.feeSeniorQuestScroll)
                .addALong(DateTime.secondsUntilEndDay()).addALong(CfgTavern.config.feeRefresh));

        List<UserTavernEntity> aTavern = mapTavern.values().stream().sorted(Comparator.comparing(UserTavernEntity::getTavernStatus)
                .thenComparing(UserTavernEntity::getTavernStar).reversed().thenComparing(UserTavernEntity::getTavernId).reversed()).collect(Collectors.toList());

        boolean has6 = false, has7 = false;
        for (int i = 0; i < aTavern.size(); i++) {
            UserTavernEntity tavernEntity = aTavern.get(i);
            if (tavernEntity.getTavernStatus() == 2) {
                if (CfgAccount.config.accountFixTavern.contains(user.getId()) && tavernEntity.getTavernStar() == 6) {
                    if (has6) continue;
                    else has6 = true;
                } else if (CfgAccount.config.accountFixTavern.contains(user.getId()) && tavernEntity.getTavernStar() == 7) {
                    if (has7) continue;
                    else has7 = true;
                }
            }
            //
            builder.addAVector(CommonVector.newBuilder().addALong(tavernEntity.getTavernId()).addALong(tavernEntity.getTavernStar()).addALong(tavernEntity.getTavernStatus())
                    .addALong(tavernEntity.getTavernLock()).addALong(CfgTavern.config.timeComplete[tavernEntity.getTavernStar() - 1]).addALong(tavernEntity.getTavernCoundown()).addALong(CfgTavern.config.feeSpeedup[tavernEntity.getTavernStar() - 1]).addAllALong(tavernEntity.getTavernBonus()).addAString("Tavern " + tavernEntity.getTavernId()));
            //require
            builder.addAVector(CommonVector.newBuilder().addALong(CfgTavern.config.requireNumberHero[tavernEntity.getTavernStar() - 1]).addAllALong(tavernEntity.getTavernTeam()).addAllALong(tavernEntity.getTavernRequire()));
        }

        addResponse(TAVERN_STATUS, builder.build());
    }


    void useItem() {
        Pbmethod.CommonVector commonVector = CommonProto.parseCommonVector(requestData);
        if (commonVector.getALongList().size() >= 0) {
            int idItem = (int) commonVector.getALong(0);

            if (idItem != MaterialType.QUEST_SCROLL.id && idItem != MaterialType.SENIOR_QUEST_SCROLL.id) {
                addErrResponse(getLang(Lang.item_not_own));
                return;
            }

            if (idItem == MaterialType.QUEST_SCROLL.id) {
                UserMaterialEntity userQuestScroll = mUser.getResources().getMaterial(MaterialType.QUEST_SCROLL);
                if (userQuestScroll == null) {
                    userQuestScroll = new UserMaterialEntity();
                }

                if (userQuestScroll.getNumber() < CfgTavern.config.feeBasicQuestScroll) {
                    addErrResponse(getLang(Lang.not_enough_item));
                    return;
                }

                List<Long> results = Bonus.receiveListItem(mUser, "tavern_use_item", Bonus.viewMaterial(MaterialType.QUEST_SCROLL, -CfgTavern.config.feeBasicQuestScroll));
                if (results.isEmpty()) {
                    addErrResponse();
                    return;
                }

                // add new quest
                int idTavernConfig = CfgTavern.getRandomIdTavernNormal();
                UserTavernEntity objTavern = addQuest("quest", idTavernConfig);
                if (objTavern != null) {
                    addTavern(objTavern);
                }
                //
                addResponse(CommonProto.getCommonVectorProto(results));
                status();
            } else if (idItem == MaterialType.SENIOR_QUEST_SCROLL.id) {
                UserMaterialEntity userSeniorQuestScroll = mUser.getResources().getMaterial(MaterialType.SENIOR_QUEST_SCROLL);
                if (userSeniorQuestScroll == null) {
                    userSeniorQuestScroll = new UserMaterialEntity();
                }

                if (userSeniorQuestScroll.getNumber() < CfgTavern.config.feeSeniorQuestScroll) {
                    addErrResponse(getLang(Lang.not_enough_item));
                    return;
                }

                List<Long> results = Bonus.receiveListItem(mUser, "tavern_use_item", Bonus.viewMaterial(MaterialType.SENIOR_QUEST_SCROLL, -CfgTavern.config.feeSeniorQuestScroll));
                if (results.isEmpty()) {
                    addErrResponse();
                    return;
                }

                // add new quest
                int idTavernConfig = CfgTavern.getRandomIdTavernSenior();
                UserTavernEntity objTavern = addQuest("quest_senior", idTavernConfig);
                if (objTavern != null) {
                    addTavern(objTavern);
                }
                //
                addResponse(CommonProto.getCommonVectorProto(results));
                status();
            }
        } else addErrResponse();
    }

    void refreshTavern() {
        int totalGemRefresh = countQuestUnlock() * CfgTavern.config.feeRefresh;

        if (user.getGem() < totalGemRefresh) {
            addErrResponse(getLang(Lang.err_not_enough_gem));
        } else if (totalGemRefresh == 0) {
            addErrResponse(getLang(Lang.no_need_refresh));
        } else {
            // refresh
            List<Long> result = Bonus.receiveListItem(mUser, "tavern_refresh", Bonus.viewGem(-totalGemRefresh));
            if (result.isEmpty()) {
                addErrResponse();
                return;
            }

            int numbInstance = (int) aUserTavern.stream().filter(tavern -> tavern.getTavernLock() == TAVERN_UNLOCK).count();
            if (removeUnlockQuest(aUserTavern)) {
                for (int i = 0; i < numbInstance; i++) { // add new quest
                    int idTavernConfig = CfgTavern.getRandomIdTavern(mUser);
                    UserTavernEntity objTavern = addQuest("refresh", idTavernConfig);
                    if (objTavern != null) {
                        addTavern(objTavern);
                    }
                }
                addResponse(CommonProto.getCommonVectorProto(result));
                status();
            } else {
                Bonus.receiveListItem(mUser, "tavern_refresh_fail", Bonus.viewGem(totalGemRefresh));
                addErrResponse();
            }
        }
    }

    void speedUpTavern() {
        try {
            int idTavern = (int) CommonProto.parseCommonVector(requestData).getALong(0);
            if (!mapTavern.containsKey(idTavern)) {
                addErrResponse(getLang(Lang.not_exist_quest));
                return;
            }

            UserTavernEntity tavern = mapTavern.get(idTavern);
            int feeSpeedup = CfgTavern.config.feeSpeedup[tavern.getTavernStar() - 1];

            if (user.getGem() < feeSpeedup) {
                addErrResponse(getLang(Lang.err_not_enough_gem));
                return;
            }
            List<Long> lstBonus = Bonus.receiveListItem(mUser, "tavern_speed_up", Bonus.viewGem(-feeSpeedup));
            if (lstBonus.isEmpty()) {
                addErrResponse();
                return;
            }
            CommonVector.Builder builder = CommonVector.newBuilder();
            tavern.setTavernStatus(TAVERN_STATUS_COMPLETE);
            tavern.updateTavernStatus();
            //
            builder.addALong(tavern.getTavernId()).addALong(tavern.getTavernStatus());
            //

            builder.addAllALong(lstBonus);

            checkTavernNotify();
            addResponse(TAVERN_SPEED_UP, builder.build());
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        }
    }

    void lockAndUnlockTavern() {
        try {
            int idTavern = (int) CommonProto.parseCommonVector(requestData).getALong(0);
            if (!mapTavern.containsKey(idTavern)) {
                addErrResponse(getLang(Lang.not_exist_quest));
                return;
            }

            UserTavernEntity tavern = mapTavern.get(idTavern);

            if (tavern.getTavernStatus() == TAVERN_STATUS_PROCESSING) {
                addErrResponse(getLang(Lang.err_not_lock_quest));
                return;
            }

            if (tavern.getTavernLock() == TAVERN_LOCK) {
                tavern.setTavernLock(TAVERN_UNLOCK);
                tavern.updateTavernLock();
            } else {
                tavern.setTavernLock(TAVERN_LOCK);
                tavern.updateTavernLock();
            }

            CommonVector.Builder builder = CommonVector.newBuilder();
            builder.addALong(idTavern).addALong(tavern.getTavernLock());
            addResponse(TAVERN_LOCK_UNLOCK, builder.build());
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        }
    }

    void startTavern() {
        try {
            Pbmethod.CommonVector comm = CommonProto.parseCommonVector(requestData);
            int idTavern = (int) comm.getALong(0);
            List<Long> lstIdHero = comm.getALongList().subList(1, comm.getALongCount())
                    .stream().distinct().collect(Collectors.toList());
            if (!mapTavern.containsKey(idTavern)) {
                addErrResponse(getLang(Lang.not_exist_quest));
                return;
            }
            //
            List<Integer> lstInfoHero = new ArrayList<>();
            List<Long> reqTavern = mapTavern.get(idTavern).getTavernRequire();
            List<UserTavernEntity> listTavernProcess = getQuestProcessing();
            for (Long idHero : lstIdHero) {
                if (listTavernProcess.stream().filter(tavernProcess -> tavernProcess.containHeroId(idHero)).findAny().orElse(null) != null) {
                    addErrResponse(getLang(Lang.hero_used));
                    return;
                }
            }

            if (!mapTavern.containsKey(idTavern) || reqTavern.isEmpty()) {
                addErrResponse(getLang(Lang.not_exist_quest));
                return;
            }

            UserTavernEntity tavern = mapTavern.get(idTavern);

            if (lstIdHero.size() <= 0) {
                addErrResponse(getLang(Lang.select_one_hero));
                return;
            }

            if (lstIdHero.size() != CfgTavern.config.requireNumberHero[tavern.getTavernStar() - 1]) {
                addErrResponse(getLang(Lang.err_params));
                return;
            }

            //
            boolean checkReq = false;
            for (int i = 0; i < reqTavern.size(); i += 2) {
                long type = reqTavern.get(i);
                long data = reqTavern.get(i + 1);
                //
                for (int j = 0; j < lstIdHero.size(); j++) {
                    int idHero = Integer.parseInt(lstIdHero.get(j).toString());
                    UserHeroEntity userHero = mUser.getResources().getHero(idHero);
                    if (userHero == null) {
                        addErrResponse(getLang(Lang.hero_not_own));
                        return;
                    }
                    ResHeroEntity heroCheck = ResHero.getHero(userHero.getHeroId());
                    //
                    if (type == CfgTavern.TYPE_REQ_STAR) {
                        if (heroCheck.getStar() == data) {
                            checkReq = true;
                            break;
                        } else {
                            checkReq = false;
                        }
                    } else if (type == CfgTavern.TYPE_REQ_FACTION) {
                        if (heroCheck.getHeroFaction().value == data) {
                            checkReq = true;
                            break;
                        } else {
                            checkReq = false;
                        }
                    } else if (type == CfgTavern.TYPE_REQ_CLASS) {
                        if (heroCheck.getHeroClass().value == data) {
                            checkReq = true;
                            break;
                        } else {
                            checkReq = false;
                        }
                    }
                }

            }

            if (!checkReq) {
                addErrResponse(getLang(Lang.err_hero_not_fit_condition));
                return;
            }
            //
            for (long idHero : lstIdHero) {
                lstInfoHero.add(mUser.getResources().getHero((int) idHero).getHeroId());
                lstInfoHero.add((int) idHero);
            }
            //
            tavern.setTavernTeam(new Gson().toJson(lstInfoHero));
            tavern.setTavernStatus(TAVERN_STATUS_PROCESSING);
            tavern.setTavernLock(TAVERN_LOCK);
            tavern.setTavernTimeStart(System.currentTimeMillis());
            boolean isOk = tavern.update();
            if (isOk) {
                addResponse(TAVERN_START, CommonVector.newBuilder().addALong(idTavern).build());
                checkTavernNotify();
            } else addErrResponse();
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        }
    }

    void receiveTavern() {
        try {
            int idTavern = (int) CommonProto.parseCommonVector(requestData).getALong(0);

            if (!mapTavern.containsKey(idTavern)) {
                addErrResponse(getLang(Lang.not_exist_quest));
                return;
            }

            UserTavernEntity tavern = mapTavern.get(idTavern);
            if (tavern.getTavernStatus() != TAVERN_STATUS_COMPLETE) {
                addErrResponse(getLang(Lang.quest_unfinished));
                return;
            }

            if (!removeQuest(idTavern)) {
                addErrResponse();
                return;
            }

            JsonArray bonus = new JsonArray();
            bonus.addAll(GsonUtil.parseFromListLong(tavern.getTavernBonus()));

            List<Long> lstBonus = Bonus.receiveListItem(mUser, bonus, "tavern_received");
            if (lstBonus.isEmpty()) {
                addErrResponse();
                return;
            }
            //
            CommonVector.Builder builder = CommonVector.newBuilder();
            builder.addALong(idTavern);
            builder.addAllALong(lstBonus);

            CfgDailyQuest.addQuest(mUser, QuestType.TAVERN);
            switch (tavern.getTavernStar()) {
                case 4:
                    EventMonitor.getInstance().addDropItem(user.getId(), EventType.TAVERN_4STAR);
                    CfgChallenge.addChallenge(mUser, ChallengeType.COMPLETE_QUEST_4STAR);
                    for (int i = 0; i < tavern.getTavernTeam().size(); i += 2) {
                        CfgHeroExpert.checkUpdate(ExpertQuestType.TAVERN_4_STAR, mUser, tavern.getTavernTeam().get(i).intValue(), 1);
                    }
                    break;
                case 5:
                    EventMonitor.getInstance().addDropItem(user.getId(), EventType.TAVERN_5STAR);
                    CfgChallenge.addChallenge(mUser, ChallengeType.COMPLETE_QUEST_5STAR);
                    for (int i = 0; i < tavern.getTavernTeam().size(); i += 2) {
                        CfgHeroExpert.checkUpdate(ExpertQuestType.TAVERN_5_STAR, mUser, tavern.getTavernTeam().get(i).intValue(), 1);
                    }
                    break;
                case 6:
                    EventMonitor.getInstance().addDropItem(user.getId(), EventType.TAVERN_6STAR);
                    CfgChallenge.addChallenge(mUser, ChallengeType.COMPLETE_QUEST_6STAR);
                    for (int i = 0; i < tavern.getTavernTeam().size(); i += 2) {
                        CfgHeroExpert.checkUpdate(ExpertQuestType.TAVERN_6_STAR, mUser, tavern.getTavernTeam().get(i).intValue(), 1);
                    }
                    break;
                case 7:
                    EventMonitor.getInstance().addDropItem(user.getId(), EventType.TAVERN_7STAR);
                    break;
            }
            checkTavernNotify();
            addResponse(TAVERN_RECEIVE, builder.build());
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        }
    }

    void cancelTavern() {
        try {
            int idTavern = (int) CommonProto.parseCommonVector(requestData).getALong(0);

            if (!mapTavern.containsKey(idTavern)) {
                addErrResponse(getLang(Lang.not_exist_quest));
                return;
            }

            if (removeQuest(idTavern)) {
                addResponse(null);
                checkTavernNotify();
                status();
            } else {
                addErrResponse();
            }
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        }
    }
    //endregion

    //region SP
    private void checkTavernNotify() {
        List<UserTavernEntity> aTavern = getUserTavern();
        long notify = -1;
        for (UserTavernEntity tavern : aTavern) {
            if (tavern.getTavernStatus() == TAVERN_STATUS_COMPLETE) {
                notify = 0;
            } else if (tavern.getTavernStatus() == TAVERN_STATUS_PROCESSING) {
                long countdown = tavern.getTavernCoundown();
                if (notify == -1 || notify > tavern.getTavernCoundown()) notify = countdown;
            }
        }
        if (mUser.getUData().getTavernNotify() != notify) {
            mUser.getUData().setTavernNotify(System.currentTimeMillis() + notify);
            mUser.getUData().update("tavern_notify", System.currentTimeMillis() + notify);
        }
    }

    public long getTavernCountdownRefresh() {
        long currTimeMSecond = DateTime.getMSHour(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) + DateTime.getMSMin(Calendar.getInstance().get(Calendar.MINUTE)) + DateTime.getMSSecond(Calendar.getInstance().get(Calendar.SECOND));
        long timeDetal = DateTime.getMSHour(CfgTavern.config.hourRefresh) - currTimeMSecond;
        long timeRemain = 0;

        if (timeDetal < 0)
            timeRemain = (DateTime.secondsUntilEndDay() * 1000) + DateTime.getMSHour(CfgTavern.config.hourRefresh);
        else
            timeRemain = timeDetal;

        return timeRemain;
    }

    public UserTavernEntity addQuest(String k, int idTavernConfig) {
        UserTavernEntity uTavern = new UserTavernEntity(user.getId());

        uTavern.setTavernBonus(CfgTavern.getTavernBonusShow(idTavernConfig).toString());

        int[] slotHeroes = new int[CfgTavern.config.requireNumberHero[idTavernConfig] * 2];
        Arrays.fill(slotHeroes, 0);
        Gson gson = new Gson();
        uTavern.setTavernTeam(gson.toJson(slotHeroes));

        uTavern.setTavernStar(idTavernConfig + 1);

        JSONArray lstRequire = new JSONArray();
        lstRequire.addAll(CfgTavern.getRequireQuest(idTavernConfig));
        uTavern.setTavernRequire(lstRequire.toString());

        boolean isOk = DBJPA.save(uTavern);
        if (!isOk) {
            return null;
        }
//        CompletableFuture.runAsync(() -> DBJPA.rawSQL(DBHelper.sqlRandTavern(k, uTavern.getTavernStar())));
        Actions.save(user, "tavern", k, "id", uTavern.getTavernId(), "star", uTavern.getTavernStar());
        return uTavern;
    }

    public boolean removeQuest(int idTavern) {
        if (mapTavern.containsKey(idTavern)) {
            UserTavernEntity uTavern = mapTavern.get(idTavern);
            if (uTavern.deleteTavern()) {
                mapTavern.remove(idTavern);
                aUserTavern.remove(uTavern);
                Actions.save(user, "tavern", "remove", "id", uTavern.getTavernId(), "star", uTavern.getTavernStar());
                return true;
            }
        }
        return false;
    }

    public int countQuestUnlock() {
        int countQuestLock = 0;
        for (Map.Entry<Integer, UserTavernEntity> tavern : mapTavern.entrySet()) {// delete quest unlock
            if (tavern.getValue().getTavernLock() == 0) {
                countQuestLock++;
            }
        }
        return countQuestLock;
    }

    public void addTavern(UserTavernEntity uTavern) {
        aUserTavern.add(uTavern);
        mapTavern.put(uTavern.getTavernId(), uTavern);
    }

//    public void updateCache() {
//        List<UserTavernEntity> obTavern = new ArrayList<>();
//        for (Map.Entry<Integer, UserTavernEntity> tavern : mapTavern.entrySet()) {
//            obTavern.add(tavern.getValue());
//        }
//
//        mUser.getCache().set(KEY_DATA, obTavern);
//    }
    //endregion

    //region Logic
    List<UserTavernEntity> getUserTavern() {
        List<UserTavernEntity> obTavern = (List<UserTavernEntity>) mUser.getCache().get(KEY_DATA);
        if (obTavern == null) {
            obTavern = dbGetUserTavern();
            if (obTavern == null) {
                addErrResponse();
                return null;
            }
            mUser.getCache().set(KEY_DATA, obTavern);
        }

        if (obTavern != null && checkRefresh()) {
            // TODO nên xóa tất cả quest trong 1 query db
            removeUnlockQuest(obTavern);
            int numbTavernLock = (int) obTavern.stream().filter(tavern -> tavern.getTavernLock() == TAVERN_LOCK && tavern.getTavernStatus() == 0).count();
            int numbTavernSpawn = CfgUser.getVipTavern(user.getVip()) - numbTavernLock;

            for (int i = 0; i < numbTavernSpawn; i++) { // add new quest
                int idTavernConfig = CfgTavern.getRandomIdTavern(mUser);
                UserTavernEntity tavernEntity = addQuest("refresh", idTavernConfig);
                if (tavernEntity != null) {
                    obTavern.add(tavernEntity);
                }
            }
        }
        return obTavern;
    }

    private boolean checkCompleteTavern(List<UserTavernEntity> aTavern) {
        List<UserTavernEntity> completeTaverns = aTavern.stream().filter(tavernEntity -> tavernEntity.getTavernStatus() == TAVERN_STATUS_PROCESSING && tavernEntity.getTavernCoundown() == 0).collect(Collectors.toList());
        if (completeTaverns.isEmpty()) return true;
        String strIds = completeTaverns.stream().map(tavern -> String.valueOf(tavern.getTavernId())).collect(Collectors.joining(","));
        if (DBJPA.rawSQL(String.format("update user_tavern set tavern_status=%s where tavern_id in (%s)", TAVERN_STATUS_COMPLETE, strIds))) {
            completeTaverns.forEach(tavern -> tavern.setTavernStatus(TAVERN_STATUS_COMPLETE));
            return true;
        }
        return false;
//        for (Map.Entry<Integer, UserTavernEntity> quest : mapTavern.entrySet()) {
//            UserTavernEntity tavernEntity = quest.getValue();
//            //
//            if (tavernEntity.getTavernStatus() == TAVERN_STATUS_PROCESSING && tavernEntity.getTavernCoundown() == 0) {
//                tavernEntity.setTavernStatus(TAVERN_STATUS_COMPLETE);
//                boolean isUpdate = tavernEntity.updateTavernStatus();
//                if (!isUpdate) {
//                    tavernEntity.setTavernStatus(TAVERN_STATUS_PROCESSING);
//                    addErrResponse();
//                    return;
//                }
//            }
//        }
    }

    /**
     * remove unlock tavern
     *
     * @param obTavern
     * @return
     */
    private boolean removeUnlockQuest(List<UserTavernEntity> obTavern) {
        String ids = obTavern.stream().filter(tavern -> tavern.getTavernLock() == TAVERN_UNLOCK)
                .map(tavern -> String.valueOf(tavern.getTavernId())).collect(Collectors.joining(","));
        if (StringHelper.isEmpty(ids)) return true; // no unlock tavern
        if (DBJPA.rawSQL("delete from user_tavern where tavern_id in (" + ids + ")")) {
            for (int i = obTavern.size() - 1; i >= 0; i--) {
                if (obTavern.get(i).getTavernLock() == TAVERN_UNLOCK) {
                    mapTavern.remove(obTavern.get(i).getTavernId());
                    obTavern.remove(i);
                }
            }
            return true;
        }
        return false;
    }

    public boolean checkRefresh() {
        boolean hasRefresh = false;
        UserInt uInt = mUser.getUData().getUInt();
        int lastTimeRefresh = uInt.getValue(UserInt.REFRESH_TAVERN);
        int timeRefresh = Calendar.getInstance().get(Calendar.YEAR) + Calendar.getInstance().get(Calendar.MONTH) + Calendar.getInstance().get(Calendar.DAY_OF_YEAR);

        if (lastTimeRefresh == 0 || (lastTimeRefresh < timeRefresh || lastTimeRefresh > timeRefresh)) {
            uInt.setValue(UserInt.REFRESH_TAVERN, timeRefresh);
            if (!uInt.update(user.getId())) {
                uInt.setValue(UserInt.REFRESH_TAVERN, lastTimeRefresh);
                addErrResponse();
                return false;
            }
            hasRefresh = true;
        }

        return hasRefresh;
    }

    private List<UserTavernEntity> getQuestProcessing() {
        return aUserTavern.stream().filter(tavern -> tavern.getTavernStatus() == 1).collect(Collectors.toList());
    }
    //endregion

    //region Database
    List<UserTavernEntity> dbGetUserTavern() {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            List<UserTavernEntity> aTavern = session.createNativeQuery("select * from user_tavern where user_id=" + user.getId(), UserTavernEntity.class).getResultList();
            return aTavern;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return null;
    }

//    List<UserTavernEntity> dbGetAllQuestProcessing() {
//        EntityManager session = null;
//        try {
//            session = DBJPA.getEntityManager();
//            List<UserTavernEntity> aTavern = new ArrayList<>();
//            aTavern = session.createNativeQuery("select * from user_tavern where user_id=" + user.getId() + " and tavern_status = 1", UserTavernEntity.class).getResultList();
//            return aTavern;
//        } catch (Exception ex) {
//            Logs.error(GUtil.exToString(ex));
//        } finally {
//            closeSession(session);
//        }
//        return null;
//    }
    //endregion

}
