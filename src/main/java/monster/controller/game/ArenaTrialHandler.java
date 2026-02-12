package monster.controller.game;

import com.google.gson.Gson;
import grep.database.DBJPA;
import grep.helper.GUtil;
import grep.helper.StringHelper;
import grep.log.Logs;
import grep.timer.ITimer;
import grep.timer.TimeCounter;
import grep.timer.TurnInfor;
import lombok.NoArgsConstructor;
import monster.cache.memcached.MCache;
import monster.cache.redis.JCache;
import monster.config.*;
import monster.config.lang.Lang;
import monster.config.penum.*;
import monster.controller.AHandler;
import monster.dao.UserDAO;
import monster.dao.mapping.EventRewardEntity;
import monster.dao.mapping.UserArenaTrialEntity;
import monster.dao.mapping.UserEntity;
import monster.dao.mapping.UserPetEntity;
import monster.object.BattleTeam;
import monster.object.MyUser;
import monster.object.RankController;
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
import protocol.Pbmethod;

import javax.persistence.EntityManager;
import javax.persistence.Query;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Arena Trial
 */
@NoArgsConstructor
public class ArenaTrialHandler extends AGame implements ITimer {
    final String KEY_DATA = "arena_trial";

    boolean initFinish = false;
    int eventId = 0;
    Pbmethod.PbListUser pbTop = null;
    RankController rankController;
    String keyCache = "arena_trial_top";

    public ArenaTrialHandler(Map<String, AGame> mGameHandler, int serverId) {
        super(mGameHandler, serverId);
        rankController = RankController.builder().serverId(serverId).numberTop(50).key(String.format("%s:rank:trial", serverId))
                .sql(String.format("select user_id, point from user_arena_trial where server_id=%s order by point desc limit 0,%s", serverId, CfgArenaCrystal.config.maxRank)).build();
    }

    @Override
    public void initAction(Map<String, AGame> mGameHandler) {
        List<Integer> actions = Arrays.asList(TRIAL_STATUS, TRIAL_RECORD, TRIAL_REVENGE, TRIAL_SAVE_DEFENSE_TEAM,
                TRIAL_FIND_OPPONENT, TRIAL_BATTLE, TRIAL_TOP_USER, TRIAL_LAST_SEASON);
        actions.forEach(action -> mGameHandler.put(getKey(action), this));
        CompletableFuture.runAsync(() -> doExpireTurn(-1));
    }

