package monster.controller;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import grep.database.DBJPA;
import grep.helper.DateTime;
import grep.helper.GUtil;
import grep.helper.GsonUtil;
import grep.log.Logs;
import monster.cache.redis.JCachePubSub;
import monster.config.*;
import monster.config.lang.Lang;
import monster.config.penum.*;
import monster.dao.mapping.*;
import monster.dao.mapping.main.FeedbackEntity;
import monster.dao.mapping.main.MainUserEntity;
import monster.object.BattleTeam;
import monster.object.UserInt;
import monster.protocol.CommonProto;
import monster.service.ApiServer;
import monster.service.DBServices;
import monster.service.Services;
import monster.service.battle.common.entity.HeroInfoEntity;
import monster.service.monitor.BossMonitor;
import monster.service.monitor.ClanMonitor;
import monster.service.monitor.UserOnline;
import monster.service.resource.ResHero;
import monster.service.user.Actions;
import monster.service.user.Bonus;
import monster.service.user.UserTeam;
import net.sf.json.JSONArray;
import protocol.Pbmethod;

import javax.persistence.EntityManager;
import javax.persistence.Query;
import java.text.ParseException;
import java.util.*;
import java.util.stream.Collectors;

/**
 * User Infomation
 */
public class UserHandler extends AHandler {

    @Override
    public AHandler newInstance() {
        return new UserHandler();
    }

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(UPDATE_NAME, AVATAR_LIST, AVATAR_CHOOSE, USER_CONFIG, USER_NOTIFY, FEED_BACK,
                UPDATE_BONUS, ONLINE_BONUS_RECEIVE, USER_TEAM_INFO, TRAINING_STATUS, CONFIRM_BONUS_GIFT, HELP_VALUE);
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
                case UPDATE_NAME:
                    updateName();
                    break;
                case AVATAR_LIST:
                    avatarList();
                    break;
                case AVATAR_CHOOSE:
                    avatarChoose();
                    break;
                case USER_CONFIG:
                    userConfig();
                    break;
                case USER_NOTIFY:
                    userNotify();
                    break;
                case FEED_BACK:
                    feedback();
                    break;
                case UPDATE_BONUS:
                    updateBonus();
                    break;
                case ONLINE_BONUS_RECEIVE:
                    onlineBonusReceive();
                    break;
                case USER_TEAM_INFO:
                    userTeam();
                    break;
                case TRAINING_STATUS:
                    trainingStatus();
                    break;
                case CONFIRM_BONUS_GIFT:
                    confirmBonusGift();
                    break;
                case HELP_VALUE:
                    helpValue();
                    break;
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    //region Handler service
    private static Map<String, String> mHelp = new HashMap<>();

    void helpValue() {
        String k = CommonProto.parseCommonVector(requestData).getAString(0);
        String kCache = k + mUser.getLang().getLocale();
        if (!mHelp.containsKey(kCache)) {
            String value = DBJPA.getUniqueColumn(CfgServer.DB_MAIN + "config_help", Arrays.asList("k", k), mUser.getLang().getLocale());
            if (value == null) value = "";
            if (k.equals("client_config") && (CfgServer.isTestServer() || user.getServer() < 4)) {
                JsonObject obj = GsonUtil.parseJsonObject(value);
                obj.addProperty("hero_mastering_on", 1);
                value = obj.toString();
            }
            mHelp.put(kCache, value);
        }
        addResponse(CommonProto.getCommonVectorProto(null, Arrays.asList(k, mHelp.get(kCache))));
    }

    void trainingStatus() {
        Pbmethod.CommonVector.Builder builder = Pbmethod.CommonVector.newBuilder();
        builder.addALong(CfgTrialNew.inEvent(mUser) ? 1 : 0).addALong(CfgTrialNew.countdown(mUser));
        builder.addALong(1).addALong(CfgLabyrinth.getCountdown());
        addResponse(builder.build());
    }

