package monster.controller.game;

import com.google.gson.Gson;
import grep.database.DBJPA;
import grep.helper.GUtil;
import grep.helper.NumberUtil;
import grep.helper.StringHelper;
import grep.log.Logs;
import grep.timer.ITimer;
import grep.timer.TimeCounter;
import grep.timer.TurnInfor;
import lombok.NoArgsConstructor;
import monster.config.*;
import monster.config.lang.Lang;
import monster.config.penum.BattleType;
import monster.config.penum.FunctionType;
import monster.config.penum.MaterialType;
import monster.config.penum.TeamType;
import monster.controller.AHandler;
import monster.dao.ArenaDAO;
import monster.dao.mapping.*;
import monster.object.BattleTeam;
import monster.object.MyUser;
import monster.object.SwapPointReceive;
import monster.protocol.CommonProto;
import monster.server.AppConfig;
import monster.service.battle.common.entity.HeroInfoEntity;
import monster.service.battle.dependence.BattleConfig;
import monster.service.battle.dependence.BattleResultEntity;
import monster.service.battle.dependence.BattleUtil;
import monster.service.battle.dependence.IMath;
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
 * Arena Swap
 */
@NoArgsConstructor
public class ArenaSwapHandler extends AGame implements ITimer {
    final String KEY_DATA = "arena_swap";

    private ArenaDAO dao = new ArenaDAO();
    boolean initFinish = false;
    private Map<Integer, BattleResolve> mBattleResolve = new HashMap<>();

    public ArenaSwapHandler(Map<String, AGame> mGameHandler, int serverId) {
        super(mGameHandler, serverId);
        if (CfgServer.isRealServer()) CompletableFuture.runAsync(() -> doExpireTurn(-1));
    }

    private synchronized BattleResolve getBattleResolve(int cluster) {
        if (!mBattleResolve.containsKey(cluster)) mBattleResolve.put(cluster, new BattleResolve(cluster));
        return mBattleResolve.get(cluster);
    }

    @Override
    public void initAction(Map<String, AGame> mGameHandler) {
        List<Integer> actions = Arrays.asList(SWAP_STATUS, SWAP_RECORD, SWAP_SAVE_DEFENSE_TEAM,
                SWAP_FIND_OPPONENT, SWAP_BATTLE, SWAP_TOP_RANK, SWAP_LAST_SEASON, SWAP_TOP_POINT,
                SWAP_FINAL, SWAP_FINAL_RESULT, SWAP_BUY_TICKET,
                SWAP_BET, SWAP_BET_HISTORY, SWAP_FINAL_NEW);
        actions.forEach(action -> mGameHandler.put(getKey(action), this));
    }

