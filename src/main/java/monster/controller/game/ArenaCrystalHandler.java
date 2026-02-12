package monster.controller.game;

import com.google.gson.Gson;
import grep.database.DBJPA;
import grep.helper.DateTime;
import grep.helper.GUtil;
import grep.helper.StringHelper;
import grep.log.Logs;
import grep.timer.ITimer;
import grep.timer.TimeCounter;
import grep.timer.TurnInfor;
import lombok.NoArgsConstructor;
import monster.cache.redis.JCache;
import monster.cache.memcached.MCache;
import monster.config.*;
import monster.config.lang.Lang;
import monster.config.penum.*;
import monster.controller.AHandler;
import monster.dao.UserDAO;
import monster.dao.mapping.EventRewardEntity;
import monster.dao.mapping.UserArenaCrystalEntity;
import monster.dao.mapping.UserEntity;
import monster.dao.mapping.UserPetEntity;
import monster.object.BattleTeam;
import monster.object.MyUser;
import monster.object.RankController;
import monster.object.UserInt;
import monster.protocol.CommonProto;
import monster.server.IAction;
import monster.service.battle.common.entity.HeroInfoEntity;
import monster.service.battle.dependence.BattleConfig;
import monster.service.battle.dependence.BattleResultEntityNew;
import monster.service.battle.dependence.BattleUtil;
import monster.service.battle.dependence.IMath;
import monster.service.monitor.EventMonitor;
import monster.service.monitor.UserOnline;
import monster.service.user.Actions;
import monster.service.user.Bonus;
import monster.service.user.UserTeam;
import monster.util.ValidateParam;
import protocol.Pbmethod;

import javax.persistence.EntityManager;
import javax.persistence.Query;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Arena Crystal
 */
@NoArgsConstructor
public class ArenaCrystalHandler extends AGame implements ITimer {
    final String KEY_DATA = "arena_crystal";
    boolean initFinish = false;
    int eventId = 0;
    Pbmethod.PbListUser pbTop = null;
    RankController rankController;
    String keyCache = "arena_crystal_top";

    public ArenaCrystalHandler(Map<String, AGame> mGameHandler, int serverId) {
        super(mGameHandler, serverId);
        rankController = RankController.builder().serverId(serverId).numberTop(50).key(String.format("%s:rank:crystal", serverId))
                .sql(String.format("select user_id, point from user_arena_crystal where server_id=%s order by point desc limit 0,%s", serverId, CfgArenaCrystal.config.maxRank)).build();
    }

    @Override
    public void initAction(Map<String, AGame> mGameHandler) {
        List<Integer> actions = Arrays.asList(ARENA_STATUS, CRYSTAL_STATUS, CRYSTAL_RECORD, CRYSTAL_REVENGE, CRYSTAL_SAVE_DEFENSE_TEAM,
                CRYSTAL_BUY_TICKET, CRYSTAL_FIND_OPPONENT, CRYSTAL_BATTLE, CRYSTAL_TOP_USER, CRYSTAL_LAST_SEASON);
        actions.forEach(action -> mGameHandler.put(getKey(action), this));
        CompletableFuture.runAsync(() -> doExpireTurn(-1));
    }