    void userTeam() {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int userId = aLong.get(0).intValue(), teamId = aLong.get(1).intValue();
        UserEntity user = UserOnline.getDbUser(userId);
        TeamType teamType = TeamType.get(teamId);

        if (teamType == TeamType.ARENA_SWAP_DEF && CfgArenaSwap.getState() == CfgArenaSwap.STATE_FINAL) {
            addErrResponse(getLang(Lang.arena_formation));
            return;
        }
        if (user == null) addErrResponse(getLang(Lang.user_not_found));
        else {
            UserTeamEntity userTeam = null;

            if (teamType == TeamType.CAMPAIGN) {
                userTeam = UserTeam.getTeam(userId, TeamType.ARENA_CRYSTAL_DEF);
                if (userTeam == null) userTeam = UserTeam.getTeam(userId, teamType);
            } else userTeam = UserTeam.getTeam(userId, teamType);

            if (userTeam == null) userTeam = UserTeam.getTeam(userId, TeamType.ARENA_CRYSTAL_DEF);

            Pbmethod.PbUser.Builder pbUser = user.protoTinyUser();
            if (userTeam != null) {
                pbUser.setPower(userTeam.getPower());
                BattleTeam team = new Gson().fromJson(userTeam.getData(), BattleTeam.class);
                if (team != null && team.getAPet() != null) {
                    for (int index = 0; index < team.getAPet().length; index++) {
                        if (team.getAPet()[index] != null)
                            pbUser.addTeamPet(team.getAPet()[index].getPetId()).addTeamPet(team.getAPet()[index].getTier());
                    }
                }
                if (team != null) {
                    for (HeroInfoEntity heroEntity : team.getAHero()) {
                        if (heroEntity != null) {
                            pbUser.addTeam(heroEntity.protoTeamHero());
                        } else pbUser.addTeam(Pbmethod.PbTeamHeroInfo.newBuilder());
                    }
                } else {
                    for (int index = 0; index < 5; index++)
                        pbUser.addTeam(Pbmethod.PbTeamHeroInfo.newBuilder());
                }
            }
            addResponse(pbUser.build());
        }
    }

    void onlineBonusReceive() {
        List<Long> aBonus = CfgOnlineBonus.getBonus(mUser);
        if (aBonus.isEmpty() || aBonus.get(0) != 0) return;
        UserInt uInt = mUser.getUData().getUInt();
        int time = uInt.getValue(UserInt.ONLINE_TIME);
        int bonusIndex = uInt.getValue(UserInt.ONLINE_RECEIVE);
        uInt.setValue(UserInt.ONLINE_TIME, (int) (System.currentTimeMillis() / 1000));
        uInt.setValue(UserInt.ONLINE_RECEIVE, bonusIndex + 1);
        if (uInt.update(user.getId())) {
            aBonus.remove(0);
            aBonus = Bonus.receiveListItem(mUser, "online_" + bonusIndex, aBonus);

            addResponse(Pbmethod.CommonVector.newBuilder().addAllALong(aBonus).addALong(-1).addAllALong(CfgOnlineBonus.getBonus(mUser)).build());
        } else {
            uInt.setValue(UserInt.ONLINE_RECEIVE, bonusIndex);
            uInt.setValue(UserInt.ONLINE_TIME, time);
            addErrResponse();
        }
    }

    void updateBonus() {
        addResponse(getCommonVector((long) Bonus.BONUS_GOLD, (long) user.getGold(), 0L));
    }

    void feedback() {
        String feedback = CommonProto.parseCommonVector(requestData).getAString(0);
        if (feedback.length() < 1000) {
            if (DBJPA.save(new FeedbackEntity(user, feedback))) addResponse(null);
            else addErrResponse();
        }
    }

    void userConfig() throws ParseException {
        Pbmethod.ListCommonVector.Builder builder = Pbmethod.ListCommonVector.newBuilder();
        {
            int curHeroSlot = CfgHero.getMaxHeroSlot(mUser);
            int feeAddSlot = CfgHero.getFeeBuySlot(mUser);
            long checkInCountdown = 0;
            UserClanEntity userClan = mUser.getCache().getUserClan(this, mUser);
            if (userClan != null && !userClan.canCheckIn()) checkInCountdown = DateTime.secondsUntilEndDay();

            int maxStar = CfgHero.getMaxHeroStar(user.getServer());

            Pbmethod.CommonVector.Builder cfgBuilder = Pbmethod.CommonVector.newBuilder().addALong(200).addALong(feeAddSlot)
                    .addALong(curHeroSlot).addALong(checkInCountdown).addALong(CfgClan.config.feeCreate)
                    .addALong(CfgBrokenSpace.feeMaterial).addALong(CfgOblivion.config.price)
                    .addALong(CfgClan.config.feeChangeName)
                    .addALong(maxStar);
            if (CfgLimitFunction.config.offFunction != null)
                cfgBuilder.addAllAString(CfgLimitFunction.config.offFunction);

            cfgBuilder.addAString("bravetrial2");
//            if (CfgServer.isRealServer()) cfgBuilder.addAString("bravetrial1");
//            else cfgBuilder.addAString("bravetrial2");

            builder.addAVector(cfgBuilder);
        }
        {
            UserInt uInt = mUser.getUData().getUInt();
            builder.addAVector(Pbmethod.CommonVector.newBuilder().addALong(uInt.getValue(UserInt.HIDDEN_VIP)).build());
        }
        addResponse(builder.build());
        userNotify();
    }

