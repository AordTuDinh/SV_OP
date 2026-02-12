package monster.controller;

import grep.database.DBJPA;
import grep.helper.GUtil;
import grep.log.Logs;
import monster.config.CfgBonus;
import monster.config.CfgLimitFunction;
import monster.config.CfgSealLand;
import monster.config.lang.Lang;
import monster.dao.mapping.UserSealLandEntity;
import monster.object.BattleTeam;
import monster.protocol.CommonProto;
import monster.service.battle.dependence.BattleResultEntity;
import monster.service.battle.dependence.BattleUtil;
import monster.service.user.Actions;
import monster.service.user.Bonus;
import protocol.Pbmethod;

import javax.persistence.EntityManager;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Item and material
 */
public class SealLandHandler extends AHandler {

    @Override
    public AHandler newInstance() {
        return new SealLandHandler();
    }

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(SEALLAND_STATUS, SEALLAND_BUY_ATTACK, SEALLAND_BATTLE, SEALLAND_SMASH, SEALLAND_REWARD);
        actions.forEach(action -> mHandler.put(action, this));
    }

    private static final String KEY_DATA = "seal_land";
    private UserSealLandEntity land;

    @Override
    public void handle(Pbmethod.ResponseData.Builder response, String session, int actionId, byte[] requestData) {
        super.handle(response, session, actionId, requestData);

        if (!validateSession(session)) {
            addResponse(LOGIN_REQUIRE, null);
            return;
        }
        checkTimeMonitor("s");

        if (CfgLimitFunction.isOffFunction(CfgLimitFunction.functionSealLand)) {
            addErrResponse(getLang(Lang.user_function_not_open));
            return;
        }

        if (user.getLevel() < 80) {
            addErrResponse(String.format(getLang(Lang.user_function_level_required), 80));
            return;
        }

        this.land = getLand();
        if (land != null) {
            try {
                switch (actionId) {
                    case SEALLAND_STATUS:
                        status();
                        break;
                    case SEALLAND_SMASH:
                        smash();
                        break;
                    case SEALLAND_BATTLE:
                        battle();
                        break;
                    case SEALLAND_BUY_ATTACK:
                        buyAttack();
                        break;
                    case SEALLAND_REWARD:
                        reward();
                        break;

                }
            } catch (Exception ex) {
                Logs.error(ex);
            }
        }
    }

    //region Handle service
    private void reward() {
        addResponse(CfgSealLand.protoReward());
    }

    void status() {
        addResponse(land.protoStatus());
    }

    void smash() {
        Pbmethod.CommonVector cmm = CommonProto.parseCommonVector(requestData);
        int type = (int) cmm.getALong(0);
        int level = (int) cmm.getALong(1);
        int number = (int) cmm.getALong(2);

        if (level <= 0 || number <= 0) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }
        if (level >= land.getLevel(type)) {
            addErrResponse(getLang(Lang.err_not_pass_level));
            return;
        }
        if (number > land.getNumberSmash()) {
            addErrResponse(getLang(Lang.err_number_attack));
            return;
        }
        List<Long> aBonus = CfgSealLand.getSmashBonus(type, level, number);
        if (CfgBonus.isX2()) {
            aBonus.addAll(aBonus);
        }
        if (land.updateNumberSmash(-number)) {
            Actions.save(user, "smash", "seal_land", "numberSmash", land.getNumberSmash(), "level", level, "type", type);
            List<Long> aLong = Bonus.receiveListItem(mUser, String.format("seal_land", type, level), aBonus);
            addResponse(Pbmethod.CommonVector.newBuilder().addALong(land.getNumberSmash()).addAllALong(aLong).build());
        } else addErrResponse();
    }

    void battle() {
        Pbmethod.CommonVector cmm = CommonProto.parseCommonVector(requestData);
        int type = (int) cmm.getALong(0);
        List<Long> heroIds = cmm.getALongList().subList(1, cmm.getALongCount());
        int level = land.getLevel(type);
        if (level > 20) {
            addErrResponse(getLang(Lang.err_max_level));
            return;
        }
        if (land.getNumberAttack() <= 0) {
            addErrResponse(getLang(Lang.err_number_attack));
            return;
        }
        BattleTeam myTeam = BattleTeam.getInstance(mUser, heroIds);
        if (!myTeam.isOk()) {
            addErrResponse(getLang(Lang.err_team_invalid));
            return;
        }
        BattleResultEntity battleResult = BattleUtil.battle(myTeam, CfgSealLand.getMonster(type, level));
        String title = Lang.getTitle("title_labyrinth_level");
        Pbmethod.PbListBattleResult.Builder builder = battleResult.toProto(mUser.getUser(), title + level);
        List<Long> aBonus = new ArrayList<>();
        if (battleResult.isWin()) {
            aBonus = CfgSealLand.getWinBonus(type, level);
            if (CfgBonus.isX2()) {
                aBonus.addAll(aBonus);
            }
        }
        if (land.updateNumberAttack(-1)) {
            if (land.updateLevel(type, battleResult.isWin())) {
                Actions.save(user, "battle", "seal_land",
                        "numberAttack", land.getNumberAttack(), "result", battleResult.isWin() ? 1 : 0, "level", level, "type", type);
                if (!aBonus.isEmpty()) {
                    builder.addAllABonus(Bonus.receiveListItem(mUser, String.format("seal_land_%s_%s", type, level), aBonus));
                }
                addResponse(builder.build());
            } else {
                land.updateNumberAttack(1);
                addErrResponse();
            }
        } else addErrResponse();
    }

    void buyAttack() {
        Pbmethod.CommonVector cmm = CommonProto.parseCommonVector(requestData);
        int type = (int) cmm.getALong(0);
        int number = (int) cmm.getALong(1);
        if (number <= 0 || number > 100) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }
        if (type == 1) { // mua lượt tấn công -> thoải mái
            int feeRequired = number * CfgSealLand.config.feeBuyAtk;
            if (user.getGem() < feeRequired) {
                addErrResponse(getLang(Lang.err_not_enough_gem));
                return;
            }
            if (!Bonus.receiveListItem(mUser, KEY_DATA + "_buy", Bonus.viewGem(-feeRequired)).isEmpty()) {
                land.updateNumberAttack(number);
                addResponse(Pbmethod.CommonVector.newBuilder().addALong(user.getGem())
                        .addALong(land.getNumberSmash()).addALong(CfgSealLand.maxBuySmashPerDay - land.getNumberBuySmash()).addALong(land.getNumberAttack())
                        .build());
                Actions.save(user, KEY_DATA, "buy_attack", "number", land.getNumberAttack(), "addNumber", number);
            } else addErrResponse();
        } else {
            int feeRequired = number * CfgSealLand.config.feeBuySmash;
            if (user.getGem() < feeRequired) {
                addErrResponse(getLang(Lang.err_not_enough_gem));
                return;
            }
            if (CfgSealLand.maxBuySmashPerDay <= land.getNumberBuySmash()) {
                addErrResponse(getLang(Lang.err_max_buy));
                return;
            }
            if (number > CfgSealLand.maxBuySmashPerDay - land.getNumberBuySmash()) {
                addErrResponse(getLang(Lang.err_max_buy_turn_attack, land.getNumberBuySmash()));
                return;
            }
            if (!Bonus.receiveListItem(mUser, KEY_DATA + "_buy", Bonus.viewGem(-feeRequired)).isEmpty()) {
                land.updateNumberSmash(number);
                addResponse(Pbmethod.CommonVector.newBuilder().addALong(user.getGem())
                        .addALong(land.getNumberSmash()).addALong(CfgSealLand.maxBuySmashPerDay - land.getNumberBuySmash()).addALong(land.getNumberAttack())
                        .build());
                Actions.save(user, KEY_DATA, "buy_smash", "number", land.getNumberSmash(), "addNumber", number);
            } else addErrResponse();
        }
    }
    //endregion

    //region Logic
    private UserSealLandEntity getLand() {
        UserSealLandEntity sealLand = (UserSealLandEntity) mUser.getCache().get(KEY_DATA);
        if (sealLand == null) {
            sealLand = dbGetSealLand();
            if (sealLand == null) {
                addErrResponse();
                return null;
            }
            mUser.getCache().set(KEY_DATA, sealLand);
        }
        sealLand.checkRefreshAttack();
        return sealLand;
    }
    //endregion

    //region Database
    private UserSealLandEntity dbGetSealLand() {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            List<UserSealLandEntity> aLand = session.createNativeQuery("select * from user_seal_land where user_id=" + user.getId(), UserSealLandEntity.class).getResultList();
            if (aLand.isEmpty()) {
                UserSealLandEntity land = new UserSealLandEntity(user.getId());
                session.getTransaction().begin();
                session.persist(land);
                session.getTransaction().commit();
                return land;
            }
            return aLand.get(0);
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return null;
    }

    private boolean dbUpdateBattle(int type) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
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
