package monster.controller;

import grep.helper.DateTime;
import grep.log.Logs;
import monster.config.CfgDailyQuest;
import monster.config.lang.Lang;
import monster.config.penum.EventType;
import monster.config.penum.Status;
import monster.dao.mapping.UserQuestEntity;
import monster.protocol.CommonProto;
import monster.service.monitor.EventMonitor;
import monster.service.user.Bonus;
import net.sf.json.JSONArray;
import protocol.Pbmethod;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Mail and Friend
 */
public class DailyQuestHandler extends AHandler {

    @Override
    public AHandler newInstance() {
        return new DailyQuestHandler();
    }

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(DAILY_QUEST_STATUS, DAILY_QUEST_RECEIVE);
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
        try {
            switch (actionId) {
                case DAILY_QUEST_STATUS:
                    status();
                    break;
                case DAILY_QUEST_RECEIVE:
                    receive();
                    break;
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    //region Handle service
    void status() {
        UserQuestEntity userQuest = CfgDailyQuest.getUserQuest(mUser);
        if (userQuest != null) {
            int hasNotify = 0;
            JSONArray questData = JSONArray.fromObject(userQuest.getData());
            List<List<Long>> aBonus = userQuest.getListAward();

            Pbmethod.ListCommonVector.Builder builder = Pbmethod.ListCommonVector.newBuilder();
            int numberComplete = 0;
            for (int i = 0; i < CfgDailyQuest.config.quests.size(); i++) {
                CfgDailyQuest.QuestObject quest = CfgDailyQuest.config.quests.get(i);
                Pbmethod.CommonVector.Builder pbQuest = Pbmethod.CommonVector.newBuilder();
                pbQuest.addALong(quest.id);
                pbQuest.addALong(getStatus(questData.getInt(i + 1), quest.number));
                pbQuest.addALong(questData.getInt(i + 1)).addALong(quest.number);
                pbQuest.addAllALong(aBonus.get(i));
                pbQuest.addAString(quest.getTitle(mUser.getLang()));
                builder.addAVector(pbQuest);
                if (questData.getInt(i + 1) >= quest.number) numberComplete++;
                if (getStatus(questData.getInt(i + 1), quest.number) == Status.MISSION_FINISH.value) {
                    hasNotify = 1;
                }
            }
            {
                int received = questData.getInt(questData.size() - 1);
                Pbmethod.CommonVector.Builder cmm = Pbmethod.CommonVector.newBuilder();
                cmm.addALong(0);
                cmm.addALong(received == 1 ? Status.MISSION_RECEIVED.value : getStatus(numberComplete, CfgDailyQuest.config.quests.size()));
                cmm.addALong(numberComplete).addALong(CfgDailyQuest.config.quests.size());
                cmm.addAllALong(CfgDailyQuest.config.finishBonus);
                cmm.addAString(CfgDailyQuest.config.getTitle(mUser.getLang()));
                builder.addAVector(0, cmm);
                if (received != 1 && getStatus(numberComplete, CfgDailyQuest.config.quests.size()) == Status.MISSION_FINISH.value) {
                    hasNotify = 1;
                }
            }
            {
                builder.addAVector(0, CommonProto.getCommonVectorProto(Arrays.asList(DateTime.secondsUntilEndDay()), null));
            }
            addResponse(builder.build());
            if (hasNotify != userQuest.getNotify()) {
                userQuest.updateNotify(hasNotify);
            }
        } else addErrResponse();
    }

    void receive() {
        UserQuestEntity userQuest = CfgDailyQuest.getUserQuest(mUser);
        if (userQuest != null) {
            JSONArray questData = JSONArray.fromObject(userQuest.getData());
            List<List<Long>> aBonus = userQuest.getListAward();

            int questId = (int) CommonProto.parseCommonVector(requestData).getALong(0);
            if (questId > 0) {
                CfgDailyQuest.QuestObject quest = CfgDailyQuest.config.quests.get(questId - 1);
                if (questData.getInt(questId) < quest.number) {
                    addErrResponse(getLang(Lang.quest_unfinished));
                    return;
                } else if (questData.getInt(questId) > quest.number) {
                    addErrResponse(getLang(Lang.bonus_already_received));
                    return;
                }
                questData.set(questId, quest.number + 1);
                if (userQuest.update(questData.toString())) {
                    List<Long> aLong = Bonus.receiveListItem(mUser, "daily_quest_" + questId, aBonus.get(questId - 1));
                    addResponse(CommonProto.getCommonVectorProto(aLong, null));
                }
            } else {
                int numberComplete = 0;
                for (int i = 0; i < CfgDailyQuest.config.quests.size(); i++) {
                    CfgDailyQuest.QuestObject quest = CfgDailyQuest.config.quests.get(i);
                    if (questData.getInt(i + 1) >= quest.number) numberComplete++;
                }
                if (numberComplete < CfgDailyQuest.config.quests.size()) {
                    addErrResponse(getLang(Lang.quest_unfinished));
                    return;
                } else if (questData.getInt(questData.size() - 1) == 1) {
                    addErrResponse(getLang(Lang.bonus_already_received));
                    return;
                }
                questData.set(questData.size() - 1, 1);
                if (userQuest.update(questData.toString())) {
                    List<Long> aLong = Bonus.receiveListItem(mUser, "daily_quest_" + questId, CfgDailyQuest.config.finishBonus);
                    addResponse(CommonProto.getCommonVectorProto(aLong, null));
                    EventMonitor.getInstance().addDropItem(user.getId(), EventType.COMPLETE_DAILY_MISSION);
                }
            }
        } else addErrResponse();
    }
    //endregion

    //region Logic
    int getStatus(int curNumber, int maxNumber) {
        if (curNumber < maxNumber) return Status.MISSION_NONE.value;
        if (curNumber == maxNumber) return Status.MISSION_FINISH.value;
        return Status.MISSION_RECEIVED.value;
    }
    //endregion

    //region Database

    //endregion

}
