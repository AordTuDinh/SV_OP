package monster.controller;

import grep.database.DBJPA;
import grep.helper.DateTime;
import grep.helper.StringHelper;
import grep.log.Logs;
import monster.config.CfgCelestial;
import monster.config.CfgDailyQuest;
import monster.config.lang.Lang;
import monster.config.penum.Quest2Type;
import monster.config.penum.Status;
import monster.dao.mapping.UserQuestEntity;
import monster.dao.mapping.main.ResQuest2Entity;
import monster.object.MyUser;
import monster.protocol.CommonProto;
import monster.service.user.Bonus;
import net.sf.json.JSONArray;
import org.apache.commons.collections.ArrayStack;
import protocol.Pbmethod;

import java.lang.reflect.Array;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Mail and Friend
 */
public class Quest2Handler extends AHandler {

    @Override
    public AHandler newInstance() {
        return new Quest2Handler();
    }

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(QUEST2_STATUS, QUEST2_RECEIVE);
        actions.forEach(action -> mHandler.put(action, this));
    }

    private UserQuestEntity uQuest;
    private Quest2Type questType;
    private ResQuest2Entity resQuest;

    @Override
    public void handle(Pbmethod.ResponseData.Builder response, String session, int actionId, byte[] requestData) {
        super.handle(response, session, actionId, requestData);

        if (!validateSession(session)) {
            addResponse(LOGIN_REQUIRE, null);
            return;
        }
        checkTimeMonitor("s");
        uQuest = CfgDailyQuest.getUserQuest(mUser);
        if (uQuest == null) {
            addErrResponse();
            return;
        }
        resQuest = CfgDailyQuest.getResQuest(uQuest.getQuest2());
        if (resQuest != null)
            questType = Quest2Type.get(resQuest.getQuestType());

        try {
            switch (actionId) {
                case QUEST2_STATUS:
                    status();
                    break;
                case QUEST2_RECEIVE:
                    receive();
                    break;
//                case QUESST2_DONE:
//                    checkQuest2();
//                    break;
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

//    private void checkQuest2() {
//        int status = getStatus();
//        if (status == 2) addErrResponse("Hoàn thành nhiệm vụ " + resQuest.getTitle());
//        else addErrResponse();
//    }

    //region Handle service
    private void status() {
        if (resQuest == null || questType == null) {
            addResponse(getCommonVector(0));
        } else {
            int status = getStatus();
            if (status == 2) uQuest.setQuest2Number(resQuest.getValue1());
            Pbmethod.CommonVector.Builder builder = Pbmethod.CommonVector.newBuilder();
            builder.addALong(status).addALong(uQuest.getQuest2()).addALong(uQuest.getQuest2number()).addALong(resQuest.getValue1());
            addResponse(builder.build());
        }
    }

    private void receive() {
        if (resQuest == null || questType == null) {
            addErrResponse(getLang(Lang.quest_completed));
        } else if (getStatus() == 2) {
            if (uQuest.updateQuest2(uQuest.getQuest2() + 1)) {
                List<Long> aLong = Bonus.receiveListItem(mUser, "quest2_" + (uQuest.getQuest2() - 1), resQuest.getBonus());
                addResponse(CommonProto.getCommonVectorProto(aLong, null));
                uQuest.resetQuest2Number();
            }
        } else addErrResponse();
    }
    //endregion

    //region Logic
    public int getStatus() {
        return CfgDailyQuest.getStatus(mUser, questType, uQuest, resQuest);
    }
    //endregion

    //region Database

    //endregion

}
