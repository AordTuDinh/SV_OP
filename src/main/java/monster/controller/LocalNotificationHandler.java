package monster.controller;

import grep.database.DBJPA;
import grep.log.Logs;
import monster.config.*;
import monster.object.UserInt;

import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Map;

public class LocalNotificationHandler extends AHandler {
    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(LOCAL_NOTIFICATION);
        actions.forEach(action -> mHandler.put(action, this));
    }

    @Override
    public AHandler newInstance() {
        return new LocalNotificationHandler();
    }

    public void handle(protocol.Pbmethod.ResponseData.Builder response, String session, int actionId, byte[] requestData) {
        super.handle(response, session, actionId, requestData);

        if (!validateSession(session)) {
            addResponse(LOGIN_REQUIRE, null);
            return;
        }
        checkTimeMonitor("s");
        try {
            switch (actionId) {
                case LOCAL_NOTIFICATION:
                    status();
                    break;
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    //region Handle service
    private void status() {
        long timeOpenTrial = 0;
        if (mUser == null) return;
        if (CfgTrialNew.inEvent(mUser) == false) {
            timeOpenTrial = CfgTrialNew.countdown(mUser) - 10800;
            timeOpenTrial = user.getLevel() >= 40 ? timeOpenTrial : 0;
        }
        protocol.Pbmethod.CommonVector.Builder builder = protocol.Pbmethod.CommonVector.newBuilder();
        long timeDungeon = CfgDungeon.countdown(mUser) - 10800;
        timeDungeon = user.getLevel() >= 72 ? timeDungeon : 0;
        long timeArenaCrystal = CfgArenaCrystal.getCountdown() - 7200;
        long timeLogin = 86400;
        long timeCoinFree = CfgUser.countdownHandOfMidas(mUser);
        builder.addALong(60).addALong(120).addALong(180).addALong(240);
        //builder.addALong(timeArenaCrystal > 0 ? timeArenaCrystal : 0).addALong(getTimeCampaign()).addALong(timeLogin).addALong(getTimeSummon() > 0 ? getTimeSummon() : 3600);
        addResponse(builder.build());
    }
    //endregion

    private long getTimeCampaign() {
        String sql = String.format("SELECT date_modified  FROM user_campaign WHERE user_id=%s;", user.getId());
        List<Date> results = DBJPA.getList(sql);
        long camp = 36000 - (System.currentTimeMillis() - results.get(0).getTime()) / 1000;
        return camp > 0 ? camp : 3600;
    }

    private long getTimeSummon() {
        UserInt uInt = mUser.getUData().getUInt();
        long basicCountdown = CfgSummon.basicCountdown(uInt.getValue(UserInt.SUMMON_BASIC));
        return basicCountdown;
    }
}
