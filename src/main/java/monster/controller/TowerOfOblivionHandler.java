package monster.controller;

import com.google.gson.Gson;
import grep.database.DBJPA;
import grep.helper.GUtil;
import grep.helper.GZip;
import grep.log.Logs;
import monster.config.*;
import monster.config.lang.Lang;
import monster.config.penum.ChallengeType;
import monster.config.penum.EventType;
import monster.config.penum.Quest2Type;
import monster.dao.mapping.RankTower2Entity;
import monster.dao.mapping.RankTowerEntity;
import monster.dao.mapping.UserEntity;
import monster.dao.mapping.UserOblivionEntity;
import monster.dao.mapping.main.ResOblivionTowerEntity;
import monster.object.BattleTeam;
import monster.protocol.CommonProto;
import monster.service.Services;
import monster.service.battle.dependence.*;
import monster.service.monitor.EventMonitor;
import monster.service.user.Actions;
import monster.service.user.Bonus;
import monster.util.ValidateParam;
import org.hibernate.Session;
import protocol.Pbmethod;

import javax.persistence.EntityManager;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * Tower of Oblivion
 */
public class TowerOfOblivionHandler extends AHandler {
    public static final String KEY_DATA = "oblivion";
    final String KEY_DETAIL = "oblivion";
    final int price = 5;

    @Override
    public AHandler newInstance() {
        return new TowerOfOblivionHandler();
    }

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(OBLIVION_STATUS, OBLIVION_ATTACK, OBLIVION_TOP, OBLIVION_BUY, OBLIVION_HISTORY, OBLIVION_TEST);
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

        if (user.getLevel() < CfgLimitFunction.config.level.towerOfOblivion) {
            addErrResponse(String.format(getLang(Lang.user_function_level_required), CfgLimitFunction.config.level.towerOfOblivion));
            return;
        }