    @Override
    public void doAction(AHandler handler) {
        if (AppConfig.isDeepServer()){
            return;
        }

        if (CfgArenaSwap.forceClosed() || !FunctionType.ARENA_SWAP.isEnable()) {
            handler.addErrResponse("Event is closed");
            return;
        }
//        if (!initFinish) {
//            handler.addErrResponse(handler.getLang(Lang.data_processing));
//            return;
//        }
//        if (eventId != CfgArenaSwap.getEventId()) {
//            handler.addErrResponse(handler.getLang(Lang.data_processing));
//            return;
//        }
        int actionId = handler.getActionId();
        MyUser mUser = handler.getMUser();
        byte[] requestData = handler.getRequestData();
        if (mUser.getUser().getLevel() < 80) {
            handler.addErrResponse(String.format(handler.getLang(Lang.user_function_level_required), 80));
            return;
        }
        if (!CfgArenaSwap.isServerEnable(mUser.getUser().getServer())) {
            handler.addErrResponse(handler.getLang(Lang.arena_not_open));
            return;
        }
        try {
            switch (actionId) {
                case SWAP_STATUS: // done

                    status(handler, mUser);
                    break;
                case SWAP_SAVE_DEFENSE_TEAM: // done
                    saveDefenseTeam(handler, mUser, requestData);
                    break;
                case SWAP_TOP_RANK:
                    topRank(handler, mUser);
                    break;
                case SWAP_TOP_POINT:
                    topPoint(handler, mUser);
                    break;
                case SWAP_LAST_SEASON:
                    topLastSeason(handler, mUser);
                    break;
                default:
                    UserArenaSwapEntity userArena = getUserArena(handler, mUser.getUser());
                    if (userArena != null) {
                        if (StringHelper.isEmpty(userArena.getDefTeam()) && CfgArenaSwap.isStateSwap()) {
                            handler.addErrResponse();
                            return;
                        }
                        switch (actionId) {
                            case SWAP_BUY_TICKET:
                                buyTicket(handler, mUser, requestData, userArena);
                                break;
                            case SWAP_RECORD: // done
                                handler.addResponse(userArena.toLogProto());
                                break;
                            case SWAP_FIND_OPPONENT: // done
                                findOpponent(handler, mUser, requestData);
                                break;
                            case SWAP_BATTLE: // done
                                getBattleResolve(getCluster(mUser.getUser().getServer())).battle(handler, mUser, requestData, userArena);
                                break;
                            case SWAP_FINAL:
                                finalPrepared(handler, mUser);
                                break;
                            case SWAP_FINAL_RESULT:
                                finalResult(handler, mUser);
                                break;
                            case SWAP_FINAL_NEW:
                                finalPreparedNew(handler, mUser);
                                break;
                            case SWAP_BET:
                                bet(handler, mUser, CommonProto.parseCommonVector(requestData).getALongList());
                                break;
                            case SWAP_BET_HISTORY:
                                betHistory(handler, mUser);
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
    private void bet(AHandler handler, MyUser mUser, List<Long> aLong) {
//        if (CfgServer.maintain(handler)) {
//            return;
//        }
        int matchIndex = aLong.get(0).intValue();
        int betNumber = aLong.get(1).intValue();
        if (betNumber != 1) betNumber = 2;

        UserMaterialEntity uMaterial = mUser.getResources().getMaterial(MaterialType.GUILD_COIN);
        if (uMaterial.getNumber() < 1000) {
            handler.addErrResponse(handler.getLang(Lang.err_not_enough_material));
            return;
        }
        int eventId = CfgArenaSwap.getEventId();
        UserArenaSwapBetEntity userBet = UserArenaSwapBetEntity.builder().clusterId(CfgArenaSwap.getCluster(mUser.getUser().getServer()))
                .eventId(eventId).userId(mUser.getUser().getId()).matchIndex(matchIndex).betNumber(betNumber).build();
        List<Long> aBonus = Bonus.receiveListItem(mUser, "swap_bet_" + matchIndex, Bonus.viewMaterial(MaterialType.GUILD_COIN, -1000));
        if (aBonus.isEmpty()) {
            handler.addErrResponse();
            return;
        }
        DBJPA.save(userBet);
        handler.addResponse(handler.getCommonVector(aBonus));
    }

    private void betHistory(AHandler handler, MyUser mUser) {
        int eventId = CfgArenaSwap.getEventId();
        List<UserArenaSwapBetEntity> aUserBet = DBJPA.getList("user_arena_swap_bet", Arrays.asList("event_id", eventId, "user_id", mUser.getUser().getId()), "order by id desc", UserArenaSwapBetEntity.class);
        List<UserArenaSwapFinalEntity> aUserArenaFinal = DBJPA.getList("user_arena_swap_final", Arrays.asList("event_id", eventId, "cluster", CfgArenaSwap.getCluster(mUser.getUser().getServer())), "order by id asc", UserArenaSwapFinalEntity.class);

        Pbmethod.ListCommonVector.Builder builder = Pbmethod.ListCommonVector.newBuilder();
        aUserBet.forEach(bet -> {
            if (aUserArenaFinal.size() > bet.getMatchIndex()) {
                builder.addAVector(aUserArenaFinal.get(bet.getMatchIndex()).toProtoFinal());
                builder.addAVector(Pbmethod.CommonVector.newBuilder()
                        .addALong(bet.getBetNumber()).addALong(bet.getResult()).addALong(aUserArenaFinal.get(bet.getMatchIndex()).getNumber())
                        .build());
            }
        });
        handler.addResponse(builder.build());
    }

    private void finalPreparedNew(AHandler handler, MyUser mUser) {
        int eventId = CfgArenaSwap.getEventId();
        int cluster = CfgArenaSwap.getCluster(mUser.getUser().getServer());
        List<UserArenaSwapFinalEntity> aUserArenaFinal = DBJPA.getList("user_arena_swap_final", Arrays.asList("event_id", eventId, "cluster", cluster), "order by id asc", UserArenaSwapFinalEntity.class);
        List<UserArenaSwapBetEntity> aUserBet = DBJPA.getList("user_arena_swap_bet", Arrays.asList("event_id", eventId, "user_id", mUser.getUser().getId()), "order by id desc", UserArenaSwapBetEntity.class);
        if (aUserArenaFinal != null && !aUserArenaFinal.isEmpty()) {
            Calendar ca = Calendar.getInstance();
            long countdown = 0;
            Pbmethod.ListCommonVector.Builder builder = Pbmethod.ListCommonVector.newBuilder();
            { // countdown to next round
                for (UserArenaSwapFinalEntity finalEntity : aUserArenaFinal) {
                    if (finalEntity.getBattleId() == 0) {
                        countdown = CfgArenaSwap.getCountdown();
                        break;
                    }
                }
                builder.addAVector(Pbmethod.CommonVector.newBuilder().addALong(countdown).build());
            }
            {
                for (int i = 0; i < aUserArenaFinal.size(); i++) {
                    UserArenaSwapBetEntity betEntity = findBetEntity(aUserBet, i);
                    UserArenaSwapFinalEntity finalEntity = aUserArenaFinal.get(i);
                    builder.addAVector(finalEntity.toProtoFinal());
                    builder.addAVector(handler.getCommonVector(betEntity == null ? 0 : betEntity.getBetNumber()));
                }
            }
            handler.addResponse(builder.build());
        } else handler.addErrResponse(handler.getLang(Lang.data_processing));
    }

    private void buyTicket(AHandler handler, MyUser mUser, byte[] requestData, UserArenaSwapEntity userArena) {
        if (CfgArenaSwap.config.maxBuyTicket <= userArena.getBuyNumber() || !CfgArenaSwap.isStateSwap()) {
            handler.addErrResponse(handler.getLang(Lang.err_max_buy));
            return;
        }

        int numberRemain = CfgArenaSwap.config.maxBuyTicket - userArena.getBuyNumber();
        int numberBuy = (int) CommonProto.parseCommonVector(requestData).getALong(0);
        numberBuy = numberBuy < numberRemain ? numberBuy : numberRemain;
        if (mUser.getUser().getGem() < numberBuy * CfgArenaSwap.config.feeTicket) {
            handler.addErrResponse(handler.getLang(Lang.err_not_enough_gem));
            return;
        }

        int newAttackNumber = userArena.getAttackNumber() + numberBuy;
        int newBuyNumber = userArena.getBuyNumber() + numberBuy;
        int feeGem = numberBuy * CfgArenaSwap.config.feeTicket;
        if (dbBuyTicket(userArena, newBuyNumber, newAttackNumber, feeGem)) {
            mUser.getUser().addGem(-feeGem);
            userArena.setAttackNumber(newAttackNumber);
            userArena.setBuyNumber(newBuyNumber);
            handler.addResponse(handler.getCommonVector((long) newAttackNumber, (long) (newBuyNumber + CfgArenaSwap.config.maxAttack), mUser.getUser().getGem()));
            Actions.logGem(mUser.getUser(), KEY_DATA + "_buy", -feeGem);
            Actions.save(mUser.getUser(), "receive", KEY_DATA + "_buy", "attackNumber", userArena.getAttackNumber(), "buyNumber", newBuyNumber, "add", numberBuy);
        } else handler.addErrResponse();
    }

    private void finalResult(AHandler handler, MyUser mUser) {
        int eventId = CfgArenaSwap.getEventId();
        List<UserArenaSwapFinalEntity> aUserArenaFinal = DBJPA.getList("user_arena_swap_final",
                Arrays.asList("event_id", eventId, "cluster", CfgArenaSwap.getCluster(mUser.getUser().getServer())), "order by id asc", UserArenaSwapFinalEntity.class);
        if (aUserArenaFinal != null && aUserArenaFinal.size() == 15) {
            Pbmethod.ListCommonVector.Builder builder = Pbmethod.ListCommonVector.newBuilder();
            aUserArenaFinal.forEach(arena -> builder.addAVector(arena.toProtoFinal()));
            handler.addResponse(builder.build());
        } else handler.addErrResponse(handler.getLang(Lang.data_processing));
    }

    private void finalPrepared(AHandler handler, MyUser mUser) {
        int eventId = CfgArenaSwap.getEventId();
        List<UserArenaSwapFinalEntity> aUserArenaFinal = DBJPA.getList("user_arena_swap_final",
                Arrays.asList("event_id", eventId, "event_round", 1, "cluster", CfgArenaSwap.getCluster(mUser.getUser().getServer())), "order by id asc", UserArenaSwapFinalEntity.class);

        if (aUserArenaFinal != null && aUserArenaFinal.size() == 8) {
            List<Integer> aUserId = new ArrayList<>();
            aUserArenaFinal.forEach(finalEntity -> {
                aUserId.add(finalEntity.getUserId1());
                aUserId.add(finalEntity.getUserId2());
            });

            Pbmethod.PbListUser.Builder builder = Pbmethod.PbListUser.newBuilder();
            aUserId.forEach(userId -> {
                UserEntity user = UserOnline.getDbUser(userId);
                Pbmethod.PbUser.Builder pbUser = user.protoTinyUser();
                pbUser.setName(String.format("S%s. %s", CfgCluster.getShowServer(user.getServer()), user.getName()));
                builder.addAUser(pbUser);
            });
            handler.addResponse(builder.build());
        } else handler.addErrResponse(handler.getLang(Lang.wait_for_data));
    }

    private void topPoint(AHandler handler, MyUser mUser) {
        List<UserArenaSwapEntity> aUserArena = dao.topSwapPoint(CfgArenaSwap.getEventId(), mUser.getUser().getServer());
        Pbmethod.PbListUser.Builder builder = Pbmethod.PbListUser.newBuilder();
        for (int i = 0; i < aUserArena.size(); i++) {
            UserArenaSwapEntity userArena = aUserArena.get(i);
            UserEntity user = UserOnline.getDbUser(userArena.getUserId());
            if (user != null) builder.addAUser(pbUserInfo(userArena, user));
        }
        handler.addResponse(builder.build());
    }

    private void topRank(AHandler handler, MyUser mUser) {
        List<UserArenaSwapEntity> aUserArena = dao.topSwapRank(CfgArenaSwap.getEventId(), mUser.getUser().getServer());
        Pbmethod.PbListUser.Builder builder = Pbmethod.PbListUser.newBuilder();
        for (int i = 0; i < aUserArena.size(); i++) {
            UserArenaSwapEntity userArena = aUserArena.get(i);
            UserEntity user = UserOnline.getDbUser(userArena.getUserId());
            if (user != null) builder.addAUser(pbUserInfo(userArena, user));
        }
        handler.addResponse(builder.build());
    }

    private void topLastSeason(AHandler handler, MyUser mUser) {
        List<UserArenaSwapEntity> aUserArena = DBJPA.getList("user_arena_swap", Arrays.asList("cluster", getCluster(mUser.getUser().getServer())), "order by last_rank asc limit 50", UserArenaCrystalEntity.class);
        UserArenaSwapEntity myArena = (UserArenaSwapEntity) DBJPA.getUnique("user_arena_swap", UserArenaSwapEntity.class, "user_id", mUser.getUser().getId());

        Pbmethod.PbListUser.Builder builder = Pbmethod.PbListUser.newBuilder();
        if (myArena != null) {
            builder.addAUser(mUser.getUser().protoTinyUser().setInfo(Pbmethod.CommonVector.newBuilder().addALong(myArena.getRank())));
            builder.setMyRank(myArena.getRank());
        } else {
            builder.addAUser(mUser.getUser().protoTinyUser().setInfo(Pbmethod.CommonVector.newBuilder().addALong(0)));
            builder.setMyRank(9999);
        }

        for (int i = 0; i < aUserArena.size(); i++) {
            UserArenaSwapEntity userArena = aUserArena.get(i);
            UserEntity user = UserOnline.getDbUser(userArena.getUserId());
            if (user != null)
                builder.addAUser(user.protoTinyUser().setInfo(Pbmethod.CommonVector.newBuilder().addALong(userArena.getRank())));
        }
        handler.addResponse(builder.build());
    }

    private void checkNotify(AHandler handler, UserArenaSwapEntity userArena) {
        if (userArena.getDefNotify() == 1) {
            userArena.updateNotify(0);
            handler.addResponse(SWAP_HAS_RECORD, null);
        }
    }

    private void findOpponent(AHandler handler, MyUser mUser, byte[] requestData) {
        if (CfgArenaSwap.getEventId() == CfgArenaSwap.STATE_CLOSED) {
            handler.addErrResponse(handler.getLang(Lang.err_event_not_start));
            return;
        }
        UserArenaSwapEntity userArena = getUserArena(handler, mUser.getUser());
        if (userArena != null) {
            List<Integer> rankOpp = getRankOpp(userArena.getRank());
            if (rankOpp.isEmpty()) handler.addResponse(Pbmethod.PbListUser.newBuilder().build());
            else {
                List<UserArenaSwapEntity> aOpp = dbFindOpponent(userArena.getCluster(), rankOpp);
                Pbmethod.PbListUser.Builder builder = Pbmethod.PbListUser.newBuilder();
                aOpp.forEach(opp -> {
                    UserEntity userEntity = UserOnline.getDbUser(opp.getUserId());
                    if (userEntity != null) builder.addAUser(pbUserInfo(opp, userEntity));
                });
                handler.addResponse(builder.build());
            }
        }
    }

    void saveDefenseTeam(AHandler handler, MyUser mUser, byte[] requestData) {
        UserArenaSwapEntity userArena = getUserArena(handler, mUser.getUser());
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
                mUser.getResources().heroes.forEach(hero -> hero.setLockedVodau(heroIds.contains((long) hero.getId()) ? 1 : 0));
                handler.addResponse(null);
                UserTeam.saveOrUpdateUserTeam(mUser.getUser(), TeamType.ARENA_SWAP_DEF, myTeam, 0);
            } else handler.addErrResponse();
        }
    }

    void status(AHandler handler, MyUser mUser) {


        UserArenaSwapEntity userArena = getUserArena(handler, mUser.getUser());
        if (userArena != null) {
            Pbmethod.ListCommonVector.Builder builder = Pbmethod.ListCommonVector.newBuilder();
            builder.addAVector(Pbmethod.CommonVector.newBuilder().addALong(CfgArenaSwap.getState()).addALong(CfgArenaSwap.getCountdown())
                    .addALong(mUser.getUser().getPower()).addALong(userArena.getRank()).addALong(userArena.getPoint())
                    .addALong(userArena.getAttackNumber()).addALong(CfgArenaSwap.config.maxAttack + userArena.getBuyNumber())
                    .addALong(CfgArenaSwap.config.feeTicket).addALong(CfgArenaSwap.config.maxBuyTicket - userArena.getBuyNumber()));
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
    private UserArenaSwapBetEntity findBetEntity(List<UserArenaSwapBetEntity> aUserBet, int matchIndex) {
        return aUserBet.stream().filter(bet -> bet.getMatchIndex() == matchIndex).findFirst().orElse(null);
    }

    private int getCluster(int serverId) {
        return CfgArenaSwap.getCluster(serverId);
    }

    private List<Integer> getRankOpp(int curRank) {
        List<Integer> aInt = new ArrayList<>();
        int startRank = 1;
        if (curRank <= 20) startRank = 1;
        else if (curRank <= 40) startRank = 10;
        else if (curRank <= 100) startRank = 20;
        else if (curRank <= 200) startRank = 50;
        else startRank = 100;
        for (int i = 0; i < 3; i++) {
            int rank = NumberUtil.getRandom(startRank, curRank - 1);
            if (!aInt.contains(rank)) aInt.add(rank);
        }
        return aInt.stream().distinct().collect(Collectors.toList());
    }

    public void checkUpdateDefenseTeam(MyUser mUser, UserArenaSwapEntity userArena) {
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
                        UserTeam.saveOrUpdateUserTeam(mUser.getUser(), TeamType.ARENA_SWAP_DEF, myTeam, 0);
                    }
                }
            }
        }
    }

    UserArenaSwapEntity getUserArena(AHandler handler, UserEntity user) {
        return getUserArena(handler, user.getId(), user.getServer());
    }

    UserArenaSwapEntity getUserArena(AHandler handler, int userId, int serverId) {
        UserArenaSwapEntity arena = CfgArenaSwap.getArenaSwap(serverId, userId);
        if (arena == null && handler != null) {
            handler.addErrResponse();
        }

        return arena;
    }

    private Pbmethod.PbUser.Builder pbUserInfo(UserArenaSwapEntity userArena, UserEntity user) {
        Pbmethod.PbUser.Builder pbUser = user.protoTinyUser();
        pbUser.setName(String.format("S%s. %s", CfgCluster.getShowServer(user.getServer()), user.getName()));
        pbUser.setInfo(Pbmethod.CommonVector.newBuilder().addALong(userArena.getRank()).addALong(userArena.getPoint()));
        BattleTeam.toPbUserProto(pbUser, userArena.getDefTeamEntity());
        return pbUser;
    }
    //endregion

    //region Database
    private boolean dbBuyTicket(UserArenaSwapEntity userArena, int numberBuy, int newAtk, int feeGem) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            session.createNativeQuery(String.format("update user set gem=gem-%s where id=%s", feeGem, userArena.getUserId())).executeUpdate();
            session.createNativeQuery(String.format("update user_arena_swap set attack_number=%s, buy_number=%s where user_id=%s and event_id=%s", newAtk, numberBuy, userArena.getUserId(), userArena.getEventId())).executeUpdate();
            session.getTransaction().commit();
            return true;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return false;
    }

