package monster.controller;

import com.google.gson.JsonArray;
import com.google.gson.JsonPrimitive;
import grep.database.DBJPA;
import grep.helper.GUtil;
import grep.helper.GsonUtil;
import grep.log.Logs;
import monster.config.*;
import monster.config.lang.Lang;
import monster.config.penum.EventType;
import monster.config.penum.QuestType;
import monster.dao.mapping.UserRaidEntity;
import monster.object.BattleTeam;
import monster.protocol.CommonProto;
import monster.service.battle.dependence.BattleConfig;
import monster.service.battle.dependence.BattleResultEntity;
import monster.service.battle.dependence.BattleUtil;
import monster.service.monitor.EventMonitor;
import monster.service.user.Actions;
import monster.service.user.Bonus;
import protocol.Pbmethod;

import javax.persistence.EntityManager;
import javax.persistence.Query;
import java.util.*;

/**
 * Event Raid
 */
public class EventRaidHandler extends AHandler {
    final String KEY_DETAIL = "event_raid";
    final String KEY_DATA = "event_raid";

    @Override
    public AHandler newInstance() {
        return new EventRaidHandler();
    }

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(EVENTRAID_STATUS, EVENTRAID_BATTLE, EVENTRAID_BUY_TURN, EVENTRAID_BATTLE_WITH_NUMBER);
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
                case EVENTRAID_STATUS:
                    status();
                    break;
                case EVENTRAID_BATTLE_WITH_NUMBER:
                    battleWithNumber();
                    break;
                case EVENTRAID_BATTLE:
                    battle();
                    break;
                case EVENTRAID_BUY_TURN:
                    buyTurn();
                    break;
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    //region Handle service
    void status() {
        UserRaidEntity uRaid = getUserRaid();
        if (uRaid != null) {
            int type = (int) CommonProto.parseCommonVector(requestData).getALong(0);
            if (type < 0 || type > 2) addErrResponse(getLang(Lang.err_params));
            else {
                int numberBuyAllow = CfgUser.getNumberBuyEventRaid(user.getVip());
                int numberBought = uRaid.getNumberBuyAttack(type);
                List<CfgEventRaid.RaidObject> aRaid = CfgEventRaid.config.events.get(type);
                Pbmethod.ListCommonVector.Builder builder = Pbmethod.ListCommonVector.newBuilder();
                builder.addAVector(
                        getCommonVector(numberBuyAllow - numberBought, uRaid.getNumberAttack(type), 2, CfgEventRaid.config.feeTurn));
                aRaid.forEach(raid -> builder.addAVector(raid.toProto()));
                addResponse(builder.build());
            }
        }
    }

    void buyTurn() {
        UserRaidEntity uRaid = getUserRaid();
        if (uRaid != null) {
            List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
            int type = aLong.get(0).intValue();
            int number = aLong.get(1).intValue();
            if (type < 0 || type > 2) addErrResponse(getLang(Lang.err_params));
            else {
                if (user.getGem() < CfgEventRaid.config.feeTurn * number) {
                    addErrResponse(getLang(Lang.err_not_enough_gem));
                    return;
                }
                int numberBuyAllow = CfgUser.getNumberBuyEventRaid(user.getVip());
                JsonArray arrAttack = GsonUtil.parseJsonArray(uRaid.getNumberAttack());
                JsonArray arrBuyAttack = GsonUtil.parseJsonArray(uRaid.getNumberBuyAttack());
                if (arrBuyAttack.get(type).getAsInt() + number <= numberBuyAllow) {
                    arrAttack.set(type, new JsonPrimitive(arrAttack.get(type).getAsInt() + number));
                    arrBuyAttack.set(type, new JsonPrimitive(arrBuyAttack.get(type).getAsInt() + number));
                    if (dbBuyAttack(arrAttack.toString(), arrBuyAttack.toString(), number)) {
                        uRaid.setNumberAttack(arrAttack.toString());
                        uRaid.setNumberBuyAttack(arrBuyAttack.toString());
                        user.addGem(-CfgEventRaid.config.feeTurn * number);

                        addResponse(Pbmethod.CommonVector.newBuilder().addALong(numberBuyAllow - arrBuyAttack.get(type).getAsInt())
                                .addALong(uRaid.getNumberAttack(type))
                                .addALong(2)
                                .addALong(mUser.getUser().getGem()).build());
                        Actions.logGem(user, KEY_DETAIL, -(CfgEventRaid.config.feeTurn * number));
                        Actions.save(user, Actions.GGAME, KEY_DETAIL, "attack", uRaid.getNumberAttack(type), "type", type);
                    } else addErrResponse();
                } else
                    addErrResponse(String.format(getLang(Lang.user_max_buy_eventraid), user.getVip(), numberBuyAllow));
            }
        }
    }

    private void battleWithNumber() {
        UserRaidEntity uRaid = getUserRaid();
        if (uRaid != null) {
            List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
            int type = aLong.get(0).intValue();
            int levelIndex = aLong.get(1).intValue();
            int number = aLong.get(2).intValue();
            if (number == 0 || number > 100 || number < 0) addErrResponse();
            else {
                List<Long> heroIds = aLong.subList(3, aLong.size());
                if (levelIndex < 0 || levelIndex > CfgEventRaid.config.events.get(type).size() || heroIds.size() != BattleConfig.TEAM_INPUT) {
                    addErrResponse(getLang(Lang.err_params));
                    return;
                }
                CfgEventRaid.RaidObject raid = CfgEventRaid.config.events.get(type).get(levelIndex);
                if (user.getLevel() < raid.level) {
                    addErrResponse(getLang(Lang.err_not_enough_level));
                    return;
                }
                JsonArray arr = GsonUtil.parseJsonArray(uRaid.getNumberAttack());
                if (arr.get(type).getAsInt() < number) {
                    addErrResponse(getLang(Lang.err_params));
                    return;
                }
                battle(type, levelIndex, number, heroIds, uRaid, raid, arr);
            }
        }
    }

