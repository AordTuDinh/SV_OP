package monster.controller;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonPrimitive;
import grep.database.DBJPA;
import grep.database.DBJPA2;
import grep.helper.*;
import grep.log.Logs;
import monster.cache.redis.JCache3;
import monster.cache.redis.JCachePubSub;
import monster.config.*;
import monster.config.lang.Lang;
import monster.config.penum.BattleType;
import monster.config.penum.MaterialType;
import monster.dao.mapping.*;
import monster.dao.mapping.main.MainUserEntity;
import monster.dao.mongo.TowerDAO;
import monster.dao.mongo.mapping.TowerPojo;
import monster.object.MyUser;
import monster.object.UserInt;
import monster.object.UserResources;
import monster.protocol.CommonProto;
import monster.server.AppConfig;
import monster.service.ApiServer;
import monster.service.battle.dependence.BattleInput;
import monster.service.battle.dependence.BattleResultEntity;
import monster.service.battle.dependence.BattleResultEntityNew;
import monster.service.monitor.FileBattleData;
import monster.service.monitor.UserOnline;
import monster.service.user.Actions;
import protocol.Pbmethod;

import javax.persistence.EntityManager;
import javax.persistence.Query;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Đăng nhập và đăng ký
 */
public class LoginHandler extends AHandler {