    private List<UserArenaSwapEntity> dbFindOpponent(int cluster, List<Integer> aRank) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            return session.createNativeQuery(String.format("select * from user_arena_swap where event_id=%s and cluster=%s and `user_rank` in (%s)", CfgArenaSwap.getEventId(), cluster, NumberUtil.joiningListInt(aRank)), UserArenaSwapEntity.class).getResultList();
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return null;
    }

    private List<UserArenaSwapEntity> dbListTop() {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            return session.createNativeQuery("select * from user_arena_trial where server_id=" + serverId + " and def_team is not null order by point desc limit 0,3000",
                    UserArenaSwapEntity.class).getResultList();
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return null;
    }

    boolean dbSwapRank(boolean isWin, UserArenaSwapEntity userArena1, UserArenaSwapEntity userArena2) {
        EntityManager session = null;
        try {
            int eventId = CfgArenaSwap.getEventId();
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            session.createNativeQuery("update user_arena_swap set attack_number=attack_number-1, logs=:logs where event_id=" + eventId + " and user_id=" + userArena1.getUserId()).setParameter("logs", userArena1.getLogs()).executeUpdate();
            if (isWin) {
                session.createNativeQuery(String.format("UPDATE user_arena_swap SET `user_rank`=IF(user_id=%s,%s,%s) WHERE user_id IN (%s,%s) and event_id=" + eventId,
                        userArena1.getUserId(), userArena2.getRank(), userArena1.getRank(), userArena1.getUserId(), userArena2.getUserId())).executeUpdate();
            }
            session.createNativeQuery("update user_arena_swap set logs=:logs where event_id=" + eventId + " and user_id=" + userArena2.getUserId()).setParameter("logs", userArena2.getLogs()).executeUpdate();
            session.getTransaction().commit();
            return true;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return false;
    }

    boolean dbUpdateDefTeam(int userId, String defTeam, long power, String lockedHeroes) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            session.createNativeQuery(String.format("update user_hero set locked_trial = (case when id in (%s) then 1 else 0 end) where user_id=%s;", lockedHeroes, userId)).executeUpdate();
            Query query = session.createNativeQuery("update user_arena_swap set def_team=:defTeam, power=:power where user_id=" + userId);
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
    @Override
    public void doExpireTurn(int turnId) {
        try {
            doJob();
            doPointReceive();
        } catch (Exception ex) {
            Logs.error(ex);
        }
        addTimer();
    }

    private void doPointReceive() {
        SwapPointReceive.builder().build().process(CfgArenaSwap.getEventId());
//        String strClusterIds = CfgArenaSwap.getAvailableCluster();
//        if (!StringHelper.isEmpty(strClusterIds)) {
//            boolean needReset = false;
//            List<UserArenaSwapCacheEntity> aCache = null;
//            do {
//                if (true) break;
//                aCache = dao.getListSwapCache(strClusterIds);
//                if (aCache != null && aCache.size() > 0) {
//                    dao.updateRankPoint(aCache);
//                    aCache = dao.getListSwapCache(strClusterIds);
//                    needReset = true;
//                }
//            } while (aCache.size() > 0);
//            if (needReset) {
//                CfgArenaSwap.clearCache();
//                Logs.warn("Arena Swap Clean");
//            }
//        }
    }

    private void doJob() {
//        if (CfgCluster.isRealServer()) {
        boolean seasonOk = checkSeasonBonus();
        if (seasonOk) {
            this.initFinish = true;
        }
//            Backup.save(serverId + KEY_DATA, new Gson().toJson(new ArrayList<>(aUserArena)));
//        }
    }

    public boolean checkSeasonBonus() {
//        if (CfgArenaSwap.isOpen()) return true; // Đang sự kiện thì không trao thưởng

//        int oldEventId = CfgArenaSwap.getEventId();
//        EventRewardType eventType = EventRewardType.ARENA_SWAP_SEASON;

//        int ret = dbNeedReward(eventType.value, String.valueOf(oldEventId));
//        if (ret == 0) return false; // error
//        if (ret == 1) return true; // không cần trao thưởng

//        String key = String.format("r%s_%s", serverId, eventType.value);
//        if (sendRewards(new EventRewardEntity(serverId, eventType.value, String.valueOf(oldEventId)), "update user_arena_trial set last_point=point, daily_rank=0, daily_receive=1, last_season_rank=0, last_season_receive=0 where server_id=" + serverId + " and def_team is not null",
//                String.format("SET @%s=0", key),
//                String.format("update user_arena_trial SET last_season_rank = @%s\\:=(@%s +1) where server_id=" + serverId + " and def_team is not null ORDER BY point DESC, date_point asc limit " + CfgArenaSwap.config.maxRank, key, key),
//                String.format("update user_arena_trial set point=1000,def_notify=0,logs='[]' where server_id=%s", serverId))) {
//            return true;
//        }
        return true;
    }

    public void addTimer() {
        TimeCounter.getInstance().addQueue(new TurnInfor(this, 1, 30));
    }
    //endregion

    private class BattleResolve {
        private int cluster;

        public BattleResolve(int cluster) {
            this.cluster = cluster;
        }

        private void battle(AHandler handler, MyUser mUser, byte[] requestData, UserArenaSwapEntity userArena) {
            if (CfgArenaSwap.getState() == CfgArenaSwap.STATE_FINAL) {
                handler.addErrResponse(handler.getLang(Lang.arena_state_final));
                return;
            }
            if (CfgArenaSwap.getState() == CfgArenaSwap.STATE_CLOSED) {
                handler.addErrResponse(handler.getLang(Lang.err_event_not_start));
                return;
            }
            List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
            if (aLong.size() != BattleConfig.TEAM_INPUT * 3 + 2) {
                handler.addErrResponse(handler.getLang(Lang.err_params));
                return;
            }
            if (userArena.getAttackNumber() <= 0) {
                handler.addErrResponse(handler.getLang(Lang.err_number_attack));
                return;
            }
            int oppId = aLong.get(0).intValue(), oppRank = aLong.get(1).intValue();
            if (oppId == userArena.getUserId()) {
                handler.addErrResponse(handler.getLang(Lang.arena_attack_self));
                return;
            }
            List<Long> heroIds = aLong.subList(2, aLong.size());
            BattleTeam myTeam = BattleTeam.getInstance(mUser, heroIds);
            UserArenaSwapEntity oppArena = getUserArena(null, oppId, mUser.getUser().getServer());
            if (oppArena == null || userArena == null) {
                handler.addErrResponse();
                return;
            }
            BattleTeam defTeam = oppArena.getDefTeamEntity();
            if (defTeam == null) defTeam = new Gson().fromJson(BattleConfig.TEAM3_FAKE, BattleTeam.class);

            BattleResultEntity battleResult = BattleUtil.battle(BattleType.PVP, myTeam.getAHero(), myTeam.getAPet(), defTeam.getAHero(), defTeam.getAPet());
            boolean isWin = battleResult.isWin();
            if (!isWin) loose(handler, mUser, userArena, oppArena, battleResult);
            else win(handler, mUser, userArena, oppArena, battleResult, oppRank);
            CfgHeroExpert.checkUpdate(mUser, battleResult);
        }

        private synchronized void win(AHandler handler, MyUser mUser, UserArenaSwapEntity userArena, UserArenaSwapEntity oppArena, BattleResultEntity battleResult, int oppRank) {
            if (oppArena.getRank() != oppRank) { // người chơi đã bị thay đổi thứ hạng, cần đánh lại
                handler.addPopupResponse(handler.getLang(Lang.arena_rank_changed));
                return;
            }
            UserEntity oppUserEntity = UserOnline.getDbUser(oppArena.getUserId());
            String title = Lang.getTitle("title_arena_fight");
//            String title = Lang.instance().isVi() ? "Đấu liên sv với " : "Inter-server Fight with ";
            Pbmethod.PbListBattleResult.Builder builder = battleResult.toProto(mUser.getUser(), oppUserEntity, title + oppUserEntity.getName());
            userArena.addLog(userArena.getUserId(), oppUserEntity, userArena.getRank(), oppArena.getRank(), (int) builder.getBattleId(), battleResult.isWin());
            oppArena.addLog(userArena.getUserId(), mUser.getUser(), oppArena.getRank(), userArena.getRank(), (int) builder.getBattleId(), !battleResult.isWin());

            if (dbSwapRank(true, userArena, oppArena)) {
                userArena.setAttackNumber(userArena.getAttackNumber() - 1);

                List<Long> aBonus = CfgArenaCrystal.getBattleBonus(mUser.getUser().getLevel());
                builder.addAllABonus(Bonus.receiveListItem(mUser, KEY_DATA, aBonus));
                builder.addAllAFakeBonus(CfgArenaCrystal.getBattleBonus(mUser.getUser().getLevel()))
                        .addAllAFakeBonus(CfgArenaCrystal.getBattleBonus(mUser.getUser().getLevel()));

                handler.addResponse(builder.build());

                // swap rank
                int tmpRank = oppArena.getRank();
                oppArena.setRank(userArena.getRank());
                userArena.setRank(tmpRank);

                Actions.save(mUser.getUser(), KEY_DATA, "attack_win", "rank", userArena.getRank(), "oppId", oppArena.getUserId(), "oppRank", oppArena.getRank());
                Actions.save(oppUserEntity, KEY_DATA, "def_loose", "rank", oppArena.getRank(), "oppId", mUser.getUser().getId(), "oppRank", userArena.getRank());
                checkUpdateDefenseTeam(mUser, userArena);

                // notify defender
                oppArena.updateNotify(1);
            }
        }

        private void loose(AHandler handler, MyUser mUser, UserArenaSwapEntity userArena, UserArenaSwapEntity oppArena, BattleResultEntity battleResult) {
            UserEntity oppUserEntity = UserOnline.getDbUser(oppArena.getUserId());
            String title = Lang.getTitle("title_arena_fight");
//            String title = Lang.instance().isVi() ? "Đấu liên sv với " : "Inter-server Fight with ";
            Pbmethod.PbListBattleResult.Builder builder = battleResult.toProto(mUser.getUser(), oppUserEntity, title + oppUserEntity.getName());
            userArena.addLog(userArena.getUserId(), oppUserEntity, userArena.getRank(), userArena.getRank(), (int) builder.getBattleId(), false);
            oppArena.addLog(userArena.getUserId(), mUser.getUser(), oppArena.getRank(), oppArena.getRank(), (int) builder.getBattleId(), true);

            if (dbSwapRank(false, userArena, oppArena)) {
                userArena.setAttackNumber(userArena.getAttackNumber() - 1);
                handler.addResponse(builder.build());
                Actions.save(mUser.getUser(), KEY_DATA, "attack_loose", "rank", userArena.getRank(), "oppId", oppArena.getUserId(), "oppRank", oppArena.getRank());
                checkUpdateDefenseTeam(mUser, userArena);
            }
        }
    }
}
