package monster.controller;

import com.google.gson.Gson;
import grep.database.DBJPA;
import grep.database.DBJPA2;
import grep.log.Logs;
import monster.config.CfgChallenge;
import monster.config.CfgDailyQuest;
import monster.config.lang.Lang;
import monster.config.penum.ChallengeType;
import monster.config.penum.EventType;
import monster.config.penum.Quest2Type;
import monster.dao.mapping.UserMailEntity;
import monster.protocol.CommonProto;
import monster.service.monitor.EventMonitor;
import monster.service.user.Actions;
import monster.service.user.Bonus;
import protocol.Pbmethod;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Mail and Friend
 */
public class MailHandler extends AHandler {

    private static final int STATUS_NORMAL = 0;
    private static final int STATUS_RECEIVED = 1;
    private static final int STATUS_REMOVE = 2;

    @Override
    public AHandler newInstance() {
        return new MailHandler();
    }

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(MAIL_LIST, MAIL_RECEIVE, MAIL_DELETE);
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
                case MAIL_LIST:
                    list();
                    break;
                case MAIL_RECEIVE:
                    receive();
                    break;
                case MAIL_DELETE:
                    delete();
                    break;
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    //region Handle service
    void list() {
        List<UserMailEntity> uMail = dbGetList();
        Pbmethod.PbListMail.Builder builder = Pbmethod.PbListMail.newBuilder();
        uMail.forEach(mail -> {
            try {
                builder.addAMail(mail.toProto(mUser));
            } catch (Exception ex) {
                Logs.error(new Gson().toJson(mail));
                Logs.error(ex);
                mail.updateStatus(STATUS_RECEIVED);
            }
        });
        addResponse(builder.build());
    }

    void receive() {
        int oldLevel = user.getLevel();
        int mailId = (int) CommonProto.parseCommonVector(requestData).getALong(0);
        if (mailId == -1) {
//            int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
//            if (true) {
//                addPopupResponse("Chức năng nhận thư nhanh được tạm khóa. Thuyền trưởng hãy thử lại sau ít phút!");
//                return;
//            }
            List<UserMailEntity> uMail = dbGetListUnreceived();
            if (uMail.isEmpty()) {
                addResponse(Pbmethod.ListCommonVector.newBuilder().build());
            } else {
                String ids = uMail.stream().map(mail -> String.valueOf(mail.getId())).collect(Collectors.joining(","));
                if (DBJPA2.rawSQL("update user_mail set receive=" + STATUS_RECEIVED + " where user_id=" + user.getId() + " and id in (" + ids + ")")) {
                    Actions.save(user, "mail", "update_receive", "ids", ids);
                    List<Long> bonus = new ArrayList<>();
                    Pbmethod.ListCommonVector.Builder builder = Pbmethod.ListCommonVector.newBuilder();
                    for (UserMailEntity mail : uMail) {
                        List<Long> tmp = mail.getListBonus();
                        if (!tmp.isEmpty()) bonus = Bonus.merge(bonus, tmp);
                    }
                    builder.addAVector(CommonProto.getCommonVectorProto(Bonus.receiveListItem(mUser, "mail", bonus)));
                    addResponse(builder.build());
                }
            }
        } else {
            UserMailEntity uMail = dbGetMail(mailId);
            if (uMail == null || uMail.getReceive() >= STATUS_RECEIVED) {
                addErrResponse(getLang(Lang.err_params));
                return;
            }
            if (uMail.updateStatus(STATUS_RECEIVED)) {
                Pbmethod.ListCommonVector.Builder builder = Pbmethod.ListCommonVector.newBuilder();
                builder.addAVector(CommonProto.getCommonVectorProto(uMail.receive(mUser)));
                addResponse(builder.build());
            } else addErrResponse();
        }
        if (user.getLevel() > oldLevel) {
            addResponse(LEVEL_BONUS, getCommonVector(Bonus.receiveListItem(mUser, "level_up", Bonus.viewGem(10 * (user.getLevel() - oldLevel)))));
            CfgChallenge.updateIfBetterChallenge(mUser, ChallengeType.UPGRADE_LEVEL, user.getLevel());
            EventMonitor.getInstance().addDropItem(user.getId(), EventType.USER_LEVEL_UP, user.getLevel());
            CfgDailyQuest.checkQuest2NotifyComplete(mUser, Quest2Type.USER_LEVEL);
        }
    }

    void delete() {
        int mailId = (int) CommonProto.parseCommonVector(requestData).getALong(0);
        if (mailId == -1) {
            if (dbDeleteAllMail()) addResponse(null);
            else addErrResponse();
        } else {
            UserMailEntity uMail = dbGetMail(mailId);
            if (uMail == null || uMail.getUserId() != user.getId()) {
                addErrResponse();
                return;
            }
            if (dbDeleteMail(mailId)) {
                addResponse(null);
            } else addErrResponse();
        }
    }
    //endregion

    //region Logic
    //endregion

    //region Database
    List<UserMailEntity> dbGetList() {
        return DBJPA2.getList("user_mail", Arrays.asList("user_id", user.getId()), " and receive in (0,1) and (available_time is null or available_time<now()) order by receive asc, date_created desc limit 50", UserMailEntity.class);
    }

    List<UserMailEntity> dbGetListUnreceived() {
        return DBJPA2.getList("user_mail", Arrays.asList("user_id", user.getId(), "receive", STATUS_NORMAL), " and (available_time is null or available_time<now()) order by date_created desc limit 50", UserMailEntity.class);
    }

    private boolean dbDeleteMail(int mailId) {
        return DBJPA2.update("user_mail", Arrays.asList("receive", STATUS_REMOVE), Arrays.asList("user_id", user.getId(), "id", mailId));
    }

    private boolean dbDeleteAllMail() {
        return DBJPA2.rawSQL("update user_mail set receive=2 where user_id=" + user.getId() + " and receive=1");
    }

    private UserMailEntity dbGetMail(int mailId) {
        return (UserMailEntity) DBJPA2.getUnique("user_mail", UserMailEntity.class, "user_id", user.getId(), "id", mailId);
    }
    //endregion

}
