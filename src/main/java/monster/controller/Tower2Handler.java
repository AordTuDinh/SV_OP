package monster.controller;

import com.google.gson.Gson;
import grep.database.DBJPA;
import grep.helper.DateTime;
import grep.helper.GUtil;
import grep.helper.GsonUtil;
import grep.log.Logs;
import monster.config.*;
import monster.config.lang.Lang;
import monster.config.penum.ChallengeType;
import monster.config.penum.EventType;
import monster.dao.mapping.RankTower2Entity;
import monster.dao.mapping.UserOblivionEntity;
import monster.dao.mapping.UserTower2Entity;
import monster.dao.mapping.main.ResTower2Entity;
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
 * Tower2
 */
public class Tower2Handler extends AHandler {
    final String KEY_DATA = "tower2";
    final String KEY_DETAIL = "tower2";
    final int price = 5;

    @Override
    public AHandler newInstance() {
        return new Tower2Handler();
    }

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(TOWER2_STATUS, TOWER2_ATTACK, TOWER2_TOP, TOWER2_BUY, TOWER2_HISTORY, TOWER2_STATUS2, TOWER2_DAILY_BONUS, TOWER2_TEST);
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

        UserOblivionEntity uOblivion = getOblivion();
        if (uOblivion != null && uOblivion.getLevel() < 100) {
            addErrResponse(getLang(Lang.tower2_lock));
            return;
        }

        if (user.getLevel() < CfgLimitFunction.config.level.towerOfOblivion) {
            addErrResponse(String.format(getLang(Lang.user_function_level_required), CfgLimitFunction.config.level.towerOfOblivion));
            return;
        }