    void battle() {
        UserRaidEntity uRaid = getUserRaid();
        if (uRaid != null) {
            List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
            int type = aLong.get(0).intValue();
            int levelIndex = aLong.get(1).intValue();
            List<Long> heroIds = aLong.subList(2, aLong.size());
            if (levelIndex < 0 || levelIndex > CfgEventRaid.config.events.get(type).size() || heroIds.size() != BattleConfig.TEAM_INPUT) {
                addErrResponse(getLang(Lang.err_params));
                return;
            }
            CfgEventRaid.RaidObject raid = CfgEventRaid.config.events.get(type).get(levelIndex);
            if (user.getLevel() < raid.level) {
                addErrResponse(getLang(Lang.err_not_enough_level));
                return;
            }
            JsonArray arr = GsonUtil.parseJsonArray(uRaid.getNumberAttack());
            if (arr.get(type).getAsInt() <= 0) {
                addErrResponse(getLang(Lang.err_params));
                return;
            }
            battle(type, levelIndex, 1, heroIds, uRaid, raid, arr);
        }
    }

    private void battle(int type, int levelIndex, int number, List<Long> heroIds, UserRaidEntity uRaid, CfgEventRaid.RaidObject raid, JsonArray arr) {
        BattleTeam myTeam = BattleTeam.getInstance(mUser, heroIds);
        BattleResultEntity battleResult = BattleUtil.battle(myTeam, raid.getMonster());
        String title = Lang.getTitle("title_operation");
        Pbmethod.PbListBattleResult.Builder builder = battleResult.toProto(mUser.getUser(), title + levelIndex);
        if (battleResult.isWin()) {
            arr.set(type, new JsonPrimitive(arr.get(type).getAsInt() - number));
            if (DBJPA.update("user_raid", Arrays.asList("number_attack", arr.toString()), Arrays.asList("user_id", uRaid.getUserId()))) {
                uRaid.setNumberAttack(arr.toString());
                List<Long> aBonus = new ArrayList<>();
                if (battleResult.isWin()) {
                    List<Long> award = new ArrayList<>();
                    for (int i = 0; i < number; i++) {
                        int rand = new Random().nextInt(100);
                        if (rand == 0) {
                            award = Bonus.merge(award, new ArrayList<>(raid.bonus));
                            award = Bonus.merge(award, new ArrayList<>(raid.bonus));
                            award = Bonus.merge(award, new ArrayList<>(raid.bonus));
                        } else if (rand <= 10) {
                            award = Bonus.merge(award, new ArrayList<>(raid.bonus));
                            award = Bonus.merge(award, new ArrayList<>(raid.bonus));
                        } else award = Bonus.merge(award, new ArrayList<>(raid.bonus));
                    }
                    if (CfgBonus.isX2()) {
                        award.addAll(award);
                    }
                    aBonus = Bonus.receiveListItem(mUser, "event_raid_" + type, award);
                }
                builder.addAllABonus(aBonus);
                if (battleResult.isWin()) CfgDailyQuest.addQuest(mUser, QuestType.EVENT_RAID, number);
                addResponse(builder.build());
                Actions.save(user, Actions.GGAME, KEY_DETAIL, "attack", uRaid.getNumberAttack(type), "type", type);
                EventMonitor.getInstance().addDropItem(user.getId(), EventType.EVENT_RAID, number);
            } else addErrResponse();
        } else {
            addResponse(builder.build());
        }
    }
    //endregion

    //region Logic
    UserRaidEntity getUserRaid() {
        UserRaidEntity raid = (UserRaidEntity) mUser.getCache().get(KEY_DATA);
        if (raid == null) {
            raid = dbGetUserRaid();
            if (raid == null) {
                addErrResponse();
                return null;
            }
            mUser.getCache().set(KEY_DATA, raid);
        }
        raid.checkRefresh();
        return raid;
    }
    //endregion

    //region Database
    boolean dbBuyAttack(String numberAttack, String numberBuyAttack, int number) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            session.createNativeQuery("update user set gem=gem-" + (CfgEventRaid.config.feeTurn * number) + " where id=" + user.getId()).executeUpdate();
            Query query = session.createNativeQuery("update user_raid set number_attack=:numberAttack, number_buy_attack=:numberBuy where user_id=" + user.getId());
            query.setParameter("numberAttack", numberAttack);
            query.setParameter("numberBuy", numberBuyAttack);
            query.executeUpdate();
            session.getTransaction().commit();
            return true;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return false;
    }

    UserRaidEntity dbGetUserRaid() {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            List<UserRaidEntity> aRaid = session.createNativeQuery("select * from user_raid where user_id=" + user.getId(), UserRaidEntity.class).getResultList();
            if (aRaid.isEmpty()) {
                UserRaidEntity userRaid = new UserRaidEntity(user.getId());
                session.getTransaction().begin();
                session.persist(userRaid);
                session.getTransaction().commit();
                return userRaid;
            }
            return aRaid.get(0);
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return null;
    }
    //endregion

}
