package monster.controller;

import grep.database.DBJPA;
import grep.helper.DateTime;
import grep.helper.GUtil;
import grep.log.Logs;
import monster.config.CfgDailyQuest;
import monster.config.CfgUser;
import monster.config.lang.Lang;
import monster.config.penum.EventType;
import monster.config.penum.QuestType;
import monster.dao.mapping.UserCampaignEntity;
import monster.dao.mapping.main.ResCampaignEntity;
import monster.object.UserInt;
import monster.protocol.CommonProto;
import monster.service.monitor.EventMonitor;
import monster.service.resource.ResCampaign;
import monster.service.user.Bonus;
import net.sf.json.JSONArray;
import net.sf.json.JSONObject;
import org.checkerframework.checker.units.qual.C;
import protocol.Pbmethod;

import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * Mail and Friend
 */
public class HandOfMidasHandler extends AHandler {

    static final int fee2 = 20, fee3 = 50;

    @Override
    public AHandler newInstance() {
        return new HandOfMidasHandler();
    }

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(MIDAS_STATUS, MIDAS_RECEIVE);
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

        if (!checkStatus()) addErrResponse();
        else {
            try {
                switch (actionId) {
                    case MIDAS_STATUS:
                        status();
                        break;
                    case MIDAS_RECEIVE:
                        receive();
                        break;
                }
            } catch (Exception ex) {
                Logs.error(ex);
            }
        }
    }

    //region Handle service
    void status() {
        UserInt uInt = mUser.getUData().getUInt();
        Pbmethod.CommonVector.Builder builder = Pbmethod.CommonVector.newBuilder();
        {
            builder.addALong((long) (getGoldMidas() * CfgUser.getGoldFree())).addALong(CfgUser.countdownHandOfMidas(mUser));
        }
        {
            builder.addALong((long) (getGoldMidas() * CfgUser.getGoldX2())).addALong(uInt.getValue(UserInt.MIDAS_2) == 0 ? 1 : 0).addALong(fee2);
        }
        {
            builder.addALong((long) (getGoldMidas() * CfgUser.getGoldX5())).addALong(uInt.getValue(UserInt.MIDAS_3) == 0 ? 1 : 0).addALong(fee3);
        }
        addResponse(builder.build());
    }

    void receive() {
        UserInt uInt = mUser.getUData().getUInt();
        int index = (int) CommonProto.parseCommonVector(requestData).getALong(0);
        if (index == 1) {
            long countdown = CfgUser.countdownHandOfMidas(mUser);
            if (countdown > 0) addErrResponse(getLang(Lang.err_params));
            else {
                uInt.setValue(UserInt.MIDAS_1_TIME, (int) (System.currentTimeMillis() / 1000));
                if (uInt.update(user.getId())) {
                    List<Long> bonus = Bonus.viewGold((int) (getGoldMidas() * CfgUser.getGoldFree()));
                    CfgDailyQuest.addQuest(mUser, QuestType.HAND_OF_MIDAS);
                    addResponse(getCommonVector(Bonus.receiveListItem(mUser, "midas_1", bonus)));
                } else addErrResponse();
            }
        } else if (index == 2) {
            if (uInt.getValue(UserInt.MIDAS_2) == 0) {
                if (user.getGem() < fee2) {
                    addErrResponse(getLang(Lang.err_not_enough_gem));
                } else {
                    uInt.setValue(UserInt.MIDAS_2, 1);
                    if (uInt.update(user.getId())) {
                        List<Long> bonus = Bonus.viewGem(-fee2);
                        bonus.addAll(Bonus.viewGold((int) (getGoldMidas() * CfgUser.getGoldX2())));
                        CfgDailyQuest.addQuest(mUser, QuestType.HAND_OF_MIDAS);
                        addResponse(getCommonVector(Bonus.receiveListItem(mUser, "midas_2", bonus)));
                        EventMonitor.getInstance().addDropItem(user.getId(), EventType.MIDAS);
                    } else addErrResponse();
                }
            } else addErrResponse(getLang(Lang.err_params));
        } else if (index == 3) {
            if (uInt.getValue(UserInt.MIDAS_3) == 0) {
                if (user.getGem() < fee3) {
                    addErrResponse(getLang(Lang.err_not_enough_gem));
                } else {
                    uInt.setValue(UserInt.MIDAS_3, 1);
                    if (uInt.update(user.getId())) {
                        List<Long> bonus = Bonus.viewGem(-fee3);
                        bonus.addAll(Bonus.viewGold((int) (getGoldMidas() * CfgUser.getGoldX5())));
                        CfgDailyQuest.addQuest(mUser, QuestType.HAND_OF_MIDAS);
                        addResponse(getCommonVector(Bonus.receiveListItem(mUser, "midas_3", bonus)));
                        EventMonitor.getInstance().addDropItem(user.getId(), EventType.MIDAS);
                    } else addErrResponse();
                }
            } else addErrResponse(getLang(Lang.err_params));
        }
    }
    //endregion

    //region Logic
    boolean checkStatus() {
        UserInt uInt = mUser.getUData().getUInt();
        Integer curDate = new Integer(DateTime.getDateyyyyMMdd(new Date()));
        if (uInt.getValue(UserInt.MIDAS_DAY) != curDate) {
            uInt.setValue(UserInt.MIDAS_DAY, curDate);
            uInt.setValue(UserInt.MIDAS_2, 0);
            uInt.setValue(UserInt.MIDAS_3, 0);
            return uInt.update(user.getId());
        }
        return true;
    }

    long getGoldMidas() {
        try {
            UserCampaignEntity campaign = (UserCampaignEntity) mUser.getCache().get("campaign");
            if (campaign != null) {
                ResCampaignEntity resCampaign = ResCampaign.getCampaign(campaign.getLevel());
                if (resCampaign != null) {
                    return (long) (resCampaign.getGold() * 12 * 60 * CfgUser.getVipMidas(user.getVip()));
                }
            }
            String sql = "SELECT output_old FROM dson_main.res_campaign WHERE id = (SELECT level FROM dson.user_campaign WHERE user_id = " + user.getId() + ")";
            List list = DBJPA.getList(sql);
            if (list == null || list.isEmpty()) {
                return (long) (20 * 12 * 60 * CfgUser.getVipMidas(user.getVip()));
            }
            String perGold = (String) DBJPA.getList(sql).get(0);
            if (perGold != null) {
                JSONObject obj = JSONObject.fromObject(perGold);
                return (long) (obj.getInt("aG") * 12 * 60 * CfgUser.getVipMidas(user.getVip()));
            }
        } catch (Exception ex) {
            Logs.error(user.getId() + " -> " + GUtil.exToString(ex));
        }
        return (long) (20 * 12 * 60 * CfgUser.getVipMidas(user.getVip()));
    }
    //endregion

    //region Database
    //endregion

}
