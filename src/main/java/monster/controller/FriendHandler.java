package monster.controller;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import grep.database.DBJPA;
import grep.helper.DateTime;
import grep.helper.GUtil;
import grep.helper.GsonUtil;
import grep.log.Logs;
import monster.cache.redis.JCache;
import monster.config.*;
import monster.config.lang.Lang;
import monster.config.penum.*;
import monster.dao.UserDAO;
import monster.dao.mapping.*;
import monster.dao.mapping.main.ResMonsterEntity;
import monster.object.BattleTeam;
import monster.object.MyUser;
import monster.object.ScoutBossObject;
import monster.object.UserInt;
import monster.protocol.CommonProto;
import monster.service.battle.common.entity.HeroBattleEntity;
import monster.service.battle.common.entity.HeroInfoEntity;
import monster.service.battle.dependence.BattleConfig;
import monster.service.battle.dependence.BattleResultEntity;
import monster.service.battle.dependence.BattleUtil;
import monster.service.battle.dependence.Point;
import monster.service.monitor.EventMonitor;
import monster.service.monitor.UserOnline;
import monster.service.resource.ResMonster;
import monster.service.user.Actions;
import monster.service.user.Bonus;
import monster.service.user.UserTeam;
import monster.task.dbcache.MailCreatorCache;
import monster.util.ValidateParam;
import protocol.Pbmethod;
import protocol.Pbmethod.CommonVector;

import javax.persistence.EntityManager;
import java.util.*;
import java.util.stream.Collectors;

public class FriendHandler extends AHandler {
    final String KEY_DATA = "friend";
    final String KEY_DETAIL = "friend";
    //
    final int STATUS_REQ = 0;
    final int STATUS_IS_FRIEND = 1;
    //
    Gson gson = new Gson();
    List<UserFriendRelationshipEntity> listFriends = new ArrayList<>();
    UserFriendDataEntity userFriendData;

    @Override
    public AHandler newInstance() {
        return new FriendHandler();
    }

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(FRIEND_STATUS, FRIEND_LIST, FRIEND_LIST_REQ, FRIEND_RECOMMENDED, FRIEND_APPLY, FRIEND_DELETE, FRIEND_GET_SCOUT,
                FRIEND_REP_APPLY, FRIEND_SEND_MAIL, FRIEND_FIGHT_FRIEND, FRIEND_SCOUT_STATUS, FRIEND_SEND_FRIENDSHIP, FRIEND_RECEIVED_FRIENDSHIP, FRIEND_HELP_FIGHT_BOSS, FRIEND_FIGHT_BOSS, FRIEND_SEND_AND_RECEIVE,
                FRIEND_SMASH, SMASH_HELP_FIGHT_BOSS, FRIEND_LIST_NEW);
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