        try {
            switch (actionId) {
                case TOWER2_STATUS:
                    status();
                    break;
                case TOWER2_STATUS2:
                    status2();
                    break;
                case TOWER2_ATTACK:
                    attack();
                    break;
                case TOWER2_TOP:
                    top();
                    break;
                case TOWER2_BUY:
                    buy();
                    break;
                case TOWER2_HISTORY:
                    history();
                    break;
                case TOWER2_DAILY_BONUS:
                    dailyBonus();
                    break;
                case TOWER2_TEST:
                    fightForTest();
                    break;
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    //region Handle service
    private void dailyBonus() {
        UserTower2Entity uTower = getTower();
        if (uTower != null) {
            int curDate = new Integer(DateTime.getDateyyyyMMdd(new Date()));
            if (curDate == uTower.getDailyBonus()) {
                addErrResponse(getLang(Lang.bonus_already_received));
                return;
            }
            ResTower2Entity resTower = CfgOblivion.getTower2(uTower.getLevel());
            if (uTower.dbUpdate("daily_bonus", curDate)) {
                uTower.setDailyBonus(curDate);
                addResponse(getCommonVector(Bonus.receiveListItem(mUser, "tower2_daily_bonus", GsonUtil.strToListLong(resTower.getDailyBonus()))));
            } else addErrResponse();
        }
    }

    private void history() {
        int dbId = (int) CommonProto.parseCommonVector(requestData).getALong(0);
        RankTower2Entity tower = (RankTower2Entity) DBJPA.getUnique("rank_tower2", RankTower2Entity.class, "id", dbId);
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
            UserTower2Entity uTower = getTower();
            if (uTower != null) {
                int curAttack = uTower.getNumberAttack();
                long curTime = uTower.getTimeCountdown();
                uTower.setNumberAttack(curAttack + number);
                uTower.checkCountdown();
                if (dbBuyTurn(uTower, number * CfgOblivion.config.price)) {
                    user.addGem(-number * CfgOblivion.config.price);
                    addResponse(getCommonVector(user.getGem(), (long) uTower.getNumberAttack(), (long) uTower.getCountdown()));
                    Actions.logGem(user, KEY_DATA + "_buy", -number * CfgOblivion.config.price);
                } else {
                    uTower.setNumberAttack(curAttack);
                    uTower.setTimeCountdown(curTime);
                    addErrResponse();
                }
            }
        }
    }

    private void status() {
        UserTower2Entity uTower = getTower();
        if (uTower != null) {
            //Nếu qua ngày mới thì set đếm level hàng ngày cnt_level_daily = 0
            if (!uTower.isToday() && DBJPA.update("user_tower2", Arrays.asList("cnt_level_daily", 0), Arrays.asList("user_id", user.getId())))
                uTower.setCntLevelDaily(0);

            addResponse(uTower.toProto2(Services.tower2Service.getRank(user.getServer(), uTower.getLevel()), user.getListAvatar2()));
        }

    }

    private void status2() {
        UserTower2Entity uTower = getTower();
        if (uTower != null) {
            //Nếu qua ngày mới thì set đếm level hàng ngày cnt_level_daily = 0
            if (!uTower.isToday() && DBJPA.update("user_tower2", Arrays.asList("cnt_level_daily", 0), Arrays.asList("user_id", user.getId())))
                uTower.setCntLevelDaily(0);

            addResponse(uTower.toProto2(Services.tower2Service.getRank(user.getServer(), uTower.getLevel()), user.getListAvatar2()));
        }
    }

    private void attack() {
        UserTower2Entity uTower = getTower();
        if (uTower != null) {
            if (uTower.getLevel() > CfgLimitFunction.getMaxTower2()) {
                addPopupResponse(getLang(Lang.tower_max_level2));
                return;
            }
            //Nếu qua ngày mới thì set đếm level hàng ngày cnt_level_daily = 0
            if (!uTower.isToday() && DBJPA.update("user_tower2", Arrays.asList("cnt_level_daily", 0), Arrays.asList("user_id", user.getId())))
                uTower.setCntLevelDaily(0);

            //Khi qua level 100 thì 1 ngày chỉ được leo 20 tầng
            if (uTower.isToday() && (uTower.getLevel() > CfgTower.getBaseTower2() && uTower.getCntLevelDaily() >= CfgTower.getStepTower2())) {
                addErrResponse(String.format(getLang(Lang.tower_max_level_daily), CfgTower.getStepTower2()));
                return;
            }

            if (uTower.getNumberAttack() <= 0) {
                addErrResponse(getLang(Lang.err_number_attack));
                return;
            }
            List<Long> heroIds = CommonProto.parseCommonVector(requestData).getALongList();
            if (heroIds.size() != BattleConfig.TEAM_INPUT * 2) {
                addErrResponse(getLang(Lang.err_params));
                return;
            }
            BattleTeam myTeam = BattleTeam.getInstance(mUser, heroIds);
            ResTower2Entity resTower2 = CfgOblivion.getTower2(uTower.getLevel());
            BattleResultEntityNew battleResult = BattleUtil.battleNew(myTeam.getAHero(), myTeam.getAPet(), resTower2.getAMonster(), null);
            uTower.dbUpdateTeamLastAttack(new Gson().toJson(myTeam));
            String title = Lang.getTitle("title_oblivion");
            Pbmethod.PbListBattleResult.Builder builder = battleResult.toProto(user, title + uTower.getLevel());
            SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            int oldLevel = uTower.getLevel();
            if (battleResult.isWin()) {
                int cntLevelDaily = uTower.getLevel() > CfgTower.getBaseTower2() ? uTower.getCntLevelDaily() + 1 : 0;
                if (DBJPA.update("user_tower2", Arrays.asList("level", uTower.getLevel() + 1, "date_level_up", DateTime.getFullDate(), "cnt_level_daily", cntLevelDaily, "last_time_attack", df.format(new Date())), Arrays.asList("user_id", user.getId()))) {
                    uTower.setLevel(uTower.getLevel() + 1);
                    uTower.setCntLevelDaily(cntLevelDaily);
                    uTower.setLastTimeAttack(new Date());
                    List<Long> retBonus = Bonus.receiveListItem(mUser, "tower2", GsonUtil.strToListLong(resTower2.getBonus()));
                    builder.addAllABonus(retBonus);
                    addResponse(builder.build());
                    Actions.save(user, Actions.GGAME, KEY_DETAIL, "attack", uTower.getNumberAttack(), "level", uTower.getLevel(), "addAtk", 0);
                    Services.tower2Service.checkRank(user, uTower.getLevel() - 1, builder.build().toByteArray());
                } else addErrResponse();
            } else if (DBJPA.update("user_tower2", Arrays.asList("number_attack", uTower.getNumberAttack() - 1, "time_countdown", uTower.getTimeCountdown()), Arrays.asList("user_id", user.getId()))) {
                uTower.setNumberAttack(uTower.getNumberAttack() - 1);
                addResponse(builder.build());
                Actions.save(user, Actions.GGAME, KEY_DETAIL, "attack", uTower.getNumberAttack(), "level", uTower.getLevel(), "addAtk", -1);
            } else addErrResponse();

            //Thành tựu
            if (uTower.getLevel() > oldLevel) {
                CfgChallenge.updateIfBetterChallenge(mUser, ChallengeType.TOWER_2, uTower.getLevel());
            }
            EventMonitor.getInstance().addDropItem(user.getId(), EventType.TOWER2_LEVEL, uTower.getLevel() - 1);
            EventMonitor.getInstance().addDropItem(user.getId(), EventType.TOWER2_ATTACK);
            if (battleResult.isWin()) {
                Services.daoTower.addTower2(user, uTower.getLevel() - 1, battleResult.logInput, battleResult.logBin, myTeam.getPower(), battleResult.getTotalRound());
                Services.daoTower.addHeroLog2(uTower.getLevel() - 1, myTeam.getHeroIds());
            }
        }
    }

    private void top() {
    }

    private void fightForTest() throws Exception {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int userId = aLong.get(0).intValue();
        int towerLevel = aLong.get(1).intValue();
        ResTower2Entity resTower2 = new ResTower2Entity();
        String logInput = Services.daoTower.getLogInput(userId, towerLevel);
        BattleInput battleInput = new Gson().fromJson(logInput, BattleInput.class);
        BattleResultEntity result = battleInput.replayWithMonster(resTower2.getAMonster());
        addResponse(result.builder.build());
    }
    //endregion

    //region Logic
    private UserTower2Entity getTower() {
        return mUser.getCache().getUserTower2(this, mUser);
    }

    private UserOblivionEntity getOblivion() {
        UserOblivionEntity oblivion = (UserOblivionEntity) mUser.getCache().get(TowerOfOblivionHandler.KEY_DATA);
        if (oblivion == null) {
            oblivion = dbGetUserOblivion();
            if (oblivion == null) {
                addErrResponse();
                return null;
            }
            mUser.getCache().set(KEY_DATA, oblivion);
        }
        oblivion.checkCountdown();
        return oblivion;
    }
    //endregion

    //region Database
    private boolean dbBuyTurn(UserTower2Entity uTower, int requiredGem) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            session.unwrap(Session.class).update(uTower);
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
