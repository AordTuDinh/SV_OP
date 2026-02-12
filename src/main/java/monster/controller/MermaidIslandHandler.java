package monster.controller;

import grep.database.DBJPA;
import grep.helper.*;
import grep.log.Logs;
import monster.cache.memcached.MCache;
import monster.config.CfgArenaCrystal;
import monster.config.CfgMermaidIsland;
import monster.config.CfgQuestionBonus;
import monster.config.CfgServer;
import monster.config.lang.Lang;
import monster.config.penum.FunctionType;
import monster.dao.UserDAO;
import monster.dao.mapping.UserArenaCrystalEntity;
import monster.dao.mapping.UserEntity;
import monster.dao.mapping.UserMermaidIslandEntity;
import monster.dao.mapping.UserQuestionEntity;
import monster.object.BattleTeam;
import monster.protocol.CommonProto;
import monster.service.aop.CacheRedis;
import monster.service.battle.dependence.BattleConfig;
import monster.service.battle.dependence.BattleResultEntity;
import monster.service.battle.dependence.BattleUtil;
import monster.service.user.Actions;
import monster.service.user.Bonus;
import protocol.Pbmethod;

import javax.persistence.EntityManager;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

public class MermaidIslandHandler extends AHandler {
    UserMermaidIslandEntity uMermaidIsland;

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(CANDY_RAIN, MOUSE_MASHING, ZORO_CHALLENGE_FIND_OPP, MERMAID_ISLAND_STATUS, ZORO_CHALLENGE_FIGHT);
        actions.forEach(action -> mHandler.put(action, this));
    }

    @Override
    public AHandler newInstance() {
        return new MermaidIslandHandler();
    }

    @Override
    public void handle(protocol.Pbmethod.ResponseData.Builder response, String session, int actionId, byte[] requestData) {
        super.handle(response, session, actionId, requestData);

        if (!validateSession(session)) {
            addResponse(LOGIN_REQUIRE, null);
            return;
        }
        checkTimeMonitor("s");
        uMermaidIsland = mUser.getCache().getUMermaidIsland(this, mUser);

        try {
            switch (actionId) {
                case MERMAID_ISLAND_STATUS:
                    status();
                    break;
                case CANDY_RAIN:
                    candy();
                    break;
                case MOUSE_MASHING:
                    mouse();
                    break;
                case ZORO_CHALLENGE_FIND_OPP:
                    findOpp();
                    break;
                case ZORO_CHALLENGE_FIGHT:
                    challenge();
                    break;
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    //region Handler services
    void status() {
        //Check null
        if (uMermaidIsland == null) {
            addErrResponse();
            return;
        }

        //Client
        List<Integer> status = new ArrayList<>(uMermaidIsland.getStatus());
        status.add(mUser.getUData().hasVipPrivilege() ? 1 : 0);

        UserQuestionEntity uQuestion = mUser.getCache().getUQuestion(this, mUser);
        String key = String.format("question:%s:%s", DateTime.getDateyyyyMMdd(new Date()), user.getId());
        if (MCache.getInstance().get(key) == null && uQuestion.isDayAfter() && CfgQuestionBonus.isOn()) {
            status.add(1);
        } else {
            status.add(0);
        }

        status.addAll(Arrays.asList(1, 1, 0));

        addResponse(Pbmethod.CommonVector.newBuilder().addAllALong(GsonUtil.toListLong(status)).addAString("Tính năng sắp ra mắt").build());
    }

    void candy() {
        //Check đã tham gia
        if (uMermaidIsland.isCompleted(CfgMermaidIsland.CANDY_RAIN)) {
            addErrResponse(getLang(Lang.function_is_completed));
            return;
        }

        int point = (int) CommonProto.parseCommonVector(requestData).getALong(0);

        //Nếu có thẻ quyền lợi vip -> point = -1 -> mốc quà cao nhất
        if (point == -1) {
            if (!FunctionType.VIP_PRIVILEGE_CARD.isEnable()) {
                addErrResponse(getLang(Lang.user_function_not_open));
                return;
            }

            if (!mUser.getUData().hasVipPrivilege()) {
                addErrResponse(getLang(Lang.require_free_hand_card));
                return;
            }
        }

        //Check null
        if (uMermaidIsland == null) {
            debug("-------1-------");
            addErrResponse();
            return;
        }

        //Bonus
        List<Long> aBonus = CfgMermaidIsland.getBonus(CfgMermaidIsland.CANDY_RAIN, point);
        if (aBonus == null) {
            debug("-------2-------");

            addErrResponse();
            return;
        }

        int newCandyRain = Math.min(CfgMermaidIsland.config.getNumberTurnDailyCandy(), uMermaidIsland.getCandyRain() + 1);

        //Update số lượt chơi tham gia
        SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        if (!DBJPA.update("user_mermaid_island", Arrays.asList("candy_rain", newCandyRain, "last_time", df.format(new Date())), Arrays.asList("user_id", user.getId()))) {
            debug("-------3-------");

            addErrResponse();
            return;
        }

        uMermaidIsland.setCandyRain(newCandyRain);
        uMermaidIsland.setLastTime(new Date());

        //Add bonus
        aBonus = Bonus.receiveListItem(mUser, "candy_rain", aBonus);

        //Log
        Actions.save(user, "mermaid", "candy_rain", "point", point, "bonus", aBonus);

        //Client
        protocol.Pbmethod.ListCommonVector.Builder builder = Pbmethod.ListCommonVector.newBuilder();
        builder.addAVector(getCommonVector(newCandyRain));
        builder.addAVector(getCommonVector(aBonus));

        addResponse(builder.build());
    }

    void mouse() {
        //Check đã tham gia
        if (uMermaidIsland.isCompleted(CfgMermaidIsland.MOUSE_MASHING)) {
            addErrResponse(getLang(Lang.function_is_completed));
            return;
        }


        int point = (int) CommonProto.parseCommonVector(requestData).getALong(0);

        //Nếu có thẻ quyền lợi vip -> point = -1 -> mốc quà cao nhất
        if (point == -1) {
            if (!FunctionType.VIP_PRIVILEGE_CARD.isEnable()) {
                addErrResponse(getLang(Lang.user_function_not_open));
                return;
            }

            if (!mUser.getUData().hasVipPrivilege()) {
                addErrResponse(getLang(Lang.require_free_hand_card));
                return;
            }
        }


        //Check null
        if (uMermaidIsland == null) {
            addErrResponse();
            return;
        }

        //Bonus
        List<Long> aBonus = CfgMermaidIsland.getBonus(CfgMermaidIsland.MOUSE_MASHING, point);
        if (aBonus == null) {
            addErrResponse();
            return;
        }

        int newMouseMashing = Math.min(CfgMermaidIsland.config.getNumberTurnDailyMouse(), uMermaidIsland.getMouseMashing() + 1);


        //Update số lượt chơi tham gia
        SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        if (!DBJPA.update("user_mermaid_island", Arrays.asList("mouse_mashing", newMouseMashing, "last_time", df.format(new Date())), Arrays.asList("user_id", user.getId()))) {
            addErrResponse();
            return;
        }

        uMermaidIsland.setMouseMashing(newMouseMashing);
        uMermaidIsland.setLastTime(new Date());

        //Add bonus
        aBonus = Bonus.receiveListItem(mUser, "mouse_mashing", aBonus);

        //Log
        Actions.save(user, "mermaid", "mouse_mashing", "point", point, "bonus", aBonus);

        //Client
        protocol.Pbmethod.ListCommonVector.Builder builder = Pbmethod.ListCommonVector.newBuilder();
        builder.addAVector(getCommonVector(newMouseMashing));
        builder.addAVector(getCommonVector(aBonus));

        addResponse(builder.build());
    }

    void findOpp() {
        //Check đã tham gia
        if (uMermaidIsland.isCompleted(CfgMermaidIsland.ZORO_CHALLENGE)) {
            addErrResponse(getLang(Lang.function_is_completed));
            return;
        }

        if (!CfgServer.isTestServer()) {
            addErrResponse(getLang(Lang.user_function_not_open));
            return;
        } else {
            CfgArenaCrystal.clearCache(1); //Clear cache của các server test -> đồng bộ cập nhật lại đội hình thủ thách đấu
        }

        UserArenaCrystalEntity userArena = getUserArena(user.getId(), user.getServer());
        if (userArena == null) {
            addErrResponse(getLang(Lang.user_team_not_found));
            return;
        }

        if (StringHelper.isEmpty(userArena.getDefTeam())) {
            addErrResponse(getLang(Lang.user_team_not_found));
            return;
        }

        //Random trong list opp
        UserArenaCrystalEntity opp = getOpp(userArena.getPoint(), mUser.getUser().getPower());
        if (opp == null) {
            addErrResponse(getLang(Lang.war_opp_not_found1));
            return;
        }

        UserEntity userOpp = new UserDAO().getUser(opp.getUserId());
        if (userOpp == null) {
            addErrResponse(getLang(Lang.user_not_found));
            return;
        }

        protocol.Pbmethod.PbUser.Builder builder = pbUserInfo(opp, userOpp);
        addResponse(builder.build());
    }

    void challenge() {
        //Check đã tham gia
        if (uMermaidIsland.isCompleted(CfgMermaidIsland.ZORO_CHALLENGE)) {
            addErrResponse(getLang(Lang.function_is_completed));
            return;
        }

        if (!CfgServer.isTestServer()) {
            addErrResponse("Tính năng sắp ra mắt");
            return;
        }

        List<Long> heroIds = CommonProto.parseCommonVector(requestData).getALongList();

        //Check team
        if (heroIds.size() != BattleConfig.TEAM_INPUT) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }

        UserArenaCrystalEntity userArena = getUserArena(user.getId(), user.getServer());
        if (userArena == null) {
            addErrResponse(getLang(Lang.user_team_not_found));
            return;
        }

        if (StringHelper.isEmpty(userArena.getDefTeam())) {
            addErrResponse(getLang(Lang.user_team_not_found));
            return;
        }

        UserArenaCrystalEntity opp = getOpp(userArena.getPoint(), mUser.getUser().getPower());
        if (opp == null) {
            addErrResponse(getLang(Lang.war_opp_not_found1));
            return;
        }

        if (StringHelper.isEmpty(opp.getDefTeam())) {
            addErrResponse(getLang(Lang.user_team_not_found));
            return;
        }

        int newZoroChallenge = Math.max(CfgMermaidIsland.config.getNumberTurnDailyChallenge(), uMermaidIsland.getZoroChallenge() + 1);


        //Update số lượt chơi tham gia
        SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        if (!DBJPA.update("user_mermaid_island", Arrays.asList("zoro_challenge", newZoroChallenge, "last_time", df.format(new Date())), Arrays.asList("user_id", user.getId()))) {
            addErrResponse();
            return;
        }

        uMermaidIsland.setZoroChallenge(newZoroChallenge);
        uMermaidIsland.setLastTime(new Date());

        BattleTeam myTeam = BattleTeam.getInstance(mUser, heroIds);
        BattleResultEntity battleResult = BattleUtil.battle(myTeam, opp.getDefTeamEntity());
        List<Long> aBonus = Bonus.receiveListItem(mUser, "zoro_challenge", CfgMermaidIsland.getChallengeBonus(battleResult.isWin()));
        if (aBonus.isEmpty()) {
            addErrResponse();
            return;
        }

        //Client
        String title = Lang.getTitle("title_zoro_challenge");
        protocol.Pbmethod.PbListBattleResult.Builder builder = battleResult.toProto(mUser.getUser(), title);
        builder.addAllABonus(aBonus);

        //Log
        Actions.save(user, "mermaid", "zoro_challenge", "battle_id", builder.getBattleId(), "bonus", aBonus);

        addResponse(builder.build());
    }

    //endregion
    private UserArenaCrystalEntity getUserArena(int userId, int serverId) {
        return CfgArenaCrystal.getArenaCrystal(serverId, userId);
    }

    private protocol.Pbmethod.PbUser.Builder pbUserInfo(UserArenaCrystalEntity userArena, UserEntity user) {
        protocol.Pbmethod.PbUser.Builder pbUser = user.protoTinyUser();
        pbUser.setInfo(protocol.Pbmethod.CommonVector.newBuilder().addALong(userArena.getPoint()));
        BattleTeam.toPbUserProto(pbUser, userArena.getDefTeamEntity());
        return pbUser;
    }

    //Cache đối thủ 600s
    @CacheRedis(expire = 600)
    private UserArenaCrystalEntity getOpp(int curPoint, long power) {
        List<UserArenaCrystalEntity> aOpp = dbFindOpponent(curPoint, power);
        if (aOpp.isEmpty()) return null;

        aOpp = aOpp.stream().filter(arena -> arena.getUserId() != mUser.getUser().getId()).collect(Collectors.toList());

        // remove duplicate
        for (int i = aOpp.size() - 1; i >= 0; i--) {
            for (int j = 0; j < i; j++) {
                if (aOpp.get(i).getUserId() == aOpp.get(j).getUserId()) {
                    aOpp.remove(i);
                    break;
                }
            }
        }

        //Random trong list opp
        return LogicUtil.getRandom(aOpp);
    }

    //region Logic
    //endregion

    //region Database access
    private List<UserArenaCrystalEntity> dbFindOpponent(int curPoint, long power) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            int lowPoint = curPoint * 8 / 10, highPoint = curPoint * 12 / 10;
            int serverId = user.getServer();

            List<UserArenaCrystalEntity> aUserArena = new ArrayList<>();
            aUserArena.addAll(session.createNativeQuery("select * from user_arena_crystal " +
                    "where server_id=" + serverId + " and point<" + highPoint + " and is_team_null=0 order by point desc limit 20", UserArenaCrystalEntity.class).getResultList());
            if (!aUserArena.isEmpty() && aUserArena.get(aUserArena.size() - 1).getPoint() <= curPoint) {
                aUserArena.addAll(session.createNativeQuery("select * from user_arena_crystal " +
                        "where server_id=" + serverId + " and point>" + curPoint + " and is_team_null=0 order by point asc limit 20", UserArenaCrystalEntity.class).getResultList());
            }
            aUserArena.addAll(session.createNativeQuery("select * from user_arena_crystal " +
                    "where server_id=" + serverId + " and point<" + lowPoint + " and is_team_null=0 order by point desc limit 10", UserArenaCrystalEntity.class).getResultList());
            aUserArena.addAll(session.createNativeQuery("select * from user_arena_crystal " +
                    "where server_id=" + serverId + " and power<" + power + " and is_team_null=0 order by power desc limit 10", UserArenaCrystalEntity.class).getResultList());
            return aUserArena;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return new ArrayList<>();
    }
    //endregion
}