    void confirmBonusGift() {
        CfgUser.removeBonusGift(user.getId());
        addResponse(null);
    }

    void userNotify() throws ParseException {
        // check bonus gift
        CfgUser.checkBonusGift(this, mUser);
//        if (CfgDungeon.isCleanId(user.getId())) {
//            DBJPA.delete("user_dungeon", "user_id", user.getId());
//        }
        // TODO check register account
        if (!mUser.getUser().isRegisterAccount()) {
            MainUserEntity mainUser = (MainUserEntity) DBJPA.getUnique(CfgServer.DB_MAIN + "user", MainUserEntity.class, "username", user.getRealUsername());
            if (mainUser != null && mainUser.isRegisterAccount()) {
                user.setRegisterAccount(true);
                DBJPA.update("user", Arrays.asList("register_account", true), Arrays.asList("id", user.getId()));
            }
        }
        Pbmethod.ListCommonVector.Builder builder = Pbmethod.ListCommonVector.newBuilder();
        {
            UserInt uInt = mUser.getUData().getUInt();
            Pbmethod.CommonVector.Builder cmm = Pbmethod.CommonVector.newBuilder();

            if (CfgUser.countdownHandOfMidas(mUser) == 0) cmm.addALong(NotifyType.HAND_OF_MIDAS.value);
            if (mUser.getUData().getTavernNotify() >= 0 && mUser.getUData().getTavernNotify() < System.currentTimeMillis()) { // tavern
                cmm.addALong(NotifyType.TAVERN.value);
                if (mUser.getUData().getTavernNotify() > 0) {
                    mUser.getUData().setTavernNotify(0);
                    mUser.getUData().update("tavern_notify", 0);
                }
            }
            if (CfgDungeon.getEventId(mUser) > 0) cmm.addALong(NotifyType.ASPEN_DUNGEON.value); // aspen dungeon
            if (CfgTrialNew.inEvent(mUser)) cmm.addALong(NotifyType.BRAVE_TRIAL.value); // brave trial
            if (CfgSummon.heroicCountdown(uInt.getValue(UserInt.SUMMON_HEROIC)) == 0 // summon hero
                    || CfgSummon.basicCountdown(uInt.getValue(UserInt.SUMMON_BASIC)) == 0)
                cmm.addALong(NotifyType.SUMMON_CIRCLE.value);
            if (DBServices.mailDAO.hasMail(user.getId())) cmm.addALong(NotifyType.MAIL.value); // has mail
            // TODO friend notify
            if (DBJPA.count("user_friend_relationship", "user_id2", user.getId(), "relationship", 0) > 0)
                cmm.addALong(NotifyType.FRIEND_REQUEST.value);
            else {
                // TODO friend scout
                UserFriendDataEntity uFriendData = new FriendHandler().getUserFriendData(mUser);
                if (uFriendData != null && uFriendData.getCountdownRefreshScout() == 0)
                    cmm.addALong(NotifyType.FRIEND_REQUEST.value);
            }
            // TODO quest notify
            UserQuestEntity uQuest = CfgDailyQuest.getUserQuest(mUser);// quest
            if (uQuest != null && uQuest.getNotify() == 1) cmm.addALong(NotifyType.QUEST.value);

            // TODO boss server notify
            if (FunctionType.BOSS_SERVER.isEnable()) {
                BossServerEntity aBossServer = BossMonitor.getABossServer(user.getServer());
                UserBossServerEntity uBoss = CfgBossServer.getUserBoss(user.getServer(), user.getId());

                //Thống kê
                BossServerStatisticEntity statistic = BossMonitor.getStatistic(user.getServer(), new Date());
                if (!statistic.user.contains(user.getId())) {
                    if (DBJPA.update("boss_server_statistic", Arrays.asList("number_user", statistic.getNumberUser() + 1),
                            Arrays.asList("server_id", user.getServer(), "date_statistic", DateTime.getStartOfDay(new Date())))) {
                        statistic.setNumberUser(statistic.getNumberUser() + 1);
                        statistic.user.add(user.getId());
                    }
                }

                if (aBossServer != null && uBoss != null) {
//                if (aBossServer.isBreakTime() && CfgBossServer.str0.equals(uBoss.getLastSeasonReceive())) {
                    uBoss.sendReward(this, aBossServer);
//                }
                    if (aBossServer.isNotify(uBoss)) cmm.addALong(NotifyType.BOSS_SERVER.value);
                }
            }
            // TODO challenge notify
            if (user.isRegisterAccount()) {
                JSONArray arr = CfgChallenge.getChallenge(mUser);
                if (arr.size() > ChallengeType.LINK_REGISTER_ACCOUNT.index
                        && arr.getInt(ChallengeType.LINK_REGISTER_ACCOUNT.index) == 0) {
                    arr.set(ChallengeType.LINK_REGISTER_ACCOUNT.index, 1);
                    if (mUser.getUData().update(Arrays.asList("challenge", arr.toString(), "challenge_notify", 1))) {
                        mUser.getUData().setChallenge(arr.toString());
                        mUser.getUData().setChallengeNotify(1);
                    }
                }
            }
            if (mUser.getUData().getChallengeNotify() == 1) cmm.addALong(NotifyType.CHALLENGE.value); // challenges
            // TODO notify clan
            ClanEntity clan = ClanMonitor.getClan(user.getClan());
            UserClanEntity userClan = mUser.getCache().getUserClan(null, mUser);
            if (clan != null && userClan != null) {
                if (userClan.canCheckIn()) cmm.addALong(NotifyType.CLAN_CHECK_IN.value); // check in

                if (clan.hasClanRequest() && ClanEntity.CLAN_RULE.contains(user.getClanPosition())) // req join
                    cmm.addALong(NotifyType.CLAN_MEMBER_REQUEST.value);

                if (clan.getLevel() >= CfgLimitFunction.config.guildLevel.war) { // war clan
                    if (CfgWarClan.isBattleDay() || CfgWarClan.isPreparedDay())
                        cmm.addALong(NotifyType.CLAN_WAR.value);
                }

                if (clan.getLevel() >= CfgLimitFunction.config.guildLevel.mission) { // clan mill
                    if (CfgClan.hasMillNotify(mUser)) cmm.addALong(NotifyType.CLAN_MILL_COMPLETE.value);
                }

                if (clan.getRaidLevel() <= 60) {
                    if (userClan.getRaidRemainTime() == 0 || userClan.getRaidFee() == 0)
                        cmm.addALong(NotifyType.CLAN_RAID.value);
                } else {
                    try {
                        ClanFireEntity fire = clan.getFire();
                        if (fire.isSignUp()) {
                            List<ClanFireEntity.DamageEntity> aDamage = fire.getADamage();
                            ClanFireEntity.DamageEntity myDamage = aDamage.stream().filter(damageEntity -> damageEntity.getUserId() == user.getId()).findFirst().orElse(null);
                            if (myDamage != null) cmm.addALong(NotifyType.CLAN_RAID.value);
                        }
                    } catch (Exception ex) {
                        Logs.error(ex);
                    }
                }
            }
            { // notify chat
                long globalChat = mUser.getUData().getLastGlobalChat();
                if (globalChat < ChatHandler.getLastChat(user.getServer())) cmm.addALong(NotifyType.CHAT.value);

                long clanChat = mUser.getUData().getLastClanChat();
                if (clan != null && clanChat < clan.getLastChat()) cmm.addALong(NotifyType.CHAT_CLAN.value);

//                long serverChat = mUser.getUData().getLastServerChat();
//                if (serverChat < ChatServerHandler.getLastChat(user.getServer()))
//                    cmm.addALong(NotifyType.CHAT_SERVER.value);

//                long recruitChat = mUser.getUData().getLastRecruitChat();
//                if (recruitChat < ChatHandler.getLastRecruit(user.getServer())) cmm.addALong(NotifyType.CHAT_RECRUIT.value);

                if (!Lang.instance().isEn() && Services.chatService.hasAdminChatNotify(user, mUser.getUData()))
                    cmm.addALong(NotifyType.CHAT_ADMIN.value);
            }
            { // TODO notify điểm danh
                if (!JCachePubSub.getInstance().sismember(String.format("diemdanh:%s", DateTime.getDateyyyyMMdd(new Date())), String.valueOf(user.getId()))) {
                    cmm.addALong(NotifyType.DIEM_DANH.value);
                }
            }
            { // Notify arena ???????
                {
                    UserArenaCrystalEntity userArena = (UserArenaCrystalEntity) DBJPA.getUnique("user_arena_crystal", UserArenaCrystalEntity.class, "user_id", mUser.getUser().getId());
                    if (userArena != null && userArena.getDefNotify() == 1)
                        cmm.addALong(NotifyType.ARENA_CRYSTAL.value);
                }
                {
//                    UserArenaTrialEntity userArena = (UserArenaTrialEntity) DBJPA.getUnique("user_arena_trial", UserArenaTrialEntity.class, "user_id", mUser.getUser().getId());
                    if (CfgArenaTrial.isOpen()) // || (userArena != null && userArena.getDefNotify() == 1)
                        cmm.addALong(NotifyType.ARENA_TRIAL.value);
                }
            }
            if (FunctionType.HERO_EXPERT.isNotify()) {
                if (CfgHeroExpert.hasCacheNotify(mUser)) cmm.addALong(NotifyType.HERO_EXPERT.value);
            }
            builder.addAVector(cmm);
        }
        addResponse(USER_NOTIFY, builder.build());
    }