    @Override
    public AHandler newInstance() {
        return new LoginHandler();
    }

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(LOGIN, TEST_BATTLE_REPLAY, BATTLE_REPLAY, SIMULATE_BATTLE, BATTLE_REPLAY_WITH_MONGO);
        actions.forEach(action -> mHandler.put(action, this));
    }

    //
    @Override
    public void handle(Pbmethod.ResponseData.Builder response, String session, int actionId, byte[] requestData) {
        super.handle(response, session, actionId, requestData);
        try {
            switch (actionId) {
                case LOGIN:
                    login();
                    break;
                case TEST_BATTLE_REPLAY:
                    replayBattleTest();
                    break;
                case BATTLE_REPLAY:
                    replayBattle();
                    break;
                case SIMULATE_BATTLE:
                    simulateBattle();
                    break;
                case BATTLE_REPLAY_WITH_MONGO:
                    replayWithMongo();
                    break;
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            Logs.error(ex);
        }
    }

    //<editor-fold desc="Handle service">
    void replayWithMongo() {
        String battleId = CommonProto.parseCommonVector(requestData).getAString(0);
        if (battleId.equals(653858)) {
            RankTowerEntity rankTower = (RankTowerEntity) DBJPA.getUnique("rank_tower", RankTowerEntity.class, "id", battleId);
            addRawResponse(BATTLE_REPLAY_WITH_MONGO, rankTower.getData());
        } else if (battleId.length() > 20) { // mongo
            TowerPojo tower = battleId.startsWith("1")
                    ? new TowerDAO().getTower1(battleId.substring(1))
                    : new TowerDAO().getTower2(battleId.substring(1));
            if (tower == null) {
                addErrResponse(getLang(Lang.battle_not_found));
                return;
            }
            byte[] data = tower.getLogBin();
            try {
                addRawResponse(BATTLE_REPLAY_WITH_MONGO, GZip.decompressByte(data));
            } catch (Exception ex) {
                Logs.error(ex);
                addErrResponse();
            }
        } else {
            BattleLogEntity battleLog = (BattleLogEntity) DBJPA.getUnique("battle_log", BattleLogEntity.class, "id", battleId);
            if (battleLog == null) addErrResponse(getLang(Lang.battle_not_found));
            else {
                BattleType battleType = BattleType.get(battleLog.getBattleType());
                String tmp = DateTime.getDateyyyyMMdd(battleLog.getDateCreated());

                byte[] data = FileBattleData.readBinFile(battleType.logPath + "/" + tmp + "/" + battleId);

                if (data == null || data.length < 10) addErrResponse(getLang(Lang.battle_not_found));
                else addRawResponse(BATTLE_REPLAY, data);
            }
        }
    }

    void simulateBattle() {
        Pbmethod.CommonVector cmm = CommonProto.parseCommonVector(requestData);
        String data = cmm.getAString(0);
        BattleTestEntity battleTestEntity = new Gson().fromJson(data, BattleTestEntity.class);

        BattleResultEntityNew battleResult = battleTestEntity.replayNew();
        String response = new Gson().toJson(battleResult);
        addResponse(Pbmethod.CommonVector.newBuilder().addAString(response).build());
    }

    void login() {
        Pbmethod.CommonVector cmm = CommonProto.parseCommonVector(requestData);
        String username = cmm.getAString(0);
        String version = cmm.getAString(1);
        String osType = cmm.getAString(2).toLowerCase();
        String cp = cmm.getAString(3);
        String language = cmm.getAString(4).toLowerCase();
        String udid = cmm.getAStringCount() > 5 ? cmm.getAString(5) : "";
        int serverId = (int) cmm.getALong(0);

        if (serverId >= 0 && serverId <= 1000) CfgCluster.turnOnServerId(serverId);

//        String session = (String) MCache.getInstance().getNormal("s:" + username);
        String session = UserOnline.getSession(username);
        if (session == null) {
            addResponse(LOGIN_FAIL, CommonProto.getErrorMsg(getLang(Lang.auth_invalid)));
            return;
        }
        if (!getSession().equals(session)) {
            addResponse(LOGIN_FAIL, CommonProto.getErrorMsg(getLang(Lang.auth_invalid)));
            return;
        }

        username = serverId + "_" + username;
        UserEntity user = loginByUsername(username, cmm);
        if (user == null) {
            register(username);
            user = loginByUsername(username, cmm);
            if (user != null) {
                DBJPA2.save(new UserMaterialEntity(user.getId(), MaterialType.HERO_SHARD_3, 20));
            }
            if (user == null) {
                addResponse(LOGIN_FAIL, CommonProto.getErrorMsg(getLang(Lang.auth_user_not_exist)));
                return;
            }
        } else checkNewInformation(user, cmm);

        if (user.getBlockType() == 1) {
            addResponse(MSG_POPUP, CommonProto.getErrorMsg(getLang(Lang.auth_user_block)));
            return;
        }
        MyUser mUser = initUser(user);
        if (mUser == null) {
            addErrResponse();
            return;
        }
//        if (mUser.getUser().getId() == 357866 || mUser.getUser().getId() == 372294 || mUser.getUser().getId() == 1235693) {
//            language = "en";
//        }
//        List<Integer> blocks = Arrays.asList(6992,7122,10334,20907,26493,31772,31806,48299,70703,83526,84725,110182,114197,319261,334893);
//        if (blocks.contains(mUser.getUser().getId())) {
//            addPopupResponse("Tài khoản có dấu hiệu bất thường. Tạm thời khóa để kiểm tra. Nhi xin lỗi vì sự bất tiện này. Nhi sẽ khắc phục trong thời gian sớm nhất. Cảm ơn!");
//            return;
//        }

        mUser.setVersion(version);
        mUser.setUdid(udid);
        mUser.setSession(session);
        mUser.setLang(Lang.instance(language));
        UserOnline.saveUser(mUser);

        Pbmethod.Login.Builder builder = Pbmethod.Login.newBuilder();
        builder.setSession(session);
        builder.setUser(user.toProto());
        List<Long> aBonus = CfgOnlineBonus.getBonus(mUser);
        if (!aBonus.isEmpty()) addResponse(ONLINE_BONUS_STATUS, getCommonVector(aBonus));
        addResponse(builder.build());
        //
        CompletableFuture.runAsync(() -> checkReward(mUser));
    }

    void replayBattle() {
        long battleId = CommonProto.parseCommonVector(requestData).getALong(0);
        if (battleId == 653858L) {
            RankTowerEntity rankTower = (RankTowerEntity) DBJPA.getUnique("rank_tower", RankTowerEntity.class, "id", battleId);
            addRawResponse(BATTLE_REPLAY_WITH_MONGO, rankTower.getData());
            return;
        }
        BattleLogEntity battleLog = (BattleLogEntity) DBJPA.getUnique("battle_log", BattleLogEntity.class, "id", battleId);
        if (battleLog == null) addErrResponse(getLang(Lang.battle_not_found));
        else {
            BattleType battleType = BattleType.get(battleLog.getBattleType());
            String tmp = DateTime.getDateyyyyMMdd(battleLog.getDateCreated());

            byte[] data = FileBattleData.readBinFile(battleType.logPath + "/" + tmp + "/" + battleId);

            if (data == null || data.length < 10) addErrResponse(getLang(Lang.battle_not_found));
            else addRawResponse(BATTLE_REPLAY, data);
        }
    }

    void replayBattleTest() {
        long battleId = CommonProto.parseCommonVector(requestData).getALong(0);
        BattleLogEntity battleLog = (BattleLogEntity) DBJPA.getUnique("battle_log", BattleLogEntity.class, "id", battleId);
        if (battleLog == null) addErrResponse(getLang(Lang.battle_not_found));
        else {
            String tmp = DateTime.getDateyyyyMMdd(battleLog.getDateCreated());
            String data = FileBattleData.readFile("battlelogs/" + tmp + "/" + battleId + ".input");
            if (data == null || data.length() < 10) addErrResponse(getLang(Lang.battle_not_found));
            else {
                BattleInput battleInput = new Gson().fromJson(data, BattleInput.class);
                BattleResultEntity result = battleInput.replayWithRelic();
                addResponse(result.builder.build());
            }
        }
    }
    //</editor-fold>

    //<editor-fold desc="Logic">
    private void checkNewInformation(UserEntity user, Pbmethod.CommonVector cmm) {
        try {
            String username = cmm.getAString(0);
            String version = cmm.getAString(1).toLowerCase();
            String osType = cmm.getAString(2).toLowerCase();
            String cp = cmm.getAString(3);
            String language = cmm.getAString(4);
            JsonArray arr = GsonUtil.parseJsonArray(user.getLastIp());
            JsonPrimitive key = new JsonPrimitive(String.format("%s_%s_%s", ip, osType, version));
            if (arr.size() == 0 || !arr.get(arr.size() - 1).equals(key)) {
                arr.remove(key);
                arr.add(key);
                while (arr.size() > 10) {
                    arr.remove(0);
                }
                DBJPA.update("user", Arrays.asList("game_channel", JCachePubSub.gameChannel, "game_port", AppConfig.getAdminPort(), "last_ip", arr.toString(), "version", version), Arrays.asList("id", user.getId()));
            } else {
                DBJPA.update("user", Arrays.asList("game_channel", JCachePubSub.gameChannel, "game_port", AppConfig.getAdminPort()), Arrays.asList("id", user.getId()));
            }
//            String lastUdid = CfgServer.addLoginHistory(user, false);
//            Actions.save(user, "user", "login", "ip", ip, "version", version, "os", osType, "cp", cp, "udid", udid); // "udid", lastUdid,
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    MyUser initUser(UserEntity user) {
        MyUser mUser = new MyUser(user);
        if (dbInitUser(mUser) && mUser.getResources().isOk(mUser)) {
            // mUser.getResources().getMaterial(MaterialType.ARENA_TICKET); ???
            return mUser;
        }
        return null;
    }

    private void checkReward(MyUser mUser) {
        ApiServer.loginNotify(mUser.getUser().getId());
        CfgChat.checkBlockChat(mUser.getUser().getMainId(), mUser.getUdid());

//        CfgChallenge.updateIfBetterChallenge(mUser, ChallengeType.VIP, mUser.getUser().getVip());
//        UserEntity user = mUser.getUser();
        UserInt uInt = mUser.getUData().getUInt();
        {
            UserArenaCrystalEntity userArena = (UserArenaCrystalEntity) DBJPA.getUnique("user_arena_crystal", UserArenaCrystalEntity.class, "user_id", mUser.getUser().getId());
            if (userArena != null) userArena.sendReward();
        }
        {
            int eventId = CfgArenaTrial.getEventId();
            if (!CfgArenaTrial.isOpen() && uInt.getValue(UserInt.AWARD_ARENA_TRIAL) != eventId) {
                UserArenaTrialEntity userArena = (UserArenaTrialEntity) DBJPA.getUnique("user_arena_trial", UserArenaTrialEntity.class, "user_id", mUser.getUser().getId());
                if (userArena != null) userArena.sendReward(uInt);
            }
        }
        {
            int eventId = CfgArenaSwap.getEventId();
            if (eventId > 0 && CfgArenaSwap.isStateClosed() && uInt.getValue(UserInt.AWARD_ARENA_SWAP) != eventId) {
                UserArenaSwapEntity userArena = (UserArenaSwapEntity) DBJPA.getUnique("user_arena_swap", UserArenaSwapEntity.class, "user_id", mUser.getUser().getId(), "event_id", eventId);
                if (userArena != null) userArena.sendReward(uInt);
            }
        }
        {
            // TODO Kiểm tra thư hệ thống
            CfgServer.checkSystemMail(mUser.getUser());
//            CfgServer.checkSystemChat(mUser.getUser());
        }
    }
    //</editor-fold>

    //<editor-fold desc="Database">
    boolean dbInitUser(MyUser mUser) {
        int userId = mUser.getUser().getId();
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            UserDataEntity uData = (UserDataEntity) DBJPA.getUnique(session, "user_data", UserDataEntity.class, "user_id", userId);
            if (uData == null) {
                uData = new UserDataEntity(userId);
                session.getTransaction().begin();
                session.persist(uData);
                session.getTransaction().commit();
            }
            UserSummonCounter summonCounter = (UserSummonCounter) DBJPA.getUnique(session, "user_summon_counter", UserSummonCounter.class, "user_id", userId);
            if (summonCounter == null) {
                summonCounter = UserSummonCounter.builder().userId(userId).build();
                session.getTransaction().begin();
                session.persist(summonCounter);
                session.getTransaction().commit();
            }
//            if (userId == 6802) userId = 7296;
            mUser.setResources(new UserResources(mUser));
            mUser.getResources().images = session.createNativeQuery("select * from user_album where user_id=" + userId, UserAlbumEntity.class).getResultList();
//            mUser.getResources().heroes = session.createNativeQuery("select * from user_hero where user_id=" + userId, UserHeroEntity.class).getResultList();
            mUser.getResources().items = session.createNativeQuery("select * from user_item where user_id=" + userId, UserItemEntity.class).getResultList();
//            mUser.getResources().materials = session.createNativeQuery("select * from user_material where user_id=" + userId, UserMaterialEntity.class).getResultList();
            mUser.getResources().artifacts = session.createNativeQuery("select * from user_artifact where user_id=" + userId + " and artifact_id>0", UserArtifactEntity.class).getResultList();
            mUser.getResources().setMPet(session.createNativeQuery("select * from user_pet where user_id=" + userId, UserPetEntity.class).getResultList());
            mUser.setUData(uData);
            mUser.setSummonCounter(summonCounter);
            return true;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return false;
    }

    UserEntity loginByUsername(String username, Pbmethod.CommonVector cmm) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            UserEntity user = (UserEntity) DBJPA.getUnique(session, "user", UserEntity.class, "username", username);
            if (user != null) {
                if (!StringHelper.isEmpty(user.getName())) {
                    session.getTransaction().begin();
                    session.createNativeQuery("update user set login_time=login_time+1, last_login=now(), " +
                            "game_channel='" + JCachePubSub.gameChannel + "', game_port=" + AppConfig.getAdminPort() + " where id=" + user.getId()).executeUpdate();
                    session.getTransaction().commit();
                } else {
                    session.getTransaction().begin();
                    session.createNativeQuery("update user set game_channel='" + JCachePubSub.gameChannel + "', game_port=" + AppConfig.getAdminPort() + " where id=" + user.getId()).executeUpdate();
                    session.getTransaction().commit();
                }

                String version = cmm.getAString(1).toLowerCase();
                String osType = cmm.getAString(2).toLowerCase();
                String cp = cmm.getAString(3);
                String language = cmm.getAString(4);
                String udid = cmm.getAStringCount() > 5 ? cmm.getAString(5) : "";
                Actions.save(user, "user", "login", "ip", ip, "version", version, "os", osType, "cp", cp, "udid", udid, "lang", language); // "udid", lastUdid,
            }
            return user;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return null;
    }

    public boolean register(String username) {
        String realUsername = CfgCluster.getRealUsername(username);
        int serverId = CfgCluster.getServer(username);
        MainUserEntity mainUser = (MainUserEntity) DBJPA.getUnique(CfgServer.DB_MAIN + "user", MainUserEntity.class, "username", realUsername);
        if (mainUser == null) {
            return false;
        }
        String version = mainUser.getVersion();
        if (version == null) version = "";

        String cp = mainUser.getCp();
        cp = cp == null || cp.equals("null") ? "" : cp;
        String subCp = mainUser.getSubcp();
        subCp = subCp == null || subCp.equals("null") ? "" : subCp;

        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            UserEntity user = new UserEntity(username, "", cp, subCp);
            user.setGameChannel(JCachePubSub.gameChannel);
            user.setRegisterAccount(mainUser.isRegisterAccount());
            user.setMainId(mainUser.getId());
            user.setVersion(version);
            user.setServer(serverId);
            session.persist(user);

            session.persist(new UserItemEntity(user.getId(), 1, 1));
            session.persist(new UserItemEntity(user.getId(), 22, 1));
            session.persist(new UserItemEntity(user.getId(), 43, 1));
            session.persist(new UserItemEntity(user.getId(), 64, 1));
            session.getTransaction().commit();
            return true;
        } catch (Exception ex) {
            ex.printStackTrace();
            Logs.error(username + " " + cp + " " + subCp + "->" + GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return false;
    }

    public void updateUserVersion(int userId, String version) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            Query query = session.createNativeQuery("update user set version=:version where id=:id");
            query.setParameter("version", version);
            query.setParameter("id", userId);
            query.executeUpdate();
            session.getTransaction().commit();
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
    }
    //</editor-fold>

}
