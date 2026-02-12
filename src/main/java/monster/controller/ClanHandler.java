package monster.controller;

import grep.database.DBJPA;
import grep.database.DBJPA2;
import grep.helper.DateTime;
import grep.helper.GUtil;
import grep.helper.NumberUtil;
import grep.helper.StringHelper;
import grep.log.Logs;
import monster.cache.memcached.MCache;
import monster.config.*;
import monster.config.lang.Lang;
import monster.config.penum.ClanPosition;
import monster.config.penum.EventType;
import monster.config.penum.MaterialType;
import monster.dao.ClanDAO;
import monster.dao.UserDAO;
import monster.dao.mapping.*;
import monster.protocol.CommonProto;
import monster.server.IAction;
import monster.service.monitor.ClanMonitor;
import monster.service.monitor.EventMonitor;
import monster.service.monitor.Medal;
import monster.service.monitor.UserOnline;
import monster.service.user.Actions;
import monster.service.user.Bonus;
import monster.task.dbcache.MailCreatorCache;
import monster.util.DBHelper;
import protocol.Pbmethod;

import javax.persistence.EntityManager;
import java.util.*;

public class ClanHandler extends AHandler {
    public static String KEY_CLAN_LEAVE = "clanleave:";

    @Override
    public AHandler newInstance() {
        return new ClanHandler();
    }

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(CLAN_CREATE, CLAN_REQ, CLAN_INFO, CLAN_FINDING, CLAN_TOP, CLAN_MEMBER_LIST,
                CLAN_LEAVE, CLAN_APPLICATION_LIST, CLAN_ANSWER_REQ, CLAN_KICK_MEMBER, CLAN_SET_POSITION, CLAN_CHECK_IN,
                CLAN_CHANGE_AVATAR_AND_STATUS, CLAN_USER_UPDATE_STATE, CLAN_MAIL_TO_MEMBER, CLAN_CHANGE_NAME, WAR_CLAN_BONUS);
        actions.forEach(action -> mHandler.put(action, this));
    }

    @Override
    public void handle(protocol.Pbmethod.ResponseData.Builder response, String session, int actionId, byte[] requestData) {
        super.handle(response, session, actionId, requestData);

        if (!validateSession(session)) {
            addResponse(LOGIN_REQUIRE, null);
            return;
        }
        checkTimeMonitor("s");
        if (user.getLevel() < CfgLimitFunction.config.level.guild) {
            addErrResponse(String.format(getLang(Lang.user_function_level_required), CfgLimitFunction.config.level.guild));
            return;
        }
        try {
            switch (actionId) {
                case WAR_CLAN_BONUS:
                    warBonus();
                    break;
                case CLAN_CHANGE_NAME:
                    changeName();
                    break;
                case CLAN_USER_UPDATE_STATE:
                    updateOwnState();
                    break;
                case CLAN_CREATE:
                    createClan();
                    break;
                case CLAN_REQ:
                    sendClanReq();
                    break;
                case CLAN_INFO:
                    clanInfo();
                    break;
                case CLAN_FINDING:
                    findClan();
                    break;
                case CLAN_TOP:
                    topClan();
                    break;
                case CLAN_MEMBER_LIST:
                    memberList();
                    break;

//                case CLAN_EVENT_JOIN:
//                    joinClanEvent();
//                    break;
//                case CLAN_EVENT_MEMBER_LIST:
//                    listMemberClanEvent();
//                    break;
//                case CLAN_SORT_BATTLE:
//                    clanSortBattle();
//                    break;
//                case CLAN_EVENT_LOAD_FORMATION:
//                    clanEventLoadFormation();
//                    break;
                default:
                    if (user.getClan() == 0) {
                        addErrResponse(getLang(Lang.clan_no_clan));
                        return;
                    }
                    switch (actionId) {
                        case CLAN_MAIL_TO_MEMBER:
                            mailToMember();
                            break;
                        case CLAN_LEAVE:
                            leaveClan();
                            break;
                        case CLAN_APPLICATION_LIST:
                            applicationList();
                            break;
                        case CLAN_ANSWER_REQ:
                            answerReq();
                            break;
                        case CLAN_KICK_MEMBER:
                            kickMember();
                            break;
                        case CLAN_SET_POSITION:
                            setPosition();
                            break;
                        case CLAN_CHECK_IN:
                            checkIn();
                            break;
                        case CLAN_CHANGE_AVATAR_AND_STATUS:
                            changeClanAvatarAndStatus();
                            break;
                    }
                    break;
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    //region Handle service
    private void warBonus() {
        ClanEntity clan = ClanMonitor.getClan(user.getClan());

        if (clan == null) {
            addErrResponse(getLang(Lang.clan_not_found));
            return;
        }

        int warCoin = 1000;
        if (clan.getRaidLevel() == 0) warCoin = CfgClanRaid.config.final10Coin.get(0);
        else if (clan.getRaidLevel() >= CfgClanRaid.config.final10Coin.size())
            warCoin = CfgClanRaid.config.final10Coin.get(CfgClanRaid.config.final10Coin.size() - 1);
        else warCoin = CfgClanRaid.config.final10Coin.get(clan.getRaidLevel() - 1);

        addResponse(Pbmethod.ListCommonVector.newBuilder()
                .addAVector(Pbmethod.CommonVector.newBuilder().addAllALong(Bonus.viewMaterial(MaterialType.GUILD_COIN, warCoin)).build())
                .addAVector(Pbmethod.CommonVector.newBuilder().addAllALong(Bonus.viewMaterial(MaterialType.GUILD_COIN, warCoin / 2)).build()).build());
    }

    private void changeName() {
        String name = CommonProto.parseCommonVector(requestData).getAString(0);

        if (user.getClanPosition() == ClanPosition.LEADER.value) {
            ClanEntity clan = ClanMonitor.getClan(user.getClan());
            if (clan == null) {
                addErrResponse(getLang(Lang.clan_not_found));
                return;
            }

            if (NumberUtil.isNumber(name)) {
                addErrResponse(getLang(Lang.clan_name_character));
                return;
            }

            if (name == null || name.length() < 4) {
                addErrResponse(getLang(Lang.clan_name_min_length));
                return;
            }

            ClanDAO cDAO = new ClanDAO();
            ClanEntity findClan = cDAO.getClan(name);
            if (findClan != null) {
                addErrResponse(getLang(Lang.clan_name_exist));
                return;
            }
            int gem = CfgClan.config.feeChangeName;
            if (user.getGem() < gem) {
                addErrResponse(getLang(Lang.clan_name_change));
                return;
            }
            if (dbUpdateName(user.getClan(), name, gem)) {
                user.addGem(-gem);
                user.setClanName(name);
                clan.setName(name);
                addResponse(getCommonVector(user.getGem()));
                Actions.logGem(user, "clan_change_name", -gem);
                Actions.save(user, "clan", "change_name", "id", user.getClan(), "name", name);
            } else addErrResponse();
        } else addErrResponse(getLang(Lang.clan_leader_required));
    }

    private void mailToMember() {
        String content = CommonProto.parseCommonVector(requestData).getAString(0);

        if (content.length() >= 256) {
            addErrResponse(getLang(Lang.clan_mail_length));
            return;
        }

        if (user.getClanPosition() == ClanPosition.CO_LEADER.value || user.getClanPosition() == ClanPosition.LEADER.value) {
            ClanEntity clan = ClanMonitor.getClan(user.getClan());
            if (clan == null) {
                addErrResponse(getLang(Lang.clan_not_found));
                return;
            }

            // Random r = new Random();
            String title = String.format(Lang.getTitle("title_mai_from"), ClanPosition.getName(user.getClanPosition()), user.getName());
//            String title = String.format("Thư gửi từ %s %s ", ClanPosition.getName(user.getClanPosition()), user.getName());
            List<UserEntity> aUser = new ClanDAO().getListMember(user.getClan());
//            List<String> sql = new ArrayList<>();
//            aUser.stream().filter(userEntity -> userEntity.getId() != user.getId()).forEach(userEntity -> sql.add(DBHelper.sqlMailClan(userEntity.getId(), title, content, "")));
//            if (DBJPA2.rawSQL(sql)) {
//                addResponse(null);
//            } else addErrResponse();
            List<UserMailEntity> aMail = new ArrayList<>();
            aUser.stream().filter(userEntity -> userEntity.getId() != user.getId())
                    .forEach(userEntity -> aMail.add(UserMailEntity.builder().userId(userEntity.getId()).title(title).message(content).build()));
            MailCreatorCache.sendMail(aMail);
            addResponse(null);
        } else addErrResponse(getLang(Lang.clan_leader_coleader_required));
    }

    private void updateOwnState() {
        ClanEntity clan = user.getClan() > 0 ? ClanMonitor.getClan(user.getClan()) : null;
        if (clan == null)
            addResponse(Pbmethod.CommonVector.newBuilder().addALong(0).addALong(0).addAString("").build());
        else
            addResponse(Pbmethod.CommonVector.newBuilder().addALong(user.getClan()).addALong(ClanPosition.MEMBER.value).addAString(clan.getName()).build());
    }

    void changeClanAvatarAndStatus() {
        int position = user.getClanPosition();
        if (position != ClanPosition.LEADER.value && position != ClanPosition.CO_LEADER.value) {
            addErrResponse(getLang(Lang.clan_not_enough_position));
            return;
        }
        Pbmethod.CommonVector cmm = CommonProto.parseCommonVector(requestData);
        int avatarId = (int) cmm.getALong(0);
        String status = cmm.getAString(0);
        if (status.length() >= 256) status = status.substring(0, 256);

        ClanEntity clan = ClanMonitor.getClan(user.getClan());
        if (clan == null) {
            addErrResponse();
            return;
        }

        if (DBJPA.update("clan", Arrays.asList("status", status, "avatar", avatarId), Arrays.asList("id", clan.getId()))) {
            clan.setStatus(status);
            clan.setAvatar(avatarId);
            clan.addClanLog(getLang(Lang.clan_edit_info, user.getName()));
            addResponse(cmm);
            Actions.save(user, "clan", "change_info", "status", status, "avatar", avatarId);
        } else addErrResponse();
    }

    void checkIn() {
        UserClanEntity userClan = mUser.getCache().getUserClan(this, mUser);
        if (userClan != null) {
            if (userClan.canCheckIn()) {
                String curDate = DateTime.getDateyyyyMMdd(new Date());
                if (DBJPA.update("user_clan", Arrays.asList("check_in", curDate), Arrays.asList("user_id", user.getId()))) {
                    userClan.setCheckIn(curDate);
                    int guildExp = CfgClan.config.checkInExp, guildCoin = CfgClan.config.checkInCoin;
                    ClanEntity clan = ClanMonitor.getClan(user.getClan());
                    clan.addExp(guildExp);

                    List<Long> aBonus = Bonus.receiveListItem(mUser, "check_in", Bonus.viewMaterial(MaterialType.GUILD_COIN, guildCoin));
                    addResponse(Pbmethod.CommonVector.newBuilder().addALong(clan.getLevel()).addALong(clan.getExp()).addALong(guildExp)
                            .addALong(DateTime.secondsUntilEndDay()).addAllALong(aBonus).build());
                    EventMonitor.getInstance().addDropItem(user.getId(), EventType.CLAN_CHECK_IN);
                } else addErrResponse();
            } else addErrResponse(getLang(Lang.err_params));
        }
    }

    void setPosition() {
        Pbmethod.CommonVector cmm = CommonProto.parseCommonVector(requestData);
        int userId = (int) cmm.getALong(0);
        int newPosition = (int) cmm.getALong(1);
        if (newPosition < ClanPosition.MEMBER.value || newPosition > ClanPosition.LEADER.value) {
            addErrResponse(getLang(Lang.clan_new_position_error));
            return;
        }
        ClanEntity clan = ClanMonitor.getClan(user.getClan());
        if (clan == null) {
            addErrResponse(getLang(Lang.clan_not_found));
            return;
        }
        String result = clan.setPosition(mUser, userId, newPosition);
        if (!StringHelper.isEmpty(result)) {
            addErrResponse(result);
            return;
        }
        addResponse(null);
        Medal.transferMedalBangchu(mUser, userId);
    }

    void kickMember() {
        int kickUserId = CommonProto.parseCommonVector(requestData).getALongList().get(0).intValue();

        UserEntity memberUser = new UserDAO().getUser(kickUserId);
        if (memberUser == null) {
            addErrResponse(getLang(Lang.user_not_found));
            return;
        }

        ClanEntity clan = ClanMonitor.getClan(user.getClan());
        if (clan != null && !ClanEntity.CLAN_RULE.contains(user.getClanPosition())) {
            addErrResponse(getLang(Lang.user_not_allow_function));
            return;
        }

        if (user.getId() == kickUserId) {
            addErrResponse(getLang(Lang.clan_kick_error));
            return;
        }
        if (memberUser.getClan() != clan.getId()) {
            addErrResponse(getLang(Lang.clan_kick_error));
            return;
        }

        Integer numberKick = MCache.getInstance().getInt(DateTime.getDateyyyyMMdd(new Date()) + "clan" + clan.getId());
        if (numberKick != null && numberKick >= 5) {
            addErrResponse(getLang(Lang.clan_kick_too_many));
            return;
        }
        clan.kick(this, user.getName(), memberUser);
    }

    void leaveClan() {
        ClanEntity clan = ClanMonitor.getClan(user.getClan());
        if (user.getClanPosition() == ClanPosition.LEADER.value && clan.getMember() > 1) {
            addErrResponse(getLang(Lang.clan_leader_leave_error));
            return;
        }
        if (user.getClanJoin() != null && !CfgAccount.isAccTest(user.getUsername())) {
            Calendar calendar = Calendar.getInstance();
            calendar.add(Calendar.DATE, -2);
            if (calendar.getTime().before(user.getClanJoin())) {
                addErrResponse(String.format(getLang(Lang.clan_wait_leave), DateTime.formatTime((user.getClanJoin().getTime() - calendar.getTimeInMillis()) / 1000)));
                return;
            }
        }
        clan.leaveClan(this, user);
    }

    void answerReq() {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int userId = aLong.get(0).intValue();
        int type = aLong.get(1).intValue(); // 1 accept, 2 reject
        type = type == 1 ? type : 2;

        ClanEntity clan = ClanMonitor.getClan(user.getClan());
        if (!ClanEntity.CLAN_RULE.contains(user.getClanPosition())) {
            addErrResponse(getLang(Lang.user_not_allow_function));
            return;
        }
        Actions.save(user, "clan", "answer_req", "answer", type, "userId", userId, "clanId", user.getClan());
        if (type == 2) { // từ chối
            clan.deleteRequest(userId);
            addResponse(getCommonVector(0));
        } else { // cho vào
            if (clan.getMember() >= CfgClan.getMaxMember(clan.getLevel())) {
                addErrResponse(String.format(getLang(Lang.clan_max_member), CfgClan.getMaxMember(clan.getLevel())));
                addResponse(getCommonVector(0));
                return;
            }

            UserEntity memberUser = UserOnline.getDbUser(userId);
            UserEntity dbUser = new UserDAO().getUser(userId);
            if (memberUser == null || dbUser == null) {
                addErrResponse(getLang(Lang.user_not_found));
                addResponse(getCommonVector(0));
                return;
            }

            if (memberUser.getClan() > 0 || dbUser.getClan() > 0) {
                addErrResponse(getLang(Lang.user_in_clan));
                addResponse(getCommonVector(0));
                return;
            }


            String key = ClanHandler.KEY_CLAN_LEAVE + memberUser.getId();
            Long timeLeave = MCache.getInstance().getLong(key);
            if (timeLeave != null) {
                long timeRemain = DateTime.DAY_MILLI_SECOND * 2 + timeLeave - System.currentTimeMillis();
                if (timeRemain <= 0) addErrResponse(getLang(Lang.clan_wait_leave1));
                else
                    addErrResponse(String.format(getLang(Lang.clan_wait_leave1), DateTime.formatTime(timeRemain / 1000)));
                addResponse(getCommonVector(0));
                return;
            }
            clan.deleteRequest(userId);
            if (clan.joinUser(memberUser)) {
                addResponse(getCommonVector(1));
                Actions.save(user, "clan", "answer_req1", "answer", type, "userId", userId, "clanId", user.getClan());
            } else addErrResponse();
        }
    }

    void applicationList() {
        ClanEntity clan = ClanMonitor.getClan(user.getClan());
        if (clan != null) {
            Pbmethod.PbListUser.Builder builder = Pbmethod.PbListUser.newBuilder();
            List<ClanReqEntity> aReq = clan.getAReq();
            int size = Math.min(aReq.size(), 50);
            for (int i = 0; i < size; i++) {
                if (i < aReq.size()) {
                    ClanReqEntity req = aReq.get(i);
                    UserEntity user = UserOnline.getDbUser(req.getUserId());
                    if (user != null) {
                        builder.addAUser(user.protoTinyUser());
                    }
                }
            }
            addResponse(builder.build());
        } else addErrResponse();
    }

    void createClan() {
        Pbmethod.CommonVector cmm = CommonProto.parseCommonVector(requestData);
        String name = cmm.getAString(0).trim();
        String status = cmm.getAString(0);
        int avatar = (int) cmm.getALong(0);
        if (status.length() > 256) status = status.substring(0, 256);

        if (NumberUtil.isNumber(name)) {
            addErrResponse(getLang(Lang.clan_name_character));
            return;
        }

        if (user.getLevel() < CfgClan.config.levelCreateClan) {
            addErrResponse(String.format(getLang(Lang.user_function_level_required), CfgClan.config.levelCreateClan));
            return;
        }
        if (name == null || name.length() < 4) {
            addErrResponse(getLang(Lang.clan_name_min_length));
            return;
        }

        if (user.getClan() > 0) {
            addErrResponse(String.format(getLang(Lang.clan_leave_first), ClanMonitor.getClan(user.getClan()).getName()));
            return;
        }
        ClanDAO cDAO = new ClanDAO();
        ClanEntity findClan = cDAO.getClan(name);
        if (findClan != null) {
            addErrResponse(getLang(Lang.clan_name_exist));
            return;
        }
        int gem = CfgClan.config.feeCreate;
        if (user.getGem() < gem) {
            addErrResponse(getLang(Lang.clan_create_fee, CfgClan.config.feeCreate));
            return;
        }
        int ret = cDAO.createClan(user, name, gem, status, avatar);
        if (ret > 0) {
            user.addGem(-gem);
            user.setClan(ret);
            user.setClanName(name);
            user.setClanPosition(ClanPosition.LEADER.value);
            addResponse(getCommonVector((long) ret, (long) Bonus.BONUS_GEM, user.getGem(), (long) -gem));
            Actions.save(user, Actions.GCLAN, Actions.DCREATE, "id", ret);
            Medal.addMedalForever(mUser.getUser().getId(), Medal.BANG_CHU);
        } else {
            addErrResponse();
        }
    }

    void sendClanReq() {
        int clanId = CommonProto.parseCommonVector(requestData).getALongList().get(0).intValue();
        UserEntity dbUser = new UserDAO().getUser(user.getId());
        if (dbUser == null || dbUser.getClan() > 0) {
            addErrResponse(String.format(getLang(Lang.clan_leave_first), ClanMonitor.getClan(dbUser.getClan()).getName()));
            return;
        }
        String key = ClanHandler.KEY_CLAN_LEAVE + user.getId();
        Long timeLeave = MCache.getInstance().getLong(key);
        if (timeLeave != null && !CfgAccount.isAccTest(user.getUsername())) {
            long timeRemain = DateTime.DAY_MILLI_SECOND * 2 + timeLeave - System.currentTimeMillis();
            if (timeRemain <= 0) addErrResponse(getLang(Lang.clan_wait_leave1));
            else
                addErrResponse(String.format(getLang(Lang.clan_wait_leave1), DateTime.formatTime(timeRemain / 1000)));
            return;
        }

        ClanEntity clan = ClanMonitor.getClan(clanId);
        if (clan == null) {
            addErrResponse(getLang(Lang.clan_not_found));
            return;
        }
        if (clan.getMember() >= CfgClan.getMaxMember(clan.getLevel())) {
            addErrResponse(String.format(getLang(Lang.clan_max_member), CfgClan.getMaxMember(clan.getLevel())));
            return;
        }
        List<ClanReqEntity> aReq = clan.getAReq();
        String newKey = "clanReq_" + clanId + "_" + user.getId();
        if (MCache.getInstance().get(newKey) != null) {
            //addErrResponse(getLang(Lang.clan_request_too_quick));
//            ClanReqEntity reqEntity = (ClanReqEntity) DBJPA.getUnique("clan_req", ClanReqEntity.class, "clan_id", clan.getId(), "user_id", user.getId());
            for (int i = 0; i < aReq.size(); i++) {
                if (i < aReq.size() && aReq.get(i).getUserId() == user.getId()) {
                    addErrResponse(getLang(Lang.clan_application_processing));
                    return;
                }
            }
            Long sendTime = MCache.getInstance().getLong(newKey);
            if (sendTime != null) {
                addErrResponse(String.format(getLang(Lang.clan_application_rejected), DateTime.formatTime(DateTime.DAY_SECOND - (System.currentTimeMillis() - sendTime) / 1000)));
            } else addErrResponse(getLang(Lang.clan_application_rejected));
            return;
        }

//        if (clan.getJoinRule() == 1) { // yêu cầu xác nhận
//            clan.addClanRequest(user);
//            addResponse(CommonProto.getCommonVectorProto(Arrays.asList(1L), null));
//            MCache.getInstance().set(newKey, "1", MCache.EXPIRE_1H);
//        } else if (clan.getJoinRule() == 2) { // không cần xác nhận
//            clan.joinClan(this, user);
//        }

        ClanReqEntity clanReq = new ClanReqEntity(clan.getId(), user.getId());
        MCache.getInstance().set(newKey, System.currentTimeMillis(), MCache.EXPIRE_1D);
//        ClanReqEntity oldReq = (ClanReqEntity) DBJPA.getUnique("clan_req", ClanReqEntity.class, "clan_id", clanId, "user_id", user.getId());
        if (DBJPA.save(clanReq)) {
            aReq.add(0, clanReq);
            addResponse(getCommonVector(0L));
            Actions.save(user, "clan", "request", "clanId", clanId);
        } else addErrResponse();
    }

    void clanInfo() {
        int clanId = CommonProto.parseCommonVector(requestData).getALongList().get(0).intValue();
        ClanEntity clan = ClanMonitor.getClan(clanId);
        if (clan == null) {
            addErrResponse(getLang(Lang.clan_not_found));
            return;
        }
        addResponse(clan.protoClan().build());
    }

    void memberList() {
        int clanId = CommonProto.parseCommonVector(requestData).getALongList().get(0).intValue();

        ClanDAO cDAO = new ClanDAO();
        ClanEntity clan = ClanMonitor.getClan(clanId);
        if (clan == null) {
            addErrResponse(getLang(Lang.clan_not_found));
            return;
        }

        // Random r = new Random();
        List<UserEntity> aUser = cDAO.getListMember(clanId);
        Pbmethod.ClanInfor.Builder builder = Pbmethod.ClanInfor.newBuilder();
        for (UserEntity user : aUser) {
            builder.addMember(user.protoClanMember());
        }
        addResponse(builder.build());

        // Update average power top 10
        if (aUser.size() >= 10) {
            aUser.sort(Comparator.comparing(UserEntity::getRealPower).reversed());
            int totalPower = 0;
            for (int i = 0; i < 10; i++) totalPower += aUser.get(i).getRealPower();
            DBJPA.update("update clan set attack_power=" + totalPower + " where id=" + clanId);
        }

        if (clan.getMember() != aUser.size()) {
            Logs.warn("clan member " + clan.getId() + " " + clan.getMember() + " " + aUser.size());
            clan.setMember(aUser.size());
            DBJPA.update("clan", Arrays.asList("member", aUser.size()), Arrays.asList("id", clan.getId()));
        }
    }

    void topClan() {
        List<ClanEntity> aClan = new ClanDAO().topClan(user.getServer());
        if (aClan == null) {
            aClan = new ArrayList<>();
        }

        Pbmethod.ClanList.Builder builder = Pbmethod.ClanList.newBuilder();
        aClan.forEach(clan -> builder.addClan(clan.protoClan()));

        addResponse(builder.build());
    }

    void findClan() {
        String name = CommonProto.parseCommonVector(requestData).getAString(0);
        if (name.equals("")) {
            List<ClanEntity> aClan = new ClanDAO().suggestClan(user.getServer());
            if (aClan == null) aClan = new ArrayList<>();

            Pbmethod.ClanList.Builder builder = Pbmethod.ClanList.newBuilder();
            aClan.forEach(clan -> builder.addClan(clan.protoClan()));

            addResponse(builder.build());
        } else if (NumberUtil.isIntNumber(name.trim())) {
            ClanEntity clan = ClanMonitor.getClan(new Integer(name.trim()));
            Pbmethod.ClanList.Builder builder = Pbmethod.ClanList.newBuilder();
            if (clan != null && clan.getServer() == user.getServer()) {
                builder.addClan(clan.protoClan());
            }
            addResponse(builder.build());
        } else {
            if (name.length() < 4) {
                addErrResponse(getLang(Lang.clan_name_min_length));
                return;
            }

            List<ClanEntity> aClan = new ClanDAO().findClan(user.getServer(), name);
            if (aClan == null) aClan = new ArrayList<>();

            Pbmethod.ClanList.Builder builder = Pbmethod.ClanList.newBuilder();
            aClan.forEach(clan -> builder.addClan(clan.protoClan()));

            addResponse(builder.build());
        }
    }

    //region Logic
    void returnChatListProto(long lastReq) {
        new ChatHandler().handle(response, session, IAction.CLAN_CHAT_LIST, CommonProto.getCommonVectorProto(Arrays.asList(lastReq), null).toByteArray());
    }
    //endregion

    //region Database Access
    private boolean dbUpdateName(int clanId, String name, int feeGem) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            session.createNativeQuery("update user set gem=gem-" + feeGem + " where id=" + user.getId()).executeUpdate();
            session.createNativeQuery("update clan set name=:name where id=" + clanId).setParameter("name", name).executeUpdate();
            session.createNativeQuery("update user set clan_name=:name where clan=" + clanId).setParameter("name", name).executeUpdate();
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