    void avatarList() {
        List<UserAvatarEntity> uAvatar = DBJPA.getList("user_avatar", Arrays.asList("user_id", user.getId()), "", UserAvatarEntity.class);
        { // check old avatar
            if (uAvatar != null) {
                List<Integer> dbAvatarIds = mUser.getResources().heroes.stream().map(hero -> hero.getHeroId()).distinct().collect(Collectors.toList());
                List<UserAvatarEntity> heroAvatar = uAvatar.stream().filter(avatar -> avatar.getTypeId() == AvatarType.HERO.value).collect(Collectors.toList());
                heroAvatar.forEach(avatar -> {
                    if (dbAvatarIds.contains(avatar.getAvatarId()))
                        dbAvatarIds.remove(new Integer(avatar.getAvatarId()));
                });
                dbAvatarIds.forEach(avatarId -> {
                    UserAvatarEntity tmp = UserAvatarEntity.builder().userId(user.getId()).typeId(AvatarType.HERO.value).avatarId(avatarId).build();
                    if (DBJPA.saveOrUpdate(tmp)) uAvatar.add(tmp);
                });
            }
        }
        Pbmethod.ListCommonVector.Builder builder = Pbmethod.ListCommonVector.newBuilder();
        { // hero
            Pbmethod.CommonVector.Builder cmm = Pbmethod.CommonVector.newBuilder();
            uAvatar.stream().filter(avatar -> avatar.getTypeId() == AvatarType.HERO.value).forEach(avatar -> cmm.addALong(avatar.getAvatarId()));
            builder.addAVector(cmm);
        }
        { // special
            Pbmethod.CommonVector.Builder cmm = Pbmethod.CommonVector.newBuilder();
            uAvatar.stream().filter(avatar -> avatar.getTypeId() == AvatarType.SPECIAL.value).forEach(avatar -> cmm.addALong(avatar.getAvatarId()));
            builder.addAVector(cmm);
        }
        addResponse(builder.build());
    }

