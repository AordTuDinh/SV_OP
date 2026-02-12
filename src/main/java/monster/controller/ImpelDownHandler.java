package monster.controller;

import com.google.gson.JsonArray;
import grep.database.DBJPA;
import grep.helper.GUtil;
import grep.helper.GsonUtil;
import grep.helper.LogicUtil;
import grep.log.Logs;
import monster.config.CfgImpelDown;
import monster.config.lang.Lang;
import monster.dao.mapping.UserImpelDownEntity;
import monster.dao.mapping.UserImpelDownFloorEntity;
import monster.protocol.CommonProto;
import monster.service.user.Actions;
import monster.service.user.Bonus;
import protocol.Pbmethod;

import javax.persistence.EntityManager;
import javax.persistence.Query;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ImpelDownHandler extends AHandler {
    Map<Short, UserImpelDownFloorEntity> userImpelDownFloorMapByFloorId = new HashMap<>();
    UserImpelDownEntity userImpelDown;

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(EVENT_IMPEL_DOWN_STATUS, EVENT_IMPEL_DOWN_FLOOR_STATUS, EVENT_IMPEL_DOWN_UNLOCK, EVENT_IMPEL_DOWN_GET_REWARD);
        actions.forEach(action -> mHandler.put(action, this));
    }

    @Override
    public AHandler newInstance() {
        return new ImpelDownHandler();
    }

    @Override
    public void handle(protocol.Pbmethod.ResponseData.Builder response, String session, int actionId, byte[] requestData) {
        super.handle(response, session, actionId, requestData);

        if (!validateSession(session)) {
            addResponse(LOGIN_REQUIRE, null);
            return;
        }

        checkTimeMonitor("s");

        List<UserImpelDownFloorEntity> aUserImpelDownFloor = mUser.getCache().getListUserImpelDownFloor(this, mUser);
        userImpelDown = mUser.getCache().getUImpelDown(this, mUser);

        if (aUserImpelDownFloor == null || aUserImpelDownFloor.isEmpty() || userImpelDown == null) {
            addErrResponse();
            return;
        }

        userImpelDownFloorMapByFloorId.clear();
        for (UserImpelDownFloorEntity floor : aUserImpelDownFloor) {
            userImpelDownFloorMapByFloorId.put(floor.getFloor(), floor);
        }

        try {
            switch (actionId) {
                case EVENT_IMPEL_DOWN_STATUS:
                    status();
                    break;
                case EVENT_IMPEL_DOWN_FLOOR_STATUS:
                    floorStatus();
                    break;
                case EVENT_IMPEL_DOWN_UNLOCK:
                    unlock();
                    break;
                case EVENT_IMPEL_DOWN_GET_REWARD:
                    getReward();
                    break;
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    //region Handler services
    void status() {
        protocol.Pbmethod.ListCommonVector.Builder builder = protocol.Pbmethod.ListCommonVector.newBuilder();
        builder.addAVector(getCommonVector((int) userImpelDown.getCurrentFloor(),
                (int) userImpelDown.getMaxFloor(),
                userImpelDown.getTotalNumberUnlocked()));

        for (CfgImpelDown.RewardObject rewardObject : CfgImpelDown.config.getListReward()) {
            Pbmethod.CommonVector.Builder cmVector = Pbmethod.CommonVector.newBuilder();
            cmVector.addALong(rewardObject.getId());
            cmVector.addALong(rewardObject.getNumberUnlockToReceive());
            cmVector.addALong(userImpelDown.getRewardStatus(rewardObject));
            cmVector.addAllALong(rewardObject.getALong());
            builder.addAVector(cmVector);
        }

        addResponse(builder.build());
    }

    void floorStatus() {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        short floorId = aLong.get(0).shortValue();
        if (LogicUtil.isNegative(aLong)) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }

        if (floorId > userImpelDown.getMaxFloor()) {
            addErrResponse("Chưa mở khóa tầng này");
            return;
        }

        if (floorId > CfgImpelDown.config.getNumberFloor()) {
            addErrResponse("Đạt tầng cuối cùng");
            return;
        }

        if (floorId != userImpelDown.getCurrentFloor()) {
            if (!DBJPA.update("user_impel_down", Arrays.asList("current_floor", floorId), Arrays.asList("user_id", user.getId()))) {
                addErrResponse();
                return;
            }
        }

        userImpelDown.setCurrentFloor(floorId);

        UserImpelDownFloorEntity userImpelDownFloor = userImpelDownFloorMapByFloorId.get(floorId);
        List<List<Long>> statusFloor = userImpelDownFloor.getStatusFloor();
        Pbmethod.ListCommonVector.Builder builder = Pbmethod.ListCommonVector.newBuilder();

        for (List<Long> statusSlot : statusFloor) {
            builder.addAVector(getCommonVector(statusSlot));
        }

        CfgImpelDown.DataFloor dataFloor = CfgImpelDown.dataFloorMapById.get(floorId);
        if (dataFloor == null) {
            addErrResponse();
            return;
        }

        builder.addAVector(getCommonVector(dataFloor.getFeeUnlock()));
        builder.addAllAVector(userImpelDownFloor.getBuilderOfStatusNumber(floorId).getAVectorList());
//        System.out.println("builder: " + userImpelDownFloor.getBuilderOfStatusNumber(floorId).toString());
        addResponse(builder.build());
    }

    void unlock() {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        short floorId = aLong.get(0).shortValue();
        int slotIndex = aLong.get(1).intValue();
        UserImpelDownFloorEntity userImpelDownFloor = userImpelDownFloorMapByFloorId.get(floorId);
        CfgImpelDown.DataFloor dataFloor = CfgImpelDown.dataFloorMapById.get(floorId);
        if (userImpelDownFloor == null || dataFloor == null) {
            addErrResponse();
            return;
        }
        if (userImpelDownFloor.getNumberUnlockedOnFloor() >= CfgImpelDown.config.getRange() ||
                userImpelDownFloor.getBonusIdOfSlot(slotIndex) != -1) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }

        JsonArray arrConvertPrice = GsonUtil.parseFromListLong(dataFloor.getFeeUnlock());
        if (!mUser.checkPrice(this, arrConvertPrice)) {
            return;
        }

        CfgImpelDown.BonusObject bonusObject = getRandomBonusObjectForSlot(dataFloor, userImpelDownFloor);
        if (bonusObject == null) {
            addErrResponse();
            return;
        }

        int randomBonusId = bonusObject.getId();
        String newStatus = userImpelDownFloor.getNewStatus(slotIndex, randomBonusId);
        String newStatusNumber = userImpelDownFloor.getNewStatusNumber(randomBonusId);
        int newNumberUnlockedOnFloor = userImpelDownFloor.getNumberUnlockedOnFloor() + 1;
        int newTotalNumberUnlocked = userImpelDown.getTotalNumberUnlocked() + 1;
        int newMaxFloor = isDoorToNextFloor(randomBonusId) ? userImpelDown.getMaxFloor() + 1 : userImpelDown.getMaxFloor();
        String newRewardStatus = userImpelDown.getNewRewardStatusWhenUnlock(newTotalNumberUnlocked);
        List<Long> bonusOfSlot = bonusObject.getALong();
        arrConvertPrice.addAll(GsonUtil.parseFromListLong(bonusOfSlot));

        List<Long> aBonus = Bonus.receiveListItem(mUser, arrConvertPrice, "impel_down_unlock");
        if (aBonus.isEmpty()) {
            addErrResponse();
            return;
        }

        if (!dbUpdateWhenUnlock(floorId, newStatus, newStatusNumber, newNumberUnlockedOnFloor,
                newTotalNumberUnlocked, newMaxFloor, newRewardStatus)) {
            arrConvertPrice = GsonUtil.parseFromListLong(dataFloor.getFeeUnlock());
            arrConvertPrice.addAll(GsonUtil.parseFromListLong(LogicUtil.setLast(bonusOfSlot, -LogicUtil.getLast(bonusOfSlot))));
            Bonus.receiveListItem(mUser, arrConvertPrice, "impel_down_unlock_fail");
            addErrResponse();
            return;
        }

        userImpelDownFloor.setStatus(newStatus);
        userImpelDownFloor.setStatusNumber(newStatusNumber);
        userImpelDownFloor.setNumberUnlockedOnFloor(newNumberUnlockedOnFloor);
        userImpelDown.setTotalNumberUnlocked(newTotalNumberUnlocked);
        userImpelDown.setMaxFloor((short) newMaxFloor);
        userImpelDown.setRewardStatus(newRewardStatus);

        Actions.save(user, "impel_down", "unlock", "bonus_id", randomBonusId, "status_number", newStatusNumber,
                "unlock_floor", newNumberUnlockedOnFloor,
                "total_unlock", newTotalNumberUnlocked,
                "reward_status", newRewardStatus);
        Pbmethod.ListCommonVector.Builder listCommonVector = Pbmethod.ListCommonVector.newBuilder();
        listCommonVector.addAVector(Pbmethod.CommonVector.newBuilder().addALong(randomBonusId)
                .addALong(userImpelDownFloor.getNumberOfBonus(randomBonusId))
                .addALong(newTotalNumberUnlocked)
                .addAllALong(aBonus));
        listCommonVector.addAVector(getCommonIntVector(GsonUtil.strToListInt(newRewardStatus)));
        addResponse(listCommonVector.build());
    }

    void getReward() {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int rewardId = aLong.get(0).intValue();

        CfgImpelDown.RewardObject rewardObject = CfgImpelDown.rewardObjectMapById.get(rewardId);
        if (rewardObject == null) {
            addErrResponse();
            return;
        }

        switch (userImpelDown.getRewardStatus(rewardObject)) {
            case 0:
                addErrResponse("Chưa đủ điều kiện");
                return;
            case 2:
                addErrResponse(getLang(Lang.bonus_already_received));
                return;
        }

        String newRewardStatusWhenReceived = userImpelDown.getNewRewardStatusWhenReceived(rewardId);

        if (!dbUpdateWhenGetReward(newRewardStatusWhenReceived)) {
            addErrResponse();
            return;
        }

        List<Long> aBonus = Bonus.receiveListItem(mUser, "impel_down_receive_reward", rewardObject.getALong());
        if (aBonus.isEmpty()) {
            addErrResponse();
            return;
        }

        userImpelDown.setRewardStatus(newRewardStatusWhenReceived);

        addResponse(getCommonVector(aBonus));
    }
    //endregion

    //region Logic
    private CfgImpelDown.BonusObject getRandomBonusObjectForSlot(CfgImpelDown.DataFloor dataFloor, UserImpelDownFloorEntity userImpelDownFloor) {
        CfgImpelDown.BonusObject randomBonusObject;
        int count = 0;
        do {
            randomBonusObject = LogicUtil.getRandomByRateToMax(dataFloor.getBonus()
                    , dataFloor.getListRateOfBonusOnFloor()
                    , userImpelDownFloor.getListCurrentNumberOfBonus()
                    , dataFloor.getListMaxNumberOfBonusOnFloor());
            if (randomBonusObject == null) return null;
            if (count > 100000) return null;
            count++;
        } while (userImpelDownFloor.getNumberUnlockedOnFloor() < dataFloor.getNumberUnlockToRandomEscape() &&
                randomBonusObject.getId() == 0);

        return randomBonusObject;
    }

    private boolean isDoorToNextFloor(int bonusId) {
        return bonusId == 0;
    }
    //endregion

    //region Database access
    private boolean dbUpdateWhenUnlock(short floorId,
                                       String newStatus,
                                       String newStatusNumber,
                                       int newNumberUnlockedOnFloor,
                                       int newTotalNumberUnlocked,
                                       int newMaxFloor,
                                       String newRewardStatus) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            Query query = session.createNativeQuery("update user_impel_down_floor set status=:newStatus , " +
                    "status_number=:newStatusNumber, number_unlocked_on_floor=:newNumberUnlockedOnFloor " +
                    "where user_id=:userId and floor=:floorId");
            query.setParameter("newStatus", newStatus);
            query.setParameter("newStatusNumber", newStatusNumber);
            query.setParameter("userId", user.getId());
            query.setParameter("floorId", floorId);
            query.setParameter("newNumberUnlockedOnFloor", newNumberUnlockedOnFloor);
            query.executeUpdate();

            query = session.createNativeQuery("update user_impel_down set total_number_unlocked=:newTotalNumberUnlocked, " +
                    "max_floor=:newMaxFloor,reward_status=:newRewardStatus where user_id=:userId");
            query.setParameter("userId", user.getId());
            query.setParameter("newMaxFloor", newMaxFloor);
            query.setParameter("newRewardStatus", newRewardStatus);
            query.setParameter("newTotalNumberUnlocked", newTotalNumberUnlocked);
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

    private boolean dbUpdateWhenGetReward(String newRewardStatusWhenReceived) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            Query query = session.createNativeQuery("update user_impel_down set reward_Status=:newRewardStatusWhenReceived " +
                    "where user_id=:userId");
            query.setParameter("newRewardStatusWhenReceived", newRewardStatusWhenReceived);
            query.setParameter("userId", user.getId());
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
}