    @Override
    public void doAction(AHandler handler) {
        if (!initFinish) {
            handler.addErrResponse(handler.getLang(Lang.data_processing));
            return;
        }

        if (eventId != CfgArenaCrystal.getEventId()) {
            handler.addErrResponse(handler.getLang(Lang.data_processing));
            return;
        }

        int actionId = handler.getActionId();
        MyUser mUser = handler.getMUser();
        byte[] requestData = handler.getRequestData();

        if (actionId != ARENA_STATUS) {
            if (mUser.getUser().getLevel() < CfgLimitFunction.config.level.arena) {
                handler.addErrResponse(String.format(handler.getLang(Lang.user_function_level_required), CfgLimitFunction.config.level.arena));
                return;
            }
        }

        try {
            switch (actionId) {
                case ARENA_STATUS: // done
                    arenaStatus(handler, mUser, requestData);
                    break;
                case CRYSTAL_STATUS: // done
                    crystalStatus(handler, mUser, requestData);
                    break;
                case CRYSTAL_BUY_TICKET: // done
                    crystalBuyTicket(handler, mUser, requestData);
                    break;
                case CRYSTAL_SAVE_DEFENSE_TEAM: // done
                    crystalSaveDefenseTeam(handler, mUser, requestData);
                    break;
                case CRYSTAL_TOP_USER:
//                handler.addResponse(topUsers);
                    topSeason(handler, mUser);
                    break;
                case CRYSTAL_LAST_SEASON:
                    topLastSeason(handler, mUser);
                    break;
                default:
                    UserArenaCrystalEntity userArena = getUserArena(handler, mUser.getUser());
                    if (userArena != null) {
                        if (StringHelper.isEmpty(userArena.getDefTeam())) {
                            handler.addErrResponse();
                            return;
                        }
                        switch (actionId) {
                            case CRYSTAL_RECORD: // done
                                handler.addResponse(userArena.toLogProto());
                                break;
                            case CRYSTAL_REVENGE: // done
                                crystalRevenge(handler, mUser, userArena, requestData);
                                break;
                            case CRYSTAL_FIND_OPPONENT: // done
                                crystalFindOpponent(handler, mUser, userArena);
                                break;
                            case CRYSTAL_BATTLE: // done
                                crystalBattle(handler, mUser, requestData, userArena, false);
                                break;
                        }
                    }
                    break;
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    //region Handle service
    private void topSeason(AHandler handler, MyUser mUser) {
        if (pbTop == null) cacheTop();
        else if (MCache.getInstance().get(keyCache) == null) {
            CompletableFuture.supplyAsync(() -> cacheTop());
        }
        if (pbTop == null) handler.addResponse(Pbmethod.PbListUser.newBuilder().build());
        else handler.addResponse(pbTop);
    }

    private void topLastSeason(AHandler handler, MyUser mUser) {
        List<UserArenaCrystalEntity> aUserArena = DBJPA.getList("user_arena_crystal", Arrays.asList("server_id", serverId), "order by last_point desc limit 50", UserArenaCrystalEntity.class);
        UserArenaCrystalEntity myArena = (UserArenaCrystalEntity) DBJPA.getUnique("user_arena_crystal", UserArenaCrystalEntity.class, "user_id", mUser.getUser().getId());
        Pbmethod.PbListUser.Builder builder = Pbmethod.PbListUser.newBuilder();
        if (myArena != null) {
            builder.addAUser(mUser.getUser().protoTinyUser().setInfo(Pbmethod.CommonVector.newBuilder().addALong(myArena.getLastPoint())));
            builder.setMyRank(myArena.getLastSeasonRank());
        } else {
            builder.addAUser(mUser.getUser().protoTinyUser().setInfo(Pbmethod.CommonVector.newBuilder().addALong(0)));
            builder.setMyRank(9999);
        }

        for (int i = 0; i < aUserArena.size(); i++) {
            UserArenaCrystalEntity userArena = aUserArena.get(i);
            UserEntity user = UserOnline.getDbUser(userArena.getUserId());
            if (user != null)
                builder.addAUser(user.protoTinyUser().setInfo(Pbmethod.CommonVector.newBuilder().addALong(userArena.getLastPoint())));
        }
        handler.addResponse(builder.build());
    }

    private void checkNotify(AHandler handler, UserArenaCrystalEntity userArena) {
        if (userArena.getDefNotify() == 1) {
            userArena.updateNotify(0);
            handler.addResponse(CRYSTAL_HAS_RECORD, null);
        }
    }

    private void crystalBattle(AHandler handler, MyUser mUser, byte[] requestData, UserArenaCrystalEntity myArena, boolean isRevenge) {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        if (aLong.size() != BattleConfig.TEAM_INPUT + 1) {
            handler.addErrResponse(handler.getLang(Lang.err_params));
            return;
        }
        boolean isFreeAtk = myArena.isFreeAtk();
        if (!isFreeAtk && mUser.getResources().getMaterial(MaterialType.ARENA_TICKET).getNumber() <= 0) {
            //handler.addErrResponse(handler.getLang(Lang.err_not_enough_material));
            handler.addErrResponse(handler.getLang(Lang.user_arena_ticket_err));
            return;
        }
        int oppId = aLong.get(0).intValue();
        List<Integer> aSearchIds = (List<Integer>) mUser.getCache().get(KEY_DATA);
        if (!isRevenge) {
            if (aSearchIds == null || !aSearchIds.contains(oppId)) {
                handler.addErrResponse(handler.getLang(Lang.err_params));
                return;
            }
//            mUser.getCache().del(KEY_DATA);
        }

        List<Long> heroIds = new ArrayList<>(aLong);
        heroIds.remove(0);
        BattleTeam myTeam = BattleTeam.getInstance(mUser, heroIds);

        UserArenaCrystalEntity oppArena = getUserArena(null, oppId, mUser.getUser().getServer());
        if (oppArena == null || myArena == null) {
            handler.addErrResponse();
            return;
        }
        BattleTeam defTeam = oppArena.getDefTeamEntity();
        if (defTeam.isEmpty()) defTeam = UserTeam.getFakeOneTeam();

        BattleResultEntityNew battleResult = BattleUtil.battleNew(BattleType.PVP, myTeam.getAHero(), myTeam.getAPet(), defTeam.getAHero(), defTeam.getAPet());

        int[] point = CfgArenaCrystal.calculatePoint(myArena.getPoint(), oppArena.getPoint(), battleResult.isWin());
        int atkPoint = myArena.addPoint(point[0]);
        int defPoint = oppArena.addPoint(point[1]);

        UserEntity oppUserEntity = new UserDAO().getUser(oppId);
        String title = Lang.getTitle("title_crystal_fight");
//        String title = Lang.instance().isVi() ? "Đơn đấu với " : "Fight in Arena with ";
        Pbmethod.PbListBattleResult.Builder builder = battleResult.toProto(mUser.getUser(), oppUserEntity, title + oppUserEntity.getName());

        myArena.addLog(myArena.getUserId(), oppUserEntity, atkPoint, (int) builder.getBattleId(), battleResult.isWin());
        oppArena.addLog(myArena.getUserId(), mUser.getUser(), defPoint, (int) builder.getBattleId(), !battleResult.isWin());

        myArena.addFreeAtk(1);
        if (dbUpdateBattleResult(myArena, atkPoint, oppArena, defPoint)) {
            if (battleResult.isWin()) {
                List<Long> aBonus = CfgArenaCrystal.getBattleBonus(mUser.getUser().getLevel());
                builder.addAllABonus(Bonus.receiveListItem(mUser, KEY_DATA, aBonus));
                builder.addAllAFakeBonus(CfgArenaCrystal.getBattleBonus(mUser.getUser().getLevel()))
                        .addAllAFakeBonus(CfgArenaCrystal.getBattleBonus(mUser.getUser().getLevel()));
                CfgChallenge.addChallenge(mUser, ChallengeType.ARENA_WIN_CRYSTAL_CROWN);
                CfgChallenge.updateIfBetterChallenge(mUser, ChallengeType.ARENA_POINT_CRYSTAL_CROWN, myArena.getPoint());
            }
            fixClientErr(handler, mUser, builder);
            CfgDailyQuest.addQuest(mUser, QuestType.ARENA);
            builder.setInfo(handler.getCommonVector(myArena.getPoint(), atkPoint, oppArena.getPoint(), defPoint));
            handler.addResponse(CRYSTAL_BATTLE, builder.build());
            if (aSearchIds != null) aSearchIds.remove(new Integer(oppId));
            EventMonitor.getInstance().addDropItem(mUser.getUser().getId(), EventType.ARENA_1, battleResult.isWin() ? 2 : 1);
//            resortRanking(myArena);
//            resortRanking(oppArena);
//            cacheTop();
            handler.addResponse(IAction.UPDATE_BONUS, handler.getCommonVector((long) Bonus.BONUS_MATERIAL, (long) MaterialType.TYPE_USED_ITEM, (long) MaterialType.GLORY_COIN.id,
                    mUser.getResources().getMaterial(MaterialType.GLORY_COIN).getNumber(), 0L));
            Actions.save(mUser.getUser(), KEY_DATA, "attack", "point", myArena.getPoint(), "addPoint", atkPoint, "oppId", oppId, "oppPoint", oppArena.getPoint(), "oppAddPoint", defPoint);
            Actions.save(oppUserEntity, KEY_DATA, "def", "point", oppArena.getPoint(), "addPoint", defPoint, "oppId", mUser.getUser().getId(), "oppPoint", myArena.getPoint(), "oppAddPoint", atkPoint);
            rankController.updatePoint(myArena.getUserId(), myArena.getPoint(), oppArena.getUserId(), oppArena.getPoint());
            checkUpdateDefenseTeam(mUser, myArena);
            if (battleResult.isWin()) oppArena.updateNotify(1);
            UserTeam.saveOrUpdateUserTeam(mUser.getUser(), TeamType.ARENA_CRYSTAL_ATK, myTeam, battleResult.atkPower);
            CfgHeroExpert.checkUpdate(mUser, battleResult.aResult, myTeam, 1);
        } else myArena.addFreeAtk(-1);
    }

    private void crystalRevenge(AHandler handler, MyUser mUser, UserArenaCrystalEntity userArena, byte[] requestData) {
        int oppId = (int) CommonProto.parseCommonVector(requestData).getALong(0);
        if (userArena.canRevenge(oppId)) {
            String kCache = String.format("%s:crystal_revenge:%s", mUser.getUser().getId(), oppId);
            Long lastRevenge = JCache.getInstance().getLongValue(kCache);
            if (lastRevenge == -1) {
                crystalBattle(handler, mUser, requestData, userArena, true);
                JCache.getInstance().setValue(kCache, String.valueOf(System.currentTimeMillis()), JCache.EXPIRE_1M);
            } else {
                long seconds = 60 - (System.currentTimeMillis() - lastRevenge) / 1000;
                handler.addErrResponse(String.format(handler.getLang(Lang.wait_time_revenge_arena), seconds < 0 ? 1 : seconds));
            }
        } else handler.addErrResponse(handler.getLang(Lang.err_params));
    }

    private void crystalFindOpponent(AHandler handler, MyUser mUser, UserArenaCrystalEntity userArena) {
//        List<UserArenaCrystalEntity> aOpp = CfgArenaCrystal.getOpponent(userArena);
        List<UserArenaCrystalEntity> aOpp = dbFindOpponent(userArena.getPoint(), mUser.getUser().getPower());
        if (aOpp == null) {
            handler.addErrResponse();
            return;
        }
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

        // remove if quá nhiều :D
        if (aOpp.size() > 12) {
            aOpp.sort(Comparator.comparingLong(UserArenaCrystalEntity::getPower).reversed());
            while (aOpp.size() > 12) {
                int index = new Random().nextInt(aOpp.size());
                if (index > 3) aOpp.remove(index);
            }
        }

        aOpp.sort(Comparator.comparingInt(UserArenaCrystalEntity::getPoint).reversed());
        List<UserEntity> aUser = new UserDAO().getListUser(aOpp.stream().map(opp -> String.valueOf(opp.getUserId())).collect(Collectors.joining(",")));
//        if (aOpp.size() != aUser.size()) {
//            handler.addErrResponse(handler.getLang(Lang.err_params));
//            return;
//        }
        Pbmethod.PbListUser.Builder builder = Pbmethod.PbListUser.newBuilder();
        aOpp.forEach(opp -> {
            for (UserEntity userEntity : aUser) {
                if (userEntity.getId() == opp.getUserId()) {
                    builder.addAUser(pbUserInfo(opp, userEntity));
                }
            }
        });
        handler.addResponse(builder.build());
        mUser.getCache().set(KEY_DATA, aUser.stream().map(UserEntity::getId).collect(Collectors.toList()));
    }

    private void crystalBuyTicket(AHandler handler, MyUser mUser, byte[] requestData) {
        UserArenaCrystalEntity userArena = getUserArena(handler, mUser.getUser());
        if (userArena != null) {
            int number = (int) CommonProto.parseCommonVector(requestData).getALong(0);
            if (!ValidateParam.number(handler, number)) return;
            if (mUser.getUser().getGem() < CfgArenaCrystal.config.feeTicket * number) {
                handler.addErrResponse(handler.getLang(Lang.err_not_enough_gem));
                return;
            }
            List<Long> aLong = new ArrayList<>();
            aLong.addAll(Bonus.view(Bonus.BONUS_GEM, -CfgArenaCrystal.config.feeTicket * number));
            aLong.addAll(Bonus.viewMaterial(MaterialType.ARENA_TICKET, number));

            List<Long> aBonus = Bonus.receiveListItem(mUser, KEY_DATA + "_buy", aLong);
            if (aBonus.isEmpty()) {
                handler.addErrResponse();
                return;
            }
            handler.addResponse(handler.getCommonVector((long) CfgArenaCrystal.config.feeTicket, (long) mUser.getResources().getMaterial(MaterialType.ARENA_TICKET).getNumber(), (long) mUser.getUser().getGem()));
        }
    }

    private void crystalSaveDefenseTeam(AHandler handler, MyUser mUser, byte[] requestData) {
        UserArenaCrystalEntity userArena = getUserArena(handler, mUser.getUser());
        if (userArena != null) {
            List<Long> heroIds = CommonProto.parseCommonVector(requestData).getALongList();
            if (heroIds.size() != BattleConfig.TEAM_INPUT) {
                handler.addErrResponse(handler.getLang(Lang.err_params));
                return;
            }
            BattleTeam myTeam = BattleTeam.getInstance(mUser, heroIds);
            boolean isOk = false;
            for (HeroInfoEntity hero : myTeam.getAHero())
                if (hero != null) isOk = true;

            if (!isOk) handler.addErrResponse(handler.getLang(Lang.err_params));
            else {
                HeroInfoEntity[] aHeroInfo = myTeam.getAHero();
                long power = Stream.of(aHeroInfo).filter(Objects::nonNull).mapToLong(hero -> IMath.getPower(hero.point)).sum();
                String strHeroIds = Stream.of(aHeroInfo).filter(Objects::nonNull).map(hero -> String.valueOf(hero.id)).collect(Collectors.joining(","));
                String strDefTeam = new Gson().toJson(myTeam);

                if (dbUpdateDefTeam(mUser.getUser().getId(), strDefTeam, power, strHeroIds)) {
                    userArena.setDefTeam(strDefTeam);
                    userArena.setPower(power);
                    mUser.getResources().heroes.forEach(hero -> hero.setLockedCrystal(heroIds.contains((long) hero.getId()) ? 1 : 0));
                    handler.addResponse(null);
                    UserTeam.saveOrUpdateUserTeam(mUser.getUser(), TeamType.ARENA_CRYSTAL_DEF, myTeam, 0);
                } else handler.addErrResponse();
            }
        }
    }

    private void crystalStatus(AHandler handler, MyUser mUser, byte[] requestData) {
        UserArenaCrystalEntity userArena = getUserArena(handler, mUser.getUser());
        if (userArena != null) {
            int rank = dbGetRank(userArena);
            Pbmethod.ListCommonVector.Builder builder = Pbmethod.ListCommonVector.newBuilder();
            builder.addAVector(Pbmethod.CommonVector.newBuilder().addALong(mUser.getUser().getPower()).addALong(rank)
                    .addALong(userArena.getPoint()).addALong(CfgArenaCrystal.config.feeTicket).addALong(userArena.isFreeAtk() ? 0 : 1));
            {
                BattleTeam team = userArena.getDefTeamEntity();
                if (team == null) builder.addAVector(Pbmethod.CommonVector.newBuilder().build());
                else {
                    Pbmethod.CommonVector.Builder cmm = Pbmethod.CommonVector.newBuilder();
                    for (HeroInfoEntity hero : team.getAHero()) {
                        cmm.addALong(hero == null ? 0 : hero.id);
                    }
                    cmm.addALong(team.getAPet()[0] == null ? 0 : team.getAPet()[0].getPetId());
                    builder.addAVector(cmm);
                }
            }
            handler.addResponse(builder.build());
            checkNotify(handler, userArena);

            int eventRank = mUser.getUData().getUInt().getValue(UserInt.EVENT_RANK_ARENA);
            if (eventRank == 0 || eventRank > rank) {
                mUser.getUData().getUInt().setValue(UserInt.EVENT_RANK_ARENA, rank);
                mUser.getUData().getUInt().update(mUser.getUser().getId());
                EventMonitor.getInstance().addDropItem(mUser.getUser().getId(), EventType.ARENA_CRYSTAL_RANK, rank);
            }
        }
    }

    private void arenaStatus(AHandler handler, MyUser mUser, byte[] requestData) {
        Pbmethod.CommonVector.Builder builder = Pbmethod.CommonVector.newBuilder();
        builder.addALong(CfgArenaCrystal.config.feeTicket).addALong(CfgArenaCrystal.getCountdown());
        builder.addALong(CfgArenaTrial.isOpen() ? 1L : 0L).addALong(Math.abs(CfgArenaTrial.getCountdown()));
        builder.addALong(CfgArenaSwap.getState()).addALong(CfgArenaSwap.getCountdown());
        {
//            builder.addALong(CfgTrialNew.inEvent(mUser) ? 1 : 0).addALong(CfgTrialNew.countdown(mUser));
//            builder.addALong(1).addALong(CfgLabyrinth.getCountdown());
        }
        handler.addResponse(builder.build());
    }
    //endregion

    //region Logic
    public void checkUpdateDefenseTeam(MyUser mUser, UserArenaCrystalEntity userArena) {
        if (userArena != null) {
            BattleTeam defTeam = userArena.getDefTeamEntity();
            if (defTeam != null) {
                HeroInfoEntity[] aHero = defTeam.getAHero();
                UserPetEntity[] aPet = defTeam.getAPet();
                List<Long> heroIds = new ArrayList<>();
                for (HeroInfoEntity hero : aHero)
                    heroIds.add(hero == null ? 0L : hero.id);
                for (UserPetEntity pet : aPet)
                    heroIds.add(pet == null ? 0L : pet.getPetId());

                BattleTeam myTeam = BattleTeam.getInstance(mUser, heroIds);
                if (myTeam != null && myTeam.getAHero() != null) {
                    boolean isOk = false;
                    for (HeroInfoEntity hero : myTeam.getAHero())
                        if (hero != null) isOk = true;

                    if (isOk) {
                        HeroInfoEntity[] aHeroInfo = myTeam.getAHero();
                        long power = Stream.of(aHeroInfo).filter(hero -> hero != null).mapToLong(hero -> IMath.getPower(hero.point)).sum();
                        String strHeroIds = Stream.of(aHeroInfo).filter(hero -> hero != null).map(hero -> String.valueOf(hero.id)).collect(Collectors.joining(","));
                        String strDefTeam = new Gson().toJson(myTeam);
                        if (dbUpdateDefTeam(mUser.getUser().getId(), strDefTeam, power, strHeroIds)) {
                            userArena.setDefTeam(strDefTeam);
                            userArena.setPower(power);
                            UserTeam.saveOrUpdateUserTeam(mUser.getUser(), TeamType.ARENA_CRYSTAL_DEF, myTeam, 0);
                        }
                    }
                }
            }
        }
    }

    private void fixClientErr(AHandler handler, MyUser mUser, Pbmethod.PbListBattleResult.Builder builder) {
        Bonus.receiveListItem(mUser, KEY_DATA, Bonus.viewMaterial(MaterialType.ARENA_TICKET, -1));
        builder.addABonus(Bonus.BONUS_MATERIAL).addABonus(MaterialType.TYPE_USED_ITEM).addABonus(MaterialType.ARENA_TICKET.id)
                .addABonus(mUser.getResources().getMaterial(MaterialType.ARENA_TICKET).getNumber()).addABonus(0);
    }

//    private int getRank(UserArenaCrystalEntity userArena) {
//        int rank = aUserArena.indexOf(userArena);
//        return rank == -1 ? CfgArenaCrystal.config.maxRank + 1 : rank + 1;
//    }

    private UserArenaCrystalEntity getUserArena(AHandler handler, UserEntity user) {
        return getUserArena(handler, user.getId(), user.getServer());
    }

    private UserArenaCrystalEntity getUserArena(AHandler handler, int userId, int serverId) {
        UserArenaCrystalEntity userArena = CfgArenaCrystal.getArenaCrystal(serverId, userId);
        if (userArena == null && handler != null) handler.addErrResponse();
        return userArena;
    }

//    private void resortRanking(UserArenaCrystalEntity userArena) {
//        if (aUserArena.isEmpty()) {
//            aUserArena.add(userArena);
//            mUserArena.put(userArena.getUserId(), userArena);
//        } else {
//            int index = aUserArena.indexOf(userArena);
//            if (index == -1) { // out of list
//                if (aUserArena.get(aUserArena.size() - 1).getPoint() > userArena.getPoint()) return;
//                mUserArena.put(userArena.getUserId(), userArena);
//                aUserArena.add(userArena);
//            }
//            aUserArena.sort(Comparator.comparingInt(UserArenaCrystalEntity::getPoint).reversed().thenComparing(UserArenaCrystalEntity::getDatePoint));
//            while (aUserArena.size() > CfgArenaCrystal.config.maxRank) {
//                UserArenaCrystalEntity removeEntity = aUserArena.get(aUserArena.size() - 1);
//                mUserArena.remove(removeEntity.getUserId());
//                aUserArena.remove(aUserArena.size() - 1);
//            }
//        }
//    }

    private synchronized Pbmethod.PbListUser cacheTop() {
        if (MCache.getInstance().get(keyCache) == null) {
            MCache.getInstance().set(keyCache, "1", MCache.EXPIRE_1S * 10);
            Set<String> topUser = rankController.getTop();
            if (topUser != null && !topUser.isEmpty()) {
                Pbmethod.PbListUser.Builder builder = Pbmethod.PbListUser.newBuilder();
                Iterator<String> iterator = topUser.iterator();
                while (iterator.hasNext()) {
                    Integer userId = new Integer(iterator.next());
                    UserArenaCrystalEntity userArena = CfgArenaCrystal.getArenaCrystal(serverId, userId);
                    UserEntity user = UserOnline.getDbUser(userArena.getUserId());
                    if (userArena != null && user != null) {
                        builder.addAUser(pbUserInfo(userArena, user));
                    }
                }
                pbTop = builder.build();
            }
        }
        return pbTop;
    }

    private Pbmethod.PbUser.Builder pbUserInfo(UserArenaCrystalEntity userArena, UserEntity user) {
        Pbmethod.PbUser.Builder pbUser = user.protoTinyUser();
        pbUser.setInfo(Pbmethod.CommonVector.newBuilder().addALong(userArena.getPoint()));
        BattleTeam.toPbUserProto(pbUser, userArena.getDefTeamEntity());
        return pbUser;
    }

//    private boolean getListTop() {
//        aUserArena = dbListTop();
//        if (aUserArena != null) {
//            mUserArena.clear();
//            aUserArena.forEach(arena -> mUserArena.put(arena.getUserId(), arena));
//            cacheTop();
//            return true;
//        }
//        return false;
//    }
    //endregion

    //region Database
    private List<UserArenaCrystalEntity> dbListTop() {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            return session.createNativeQuery("select * from user_arena_crystal where server_id=" + serverId + " and def_team is not null order by point desc limit 0,3000",
                    UserArenaCrystalEntity.class).getResultList();
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return null;
    }

    boolean dbUpdateBattleResult(UserArenaCrystalEntity userArena1, int point1, UserArenaCrystalEntity userArena2, int point2) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();

            {
                Query query = session.createNativeQuery("update user_arena_crystal set point=point+:point, logs=:logs, daily_free=:dailyFree, date_point=now() where user_id=" + userArena1.getUserId());
                query.setParameter("point", point1);
                query.setParameter("logs", userArena1.getLogs());
                query.setParameter("dailyFree", userArena1.getDailyFree());
                query.executeUpdate();
            }

            {
                Query query = session.createNativeQuery("update user_arena_crystal set point=point+:point, logs=:logs, date_point=now() where user_id=" + userArena2.getUserId());
                query.setParameter("point", point2);
                query.setParameter("logs", userArena2.getLogs());
                query.executeUpdate();
            }

            session.getTransaction().commit();
            return true;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return false;
    }

    /**
     * Cơ chế cache tính bảng xếp hạng
     *
     * @param uArena
     * @return
     */
    private int dbGetRank(UserArenaCrystalEntity uArena) {
//        Integer rank = mRanking50.get(uArena.getUserId());
//        if (rank != null) return rank;
        return rankController.getRank(uArena.getUserId(),RankController.arenaCrystal);
//        String key = String.format("%s:rankCrystal", serverId);
//        if (mRanking3000.isEmpty()) cacheTop3000();
//        else if (StringHelper.isEmpty(JCache.getInstance().getValue(key))) {
//            CompletableFuture.supplyAsync(() -> cacheTop3000());
//        }
//        Integer curRank = mRanking50.get(userId);
//        if (curRank == null) {
//            curRank = mRanking3000.get(userId);
//        }
//        return curRank == null ? 3000 + 1 : curRank;

//        String key = "rank_crystal:" + userId;
//        Integer cacheRank = JCache.getInstance().getIntValue(key);
//        if (cacheRank == null) {
//            Long rank = DBJPA.getNumber(String.format("SELECT cast(`rank` AS UNSIGNED INTEGER)" +
//                    "FROM (SELECT @rank\\:=@rank+1 AS `rank`, user_id\n" +
//                    "      FROM user_arena_crystal, (SELECT @rank\\:=0) r\n" +
//                    "      WHERE server_id=%s\n" +
//                    "      ORDER BY point DESC, date_point ASC\n" +
//                    "     ) t\n" +
//                    "WHERE user_id = %s;", serverId, userId));
//            cacheRank = rank == null ? CfgArenaCrystal.config.maxRank + 1 : rank.intValue();
//            JCache.getInstance().setValue(key, String.valueOf(cacheRank), JCache.EXPIRE_1M * 10);
//        }
//        return cacheRank;
    }

//    private synchronized String cacheTop3000() {
//        String key = String.format("%s:rankCrystal", serverId);
//        JCache.getInstance().setValue(key, "ok", JCache.EXPIRE_1M * 10);
//        Map<Integer, Integer> newRank = new HashMap<>();
//        List values = DBJPA.getList(String.format("select user_id from user_arena_crystal where server_id=%s order by point desc limit 0,%s", serverId, CfgArenaCrystal.config.maxRank));
//        for (int i = 0; i < values.size(); i++) {
//            newRank.put(new Integer(values.get(i).toString()), i + 1);
//        }
//        mRanking3000 = newRank;
//        return "ok";
//    }

    /**
     * Tìm đối thủ kiểu gì bây giờ
     */
    private List<UserArenaCrystalEntity> dbFindOpponent(int curPoint, long power) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            int lowPoint = curPoint * 8 / 10, highPoint = curPoint * 12 / 10;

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

    boolean dbUpdateDefTeam(int userId, String defTeam, long power, String lockedHeroes) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();

            session.createNativeQuery(String.format("update user_hero set locked_crystal = (case when id in (%s) then 1 else 0 end) where user_id=%s;", lockedHeroes, userId)).executeUpdate();

            Query query = session.createNativeQuery("update user_arena_crystal set def_team=:defTeam, power=:power, is_team_null=0 where user_id=" + userId);
            query.setParameter("defTeam", defTeam);
            query.setParameter("power", power);
            query.executeUpdate();
            session.getTransaction().commit();
            return true;
        } catch (
                Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return false;
    }

    /**
     * @return 0: exception
     * 1: không cần trao thưởng
     * 2: cần trao thưởng
     */
    private int dbNeedReward(int eventId, String eventKey) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            List<EventRewardEntity> aReward = session.createNativeQuery(String.format("select * from event_reward where server_id=%s and event_id=%s and event_key='%s'", serverId, eventId, eventKey), EventRewardEntity.class).getResultList();
            return aReward.isEmpty() ? 2 : 1;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return 0;
    }