    void avatarChoose() {
        int avatarType = (int) CommonProto.parseCommonVector(requestData).getALong(0);
        int avatarId = (int) CommonProto.parseCommonVector(requestData).getALong(1);
        List<UserAvatarEntity> uAvatar = DBJPA.getList("user_avatar", Arrays.asList("user_id", user.getId()), "", UserAvatarEntity.class);
        boolean hasAvatar = false;
        for (UserAvatarEntity avatar : uAvatar) {
            if (avatar.getAvatarId() == avatarId && avatar.getTypeId() == avatarType) {
                hasAvatar = true;
                break;
            }
        }
        int typeSkin = 3;
        int skinId = -1;
        if (user.getListAvatar2().size() >= 4) {
            skinId = user.getListAvatar2().get(3);
        }

        if (!hasAvatar) addErrResponse(getLang(Lang.err_params));
        else if (DBJPA.update("user", Arrays.asList("avatar_type", avatarType, "avatar", String.valueOf(avatarId), "avatar2", "[" + avatarType + "," + avatarId + "," + typeSkin + "," + skinId + "]"), Arrays.asList("id", String.valueOf(user.getId())))) {
            user.setAvatar(avatarId);
            user.setAvatarType(avatarType);
            addResponse(getCommonVector(avatarType, avatarId));
        } else addErrResponse();
    }

