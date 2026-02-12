package monster.controller;

import grep.database.DBJPA;
import grep.helper.GUtil;
import grep.helper.GsonUtil;
import grep.helper.StringHelper;
import grep.log.Logs;
import monster.config.CfgAbyss;
import monster.config.CfgServer;
import monster.config.lang.Lang;
import monster.dao.mapping.*;
import monster.dao.mapping.main.*;
import monster.object.BattleTeam;
import monster.object.MyUser;
import monster.protocol.CommonProto;
import monster.service.battle.dependence.BattleConfig;
import monster.service.battle.dependence.BattleResultEntity;
import monster.service.battle.dependence.BattleUtil;
import monster.service.resource.ResHero;
import monster.service.resource.ResItem;
import protocol.Pbmethod;

import javax.persistence.EntityManager;
import java.text.SimpleDateFormat;
import java.util.*;

public class AbyssHandler extends AHandler {
    UserAbyssEntity uAbyss;

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(ABYSS_STATUS, ABYSS_ATTACK, ABYSS_CHOOSE_REWARD, ABYSS_STATUS_DETAIL);
        actions.forEach(action -> mHandler.put(action, this));
    }

    @Override
    public AHandler newInstance() {
        return new AbyssHandler();
    }

    @Override
    public void handle(protocol.Pbmethod.ResponseData.Builder response, String session, int actionId, byte[] requestData) {
        super.handle(response, session, actionId, requestData);

        if (!validateSession(session)) {
            addResponse(LOGIN_REQUIRE, null);
            return;
        }
        checkTimeMonitor("s");

        //Chặn sv thật, lúc release nhớ bỏ
        if (!CfgServer.isTestServer()) {
            addErrResponse(getLang(Lang.user_function_not_open));
            return;
        }

        uAbyss = mUser.getCache().getUAbyss(this, mUser);

        if (uAbyss == null) {
            addErrResponse();
            return;
        }

        try {
            switch (actionId) {
                case ABYSS_STATUS:
                    status();
                    break;
                case ABYSS_ATTACK:
                    attack();
                    break;
                case ABYSS_CHOOSE_REWARD:
                    chooseReward();
                    break;
                case ABYSS_STATUS_DETAIL:
                    statusDetail();
                    break;
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    //region Handler service
    void status() {
        if (uAbyss.isNewEvent()) {
            List<UserHeroCloneEntity> allNewHeroClone = new ArrayList<>();
            UserHeroTopEntity strongest2ndHero = getHeroTop(mUser.getCache().getUserHeroTop(this, mUser), 2);

            for (int i = 0; i < CfgAbyss.config.getNumberPosition(); i++) {
                int positionIndex = i;
                allNewHeroClone.addAll(getAllHeroCloneForPosition(positionIndex, strongest2ndHero));
            }

            if (!dbUpdateHeroClone(allNewHeroClone)) {
                addErrResponse();
                return;
            }
        }

        Pbmethod.ListCommonVector.Builder listCmmBuilder = Pbmethod.ListCommonVector.newBuilder();
        listCmmBuilder.addAVector(getCommonVector(uAbyss.getCurrentPosition()));

        for (int i = 0; i < CfgAbyss.config.getNumberPosition(); i++) {
            listCmmBuilder.addAVector(getCommonVectorForPosition(i));
        }

        UserTower2Entity userTower2 = mUser.getCache().getUserTower2(this, mUser);
        if (userTower2 == null) {
            addErrResponse();
            return;
        }
        int tower2Level = userTower2.getLevel();

        for (ResAbyssRewardEntity resAbyssReward : CfgAbyss.listResAbyssReward) {
            listCmmBuilder.addAVector(getCommonVectorForReward(resAbyssReward, tower2Level));
        }

        addResponse(listCmmBuilder.build());
    }

    void statusDetail() {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int positionIndex = aLong.get(0).intValue();

        BattleTeam teamClone = getTeamClone(positionIndex);
        if (teamClone == null) {
            addErrResponse();
            return;
        }

        Pbmethod.PbUser.Builder builder = getPbUser(teamClone);
        addResponse(builder.build());
    }

    void attack() {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        if (aLong.size() != BattleConfig.TEAM_INPUT + 1) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }

        int positionIndex = aLong.get(0).intValue();
        if (positionIndex > uAbyss.getCurrentPosition()) {
            addErrResponse("Chưa đánh bại ải trước");
            return;
        }

        List<Long> allHeroIdForBattle = aLong.subList(1, aLong.size());
        BattleTeam userTeam = BattleTeam.getInstance(mUser, allHeroIdForBattle);
        BattleTeam teamClone = getTeamClone(positionIndex);
        if (teamClone == null) {
            addErrResponse();
            return;
        }

        BattleResultEntity battleResult = BattleUtil.battle(userTeam, teamClone);

        String newStatusForUserAbyss = getNewStatusForUserAbyss(battleResult, positionIndex);
        int newCurrentPosition = battleResult.isWin() ? positionIndex + 1 : uAbyss.getCurrentPosition();
        if (!dbUpdateStatusForUserAbyss(newStatusForUserAbyss, newCurrentPosition)) {
            addErrResponse();
            return;
        }

        uAbyss.setStatus(newStatusForUserAbyss);
        uAbyss.setCurrentPosition(newCurrentPosition);

        //Client
        Pbmethod.PbListBattleResult.Builder builder = battleResult.toProto(mUser.getUser(), "abyss");
        builder.setInfo(getCommonVector(getAllInfoQuestCompleteThisTime(battleResult, positionIndex)));
        addResponse(builder.build());
    }

    void chooseReward() {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        String newChosenReward = uAbyss.getNewChosenReward(this, mUser, aLong);

        if (newChosenReward == null) {
            addErrResponse();
            return;
        }

        if (!dbUpdateChosenRewardForUserAbyss(newChosenReward)) {
            addErrResponse();
            return;
        }

        uAbyss.setChosenReward(newChosenReward);

        addResponse(getCommonVector(GsonUtil.strToListLong(newChosenReward)));
    }
    //endregion

    //region Logic
    private protocol.Pbmethod.PbUser.Builder getPbUser(BattleTeam teamClone) {
        protocol.Pbmethod.PbUser.Builder pbUser = Pbmethod.PbUser.newBuilder();
        BattleTeam.toPbUserProto(pbUser, teamClone);
        return pbUser;
    }

    private Pbmethod.CommonVector.Builder getCommonVectorForPosition(int positionIndex) {
        Pbmethod.CommonVector.Builder builder = Pbmethod.CommonVector.newBuilder();
        CfgAbyss.QuestData questDataForPosition = CfgAbyss.config.getQuestData().get(positionIndex);
        List<Integer> positionStatus = uAbyss.getAbyssStatus().get(positionIndex);
        List<Integer> listQuestIdForPosition = questDataForPosition.getAllQuestId();
        int numberQuest = listQuestIdForPosition.size();

        if (positionStatus.size() / 2 != numberQuest) {
            addErrResponse(getLang(Lang.err_params));
            return null;
        }

        builder.addALong(positionIndex);
        builder.addALong(numberQuest);
        builder.addAllALong(GsonUtil.toListLong(positionStatus));
        builder.addAllALong(questDataForPosition.getBonusInfoForClient());

        for (int questId : listQuestIdForPosition) {
            ResAbyssQuestEntity resQuest = CfgAbyss.resQuestMapByQuestId.get(questId);
            String nameKey = resQuest.getNameKey();
            builder.addAString(getLang(nameKey));
        }

        return builder;
    }

    private UserHeroTopEntity getHeroTop(List<UserHeroTopEntity> allHeroTop, int top) {
        if (allHeroTop == null) return null;
        for (UserHeroTopEntity heroTop : allHeroTop) {
            if (heroTop.getTop() == top) return heroTop;
        }

        return null;
    }

    private String getItemAsStringForHeroClone(String strongest2ndHeroItem, String clazz, String artifact) {
        List<Integer> allHeroItem = GsonUtil.strToListInt(strongest2ndHeroItem).subList(0, 4);

        List<Integer> allSuitItem = new ArrayList<>();
        for (int itemId : allHeroItem) {
            if (itemId == 0) {
                allSuitItem.add(0);
                continue;
            }
            ResItemEntity oldResItem = ResItem.getItem(itemId);
            if (oldResItem == null) return null;
            ResItemEntity suitableResItem = ResItem.getItem(oldResItem, clazz);
            if (suitableResItem == null) return null;

            allSuitItem.add(suitableResItem.getId());
        }


        allSuitItem.addAll(GsonUtil.strToListInt(artifact));

        return StringHelper.toDBString(allSuitItem);
    }

    private List<UserHeroCloneEntity> getAllHeroCloneForPosition(int positionIndex, UserHeroTopEntity strongest2ndHero) {
        List<UserHeroCloneEntity> allHeroCloneForPosition = new ArrayList<>();
        ResAbyssFormationEntity resFormation = CfgAbyss.getAbyssFormationForPosition(positionIndex);
        List<Integer> allHeroKey = resFormation.getAllHeroKey();
        for (int heroKey : allHeroKey) {
            String heroCloneArtifact = "[0,0]";
            if (heroKey == -1) continue;
            String clazz = ResHero.getHero(heroKey).getClazz().toLowerCase();

            UserHeroCloneEntity heroClone = new UserHeroCloneEntity(user.getId(), heroKey, positionIndex, strongest2ndHero.getLevel(),
                    strongest2ndHero.getTier(), strongest2ndHero.getStar(), getItemAsStringForHeroClone(strongest2ndHero.getItem(), clazz, heroCloneArtifact));
            allHeroCloneForPosition.add(heroClone);
        }

        return allHeroCloneForPosition;
    }

    private BattleTeam getTeamClone(int positionIndex) {
        List<UserHeroCloneEntity> allHeroClone = mUser.getCache().getAllHeroClone(this, mUser);
        List<Integer> allHeroIdForBattle = new ArrayList<>();

        for (UserHeroCloneEntity heroClone : allHeroClone) {
            if (heroClone.getPositionIndex() != positionIndex) continue;
            allHeroIdForBattle.add(heroClone.getId());
        }

        for (int i = allHeroIdForBattle.size(); i < BattleConfig.TEAM_HERO_SIZE; i++) {
            allHeroIdForBattle.add(-1);
        }

        ResAbyssFormationEntity formation = CfgAbyss.getAbyssFormationForPosition(positionIndex);
        allHeroIdForBattle.add(formation.getPet());

        return BattleTeam.getInstanceClone(mUser, allHeroIdForBattle);
    }

    private Pbmethod.CommonVector.Builder getCommonVectorForReward(ResAbyssRewardEntity resAbyssReward, int tower2Level) {
        Pbmethod.CommonVector.Builder builder = Pbmethod.CommonVector.newBuilder();
        builder.addALong(resAbyssReward.getId());
        builder.addALong(CfgAbyss.canReceiveReward(resAbyssReward, tower2Level) ? 1 : 0);
        builder.addAllALong(resAbyssReward.getAllReward());
        builder.addAString(getLang(resAbyssReward.getNameKey()));

        return builder;
    }

    private List<Long> getAllInfoQuestCompleteThisTime(BattleResultEntity battleResult, int positionIndex) {
        List<Integer> allQuestIdCompleteThisTime = getAllQuestIdCompleteThisTime(battleResult, positionIndex);
        CfgAbyss.QuestData questData = CfgAbyss.config.getQuestData().get(positionIndex);
        List<Long> allInfoQuestCompleteThisTime = new ArrayList<>();
        for (int questIdCompleteThisTime : allQuestIdCompleteThisTime) {
            if (!allInfoQuestCompleteThisTime.isEmpty()) allInfoQuestCompleteThisTime.add(-1L);

            allInfoQuestCompleteThisTime.add((long) questIdCompleteThisTime);

            for (int i = 0; i < questData.getAllQuestId().size(); i++) {
                if (questData.getAllQuestId().get(i) != questIdCompleteThisTime) continue;

                allInfoQuestCompleteThisTime.addAll(questData.getAllQuestBonus().get(i));
            }
        }

        return allInfoQuestCompleteThisTime;
    }

    private String getNewStatusForUserAbyss(BattleResultEntity battleResult, int positionIndex) {
        List<Integer> allQuestIdCompleteThisTime = getAllQuestIdCompleteThisTime(battleResult, positionIndex);
        List<List<Integer>> newStatusForUserAbyss = new ArrayList<>(uAbyss.getAbyssStatus());
        List<Integer> newQuestStatusForPosition = new ArrayList<>(uAbyss.getAbyssStatus().get(positionIndex));
        for (int i = 0; i < newQuestStatusForPosition.size() - 1; i += 2) {
            int questId = newQuestStatusForPosition.get(i);
            if (!allQuestIdCompleteThisTime.contains(questId)) continue;

            newQuestStatusForPosition.set(i + 1, 1);
        }

        newStatusForUserAbyss.set(positionIndex, newQuestStatusForPosition);

        return StringHelper.toDBString(newStatusForUserAbyss);
    }

    private List<Integer> getAllQuestIdCompleteThisTime(BattleResultEntity battleResult, int positionIndex) {
        List<Integer> allQuestStatusOfPosition = uAbyss.getAbyssStatus().get(positionIndex);
        List<Integer> allQuestIdCompleteThisTime = new ArrayList<>();
        for (int i = 0; i < allQuestStatusOfPosition.size() - 1; i += 2) {
            int questId = allQuestStatusOfPosition.get(i);
            int questStatus = allQuestStatusOfPosition.get(i + 1);
            if (questStatus == 1) continue;

            if (!isQuestComplete(battleResult, questId)) continue;

            allQuestIdCompleteThisTime.add(questId);
        }

        return allQuestIdCompleteThisTime;
    }

    private boolean isQuestComplete(BattleResultEntity battleResult, int questId) {
        ResAbyssQuestEntity resAbyssQuest = CfgAbyss.resQuestMapByQuestId.get(questId);
        int typeId = resAbyssQuest.getTypeId();
        switch (typeId) {
            case CfgAbyss.WIN:
                return battleResult.isWin();
        }

        return false;
    }
    //endregion

    //region Database access
    private boolean dbUpdateStatusForUserAbyss(String newStatusForUserAbyss, int newPositionIndexForUser) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            session.createNativeQuery("update user_abyss set status = '"
                    + newStatusForUserAbyss
                    + "', current_position = "
                    + newPositionIndexForUser
                    + " where user_id=:userId").setParameter("userId", user.getId()).executeUpdate();
            session.getTransaction().commit();
            return true;
        } catch (
                Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }

        return false;
    }

    private boolean dbUpdateChosenRewardForUserAbyss(String newChosenReward) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            session.createNativeQuery("update user_abyss set chosen_reward = '" + newChosenReward + "' where user_id=:userId").setParameter("userId", user.getId()).executeUpdate();
            session.getTransaction().commit();
            return true;
        } catch (
                Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }

        return false;
    }

    private boolean dbUpdateHeroClone(List<UserHeroCloneEntity> allNewHeroClone) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            //Tháo toàn bộ đồ khỏi tầng
            session.createNativeQuery("delete from dson.user_hero_clone where position_index != -1").executeUpdate();

            String sqlToInsertClone = "insert into user_hero_clone (user_id,hero_id,position_index,level,tier,star,item,skills," +
                    "treasure,treasure_effect,treasure_index,special_item,locked,locked_crystal,locked_trial,locked_vodau,hero_void) values ";
            for (int i = 0; i < allNewHeroClone.size(); i++) {
                UserHeroCloneEntity heroClone = allNewHeroClone.get(i);
                if (i == 0) {
                    sqlToInsertClone += "(" + heroClone.getUserId() + "," + heroClone.getHeroId() + "," + heroClone.getPositionIndex() + "," +
                            heroClone.getLevel() + "," + heroClone.getTier() + "," + heroClone.getStar() + ",'" + heroClone.getItem() + "','" + heroClone.getSkills()
                            + "'," + heroClone.getTreasure() + "," + heroClone.getTreasureEffect() + "," + heroClone.getTreasureIndex() + ",'"
                            + heroClone.getSpecialItem() + "'," + heroClone.getLocked() + "," + heroClone.getLockedCrystal() + "," + heroClone.getLockedTrial()
                            + "," + heroClone.getLockedVodau() + ",'" + heroClone.getHeroVoid() + "') ";
                    continue;
                }
                sqlToInsertClone += ", (" + heroClone.getUserId() + "," + heroClone.getHeroId() + "," + heroClone.getPositionIndex() + "," +
                        heroClone.getLevel() + "," + heroClone.getTier() + "," + heroClone.getStar() + ",'" + heroClone.getItem() + "','" + heroClone.getSkills()
                        + "'," + heroClone.getTreasure() + "," + heroClone.getTreasureEffect() + "," + heroClone.getTreasureIndex() + ",'"
                        + heroClone.getSpecialItem() + "'," + heroClone.getLocked() + "," + heroClone.getLockedCrystal() + "," + heroClone.getLockedTrial()
                        + "," + heroClone.getLockedVodau() + ",'" + heroClone.getHeroVoid() + "') ";
            }
            session.createNativeQuery(sqlToInsertClone).executeUpdate();

            session.createNativeQuery("update user_abyss set last_time = '" + new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()) + "'").executeUpdate();

            session.getTransaction().commit();
            return true;
        } catch (
                Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }

        return false;
    }
    //endregion
}