    private boolean sendRewards(EventRewardEntity eventReward, String... sqls) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            for (String sql : sqls) {
                session.createNativeQuery(sql).executeUpdate();
            }
            session.persist(eventReward);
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

    //region Timer
    int counter;

    @Override
    public void doExpireTurn(int turnId) {
        try {
            if (!initFinish) doJob(); // để gọi nhiều lần tới khi init xong
            else if (++counter % 5 == 0) {
                counter = 0;
                doJob();
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
        addTimer();
    }

    private void doJob() {
        if (CfgServer.isRealServer() || serverId <= 3) {
            boolean seasonOk = checkSeasonBonus(), dailyOk = checkDailyBonus();
            if (seasonOk && dailyOk) {
                if (this.eventId != CfgArenaCrystal.getEventId()) {
                    this.initFinish = false;
                    CfgArenaCrystal.clearCache(serverId);
                    this.eventId = CfgArenaCrystal.getEventId();
                    rankController.init();
                }
                this.initFinish = true;
            }
                backupTop();
        } else {
            if (this.eventId != CfgArenaCrystal.getEventId()) {
                this.initFinish = false;
                CfgArenaCrystal.clearCache(serverId);
                this.eventId = CfgArenaCrystal.getEventId();
            }
            this.initFinish = true;
        }
    }

    private void backupTop() {
//        Calendar ca = Calendar.getInstance();
//        if (ca.get(Calendar.MINUTE) >= 50) {
//            List<UserArenaCrystalEntity> aUserArena = DBJPA.getList("user_arena_crystal", Arrays.asList("server_id", serverId), "order by point desc, date_point asc limit 3000", UserArenaCrystalEntity.class);
//            if (aUserArena != null && !aUserArena.isEmpty())
//                Backup.save(serverId + KEY_DATA, new Gson().toJson(new ArrayList<>(aUserArena)));
//        }
    }

    private boolean checkSeasonBonus() {
        int oldEventId = CfgArenaCrystal.getEventId() - 1;
        EventRewardType eventType = EventRewardType.ARENA_CRYSTAL_SEASON;
        int ret = dbNeedReward(eventType.value, String.valueOf(oldEventId));
        if (ret == 0) return false; // error
        if (ret == 1) return true; // không cần trao thưởng

        String key = String.format("r%s_%s", serverId, eventType.value);
        if (sendRewards(new EventRewardEntity(serverId, eventType.value, String.valueOf(oldEventId)), "update user_arena_crystal set last_point=point, daily_rank=0, daily_receive=1, last_season_rank=0, last_season_receive=0 where server_id=" + serverId + " and def_team is not null",
                String.format("SET @%s=0", key),
                String.format("UPDATE user_arena_crystal SET last_season_rank = @%s\\:=(@%s +1) where server_id=" + serverId + " and is_team_null=0 ORDER BY point DESC, date_point asc limit " + CfgArenaCrystal.config.maxRank, key, key),
                String.format("update user_arena_crystal set point=1000,def_notify=0,logs='[]' where server_id=%s", serverId))) {
            Logs.warn("ArenaCrystal season bonus server=" + serverId);
            return true;
        }
        return false;
    }

    private boolean checkDailyBonus() {
        String eventKey = DateTime.getDateyyyyMMdd(new Date());
        EventRewardType eventType = EventRewardType.ARENA_CRYSTAL_DAILY;
        int hourOfDay = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hourOfDay < 22 || CfgArenaCrystal.firstDaySeason()) return true;

        int ret = dbNeedReward(eventType.value, eventKey);
        if (ret == 0) return false; // error
        if (ret == 1) return true; // không cần trao thưởng

        String key = String.format("r%s_%s", serverId, eventType.value);
        if (sendRewards(new EventRewardEntity(serverId, eventType.value, eventKey), "update user_arena_crystal set daily_rank=0, daily_receive=0 where server_id=" + serverId + " and is_team_null=0",
                String.format("SET @%s=0", key),
                String.format("UPDATE user_arena_crystal SET daily_rank = @%s\\:=(@%s +1) where server_id=%s and is_team_null=0 ORDER BY point DESC, date_point asc limit " + CfgArenaCrystal.config.maxRank, key, key, serverId))) {
            Logs.warn("ArenaCrystal daily bonus server=" + serverId);
            return true;
        }
        return false;
    }

    private void addTimer() {
        TimeCounter.getInstance().addQueue(new TurnInfor(this, 1, 60));
    }
    //endregion
}