    void updateName() {
        List<String> aStr = CommonProto.parseCommonVector(requestData).getAStringList();
        String name = aStr.get(0);
        String oldName = aStr.size() > 1 ? aStr.get(1) : null;

        if (oldName != null && !oldName.equals(user.getName())) {
            addResponse(Pbmethod.CommonVector.newBuilder().addALong(user.getGem()).addAString(user.getName()).build());
            return;
        }

//        String tmpName = CfgChat.replaceInvalidWord(name);
//        if (tmpName.contains("***")) {
//            addErrResponse("Tên không hợp lệ");
//            return;
//        }
        if (!CfgChat.isValidName2(name)) {
            addErrResponse(getLang(Lang.name_err_2));
            return;
        }

        if (name.contains("<") || name.contains(">")) {
            addErrResponse(getLang(Lang.name_err_1));
            return;
        }

        int feeGem = user.getName().equals("") ? 0 : 200;
        if (user.getGem() < feeGem) {
            addErrResponse(getLang(Lang.err_not_enough_gem));
            return;
        }
        if (feeGem == 0) { // đặt tên lần đầu
            String checkName = name;
            if (checkName.contains("_")) checkName = checkName.substring(0, checkName.indexOf("_"));
            if (ResHero.mHeroName.containsKey(checkName)) {
                Random rand = new Random();
                do {
                    name = name + rand.nextInt(10);
                } while (DBJPA.count("user", "name", name) > 0);
            }
        } else {
            int count = DBJPA.count("user", "name", name);
            if (count > 0) {
                addErrResponse(getLang(Lang.user_name_exist));
                Logs.debug("name_exist=" + user.getId() + " " + name);
                return;
            }
        }
        if (updateName(user, name, feeGem)) {
            user.addGem(-feeGem);
            user.setName(name);
            addResponse(Pbmethod.CommonVector.newBuilder().addALong(user.getGem()).addAString(user.getName()).build());
            if (feeGem == 0) {
                ApiServer.loginNotify(user.getId());
                CfgServer.addLoginHistory(user, true);
            } else Actions.logGem(user, "change_name", -feeGem);
            Actions.save(user, "user", "name", "date_created", DateTime.getFullDate(user.getDateCreated()), "last_login", DateTime.getFullDate(user.getLastLogin()));
        } else addErrResponse();
    }
    //endregion

    //<editor-fold desc="Logic">
    //</editor-fold>

    //<editor-fold desc="Database">
    private boolean updateName(UserEntity user, String name, int feeGem) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            if (feeGem == 0) {
                Query query = session.createNativeQuery("update user set name=:name, last_login=now(), date_created=now() where id=" + user.getId());
                query.setParameter("name", name);
                query.executeUpdate();
                user.setDateCreated(new Date());
                user.setLastLogin(new Date());
            } else {
                Query query = session.createNativeQuery("update user set name=:name, gem=gem-" + feeGem + " where id=" + user.getId());
                query.setParameter("name", name);
                query.executeUpdate();
            }
            session.getTransaction().commit();
            return true;
        } catch (Exception ex) {
            String strException = GUtil.exToString(ex);
            if (!strException.contains("Incorrect string value")) {
                Logs.error(strException);
            }
        } finally {
            closeSession(session);
        }
        return false;
    }

    //</editor-fold>

}