    @Override
    public void doAction(AHandler handler) {
        int actionId = handler.getActionId();
        MyUser mUser = handler.getMUser();
        byte[] requestData = handler.getRequestData();
        if (!initFinish) {
            handler.addErrResponse(handler.getLang(Lang.data_processing));
            return;
        }
        if (eventId != CfgArenaTrial.getEventId()) {
            handler.addErrResponse(handler.getLang(Lang.data_processing));
            return;
        }
        if (!CfgArenaTrial.isOpen() && actionId != TRIAL_LAST_SEASON) {
            handler.addErrResponse(handler.getLang(Lang.err_event_not_start));
            return;
        }
        if (mUser.getUser().getLevel() < CfgLimitFunction.config.level.trialChampion) {
            handler.addErrResponse(String.format(handler.getLang(Lang.user_function_level_required), CfgLimitFunction.config.level.trialChampion));
            return;
        }

        try {
            switch (actionId) {
                case TRIAL_STATUS: // done
                    trialStatus(handler, mUser, requestData);
                    break;
                case TRIAL_SAVE_DEFENSE_TEAM: // done
                    trialSaveDefenseTeam(handler, mUser, requestData);
                    break;
                case TRIAL_TOP_USER:
//                handler.addResponse(topUsers);
                    topSeason(handler, mUser);
                    break;
                case TRIAL_LAST_SEASON:
                    topLastSeason(handler, mUser);
                    break;
                default:
                    UserArenaTrialEntity userArena = getUserArena(handler, mUser.getUser());
                    if (userArena != null) {
                        if (StringHelper.isEmpty(userArena.getDefTeam())) {
                            handler.addErrResponse();
                            return;
                        }
                        switch (actionId) {
                            case TRIAL_RECORD: // done
                                handler.addResponse(userArena.toLogProto());
                                break;
                            case TRIAL_REVENGE: // done
                                revenge(handler, mUser, userArena, requestData);
                                break;
                            case TRIAL_FIND_OPPONENT: // done
                                findOpponent(handler, mUser, requestData);
                                break;
                            case TRIAL_BATTLE: // done
                                battle(handler, mUser, requestData, userArena, false);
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
        List<UserArenaTrialEntity> aUserArena = DBJPA.getList("user_arena_trial", Arrays.asList("server_id", serverId), "order by last_point desc limit 50", UserArenaTrialEntity.class);
        UserArenaTrialEntity myArena = (UserArenaTrialEntity) DBJPA.getUnique("user_arena_trial", UserArenaTrialEntity.class, "user_id", mUser.getUser().getId());

        Pbmethod.PbListUser.Builder builder = Pbmethod.PbListUser.newBuilder();
        if (myArena != null) {
            builder.addAUser(mUser.getUser().protoTinyUser().setInfo(Pbmethod.CommonVector.newBuilder().addALong(myArena.getLastPoint())));
            builder.setMyRank(myArena.getLastSeasonRank() == -1 ? 9999 : myArena.getLastSeasonRank());
        } else {
            builder.addAUser(mUser.getUser().protoTinyUser().setInfo(Pbmethod.CommonVector.newBuilder().addALong(0)));
            builder.setMyRank(9999);
        }

        for (int i = 0; i < aUserArena.size(); i++) {
            UserArenaTrialEntity userArena = aUserArena.get(i);
            UserEntity user = UserOnline.getDbUser(userArena.getUserId());
            if (user != null)
                builder.addAUser(user.protoTinyUser().setInfo(Pbmethod.CommonVector.newBuilder().addALong(userArena.getLastPoint())));
        }
        handler.addResponse(builder.build());
    }

    private void checkNotify(AHandler handler, UserArenaTrialEntity userArena) {
        if (userArena.getDefNotify() == 1) {
            userArena.updateNotify(0);
            handler.addResponse(TRIAL_HAS_RECORD, null);
        }
    }

    private void battle(AHandler handler, MyUser mUser, byte[] requestData, UserArenaTrialEntity myArena, boolean isRevenge) {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        if (aLong.size() != BattleConfig.TEAM_INPUT * 3 + 1) {
            handler.addErrResponse(handler.getLang(Lang.err_params));
            return;
        }
        if (mUser.getResources().getMaterial(MaterialType.ARENA_TICKET).getNumber() < 3) {
//            handler.addErrResponse(handler.getLang(Lang.err_not_enough_material));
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

        UserArenaTrialEntity oppArena = getUserArena(null, oppId, mUser.getUser().getServer());
        if (oppArena == null || myArena == null) {
            handler.addErrResponse();
            return;
        }
        BattleTeam defTeam = oppArena.getDefTeamEntity();
        if (defTeam.isEmpty()) defTeam = UserTeam.getFakeThreeTeam();

        BattleResultEntityNew battleResult = BattleUtil.battleNew(BattleType.PVP, myTeam.getAHero(), myTeam.getAPet(), defTeam.getAHero(), defTeam.getAPet());
        int[] point = CfgArenaCrystal.calculatePoint(myArena.getPoint(), oppArena.getPoint(), battleResult.isWin());
        int atkPoint = myArena.addPoint(point[0]);
        int defPoint = oppArena.addPoint(point[1]);

        UserEntity oppUserEntity = new UserDAO().getUser(oppId);
        String title = Lang.getTitle("title_trial_fight");
//        String title = Lang.instance().isVi() ? "Liên đấu với " : "Fight in Grand Arena with ";
        Pbmethod.PbListBattleResult.Builder builder = battleResult.toProto(mUser.getUser(), oppUserEntity, title + oppUserEntity.getName());
        myArena.addLog(myArena.getUserId(), oppUserEntity, atkPoint, (int) builder.getBattleId(), battleResult.isWin());
        oppArena.addLog(myArena.getUserId(), mUser.getUser(), defPoint, (int) builder.getBattleId(), !battleResult.isWin());

        if (dbUpdateBattleResult(myArena, oppArena)) {
            if (battleResult.isWin()) {
                List<Long> aBonus = CfgArenaCrystal.getBattleBonus(mUser.getUser().getLevel());
                builder.addAllABonus(Bonus.receiveListItem(mUser, KEY_DATA, aBonus));
                builder.addAllAFakeBonus(CfgArenaCrystal.getBattleBonus(mUser.getUser().getLevel()))
                        .addAllAFakeBonus(CfgArenaCrystal.getBattleBonus(mUser.getUser().getLevel()));
            }
            fixClientErr(handler, mUser, builder);
            builder.setInfo(handler.getCommonVector(myArena.getPoint(), atkPoint, oppArena.getPoint(), defPoint));
            handler.addResponse(TRIAL_BATTLE, builder.build());
            if (aSearchIds != null) aSearchIds.remove(new Integer(oppId));
            EventMonitor.getInstance().addDropItem(mUser.getUser().getId(), EventType.ARENA_3, battleResult.isWin() ? 2 : 1);
//            resortRanking(myArena);
//            resortRanking(oppArena);
//            cacheTop();
            handler.addResponse(IAction.UPDATE_BONUS, handler.getCommonVector((long) Bonus.BONUS_MATERIAL, (long) MaterialType.TYPE_USED_ITEM, (long) MaterialType.GLORY_COIN.id,
                    mUser.getResources().getMaterial(MaterialType.GLORY_COIN).getNumber(), 0L));
            Actions.save(mUser.getUser(), KEY_DATA, "attack", "point", myArena.getPoint(), "addPoint", atkPoint,
                    "oppId", oppId, "oppPoint", oppArena.getPoint(), "oppAddPoint", defPoint);
            Actions.save(oppUserEntity, KEY_DATA, "def", "point", oppArena.getPoint(), "addPoint", defPoint,
                    "oppId", mUser.getUser().getId(), "oppPoint", myArena.getPoint(), "oppAddPoint", atkPoint);
            rankController.updatePoint(myArena.getUserId(), myArena.getPoint(), oppArena.getUserId(), oppArena.getPoint());
            checkUpdateDefenseTeam(mUser, myArena);
            if (battleResult.isWin()) oppArena.updateNotify(1);
            CfgHeroExpert.checkUpdate(mUser, battleResult.aResult, myTeam, 2);
        }
    }

    void revenge(AHandler handler, MyUser mUser, UserArenaTrialEntity userArena, byte[] requestData) {
        int oppId = (int) CommonProto.parseCommonVector(requestData).getALong(0);
        if (userArena.canRevenge(oppId)) {
            String kCache = String.format("%s:trial_revenge:%s", mUser.getUser().getId(), oppId);
            Long lastRevenge = JCache.getInstance().getLongValue(kCache);
            if (lastRevenge == -1) {
                battle(handler, mUser, requestData, userArena, true);
                JCache.getInstance().setValue(kCache, String.valueOf(System.currentTimeMillis()), JCache.EXPIRE_1M);
            } else {
                long seconds = 60 - (System.currentTimeMillis() - lastRevenge) / 1000;
                handler.addErrResponse(String.format(handler.getLang(Lang.wait_time_revenge_arena), seconds < 0 ? 1 : seconds));
            }
        } else handler.addErrResponse(handler.getLang(Lang.err_params));
    }

    void findOpponent(AHandler handler, MyUser mUser, byte[] requestData) {
        UserArenaTrialEntity userArena = getUserArena(handler, mUser.getUser());
        if (userArena != null) {
            List<UserArenaTrialEntity> aOpp = dbFindOpponent(userArena.getPoint(), mUser.getUser().getPower());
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
                aOpp.sort(Comparator.comparingLong(UserArenaTrialEntity::getPower).reversed());
                while (aOpp.size() > 12) {
                    int index = new Random().nextInt(aOpp.size());
                    if (index > 3) aOpp.remove(index);
                }
            }

            aOpp.sort(Comparator.comparingInt(UserArenaTrialEntity::getPoint).reversed());

            List<UserEntity> aUser = new UserDAO().getListUser(aOpp.stream().map(opp -> String.valueOf(opp.getUserId())).collect(Collectors.joining(",")));
            if (aOpp.size() != aUser.size()) {
                handler.addErrResponse(handler.getLang(Lang.err_params));
                return;
            }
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
    }

    void trialSaveDefenseTeam(AHandler handler, MyUser mUser, byte[] requestData) {
        UserArenaTrialEntity userArena = getUserArena(handler, mUser.getUser());
        if (userArena != null) {
            List<Long> heroIds = CommonProto.parseCommonVector(requestData).getALongList();
            if (heroIds.size() != BattleConfig.TEAM_INPUT * 3) {
                handler.addErrResponse(handler.getLang(Lang.err_params));
                return;
            }
            BattleTeam myTeam = BattleTeam.getInstance(mUser, heroIds);
            HeroInfoEntity[] aHero = myTeam.getAHero();
            boolean isOk = false;
            for (int i = 0; i < 6; i++) {
                if (aHero[i] != null) isOk = true;
            }
            if (!isOk) {
                handler.addErrResponse(handler.getLang(Lang.err_params));
                return;
            }
            //
            isOk = false;
            for (int i = 6; i < 12; i++) {
                if (aHero[i] != null) isOk = true;
            }
            if (!isOk) {
                handler.addErrResponse(handler.getLang(Lang.err_params));
                return;
            }
            //
            isOk = false;
            for (int i = 12; i < 18; i++) {
                if (aHero[i] != null) isOk = true;
            }
            if (!isOk) {
                handler.addErrResponse(handler.getLang(Lang.err_params));
                return;
            }

            //Check pet trùng nhau
            isOk = true;
            List<Integer> listPetId = new ArrayList<>();
            UserPetEntity[] aPet = myTeam.getAPet();
            for (UserPetEntity pet : aPet){
                if (pet == null) continue;
                if (listPetId.contains(pet.getPetId())){
                    isOk = false;
                    break;
                }
                listPetId.add(pet.getPetId());
            }
            if (!isOk) {
                handler.addErrResponse(handler.getLang(Lang.err_params));
                return;
            }

            long power = Stream.of(aHero).filter(hero -> hero != null).mapToLong(hero -> IMath.getPower(hero.point)).sum();
            String strHeroIds = Stream.of(aHero).filter(hero -> hero != null).map(hero -> String.valueOf(hero.id)).collect(Collectors.joining(","));
            String strDefTeam = new Gson().toJson(myTeam);
            if (dbUpdateDefTeam(mUser.getUser().getId(), strDefTeam, power, strHeroIds)) {
                userArena.setDefTeam(strDefTeam);
                userArena.setPower(power);
                mUser.getResources().heroes.forEach(hero -> hero.setLockedTrial(heroIds.contains((long) hero.getId()) ? 1 : 0));
                handler.addResponse(null);
                UserTeam.saveOrUpdateUserTeam(mUser.getUser(), TeamType.ARENA_TRIAL_DEF, myTeam, 0);
            } else handler.addErrResponse();
        }
    }

    void trialStatus(AHandler handler, MyUser mUser, byte[] requestData) {
        UserArenaTrialEntity userArena = getUserArena(handler, mUser.getUser());
        if (userArena != null) {
            Pbmethod.ListCommonVector.Builder builder = Pbmethod.ListCommonVector.newBuilder();
            builder.addAVector(Pbmethod.CommonVector.newBuilder().addALong(mUser.getUser().getPower()).addALong(dbGetRank(userArena))
                    .addALong(userArena.getPoint()).addALong(CfgArenaCrystal.config.feeTicket).addALong(3));
            {
                BattleTeam team = userArena.getDefTeamEntity();
                if (team == null) builder.addAVector(Pbmethod.CommonVector.newBuilder().build());
                else {
                    Pbmethod.CommonVector.Builder cmm = Pbmethod.CommonVector.newBuilder();
                    for (int i = 0; i < team.getAHero().length; i++) {
                        cmm.addALong(team.getAHero()[i] == null ? 0 : team.getAHero()[i].id);
                        if ((i + 1) % BattleConfig.TEAM_HERO_SIZE == 0) {
                            UserPetEntity uPet = team.getAPet()[i / BattleConfig.TEAM_HERO_SIZE];
                            cmm.addALong(uPet == null ? 0 : uPet.getPetId());
                        }
                    }
                    builder.addAVector(cmm);
                }
            }
            handler.addResponse(builder.build());
            checkNotify(handler, userArena);
        }
    }
    //endregion

    //region Logic
    public void checkUpdateDefenseTeam(MyUser mUser, UserArenaTrialEntity userArena) {
        if (userArena != null) {
            BattleTeam defTeam = userArena.getDefTeamEntity();
            if (defTeam != null) {
                HeroInfoEntity[] aHero = defTeam.getAHero();
                UserPetEntity[] aPet = defTeam.getAPet();
                List<Long> heroIds = new ArrayList<>();

                for (int i = 0; i < aHero.length; i++) {
                    HeroInfoEntity hero = aHero[i];
                    heroIds.add(hero == null ? 0L : hero.id);
                    if (i == BattleConfig.TEAM_HERO_SIZE - 1) { // end of team -> add pet
                        UserPetEntity pet = aPet[i / BattleConfig.TEAM_HERO_SIZE];
                        heroIds.add(pet == null ? 0L : pet.getPetId());
                    }
                }

                BattleTeam myTeam = BattleTeam.getInstance(mUser, heroIds);
                if (myTeam != null && myTeam.getAHero() != null) {
                    aHero = myTeam.getAHero();
                    boolean isOk = false;
                    for (int i = 0; i < 6; i++) {
                        if (aHero[i] != null) isOk = true;
                    }
                    if (!isOk) {
                        return;
                    }
                    //
                    isOk = false;
                    for (int i = 6; i < 12; i++) {
                        if (aHero[i] != null) isOk = true;
                    }
                    if (!isOk) {
                        return;
                    }
                    //
                    isOk = false;
                    for (int i = 12; i < 18; i++) {
                        if (aHero[i] != null) isOk = true;
                    }
                    if (!isOk) {
                        return;
                    }

                    long power = Stream.of(aHero).filter(hero -> hero != null).mapToLong(hero -> IMath.getPower(hero.point)).sum();
                    String strHeroIds = Stream.of(aHero).filter(hero -> hero != null).map(hero -> String.valueOf(hero.id)).collect(Collectors.joining(","));
                    String strDefTeam = new Gson().toJson(myTeam);
                    if (dbUpdateDefTeam(mUser.getUser().getId(), strDefTeam, power, strHeroIds)) {
                        userArena.setDefTeam(strDefTeam);
                        userArena.setPower(power);
                        UserTeam.saveOrUpdateUserTeam(mUser.getUser(), TeamType.ARENA_TRIAL_DEF, myTeam, 0);
                    }
                }
            }
        }
    }

    private void fixClientErr(AHandler handler, MyUser mUser, Pbmethod.PbListBattleResult.Builder builder) {
        Bonus.receiveListItem(mUser, KEY_DATA, Bonus.viewMaterial(MaterialType.ARENA_TICKET, -3));
        builder.addABonus(Bonus.BONUS_MATERIAL).addABonus(MaterialType.TYPE_USED_ITEM).addABonus(MaterialType.ARENA_TICKET.id)
                .addABonus(mUser.getResources().getMaterial(MaterialType.ARENA_TICKET).getNumber()).addABonus(0);
    }

//    int getRank(UserArenaTrialEntity userArena) {
//        int rank = aUserArena.indexOf(userArena);
//        return rank == -1 ? CfgArenaCrystal.config.maxRank + 1 : rank + 1;
//    }

    UserArenaTrialEntity getUserArena(AHandler handler, UserEntity user) {
        return getUserArena(handler, user.getId(), user.getServer());
    }

    private UserArenaTrialEntity getUserArena(AHandler handler, int userId, int serverId) {
        UserArenaTrialEntity userArena = CfgArenaTrial.getArenaTrial(serverId, userId);
        if (userArena == null && handler != null) handler.addErrResponse();
        return userArena;
    }

//    private void resortRanking(UserArenaTrialEntity userArena) {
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
//            aUserArena.sort(Comparator.comparingInt(UserArenaTrialEntity::getPoint).reversed().thenComparing(UserArenaTrialEntity::getDatePoint));
//            while (aUserArena.size() > CfgArenaCrystal.config.maxRank) {
//                UserArenaTrialEntity removeEntity = aUserArena.get(aUserArena.size() - 1);
//                mUserArena.remove(removeEntity.getUserId());
//                aUserArena.remove(aUserArena.size() - 1);
//            }
//        }
//    }

//    private synchronized Pbmethod.PbListUser cacheTop() {
//        Map<Integer, Integer> newRank = new HashMap<>();
//        MCache.getInstance().set(keyCache, "1", MCache.EXPIRE_1S * 10);
//        List<UserArenaTrialEntity> aUserArena = DBJPA.getList("user_arena_trial", Arrays.asList("server_id", serverId), "order by point desc, date_point asc limit 50", UserArenaTrialEntity.class);
//        Pbmethod.PbListUser.Builder builder = Pbmethod.PbListUser.newBuilder();
//        for (int i = 0; i < aUserArena.size(); i++) {
//            UserArenaTrialEntity userArena = aUserArena.get(i);
//            UserEntity user = UserOnline.getDbUser(userArena.getUserId());
//            if (user != null) {
//                builder.addAUser(pbUserInfo(userArena, user));
//                newRank.put(userArena.getUserId(), i + 1);
//            }
//        }
//        pbTop = builder.build();
//        mRanking50 = newRank;
//        return pbTop;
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
                    UserArenaTrialEntity userArena = CfgArenaTrial.getArenaTrial(serverId, userId);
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

    private Pbmethod.PbUser.Builder pbUserInfo(UserArenaTrialEntity userArena, UserEntity user) {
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
    private List<UserArenaTrialEntity> dbListTop() {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            return session.createNativeQuery("select * from user_arena_trial where server_id=" + serverId + " and def_team is not null order by point desc limit 0,3000",
                    UserArenaTrialEntity.class).getResultList();
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return null;
    }

    boolean dbUpdateBattleResult(UserArenaTrialEntity userArena1, UserArenaTrialEntity userArena2) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();

            for (UserArenaTrialEntity userArena : Arrays.asList(userArena1, userArena2)) {
                Query query = session.createNativeQuery("update user_arena_trial set point=:point, logs=:logs where user_id=" + userArena.getUserId());
                query.setParameter("point", userArena.getPoint());
                query.setParameter("logs", userArena.getLogs());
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

    private int dbGetRank(UserArenaTrialEntity uArena) {
//        Integer rank = mRanking50.get(uArena.getUserId());
//        if (rank != null) return rank;
        return rankController.getRank(uArena.getUserId(), RankController.arenaTrial);
//        if (mRanking3000.isEmpty()) cacheTop3000();
//        else if (StringHelper.isEmpty(JCache.getInstance().getValue(String.format("%s:rankTrial", serverId)))) {
//            CompletableFuture.supplyAsync(() -> cacheTop3000());
//        }
//        Integer curRank = mRanking50.get(userId);
//        if (curRank == null) {
//            curRank = mRanking3000.get(userId);
//        }
//        return curRank == null ? 3000 + 1 : curRank;

//        return curRank == null ? 3000 + 1 : curRank;
//        String key = "rank_trial:" + userId;
//        Integer cacheRank = JCache.getInstance().getIntValue(key);
//        if (cacheRank == null) {
//            Long rank = DBJPA.getNumber(String.format("SELECT cast(`rank` AS UNSIGNED INTEGER)\n" +
//                    "FROM (SELECT @rank\\:=@rank+1 AS `rank`, user_id\n" +
//                    "      FROM user_arena_trial, (SELECT @rank\\:=0) r\n" +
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
//        String key = String.format("%s:rankTrial", serverId);
//        JCache.getInstance().setValue(key, "ok", JCache.EXPIRE_1M * 10);
//        Map<Integer, Integer> newRank = new HashMap<>();
//        List values = DBJPA.getList(String.format("select user_id from user_arena_trial where server_id=%s order by point desc limit 0,%s", serverId, CfgArenaCrystal.config.maxRank));
//        for (int i = 0; i < values.size(); i++) {
//            newRank.put(new Integer(values.get(i).toString()), i + 1);
//        }
//        mRanking3000 = newRank;
//        return "ok";
//    }

    List<UserArenaTrialEntity> dbFindOpponent(int curPoint, long power) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            int lowPoint = curPoint * 8 / 10, highPoint = curPoint * 12 / 10;

            List<UserArenaTrialEntity> aUserArena = new ArrayList<>();
            aUserArena.addAll(session.createNativeQuery("select * from user_arena_trial " +
                    "where server_id=" + serverId + " and point<" + highPoint + " and is_team_null=0 order by point desc limit 20", UserArenaTrialEntity.class).getResultList());
            if (!aUserArena.isEmpty() && aUserArena.get(aUserArena.size() - 1).getPoint() <= curPoint) {
                aUserArena.addAll(session.createNativeQuery("select * from user_arena_trial " +
                        "where server_id=" + serverId + " and point>" + curPoint + " and is_team_null=0 order by point asc limit 20", UserArenaTrialEntity.class).getResultList());
            }
            aUserArena.addAll(session.createNativeQuery("select * from user_arena_trial " +
                    "where server_id=" + serverId + " and point<" + lowPoint + " and is_team_null=0 order by point desc limit 10", UserArenaTrialEntity.class).getResultList());
            aUserArena.addAll(session.createNativeQuery("select * from user_arena_trial " +
                    "where server_id=" + serverId + " and power<" + power + " and is_team_null=0 order by power desc limit 10", UserArenaTrialEntity.class).getResultList());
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
            session.createNativeQuery(String.format("update user_hero set locked_trial = (case when id in (%s) then 1 else 0 end) where user_id=%s;", lockedHeroes, userId)).executeUpdate();
            Query query = session.createNativeQuery("update user_arena_trial set def_team=:defTeam, power=:power, is_team_null=0 where user_id=" + userId);
            query.setParameter("defTeam", defTeam);
            query.setParameter("power", power);
            query.executeUpdate();
            session.getTransaction().commit();
            return true;
        } catch (Exception ex) {
            Logs.error("defTeamLength = " + defTeam.length() + " -> " + GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return false;
    }

    UserArenaTrialEntity dbGetUserArenaTrial(int userId, int serverId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            List<UserArenaTrialEntity> aUserArena = session.createNativeQuery("select * from user_arena_trial where user_id=" + userId, UserArenaTrialEntity.class).getResultList();
            if (aUserArena.isEmpty()) {
                UserArenaTrialEntity userArena = new UserArenaTrialEntity(userId, serverId);
                session.getTransaction().begin();
                session.persist(userArena);
                session.getTransaction().commit();
                return userArena;
            }
            return aUserArena.get(0);
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return null;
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
            boolean seasonOk = checkSeasonBonus();
            if (seasonOk) {
                if (this.eventId != CfgArenaTrial.getEventId()) {
                    this.initFinish = false;
                    CfgArenaTrial.clearCache(serverId);
                    this.eventId = CfgArenaTrial.getEventId();
                    rankController.init();
                }
                this.initFinish = true;
            }
            backupTop();
        } else {
            if (this.eventId != CfgArenaTrial.getEventId()) {
                this.initFinish = false;
                CfgArenaTrial.clearCache(serverId);
                this.eventId = CfgArenaTrial.getEventId();
            }
            this.initFinish = true;
        }
    }

    private void backupTop() {
//        Calendar ca = Calendar.getInstance();
//        if (ca.get(Calendar.MINUTE) >= 50) {
//            List<UserArenaTrialEntity> aUserArena = DBJPA.getList("user_arena_trial", Arrays.asList("server_id", serverId), "order by point desc, date_point asc limit 3000", UserArenaTrialEntity.class);
//            if (aUserArena != null && !aUserArena.isEmpty())
//                Backup.save(serverId + KEY_DATA, new Gson().toJson(new ArrayList<>(aUserArena)));
//        }
    }

    public boolean checkSeasonBonus() {
        if (CfgArenaTrial.isOpen()) return true; // Đang sự kiện thì không trao thưởng

        int oldEventId = CfgArenaTrial.getEventId();
        EventRewardType eventType = EventRewardType.ARENA_TRIAL_SEASON;

        int ret = dbNeedReward(eventType.value, String.valueOf(oldEventId));
        if (ret == 0) return false; // error
        if (ret == 1) return true; // không cần trao thưởng

        String key = String.format("r%s_%s", serverId, eventType.value);
        if (sendRewards(new EventRewardEntity(serverId, eventType.value, String.valueOf(oldEventId)), "update user_arena_trial set last_point=point, daily_rank=0, daily_receive=1, last_season_rank=0, last_season_receive=0 where server_id=" + serverId + " and is_team_null=0",
                String.format("SET @%s=0", key),
                String.format("update user_arena_trial SET last_season_rank = @%s\\:=(@%s +1) where server_id=" + serverId + " and is_team_null=0 ORDER BY point DESC, date_point asc limit " + CfgArenaTrial.config.maxRank, key, key),
                String.format("update user_arena_trial set point=1000,def_notify=0,logs='[]' where server_id=%s", serverId))) {
            Logs.warn("ArenaTrial season bonus server=" + serverId);
            return true;
        }
        return false;
    }

    public void addTimer() {
        TimeCounter.getInstance().addQueue(new TurnInfor(this, 1, 60));
    }
    //endregion
}