        UserFriendDataEntity userFriendDataEntity = getUserFriendData(mUser);
        if (userFriendDataEntity != null) {
            this.userFriendData = userFriendDataEntity;
            listFriends = getListFriends();
            checkSizeOfFriends();
            try {
                switch (actionId) {
                    case FRIEND_STATUS:
                        status();
                        break;
                    case FRIEND_LIST:
                        getFriendList();
                        break;
                    case FRIEND_LIST_NEW:
                        getFriendListNew();
                        break;
                    case FRIEND_LIST_REQ:
                        getFriendRequest();
                        break;
                    case FRIEND_RECOMMENDED:
                        recommendFriend();
                        break;
                    case FRIEND_APPLY:
                        applyFriend();
                        break;
                    case FRIEND_DELETE:
                        deleteFriend();
                        break;
                    case FRIEND_REP_APPLY:
                        repApply();
                        break;
                    case FRIEND_SEND_MAIL:
                        sendMail();
                        break;
                    case FRIEND_FIGHT_FRIEND:
                        friendlyFight();
                        break;
                    case FRIEND_SCOUT_STATUS:
                        scoutStatus();
                        break;
                    case FRIEND_GET_SCOUT:
                        getScout();
                        break;
                    case FRIEND_FIGHT_BOSS:
                        fightBoss();
                        break;
                    case FRIEND_HELP_FIGHT_BOSS:
                        helpFightBoss();
                        break;
                    case FRIEND_SEND_FRIENDSHIP:
                        sendFriendship();
                        break;
                    case FRIEND_RECEIVED_FRIENDSHIP:
                        receivedFriendship();
                        break;
                    case FRIEND_SEND_AND_RECEIVE:
                        sendAndReceiveAll();
                        break;
                    case FRIEND_SMASH:
                        smashBoss();
                        break;
                    case SMASH_HELP_FIGHT_BOSS:
                        smashHelpFightBoss();
                        break;
                }
            } catch (Exception ex) {
                Logs.error(ex);
            }
        }
    }

    //region Handler
    void status() {
        Pbmethod.CommonVector.Builder builder = Pbmethod.CommonVector.newBuilder();
        int stamina = userFriendData.getTotalStamina();
        if (stamina != userFriendData.getStamina()) {
            userFriendData.setStamina(stamina);
            userFriendData.setTimeIncStamina(System.currentTimeMillis());
            boolean isOk = userFriendData.updateStamina();
            if (!isOk) {
                addErrResponse();
                return;
            }
        }
        //
        UserMaterialEntity userHeart = mUser.getResources().getMaterial(MaterialType.HEART);
        long numbHeart = 0;
        if (userHeart != null)
            numbHeart = userHeart.getNumber();
        //
        long timeCountdownStamina = stamina == CfgFriend.config.limitedAtkBoss ? 0 : userFriendData.getCountdownStamina();
        //
        int haveScout = 0;
        if (userFriendData.getCountdownRefreshScout() <= 0) { //  && userFriendData.getInfoBoss() == null
            haveScout = 1;
        }

        builder.addALong(numbHeart).addALong(CfgFriend.config.limitedFriend).addALong(stamina).addALong(CfgFriend.config.limitedAtkBoss).addALong(timeCountdownStamina).addALong(DateTime.getMSHour(CfgFriend.config.timeIncStamina) / 1000)
                .addALong(dbGetListReqApply().size() > 0 ? 1 : 0).addALong(haveScout);
        //
        BattleTeam battleTeams = UserTeam.getBattleTeam(mUser.getUser().getId(), TeamType.ARENA_CRYSTAL_DEF);
        if (battleTeams != null) {
            for (HeroInfoEntity hero : battleTeams.getAHero()) {
                if (hero != null)
                    builder.addALong(hero.id);
                else
                    builder.addALong(0);
            }
        } else {
            int[] arrHeroDef = new int[12];
            Arrays.fill(arrHeroDef, 0);
            for (int value : arrHeroDef) {
                builder.addALong(value);
            }
        }

//        debug("friend_status====>" + builder);
        addResponse(FRIEND_STATUS, builder.build());
    }

    void getFriendList() {
        List<Integer> aFriendId = new ArrayList<>();
        for (int i = listFriends.size() - 1; i >= 0; i--) {
            UserFriendRelationshipEntity relationshipEntity = listFriends.get(i);
            int friendId = relationshipEntity.getUserId1() == user.getId() ? relationshipEntity.getUserId2() : relationshipEntity.getUserId1();
            if (!aFriendId.contains(friendId)) aFriendId.add(friendId);
            else {
                listFriends.remove(i);
                DBJPA.delete("user_friend_relationship", "user_id1", relationshipEntity.getUserId1(), "user_id2", relationshipEntity.getUserId2());
            }
        }
        if (user.getNumberFriend() != listFriends.size()) {
            user.setNumberFriend(listFriends.size());
            DBJPA.update("user", Arrays.asList("number_friend", listFriends.size()), Arrays.asList("id", user.getId()));
        }
        // Check su kien 7 ngay
        if (mUser.getUData().getUInt().getValue(UserInt.EVENT_MAKE_FRIEND) < listFriends.size()) {
            mUser.getUData().getUInt().setValue(UserInt.EVENT_MAKE_FRIEND, listFriends.size());
            mUser.getUData().getUInt().update(mUser.getUser().getId());
            EventMonitor.getInstance().addDropItem(user.getId(), EventType.MAKE_FRIEND, listFriends.size());
        }

        List<UserEntity> aFriendUserEntity = new UserDAO().getListUser(aFriendId);
        List<UserFriendDataEntity> aUserFriendData = dbGetListUserFriendData(aFriendId);

        Pbmethod.PbListUser.Builder builder = Pbmethod.PbListUser.newBuilder();
        listFriends.forEach(friendRelationship -> {
            int friendId = friendRelationship.getUserId1() == user.getId() ? friendRelationship.getUserId2() : friendRelationship.getUserId1();
            UserEntity userEntity = aFriendUserEntity.stream().filter(user -> user.getId() == friendId).findFirst().orElse(null);
            UserFriendDataEntity friendData = aUserFriendData.stream().filter(data -> data.getUserId() == friendId).findFirst().orElse(null);
            if (userEntity != null & friendData != null) {
                int statusReceiveHeart = friendRelationship.getStatusReceiveHeart(mUser.getUser().getId());
                int statusSendHeart = friendRelationship.getStatusGiveHeart(mUser.getUser().getId());
                if (hasCacheSend(user.getId(), friendId)) statusSendHeart = CfgFriend.STT_DISABLE_GIVE;
                if (hasCacheReceive(user.getId(), friendId)) statusReceiveHeart = CfgFriend.STT_NO_RECEIVE;
                CommonVector.Builder cmm = CommonVector.newBuilder().addALong(statusReceiveHeart).addALong(statusSendHeart).addALong(userEntity.getTimeLastLogin());

                // team def
                Pbmethod.PbUser.Builder pbUser = userEntity.toProto().toBuilder();
                BattleTeam.toPbUserProto(pbUser, UserTeam.getBattleTeam(friendId, TeamType.ARENA_CRYSTAL_DEF));

                // fake
                // team def
                UserTeamEntity teamEntity = UserTeam.getTeam(friendId, TeamType.ARENA_CRYSTAL_DEF);
                if (teamEntity != null) {
                    BattleTeam battleTeams = gson.fromJson(teamEntity.getData(), BattleTeam.class);
                    for (HeroInfoEntity hero : battleTeams.getAHero()) {
                        if (hero != null)
                            cmm.addALong(hero.heroId).addALong(hero.level);
                        else
                            cmm.addAllALong(Arrays.asList(0L, 0L));
                    }
                    // power
                    cmm.addALong(teamEntity.getPower());
                } else {
                    int[] arrHeroDef = new int[12];
                    Arrays.fill(arrHeroDef, 0);
                    for (int value : arrHeroDef) {
                        cmm.addALong(value);
                    }
                    // power
                    cmm.addALong(0);
                }
                // end fake

                // boss
                ScoutBossObject scoutBossObject = dbGetUserFriendData(friendId).getInfoBoss();
                if (scoutBossObject != null && !scoutBossObject.bossDie()) {
                    cmm.addALong(CfgFriend.getLimitLevelAtkBoss(userEntity.getLevel()));
                    for (int index = 0; index < scoutBossObject.idBoss.size(); index++) {
                        cmm.addALong(scoutBossObject.idBoss.get(index)).addALong(scoutBossObject.levelBoss.get(index))
                                .addALong(scoutBossObject.currHp.get(index)).addALong(scoutBossObject.hp.get(index));
                    }
                }

                //
                pbUser.setInfo(cmm);
                if (scoutBossObject != null && !scoutBossObject.bossDie()) {
                    builder.addAUser(0, pbUser);
                } else builder.addAUser(pbUser);
            }
        });

        addResponse(FRIEND_LIST, builder.build());
    }

    void getFriendListNew() {
        List<Integer> aFriendId = new ArrayList<>();
        for (int i = listFriends.size() - 1; i >= 0; i--) {
            UserFriendRelationshipEntity relationshipEntity = listFriends.get(i);
            int friendId = relationshipEntity.getUserId1() == user.getId() ? relationshipEntity.getUserId2() : relationshipEntity.getUserId1();
            if (!aFriendId.contains(friendId)) aFriendId.add(friendId);
            else {
                listFriends.remove(i);
                DBJPA.delete("user_friend_relationship", "user_id1", relationshipEntity.getUserId1(), "user_id2", relationshipEntity.getUserId2());
            }
        }
        if (user.getNumberFriend() != listFriends.size()) {
            user.setNumberFriend(listFriends.size());
            DBJPA.update("user", Arrays.asList("number_friend", listFriends.size()), Arrays.asList("id", user.getId()));
        }
        // Check su kien 7 ngay
        if (mUser.getUData().getUInt().getValue(UserInt.EVENT_MAKE_FRIEND) < listFriends.size()) {
            mUser.getUData().getUInt().setValue(UserInt.EVENT_MAKE_FRIEND, listFriends.size());
            mUser.getUData().getUInt().update(mUser.getUser().getId());
            EventMonitor.getInstance().addDropItem(user.getId(), EventType.MAKE_FRIEND, listFriends.size());
        }

        List<UserEntity> aFriendUserEntity = new UserDAO().getListUser(aFriendId);
        List<UserFriendDataEntity> aUserFriendData = dbGetListUserFriendData(aFriendId);

        Pbmethod.PbListUser.Builder builder = Pbmethod.PbListUser.newBuilder();
        listFriends.forEach(friendRelationship -> {
            int friendId = friendRelationship.getUserId1() == user.getId() ? friendRelationship.getUserId2() : friendRelationship.getUserId1();
            UserEntity userEntity = aFriendUserEntity.stream().filter(user -> user.getId() == friendId).findFirst().orElse(null);
            UserFriendDataEntity friendData = aUserFriendData.stream().filter(data -> data.getUserId() == friendId).findFirst().orElse(null);
            if (userEntity != null & friendData != null) {
                int statusReceiveHeart = friendRelationship.getStatusReceiveHeart(mUser.getUser().getId());
                int statusSendHeart = friendRelationship.getStatusGiveHeart(mUser.getUser().getId());
                if (hasCacheSend(user.getId(), friendId)) statusSendHeart = CfgFriend.STT_DISABLE_GIVE;
                if (hasCacheReceive(user.getId(), friendId)) statusReceiveHeart = CfgFriend.STT_NO_RECEIVE;
                CommonVector.Builder cmm = CommonVector.newBuilder().addALong(statusReceiveHeart).addALong(statusSendHeart)
                        .addALong(userEntity.getTimeLastLogin()).addALong(CfgFriend.getLimitLevelAtkBoss(userEntity.getLevel()));

                // team def
                Pbmethod.PbUser.Builder pbUser = userEntity.toProto().toBuilder();
                BattleTeam.toPbUserProto(pbUser, UserTeam.getBattleTeam(friendId, TeamType.ARENA_CRYSTAL_DEF));

//                // fake
//                // team def
//                UserTeamEntity teamEntity = UserTeam.getTeam(friendId, TeamType.ARENA_CRYSTAL_DEF);
//                if (teamEntity != null) {
//                    BattleTeam battleTeams = gson.fromJson(teamEntity.getData(), BattleTeam.class);
//                    for (HeroInfoEntity hero : battleTeams.getAHero()) {
//                        if (hero != null)
//                            cmm.addALong(hero.heroId).addALong(hero.level);
//                        else
//                            cmm.addAllALong(Arrays.asList(0L, 0L));
//                    }
//                    // power
//                    cmm.addALong(teamEntity.getPower());
//                } else {
//                    int[] arrHeroDef = new int[12];
//                    Arrays.fill(arrHeroDef, 0);
//                    for (int value : arrHeroDef) {
//                        cmm.addALong(value);
//                    }
//                    // power
//                    cmm.addALong(0);
//                }
//                // end fake

                // boss
                ScoutBossObject scoutBossObject = dbGetUserFriendData(friendId).getInfoBoss();
                if (scoutBossObject != null && !scoutBossObject.bossDie()) {
                    for (int index = 0; index < scoutBossObject.idBoss.size(); index++) {
                        cmm.addALong(scoutBossObject.idBoss.get(index)).addALong(scoutBossObject.levelBoss.get(index))
                                .addALong(scoutBossObject.currHp.get(index)).addALong(scoutBossObject.hp.get(index));
                    }
                }

                //
                pbUser.setInfo(cmm);
                if (scoutBossObject != null && !scoutBossObject.bossDie()) {
                    builder.addAUser(0, pbUser);
                } else builder.addAUser(pbUser);
            }
        });

        addResponse(FRIEND_LIST_NEW, builder.build());
    }

    void getFriendRequest() {
        Pbmethod.PbListUser.Builder builder = Pbmethod.PbListUser.newBuilder();
        List<UserFriendRelationshipEntity> lstRequestAdd = dbGetListReqApply();

        for (int i = 0; i < lstRequestAdd.size(); i++) {
            UserEntity userEntity = UserOnline.getDbUser(lstRequestAdd.get(i).getUserId1());
            if (userEntity != null) {
                builder.addAUser(userEntity.toProto());
            }
        }

        addResponse(FRIEND_LIST_REQ, builder.build());
    }

    void applyFriend() {
        Pbmethod.CommonVector comm = CommonProto.parseCommonVector(requestData);
        int friendId = (int) comm.getALong(0);

        UserEntity userEntity = UserOnline.getDbUser(friendId);
        if (userEntity == null || userEntity.getServer() < 4) {
            addErrResponse(getLang(Lang.auth_user_not_exist));
            return;
        } else {
            if (!CfgFriend.FRIEND_GLOBAL) {
                if (userEntity.getServer() != mUser.getUser().getServer()) {
                    addErrResponse(getLang(Lang.friend_not_same_server));
                    return;
                }
            } else {
//                if (userEntity.getServer() <= 3 && mUser.getUser().getServer() > 3) {
//                    addErrResponse("Không tìm thấy người chơi này");
//                    return;
//                } else if (userEntity.getServer() > 3 && mUser.getUser().getServer() <= 3) {
//                    addErrResponse("Không tìm thấy người chơi này");
//                    return;
//                }
            }
        }

        if (listFriends.size() >= CfgFriend.config.limitedFriend) {
            addErrResponse(getLang(Lang.max_number_friend));
            return;
        }
        List<UserFriendRelationshipEntity> otherFriendList = dbGetListFriends(friendId);
        if (otherFriendList != null && otherFriendList.size() >= CfgFriend.config.limitedFriend) {
            addErrResponse(getLang(Lang.max_number_friend));
            return;
        }

        for (UserFriendRelationshipEntity friend : listFriends) {
            if (friend.getUserId1() == friendId || friend.getUserId2() == friendId) {
                addErrResponse(getLang(Lang.friend_already_be));
                return;
            }
        }

        List<UserFriendRelationshipEntity> lstRequestAdd = dbGetAllListReqApply();
        for (int i = 0; i < lstRequestAdd.size(); i++) {
            // neu minh da gui loi moi ket ban
            if (lstRequestAdd.get(i).getUserId2() == friendId) {
                addErrResponse(getLang(Lang.request_add_friend_success));
                return;
            } else if (lstRequestAdd.get(i).getUserId1() == friendId) { // neu ban minh da gui loi moi ket ban
                addErrResponse(getLang(Lang.player_was_applied));
                return;
            }
        }

        // set notify to friend
        MyUser userFriend = UserOnline.getMyUserFromUsername(userEntity.getUsername());
        if (userFriend != null) {
            if (userFriend.getUData().getFriendNotify() != 1) {
                userFriend.getUData().setFriendNotify(1);
                userFriend.getUData().update("friend_notify", 1);
            }
        } else {
            UserDataEntity userDataEntity = dbGetUserData(friendId);
            if (userDataEntity != null) {
                userDataEntity.setFriendNotify(1);
                boolean updateUserData = userDataEntity.update("friend_notify", 1);
                if (!updateUserData) {
                    addErrResponse();
                    return;
                }
            }
        }
        //
        UserFriendRelationshipEntity userFriendEntity = new UserFriendRelationshipEntity(mUser.getUser().getId(), friendId, STATUS_REQ);
        boolean isOk = DBJPA.save(userFriendEntity);
        if (isOk) {
            CommonVector.Builder builder = CommonVector.newBuilder();
            builder.addALong(friendId);
            addResponse(FRIEND_APPLY, builder.build());
            addErrResponse(getLang(Lang.request_add_friend_success));
        } else addErrResponse();
    }

    void repApply() {
        Pbmethod.CommonVector comm = CommonProto.parseCommonVector(requestData);
        Pbmethod.CommonVector.Builder builder = Pbmethod.CommonVector.newBuilder();

        if (comm.getALongCount() == 2) { // tra loi ket ban
            int friendId = (int) comm.getALong(0);
            int answer = (int) comm.getALong(1);
            boolean isOk = answer > 0 ? true : false;

            UserFriendRelationshipEntity userFriendEntity = dbGetUserApply(friendId);

            if (userFriendEntity != null) {
                if (isOk) {
                    if (listFriends.size() >= CfgFriend.config.limitedFriend) {
                        addErrResponse(getLang(Lang.max_number_friend));
                        return;
                    }
                    //
                    List<UserFriendRelationshipEntity> otherFriendList = dbGetListFriends(friendId);
                    if (otherFriendList != null && otherFriendList.size() >= CfgFriend.config.limitedFriend) {
                        addErrResponse(getLang(Lang.max_number_friend));
                        return;
                    }
                    //
                    for (UserFriendRelationshipEntity friend : listFriends) {
                        if (friend.getUserId2() == friendId || friend.getUserId1() == friendId) {
                            DBJPA.delete("user_friend_relationship", "user_id1", friend.getUserId1(), "user_id2", friend.getUserId2());
                            addErrResponse(getLang(Lang.friend_already_be));
                            return;
                        }
                    }
                    //
                    userFriendEntity.setRelationship(STATUS_IS_FRIEND);
                    userFriendEntity.setTimeCreated(System.currentTimeMillis());
                    boolean isDone = userFriendEntity.update();
                    if (isDone) {
                        listFriends.add(userFriendEntity);
                        if (mUser.getUData().getUInt().getValue(UserInt.EVENT_MAKE_FRIEND) < listFriends.size()) {
                            mUser.getUData().getUInt().setValue(UserInt.EVENT_MAKE_FRIEND, listFriends.size());
                            mUser.getUData().getUInt().update(mUser.getUser().getId());
                            EventMonitor.getInstance().addDropItem(user.getId(), EventType.MAKE_FRIEND, listFriends.size());
                        }
                    } else addErrResponse();
                } else {
                    boolean isDone = userFriendEntity.deleteFriend();
                    if (!isDone) {
                        addErrResponse();
                        return;
                    }
                }
                builder.addALong(friendId).addALong(answer);
            } else addErrResponse();
        } else { // tu choi tat ca loi moi
            List<Object> listUserReq = new ArrayList<>();
            for (int i = 0; i < comm.getALongCount(); i++) {
                listUserReq.add(comm.getALong(i));
                i += 1;
            }
            builder.addAllALong(comm.getALongList());

            boolean deleteDone = listUserReq.isEmpty() ? true : DBJPA.deleteIn("user_friend_relationship", "user_id1", listUserReq, "user_id2", mUser.getUser().getId());
            if (!deleteDone) {
                addErrResponse();
                return;
            }
        }

        if (dbGetListReqApply().size() == 0) {
            if (mUser.getUData().getFriendNotify() != 0) {
                mUser.getUData().setFriendNotify(0);
                mUser.getUData().update("friend_notify", 0);
            }
        }
        debug("rep_apply===>" + builder);
        addResponse(FRIEND_REP_APPLY, builder.build());
    }

    void deleteFriend() {
        Pbmethod.CommonVector comm = CommonProto.parseCommonVector(requestData);
        int friendId = (int) comm.getALong(0);
        UserFriendRelationshipEntity userFriendEntity = dbGetFriendRelationship(friendId);
        //
        if (userFriendEntity == null) {
            addErrResponse(getLang(Lang.no_friend_in_list));
            return;
        }

        boolean isdone = userFriendEntity.deleteFriend();
        if (!isdone) {
            addErrResponse();
            return;
        } else {
            listFriends.remove(userFriendEntity);
            Pbmethod.CommonVector.Builder builder = Pbmethod.CommonVector.newBuilder();
            builder.addALong(friendId);
            debug("delete_friend_" + friendId);
            addResponse(FRIEND_DELETE, builder.build());
        }
    }

    void friendlyFight() {
        Pbmethod.CommonVector comm = CommonProto.parseCommonVector(requestData);
        int friendId = (int) comm.getALong(0);

        List<Long> heroIds = comm.getALongList().subList(1, comm.getALongCount());

        if (heroIds.size() != BattleConfig.TEAM_INPUT) {
            addErrResponse(getLang(Lang.err_team_invalid));
            return;
        }
        //
        BattleTeam myTeam = BattleTeam.getInstance(mUser, heroIds);

        // get team friend
        BattleTeam def = UserTeam.getBattleTeam(friendId, TeamType.ARENA_CRYSTAL_DEF);
        if (def == null) def = UserTeam.getBattleTeam(friendId, TeamType.CAMPAIGN);

        if (def == null) {
            addErrResponse();
            return;
        }
        BattleResultEntity battleResult = BattleUtil.battle(BattleType.PVP, myTeam.getAHero(), myTeam.getAPet(), def.getAHero(), def.getAPet());

        UserEntity oppUser = UserOnline.getDbUser(friendId);

        if (oppUser == null) {
            addErrResponse();
            return;
        }
        String title = Lang.getTitle("title_friendly_fight");
//        String title = Lang.instance().isVi() ? "Giao hữu với " : "Fight with ";

        Pbmethod.PbListBattleResult.Builder battleBuilder = battleResult.toProto(mUser.getUser(), oppUser, title + oppUser.getName());
        addResponse(FRIEND_FIGHT_FRIEND, battleBuilder.build());
    }

    void sendMail() {
        Pbmethod.CommonVector comm = CommonProto.parseCommonVector(requestData);
        int friendId = (int) comm.getALong(0);
        String content = comm.getAString(0);
        content = CfgChat.replaceInvalidWord(content);
        if (dbAddMailToFriend(friendId, content)) {
            addErrResponse(getLang(Lang.send_mail_successful));
            addResponse(null);
        } else addErrResponse();
    }

    void recommendFriend() {
        List<UserEntity> lstUserRandom = dbGetRandomUser();
        Pbmethod.PbListUser.Builder builder = Pbmethod.PbListUser.newBuilder();
        for (int i = 0; i < lstUserRandom.size(); i++) {
            if (lstUserRandom.get(i).getId() == user.getId())
                continue;

            for (UserFriendRelationshipEntity friend : listFriends) {
                if (friend.getUserId1() == lstUserRandom.get(i).getId() || friend.getUserId2() == lstUserRandom.get(i).getId()) {
                    continue;
                }
            }

            builder.addAUser(lstUserRandom.get(i).toProto());
            if (builder.getAUserCount() >= 15)
                break;
        }

        addResponse(FRIEND_RECOMMENDED, builder.build());
    }

    void scoutStatus() {
        Pbmethod.ListCommonVector.Builder builder = Pbmethod.ListCommonVector.newBuilder();
        if (user.getLevel() < CfgLimitFunction.config.level.bossFriend) {
            addErrResponse(String.format(getLang(Lang.user_function_level_required), CfgLimitFunction.config.level.bossFriend));
            return;
        }

        ScoutBossObject scoutBossObject = userFriendData.getInfoBoss();
        if (scoutBossObject != null) {
            //
            Pbmethod.CommonVector.Builder commBoss = Pbmethod.CommonVector.newBuilder();

            {
                int stamina = userFriendData.getTotalStamina();
                commBoss.addALong(stamina).addALong(CfgFriend.getLimitLevelAtkBoss(user.getLevel()));
            }

            for (int i = 0; i < scoutBossObject.idBoss.size(); i++) {
                commBoss.addALong(scoutBossObject.idBoss.get(i)).addALong(scoutBossObject.levelBoss.get(i)).
                        addALong(scoutBossObject.bossDie() ? 0 : scoutBossObject.currHp.get(i)).addALong(scoutBossObject.hp.get(i));
            }
            builder.addAVector(commBoss);
            //
            builder.addAVector(Pbmethod.CommonVector.newBuilder().addAllALong(scoutBossObject.bonus));
        } else {
            builder.addAVector(Pbmethod.CommonVector.newBuilder().addALong(userFriendData.getCountdownRefreshScout()));
        }

        debug("scout_status====>" + builder);
        addResponse(FRIEND_SCOUT_STATUS, builder.build());
    }

    void getScout() {
        Pbmethod.CommonVector.Builder builder = Pbmethod.CommonVector.newBuilder();
        JsonArray bonus = new JsonArray();
        if (userFriendData.getCountdownRefreshScout() > 0) {
            addErrResponse(getLang(Lang.err_not_time));
            return;
        }
        ScoutBossObject scoutBossObject = userFriendData.getInfoBoss();
        if (scoutBossObject != null) {
            bonus.addAll(GsonUtil.parseFromListLong(scoutBossObject.bonus));
            userFriendData.setTimeRefreshScout(0);
            userFriendData.setBoss("");
            //
            boolean isOk = userFriendData.update();
            if (isOk) {
                List<Long> lstResult = Bonus.receiveListItem(mUser, bonus, "get_scout");
                if (lstResult.isEmpty()) {
                    addErrResponse();
                    return;
                }
                builder.addAllALong(lstResult);
                addResponse(FRIEND_GET_SCOUT, builder.build());
                scoutStatus();
                return;
            } else {
                addErrResponse();

                return;
            }
        }

        //
        int rand = CfgFriend.getRandomScout();
        //fake
//        if (user.getId() == 7) rand = CfgFriend.SCOUT_BOSS;
//        if (CfgServer.isTestServer()) rand = CfgFriend.SCOUT_BOSS; // Set auto ra boss để test
        //
        if (rand == CfgFriend.SCOUT_BOSS) {
            scoutBossObject = new ScoutBossObject();
            scoutBossObject.idBoss = CfgFriend.getTeamMonster(mUser.getUser().getLevel());
            for (int i = 0; i < scoutBossObject.idBoss.size(); i++) {
                if (scoutBossObject.idBoss.get(i) <= 0) {
                    scoutBossObject.add(0, 0, 0);
                } else {
                    ResMonsterEntity resMonsterEntity = ResMonster.getMonster(scoutBossObject.idBoss.get(i)).get(MonsterType.FRIEND_BOSS);
                    scoutBossObject.add(resMonsterEntity.getLevelShow(), resMonsterEntity.getPoint().get(Point.HP), resMonsterEntity.getPoint().get(Point.HP));
                }
            }
            //
            scoutBossObject.bonus.addAll(CfgFriend.getRewardFinal(mUser.getUser().getLevel()));
            userFriendData.setBoss(gson.toJson(scoutBossObject));
            boolean updateData = userFriendData.updateBoss();
            if (updateData) {
                CfgChallenge.addChallenge(mUser, ChallengeType.SEARCH_MARAUDERS);
                addResponse(null);
                scoutStatus();
            } else {
                addErrResponse();
                return;
            }
        } else if (rand == CfgFriend.SCOUT_NORMAL) {
            bonus.addAll(GsonUtil.parseFromListLong(CfgFriend.getRewardScout(mUser.getUser().getLevel())));
            userFriendData.setTimeRefreshScout(System.currentTimeMillis());
            //
            boolean isOk = userFriendData.updateTimeRefreshScout();
            if (isOk) {
                List<Long> lstResult = Bonus.receiveListItem(mUser, bonus, "get_scout");
                if (lstResult.isEmpty()) {
                    addErrResponse();
                    return;
                }
                builder.addAllALong(lstResult);
                addResponse(FRIEND_GET_SCOUT, builder.build());
                scoutStatus();
            } else {
                addErrResponse();
                return;
            }
        }
        int saveUserId = rand == CfgFriend.SCOUT_BOSS ? user.getId() : 0;
//        CompletableFuture.runAsync(() -> DBJPA.rawSQL(DBHelper.sqlRandScout(saveUserId, 0, 1)));
    }

    void fightBoss() {
        if (user.getLevel() < CfgLimitFunction.config.level.bossFriend) {
            addErrResponse(String.format(getLang(Lang.user_function_level_required), CfgLimitFunction.config.level.bossFriend));
            return;
        }
        //
        Pbmethod.CommonVector comm = CommonProto.parseCommonVector(requestData);
        List<Long> heroIds = comm.getALongList();

        if (heroIds.size() != BattleConfig.TEAM_INPUT) {
            addErrResponse(getLang(Lang.select_one_hero));
            return;
        }

        if (userFriendData.getStamina() <= 0) {
            addErrResponse(getLang(Lang.err_number_attack));
            return;
        }

        ScoutBossObject scoutBossObject = userFriendData.getInfoBoss();

        if (scoutBossObject.bossDie()) {
            addErrResponse(getLang(Lang.max_number_friend));
            return;
        }

        BattleTeam myTeam = BattleTeam.getInstance(mUser, heroIds);
        //
        ResMonsterEntity[] teamDef = getAMonster(scoutBossObject);
        //
        BattleResultEntity battleResult = BattleUtil.battle(myTeam.getAHero(), myTeam.getAPet(), teamDef, new UserPetEntity[]{});

        String title = Lang.getTitle("title_boss_friend");
        Pbmethod.PbListBattleResult.Builder battleBuilder = battleResult.toProto(mUser.getUser(), title);

        // bonus
        List<List<Long>> listReward = CfgFriend.getRewardAtkBoss(mUser.getUser().getLevel());
        int rand = new Random().nextInt(listReward.size());
        for (int i = 0; i < listReward.size(); i++) {
            if (i == rand) {
                List<Long> retBonus = Bonus.receiveListItem(mUser, "reward_atk_boss", listReward.get(i));
                if (retBonus.isEmpty()) {
                    addErrResponse();
                    return;
                }
                battleBuilder.addAllABonus(retBonus);
            } else {
                battleBuilder.addAllAFakeBonus(listReward.get(i));
            }
        }
        // update info boss
        List<HeroBattleEntity> teamCreep = battleResult.getMode().getDefTeam();
        for (int i = 0; i < teamCreep.size(); i++) {
            scoutBossObject.currHp.set(i, (long) (teamCreep.get(i).point.percentHp() / 100 * scoutBossObject.hp.get(i)));
            scoutBossObject.setRevived(i, teamCreep.get(i).point.getRevived());
        }
        userFriendData.setBoss(gson.toJson(scoutBossObject));
        //
        userFriendData.setPointAtkBoss(userFriendData.getPointAtkBoss() + battleResult.getMode().totalDamageByTeam1);
        userFriendData.setStamina(userFriendData.getStamina() - 1);
        if (userFriendData.getStamina() < CfgFriend.config.limitedAtkBoss) {
            userFriendData.setTimeIncStamina(System.currentTimeMillis());
        }
        boolean isOk = userFriendData.update();
        if (isOk) {
            if (battleResult.isWin()) {
                List<Long> retBonus = Bonus.receiveListItem(mUser, "reward_kill_boss", CfgFriend.getRewardKillBoss(mUser.getUser().getLevel()));
                if (retBonus.isEmpty()) {
                    addErrResponse();
                    return;
                }
                battleBuilder.addAllABonus(retBonus);
//                CompletableFuture.runAsync(() -> DBJPA.rawSQL(DBHelper.sqlRandScout(user.getId(), 1, 0)));
            }
            addResponse(battleBuilder.build());
            UserTeam.saveOrUpdateUserTeam(user, TeamType.FRIEND, myTeam, battleResult.atkPower);
        } else addErrResponse();
    }

    void helpFightBoss() {
        if (user.getLevel() < CfgLimitFunction.config.level.bossFriend) {
            addErrResponse(String.format(getLang(Lang.user_function_level_required), CfgLimitFunction.config.level.bossFriend));
            return;
        }
        if (!userFriendData.couldHelpBoss()) {
            addErrResponse(getLang(Lang.friend_max_help_boss_daily));
            return;
        }
        //
        Pbmethod.CommonVector comm = CommonProto.parseCommonVector(requestData);
        int friendId = (int) comm.getALong(0);

        if (!checkIsFriend(friendId)) {
            addErrResponse(getLang(Lang.no_friend_in_list));
            return;
        }
        //
        UserEntity userEntity = UserOnline.getDbUser(friendId);
        if (user.getLevel() > CfgFriend.getLimitLevelAtkBoss(userEntity.getLevel())) {
            addErrResponse(String.format(getLang(Lang.require_level_fight_boss), CfgFriend.getLimitLevelAtkBoss(userEntity.getLevel())));
            return;
        }
        //
        UserFriendDataEntity userFriendDataEntity = dbGetUserFriendData(friendId);
        ScoutBossObject scoutBossObject = userFriendDataEntity.getInfoBoss();
        if (scoutBossObject == null) {
            addErrResponse();
            return;
        }
        if (scoutBossObject.bossDie()) {
            addErrResponse(getLang(Lang.friend_boss_die));
            return;
        }

        List<Long> heroIds = comm.getALongList().subList(1, comm.getALongCount());

        if (heroIds.size() != BattleConfig.TEAM_INPUT) {
            addErrResponse(getLang(Lang.select_one_hero));
            return;
        }

        if (userFriendData.getStamina() <= 0) {
            addErrResponse(getLang(Lang.err_number_attack));
            return;
        }

        BattleTeam myTeam = BattleTeam.getInstance(mUser, heroIds);
        ResMonsterEntity[] teamDef = getAMonster(scoutBossObject);
//        debug("teamDef>>>" + teamDef.length);
        //
        BattleResultEntity battleResult = BattleUtil.battle(myTeam.getAHero(), myTeam.getAPet(), teamDef, new UserPetEntity[]{});
        String title = Lang.getTitle("title_boss_friend_help");
        Pbmethod.PbListBattleResult.Builder battleBuilder = battleResult.toProto(mUser.getUser(), title);
        UserTeam.saveOrUpdateUserTeam(user, TeamType.FRIEND, myTeam, battleResult.atkPower);

        //bonus
        List<List<Long>> listReward = CfgFriend.getRewardAtkBoss(mUser.getUser().getLevel());
        int rand = new Random().nextInt(listReward.size());
        for (int i = 0; i < listReward.size(); i++) {
            if (i == rand) {
                List<Long> retBonus = Bonus.receiveListItem(mUser, "reward_atk_boss", listReward.get(i));
                if (retBonus.isEmpty()) {
                    addErrResponse();
                    return;
                }
                battleBuilder.addAllABonus(retBonus);
            } else {
                battleBuilder.addAllAFakeBonus(listReward.get(i));
            }
        }
        if (battleResult.isWin()) {
            List<Long> retBonus = Bonus.receiveListItem(mUser, "reward_kill_boss", CfgFriend.getRewardKillBoss(mUser.getUser().getLevel()));
            if (retBonus.isEmpty()) {
                addErrResponse();
                return;
            }
            battleBuilder.addAllABonus(retBonus);
            userFriendDataEntity.addHelpBoss();
        }
        // update info boss

        List<HeroBattleEntity> teamCreep = battleResult.getMode().getDefTeam();
        for (int i = 0; i < teamCreep.size(); i++) {
            scoutBossObject.currHp.set(i, (long) (teamCreep.get(i).point.percentHp() / 100 * scoutBossObject.hp.get(i)));
            scoutBossObject.setRevived(i, teamCreep.get(i).point.getRevived());
        }
        userFriendDataEntity.setBoss(gson.toJson(scoutBossObject));
        boolean dataFriendUpdate = userFriendDataEntity.updateBoss();
        if (!dataFriendUpdate) {
            addErrResponse();
            return;
        }
        //
        userFriendData.setStamina(userFriendData.getStamina() - 1);
//        System.out.println("stamina===>" + userFriendData.getStamina());
        if (userFriendData.getStamina() < CfgFriend.config.limitedAtkBoss) {
            userFriendData.setTimeIncStamina(System.currentTimeMillis());
        }

        boolean isOk = userFriendData.update();
        if (isOk) {
            addResponse(battleBuilder.build());
            if (battleResult.isWin())
//                CompletableFuture.runAsync(() -> DBJPA.rawSQL(DBHelper.sqlRandScout(user.getId(), 1, 0)));
                getFriendListNew();
        } else addErrResponse();
    }

    void sendFriendship() {
        Pbmethod.CommonVector comm = CommonProto.parseCommonVector(requestData);
        int friendId = (int) comm.getALong(0);
        long currDay = Calendar.getInstance().get(Calendar.YEAR) + Calendar.getInstance().get(Calendar.MONTH) + Calendar.getInstance().get(Calendar.DAY_OF_YEAR);

        if (!checkIsFriend(friendId)) {
            addErrResponse(getLang(Lang.no_friend_in_list));
            return;
        }
        //

        for (int i = 0; i < listFriends.size(); i++) {
            UserFriendRelationshipEntity userFriendRelationshipEntity = listFriends.get(i);
            if ((userFriendRelationshipEntity.getUserId1() == user.getId() && userFriendRelationshipEntity.getUserId2() == friendId) ||
                    (userFriendRelationshipEntity.getUserId2() == user.getId() && userFriendRelationshipEntity.getUserId1() == friendId)) {

//                if (!userFriendRelationshipEntity.checkEnableSendFriendship(mUser.getUser().getId())) {
//                    addErrResponse();
//                    return;
//                }

                if (hasCacheSend(user.getId(), friendId)) {
                    addErrResponse(getLang(Lang.friend_already_send));
                    return;
                }

                userFriendRelationshipEntity.setHeartSend(mUser.getUser().getId(), 1);
                userFriendRelationshipEntity.setTimeGiveHeart(mUser.getUser().getId(), currDay);
                //
                boolean relationshipUpdate = userFriendRelationshipEntity.update();
                if (relationshipUpdate) {
                    CommonVector.Builder builder = CommonVector.newBuilder();
                    builder.addALong(friendId);
                    CfgDailyQuest.addQuest(mUser, QuestType.SEND_HEART);
                    EventMonitor.getInstance().addDropItem(user.getId(), EventType.GIVE_FRIEND_HEART);
                    addResponse(FRIEND_SEND_FRIENDSHIP, builder.build());
                    Actions.save(user, Actions.GGAME, KEY_DETAIL, "send_heart", 1, "friendId", friendId);
                    setCacheSend(user.getId(), friendId);
                } else {
                    addErrResponse();
                }
            }
        }
    }

    void receivedFriendship() {
        Pbmethod.CommonVector comm = CommonProto.parseCommonVector(requestData);
        int friendId = (int) comm.getALong(0);

        if (!checkIsFriend(friendId)) {
            addErrResponse(getLang(Lang.no_friend_in_list));
            return;
        }
        if (!userFriendData.enableReceiveFriendship()) {
            addErrResponse(getLang(Lang.friend_max_receive_heart));
            return;
        }
        //
        UserMaterialEntity userHeart = mUser.getResources().getMaterial(MaterialType.HEART);
//        if (userHeart.getNumber() >= 1000) {
//            addErrResponse(getLang(Lang.friend_max_heart));
//            return;
//        }
        //
        for (int i = 0; i < listFriends.size(); i++) {
            UserFriendRelationshipEntity userFriendRelationshipEntity = listFriends.get(i);
            if ((userFriendRelationshipEntity.getUserId1() == user.getId() && userFriendRelationshipEntity.getUserId2() == friendId) ||
                    (userFriendRelationshipEntity.getUserId2() == user.getId() && userFriendRelationshipEntity.getUserId1() == friendId)) {

                if (hasCacheReceive(user.getId(), friendId)) {
                    addErrResponse(getLang(Lang.friend_already_receive));
                    return;
                }

                userFriendRelationshipEntity.setHeartSend(friendId, 0);
                //
                boolean isOk = userFriendRelationshipEntity.update();
                if (isOk) {
                    userFriendData.addHeartReceived(1);
                    List<Long> retBonus = Bonus.receiveListItem(mUser, "heart", Bonus.viewMaterial(MaterialType.HEART, 1));
                    if (retBonus.isEmpty()) {
                        addErrResponse();
                        return;
                    }
                    CommonVector.Builder builder = CommonVector.newBuilder();
                    builder.addALong(friendId);
                    builder.addAllALong(retBonus);
                    addResponse(builder.build());
                    Actions.save(user, Actions.GGAME, KEY_DETAIL, "heartReceive", 1, "friendId", friendId);
                    setCacheReceive(user.getId(), friendId);
                } else {
                    addErrResponse();
                }
                break;
            }
        }
    }

    void sendAndReceiveAll() {
        int numbReceive = 0;
        int numberSend = 0;
        long currDay = Calendar.getInstance().get(Calendar.YEAR) + Calendar.getInstance().get(Calendar.MONTH) + Calendar.getInstance().get(Calendar.DAY_OF_YEAR);
        List<String> friendSend = new ArrayList<>();
        List<String> friendReceived = new ArrayList<>();

        // receive & send
        UserMaterialEntity userHeart = mUser.getResources().getMaterial(MaterialType.HEART);
        for (int i = 0; i < listFriends.size(); i++) {
            UserFriendRelationshipEntity userFriendRelationshipEntity = listFriends.get(i);

            int friendId = 0;
            if (listFriends.get(i).getUserId1() == user.getId()) {
                friendId = listFriends.get(i).getUserId2();
            } else {
                friendId = listFriends.get(i).getUserId1();
            }
            //receive
            boolean needUpdate = false;
            int friendshipReceive = userFriendRelationshipEntity.getHeartReceive(mUser.getUser().getId());
            if (friendshipReceive > 0 && !hasCacheReceive(user.getId(), friendId)) {
                if ((listFriends.get(i).getTimeGiveHeart(friendId) < currDay) || (currDay < listFriends.get(i).getTimeGiveHeart(friendId))) {
                    friendshipReceive = 0;
                }
//                if (userHeart.getNumber() + numbReceive < 1000) {
                numbReceive += friendshipReceive;
                userFriendRelationshipEntity.setHeartSend(friendId, 0);
                needUpdate = true;
                if (friendshipReceive > 0) friendReceived.add(String.valueOf(friendId));
//                }
//                else addErrResponse("Số rượu tối đa là 1000");
            }

            // send
            if (userFriendRelationshipEntity.getStatusGiveHeart(mUser.getUser().getId()) == CfgFriend.STT_ENABLE_GIVE
                    && !hasCacheSend(user.getId(), friendId)) {
                userFriendRelationshipEntity.setHeartSend(mUser.getUser().getId(), 1);
                userFriendRelationshipEntity.setTimeGiveHeart(mUser.getUser().getId(), currDay);
                numberSend++;
                needUpdate = true;
                friendSend.add(String.valueOf(friendId));
            }
            //
            if (needUpdate) {
                boolean isOk = userFriendRelationshipEntity.update();
                if (!isOk) {
                    addErrResponse();
                    return;
                }
            }
        }
        List<Long> retBonus = new ArrayList<>();
        if (numbReceive > 0) {
            int numbRealReceive = userFriendData.addHeartReceived(numbReceive);
            if (numbRealReceive > 0) {
                retBonus = Bonus.receiveListItem(mUser, "heart", Bonus.viewMaterial(MaterialType.HEART, numbRealReceive));
                if (retBonus.isEmpty()) {
                    addErrResponse();
                    return;
                }
                Actions.save(user, Actions.GGAME, KEY_DETAIL, "heartReceive", numbRealReceive, "friendId",
                        friendReceived.stream().collect(Collectors.joining(",")));
            }
            if (numbRealReceive < numbReceive) {
                addErrResponse(getLang(Lang.friend_max_receive_heart));
            }
        }

        CommonVector.Builder builder = CommonVector.newBuilder();
        builder.addAllALong(retBonus);
        addResponse(FRIEND_SEND_AND_RECEIVE, builder.build());
        if (numberSend > 0) {
            CfgDailyQuest.addQuest(mUser, QuestType.SEND_HEART, numberSend);
            EventMonitor.getInstance().addDropItem(user.getId(), EventType.GIVE_FRIEND_HEART, numberSend);
            Actions.save(user, Actions.GGAME, KEY_DETAIL, "heartSend", numberSend, "friendId",
                    friendSend.stream().collect(Collectors.joining(",")));
        }
        friendReceived.forEach(friendId -> setCacheReceive(user.getId(), new Integer(friendId)));
        friendSend.forEach(friendId -> setCacheSend(user.getId(), new Integer(friendId)));
    }

    void smashBoss() {
        Pbmethod.CommonVector comm = CommonProto.parseCommonVector(requestData);
        JsonArray bonus = new JsonArray();
        int numbAtk = (int) comm.getALong(0);

        if (!ValidateParam.number(this, numbAtk)) return;

        ScoutBossObject scoutBossObject = this.userFriendData.getInfoBoss();
        if (scoutBossObject == null) {
            addErrResponse();
            return;
        }
        if (scoutBossObject.bossDie()) {
            addErrResponse(getLang(Lang.friend_boss_die));
            return;
        }

        List<Long> heroIds = comm.getALongList().subList(1, comm.getALongCount());

        if (heroIds.size() != BattleConfig.TEAM_INPUT) {
            addErrResponse(getLang(Lang.select_one_hero));
            return;
        }

        int numberStamina = this.userFriendData.getStamina();
        if (numberStamina < numbAtk) {
            addErrResponse(getLang(Lang.err_number_attack));
            return;
        }

        BattleTeam myTeam = BattleTeam.getInstance(mUser, heroIds);
        //
        List<List<Long>> listReward = CfgFriend.getRewardAtkBoss(mUser.getUser().getLevel());
        for (int turn = 0; turn < numbAtk; turn++) {
            numberStamina--;
            BattleResultEntity battleResult = BattleUtil.battle(myTeam, getAMonster(scoutBossObject));
            UserTeam.saveOrUpdateUserTeam(user, TeamType.FRIEND, myTeam, battleResult.atkPower);
            // update info boss
            List<HeroBattleEntity> teamCreep = battleResult.getMode().getDefTeam();
            for (int i = 0; i < teamCreep.size(); i++) {
//                System.out.println((long) (teamCreep.get(i).point.percentHp() / 100 * scoutBossObject.hp.get(i)));
                scoutBossObject.currHp.set(i, (long) (teamCreep.get(i).point.percentHp() / 100 * scoutBossObject.hp.get(i)));
                scoutBossObject.setRevived(i, teamCreep.get(i).point.getRevived());
            }
            userFriendData.setBoss(gson.toJson(scoutBossObject));
            userFriendData.setPointAtkBoss(userFriendData.getPointAtkBoss() + battleResult.getMode().totalDamageByTeam1);
            // bonus
            int rand = new Random().nextInt(listReward.size());
            bonus.addAll(GsonUtil.parseFromListLong(listReward.get(rand)));
            if (battleResult.isWin()) {
                bonus.addAll(GsonUtil.parseFromListLong(CfgFriend.getRewardKillBoss(mUser.getUser().getLevel())));
//                CompletableFuture.runAsync(() -> DBJPA.rawSQL(DBHelper.sqlRandScout(user.getId(), 1, 0)));
                break;
            }
        }

        //
        userFriendData.setStamina(numberStamina);
        if (userFriendData.getStamina() < CfgFriend.config.limitedAtkBoss) {
            userFriendData.setTimeIncStamina(System.currentTimeMillis());
        }
        boolean isOk = userFriendData.update();
        if (isOk) {
            CommonVector.Builder builder = CommonVector.newBuilder();
            List<Long> resBonus = Bonus.receiveListItem(mUser, bonus, "smash_boss");
            if (resBonus.isEmpty()) {
                addErrResponse();
                return;
            }
            builder.addAllALong(resBonus);
            addResponse(FRIEND_SMASH, builder.build());
            status();
            scoutStatus();
        } else addErrResponse();
    }

    void smashHelpFightBoss() {
        Pbmethod.CommonVector comm = CommonProto.parseCommonVector(requestData);
        JsonArray bonus = new JsonArray();
        int friendId = (int) comm.getALong(0);
        int numbAtk = (int) comm.getALong(1);

        if (!checkIsFriend(friendId)) {
            addErrResponse(getLang(Lang.no_friend_in_list));
            return;
        }
        //
        UserEntity userEntity = UserOnline.getDbUser(friendId);
        if (user.getLevel() > CfgFriend.getLimitLevelAtkBoss(userEntity.getLevel())) {
            addErrResponse(String.format(getLang(Lang.require_level_fight_boss), CfgFriend.getLimitLevelAtkBoss(userEntity.getLevel())));
            return;
        }
        //

        UserFriendDataEntity userFriendDataEntity = dbGetUserFriendData(friendId);
        ScoutBossObject scoutBossObject = userFriendDataEntity.getInfoBoss();
        if (scoutBossObject == null) {
            addErrResponse();
            return;
        }
        if (scoutBossObject.bossDie()) {
            addErrResponse(getLang(Lang.friend_boss_die));
            return;
        }

        List<Long> heroIds = comm.getALongList().subList(2, comm.getALongCount());

        if (heroIds.size() != BattleConfig.TEAM_INPUT) {
            addErrResponse(getLang(Lang.select_one_hero));
            return;
        }

        int numberStamina = this.userFriendData.getStamina();
        if (numberStamina < numbAtk) {
            addErrResponse(getLang(Lang.err_number_attack));
            return;
        }

        BattleTeam myTeam = BattleTeam.getInstance(mUser, heroIds);
        //
        List<List<Long>> listReward = CfgFriend.getRewardAtkBoss(mUser.getUser().getLevel());
        for (int turn = 0; turn < numbAtk; turn++) {
            numberStamina--;
            BattleResultEntity battleResult = BattleUtil.battle(myTeam, getAMonster(scoutBossObject));
            UserTeam.saveOrUpdateUserTeam(user, TeamType.FRIEND, myTeam, battleResult.atkPower);
            // update info boss
            List<HeroBattleEntity> teamCreep = battleResult.getMode().getDefTeam();
            for (int i = 0; i < teamCreep.size(); i++) {
                scoutBossObject.currHp.set(i, (long) (teamCreep.get(i).point.percentHp() / 100 * scoutBossObject.hp.get(i)));
                scoutBossObject.setRevived(i, teamCreep.get(i).point.getRevived());
            }
            userFriendDataEntity.setBoss(gson.toJson(scoutBossObject));
            userFriendDataEntity.setPointAtkBoss(userFriendDataEntity.getPointAtkBoss() + battleResult.getMode().totalDamageByTeam1);
            // bonus
            int rand = new Random().nextInt(listReward.size());
            bonus.addAll(GsonUtil.parseFromListLong(listReward.get(rand)));
            if (battleResult.isWin()) {
                bonus.addAll(GsonUtil.parseFromListLong(CfgFriend.getRewardKillBoss(mUser.getUser().getLevel())));
//                CompletableFuture.runAsync(() -> DBJPA.rawSQL(DBHelper.sqlRandScout(user.getId(), 1, 0)));
                break;
            }
        }

        boolean dataFriendUpdate = userFriendDataEntity.updateBoss();
        if (!dataFriendUpdate) {
            addErrResponse();
            return;
        }
        //
        userFriendData.setStamina(numberStamina);
        if (userFriendData.getStamina() < CfgFriend.config.limitedAtkBoss) {
            userFriendData.setTimeIncStamina(System.currentTimeMillis());
        }
        boolean isOk = userFriendData.update();
        if (isOk) {
            CommonVector.Builder builder = CommonVector.newBuilder();
            List<Long> resBonus = Bonus.receiveListItem(mUser, bonus, "smash_help_fight_boss");
            if (resBonus.isEmpty()) {
                addErrResponse();
                return;
            }
            builder.addAllALong(resBonus);
            addResponse(SMASH_HELP_FIGHT_BOSS, builder.build());
            getFriendListNew();

            status();
            getFriendList();
        } else addErrResponse();
    }
    //endregion

    //region Logic
    private void checkSizeOfFriends() {
        while (listFriends.size() > CfgFriend.config.limitedFriend) {
            DBJPA.delete("user_friend_relationship", "user_id1", listFriends.get(0).getUserId1(), "user_id1", listFriends.get(0).getUserId2());
            listFriends.remove(0);
        }
    }

    private boolean hasCacheSend(int user1, int user2) {
        String key = String.format("send:%s:%s", user1, user2);
        return JCache.getInstance().getIntValue(key) != null;
    }

    private void setCacheSend(int user1, int user2) {
        String key = String.format("send:%s:%s", user1, user2);
        JCache.getInstance().setValue(key, "1", (int) DateTime.secondsUntilEndDay());
    }

    private boolean hasCacheReceive(int user1, int user2) {
        String key = String.format("receive:%s:%s", user1, user2);
        return JCache.getInstance().getIntValue(key) != null;
    }

    private void setCacheReceive(int user1, int user2) {
        String key = String.format("receive:%s:%s", user1, user2);
        JCache.getInstance().setValue(key, "1", (int) DateTime.secondsUntilEndDay());
    }

    List<UserFriendRelationshipEntity> getListFriends() {
        List<UserFriendRelationshipEntity> lstUserFriend = null;
        if (lstUserFriend == null) {
            lstUserFriend = dbGetListFriends(user.getId());
            if (lstUserFriend == null) {
                addErrResponse();
                return null;
            }
        }

        return lstUserFriend;
    }

    boolean checkIsFriend(int friendId) {
        for (int i = 0; i < listFriends.size(); i++) {
            if (listFriends.get(i).getUserId2() == friendId || listFriends.get(i).getUserId1() == friendId) {
                return true;
            }
        }
        return false;
    }

    boolean checkIsRequestAdd(int friendId) {
        List<UserFriendRelationshipEntity> lstRequestAdd = dbGetAllListReqApply();
        for (int i = 0; i < lstRequestAdd.size(); i++) {
            if (lstRequestAdd.get(i).getUserId2() == friendId) {
                return true;
            }
        }
        return false;
    }

    public UserFriendDataEntity getUserFriendData(MyUser mUser) {
        UserFriendDataEntity userFriendDataEntity = (UserFriendDataEntity) mUser.getCache().get(KEY_DATA);
        if (userFriendDataEntity == null) {
            userFriendDataEntity = dbGetUserFriendData(mUser.getUser().getId());
            if (userFriendDataEntity == null) {
                addErrResponse();
                return null;
            }
            mUser.getCache().set(KEY_DATA, userFriendDataEntity);
        }
        return userFriendDataEntity;
    }

    public ResMonsterEntity[] getAMonster(ScoutBossObject scoutBossObject) {
        ResMonsterEntity[] aMonster = new ResMonsterEntity[6];
        for (int i = 0; i < scoutBossObject.idBoss.size(); i++) {
            if (scoutBossObject.idBoss.get(i) != 0) {
                aMonster[i] = ResMonster.getMonster(scoutBossObject.idBoss.get(i)).get(MonsterType.FRIEND_BOSS);
                aMonster[i].getPoint().setStartHp(scoutBossObject.currHp.get(i));
                aMonster[i].getPoint().set(Point.REVIVED, scoutBossObject.getRevived(i));
            }
        }

        return aMonster;
    }
    //endregion

    //region DB
    boolean dbAddMailToFriend(int userId, String content) {
        return MailCreatorCache.sendMail(UserMailEntity.builder().senderId(user.getId()).userId(userId)
                .title(String.format(Lang.getTitle("title_mail_friend"), user.getName()))
                .message(content + "\n" + Lang.getTitle("content_mail_friend"))
                .build().initDefault());

//        EntityManager session = null;
//        try {
//            session = DBJPA.getEntityManager();
//
//            UserMailEntity mailEntity = new UserMailEntity();
//            mailEntity.setSenderId(user.getId());
//            mailEntity.setUserId(userId);
//            // mailEntity.setTitle(getLang(Lang.mail_from_to) + user.getName());
//            mailEntity.setTitle(String.format(Lang.getTitle("title_mail_friend"), user.getName()));
//            mailEntity.setMessage(content + "\n" + Lang.getTitle("content_mail_friend"));
////            mailEntity.setTitle(String.format("Người chơi: <color=#561D1E>%s</color>", user.getName()));
////            mailEntity.setMessage(content + "\n\n<size=20>Đây là thư được gửi từ người chơi trong game, không phải từ Admin.</size>");
//            //
//            session.getTransaction().begin();
//            session.persist(mailEntity);
//            session.getTransaction().commit();
//            return true;
//        } catch (Exception ex) {
//            Logs.error(GUtil.exToString(ex));
//        } finally {
//            closeSession(session);
//        }
//        return false;
    }

    List<UserFriendRelationshipEntity> dbGetListFriends(int userId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            List<UserFriendRelationshipEntity> lstFriends = new ArrayList<>();
            lstFriends = session.createNativeQuery("select * from user_friend_relationship where (user_id1=" + userId + " or user_id2=" + userId + ") and relationship= 1", UserFriendRelationshipEntity.class).getResultList();
            return lstFriends;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return null;
    }

    List<UserFriendRelationshipEntity> dbGetAllListReqApply() {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            List<UserFriendRelationshipEntity> lstRequest = new ArrayList<>();
            lstRequest = session.createNativeQuery("select * from user_friend_relationship where user_id1=" + user.getId() + " or user_id2=" + user.getId() + " and relationship= 0", UserFriendRelationshipEntity.class).getResultList();
            return lstRequest;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return null;
    }

    List<UserFriendRelationshipEntity> dbGetListReqApply() {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            List<UserFriendRelationshipEntity> lstRequest = new ArrayList<>();
            lstRequest = session.createNativeQuery("select * from user_friend_relationship where user_id2=" + user.getId() + " and relationship= 0 limit 10", UserFriendRelationshipEntity.class).getResultList();
            return lstRequest;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return null;
    }

    UserFriendRelationshipEntity dbGetUserApply(int userIdFriend) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            List<UserFriendRelationshipEntity> lstResult = new ArrayList<>();
            lstResult = session.createNativeQuery("select * from user_friend_relationship where user_id2=" + user.getId() + " and user_id1=" + userIdFriend, UserFriendRelationshipEntity.class).getResultList();
            if (lstResult.size() > 0)
                return lstResult.get(0);
            else
                return null;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return null;
    }

    UserFriendRelationshipEntity dbGetFriendRelationship(int userIdFriend) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            List<UserFriendRelationshipEntity> lstResult = new ArrayList<>();
            lstResult = session.createNativeQuery("select * from user_friend_relationship where (user_id2=" + user.getId() + " and user_id1=" + userIdFriend + ") or (user_id1=" + user.getId() + " and user_id2=" + userIdFriend + ")", UserFriendRelationshipEntity.class).getResultList();
            if (lstResult.size() > 0)
                return lstResult.get(0);
            else
                return null;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return null;
    }

    List<UserEntity> dbGetRandomUser() {
        return CfgFriend.getASuggestUser();
    }

    List<UserFriendDataEntity> dbGetListUserFriendData(List<Integer> aFriendId) {
        String ids = aFriendId.stream().map(value -> String.valueOf(value)).collect(Collectors.joining(","));
        if (ids.length() == 0) return new ArrayList<>();
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            return session.createNativeQuery("select * from user_friend_data where user_id in (" + ids + ")", UserFriendDataEntity.class).getResultList();
        } catch (Exception ex) {
            ex.printStackTrace();
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return new ArrayList<>();
    }

    UserFriendDataEntity dbGetUserFriendData(int userId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            List<UserFriendDataEntity> lstResult = new ArrayList<>();
            lstResult = session.createNativeQuery("select * from user_friend_data where user_id = " + userId, UserFriendDataEntity.class).getResultList();
            if (lstResult.isEmpty()) {
                UserFriendDataEntity userFriendDataEntity = new UserFriendDataEntity(userId);
                session.getTransaction().begin();
                session.persist(userFriendDataEntity);
                session.getTransaction().commit();
                return userFriendDataEntity;
            }
            return lstResult.get(0);
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return null;
    }

    UserDataEntity dbGetUserData(int userIdFriend) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            List<UserDataEntity> lstResult = new ArrayList<>();
            lstResult = session.createNativeQuery("select * from user_data where user_id = " + userIdFriend, UserDataEntity.class).getResultList();
            if (lstResult.size() > 0)
                return lstResult.get(0);
            else
                return null;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return null;
    }
    //endregion
}