        try {
            switch (actionId) {
                case OBLIVION_STATUS:
                    status();
                    break;
                case OBLIVION_ATTACK:
                    attack();
                    break;
                case OBLIVION_TOP:
                    top();
                    break;
                case OBLIVION_BUY:
                    buy();
                    break;
                case OBLIVION_HISTORY:
                    history();
                    break;
                case OBLIVION_TEST:
                    fightForTest();
                    break;
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    //region Handle service
    private void history() {
        int dbId = (int) CommonProto.parseCommonVector(requestData).getALong(0);
        RankTowerEntity tower = (RankTowerEntity) DBJPA.getUnique("rank_tower", RankTowerEntity.class, "id", dbId);
        if (tower == null) {
            addErrResponse(getLang(Lang.err_data_not_found));
            return;
        }
        tower.checkUpdateGzip();
        addRawResponse(OBLIVION_HISTORY, tower.getRealData());
    }

    private void buy() {
        int number = (int) CommonProto.parseCommonVector(requestData).getALong(0);
        if (ValidateParam.number(this, number)) {
            if (user.getGem() < number * price) {
                addErrResponse(getLang(Lang.err_not_enough_gem));
                return;
            }
            UserOblivionEntity uOblivion = getOblivion();
            if (uOblivion != null) {
                int curAttack = uOblivion.getNumberAttack();
                long curTime = uOblivion.getTimeCountdown();
                uOblivion.setNumberAttack(curAttack + number);
                uOblivion.checkCountdown();
                if (dbBuyTurn(uOblivion, number * CfgOblivion.config.price)) {
                    user.addGem(-number * CfgOblivion.config.price);
                    addResponse(getCommonVector(user.getGem(), (long) uOblivion.getNumberAttack(), (long) uOblivion.getCountdown()));
                } else {
                    uOblivion.setNumberAttack(curAttack);
                    uOblivion.setTimeCountdown(curTime);
                    addErrResponse();
                }
            }
        }
    }

    private void status() {
        UserOblivionEntity uOblivion = getOblivion();
        if (uOblivion != null) {
            //Nếu qua ngày mới thì set đếm level hàng ngày cnt_level_daily = 0
            if (!uOblivion.isToday() && DBJPA.update("user_oblivion", Arrays.asList("cnt_level_daily", 0), Arrays.asList("user_id", user.getId())))
                uOblivion.setCntLevelDaily(0);

            addResponse(uOblivion.toProto(Services.towerOfOblivionService.getRank(user.getServer(), uOblivion.getLevel())));
        }
    }

    private void attack() {
        UserOblivionEntity uOblivion = getOblivion();
        if (uOblivion != null) {
            if (uOblivion.getLevel() > CfgLimitFunction.getMaxTower1()) {
                addPopupResponse(getLang(Lang.tower_max_level2));
                return;
            }
            //Nếu qua ngày mới thì set đếm level hàng ngày cnt_level_daily = 0
            if (!uOblivion.isToday() && DBJPA.update("user_oblivion", Arrays.asList("cnt_level_daily", 0), Arrays.asList("user_id", user.getId())))
                uOblivion.setCntLevelDaily(0);

            //Khi qua level 100 thì 1 ngày chỉ được leo 20 tầng
            if (uOblivion.isToday() && (uOblivion.getLevel() > CfgTower.getBaseTower() && uOblivion.getCntLevelDaily() >= CfgTower.getStepTower())) {
                addErrResponse(String.format(getLang(Lang.tower_max_level_daily), CfgTower.getStepTower()));
                return;
            }

            if (uOblivion.getNumberAttack() <= 0) {
                addErrResponse(getLang(Lang.err_number_attack));
                return;
            }
            List<Long> heroIds = CommonProto.parseCommonVector(requestData).getALongList();
            if (heroIds.size() != BattleConfig.TEAM_INPUT) {
                addErrResponse(getLang(Lang.err_params));
                return;
            }
            BattleTeam myTeam = BattleTeam.getInstance(mUser, heroIds);
            ResOblivionTowerEntity oblivionTowerEntity = CfgOblivion.getOblivion(uOblivion.getLevel());
            BattleResultEntityNew battleResult = BattleUtil.battleNew(myTeam.getAHero(), myTeam.getAPet(), oblivionTowerEntity.getAMonster(), null);
            uOblivion.dbUpdateTeamLastAttack(new Gson().toJson(myTeam));
            String title = Lang.getTitle("title_oblivion");
            Pbmethod.PbListBattleResult.Builder builder = battleResult.toProto(user, title + uOblivion.getLevel());
            SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            int oldLevel = uOblivion.getLevel();
            if (battleResult.isWin()) {
                int cntLevelDaily = uOblivion.getLevel() > CfgTower.getBaseTower() ? uOblivion.getCntLevelDaily() + 1 : 0;
                if (DBJPA.update("user_oblivion", Arrays.asList("level", uOblivion.getLevel() + 1, "cnt_level_daily", cntLevelDaily, "last_time_attack", df.format(new Date())), Arrays.asList("user_id", user.getId()))) {
                    uOblivion.setLevel(uOblivion.getLevel() + 1);
                    uOblivion.setCntLevelDaily(cntLevelDaily);
                    uOblivion.setLastTimeAttack(new Date());
                    List<Long> retBonus = Bonus.receiveListItem(mUser, "oblivion", oblivionTowerEntity.getABonus());
                    builder.addAllABonus(retBonus);
                    addResponse(builder.build());
                    Actions.save(user, Actions.GGAME, KEY_DETAIL, "attack", uOblivion.getNumberAttack(), "level", uOblivion.getLevel(), "addAtk", 0);
                    Services.towerOfOblivionService.checkRank(user, uOblivion.getLevel() - 1, builder.build().toByteArray());
                    CfgDailyQuest.checkQuest2NotifyComplete(mUser, Quest2Type.TOWER1);
                } else addErrResponse();
            } else if (DBJPA.update("user_oblivion", Arrays.asList("number_attack", uOblivion.getNumberAttack() - 1, "time_countdown", uOblivion.getTimeCountdown()), Arrays.asList("user_id", user.getId()))) {
                uOblivion.setNumberAttack(uOblivion.getNumberAttack() - 1);
                addResponse(builder.build());
                Actions.save(user, Actions.GGAME, KEY_DETAIL, "attack", uOblivion.getNumberAttack(), "level", uOblivion.getLevel(), "addAtk", -1);
                if (uOblivion.getNumberAttack() == 0) {
                    EventMonitor.getInstance().addDropItem(user.getId(), EventType.NUBMER_ATK_TOWER_ZERO);
                }
            } else addErrResponse();

            //Thành tựu
//            if (uOblivion.getLevel() > oldLevel) {
            CfgChallenge.updateIfBetterChallenge(mUser, ChallengeType.OBLIVION_TOWER, uOblivion.getLevel());
            EventMonitor.getInstance().addDropItem(user.getId(), EventType.TOWER_OBLIVION, uOblivion.getLevel() - 1);
//            }
            EventMonitor.getInstance().addDropItem(user.getId(), EventType.TOWER1_ATTACK);

            if (battleResult.isWin()) {
                Services.daoTower.addTower1(user, uOblivion.getLevel() - 1, battleResult.logInput, battleResult.logBin, myTeam.getPower(), battleResult.getTotalRound());
                Services.daoTower.addHeroLog1(uOblivion.getLevel() - 1, myTeam.getHeroIds());
            }
        }
    }

    private void top() {
    }

    private void fightForTest() throws Exception {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int userId = aLong.get(0).intValue();
        int towerLevel = aLong.get(1).intValue();
        ResOblivionTowerEntity resTower = new ResOblivionTowerEntity();
        String logInput = Services.daoTower.getLogInput(userId, towerLevel);
        BattleInput battleInput = new Gson().fromJson(logInput, BattleInput.class);
        BattleResultEntity result = battleInput.replayWithMonster(resTower.getAMonster());
        addResponse(result.builder.build());

    }
    //endregion

    //region Logic
    private UserOblivionEntity getOblivion() {
        UserOblivionEntity oblivion = (UserOblivionEntity) mUser.getCache().get(KEY_DATA);
        if (oblivion == null) {
            oblivion = dbGetUserOblivion();
            if (oblivion == null) {
                addErrResponse();
                return null;
            }
            if (oblivion.getCntLevelDaily() == null) oblivion.setCntLevelDaily(0);
            mUser.getCache().set(KEY_DATA, oblivion);
        }
        oblivion.checkCountdown();
        return oblivion;
    }

    //endregion

    //region Database
    private boolean dbBuyTurn(UserOblivionEntity uOblivion, int requiredGem) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            session.unwrap(Session.class).update(uOblivion);
            session.createNativeQuery("update user set gem=gem-" + requiredGem + " where id=" + user.getId()).executeUpdate();
            session.getTransaction().commit();
            return true;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return false;
    }

    private UserOblivionEntity dbGetUserOblivion() {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            List<UserOblivionEntity> aOblivion = session.createNativeQuery("select * from user_oblivion where user_id=" + user.getId(), UserOblivionEntity.class).getResultList();
            if (aOblivion.isEmpty()) {
                UserOblivionEntity oblivion = new UserOblivionEntity(user);
                session.getTransaction().begin();
                session.persist(oblivion);
                session.getTransaction().commit();
                return oblivion;
            }
            return aOblivion.get(0);
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return null;
    }

    //endregion


}
