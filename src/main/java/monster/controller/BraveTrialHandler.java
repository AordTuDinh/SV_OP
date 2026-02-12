package monster.controller;

import com.google.gson.Gson;
import grep.database.DBJPA;
import grep.helper.DateTime;
import grep.helper.GUtil;
import grep.helper.GsonUtil;
import grep.log.Logs;
import monster.config.CfgChallenge;
import monster.config.CfgLimitFunction;
import monster.config.CfgTrial;
import monster.config.lang.Lang;
import monster.config.penum.ChallengeType;
import monster.dao.UserDAO;
import monster.dao.mapping.*;
import monster.protocol.CommonProto;
import monster.service.battle.common.AMode;
import monster.service.battle.common.entity.HeroBattleEntity;
import monster.service.battle.common.entity.HeroInfoEntity;
import monster.service.battle.dependence.BattleConfig;
import monster.service.battle.dependence.BattleResultEntity;
import monster.service.battle.dependence.BattleUtil;
import monster.service.battle.dependence.Point;
import monster.service.user.Bonus;
import protocol.Pbmethod;

import javax.persistence.EntityManager;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Tower of Oblivion
 */
public class BraveTrialHandler extends AHandler {
    final String KEY_DATA = "brave_trial";

    @Override
    public AHandler newInstance() {
        return new BraveTrialHandler();
    }

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(BRAVETRIAL_OPEN_CHEST, BRAVETRIAL_COUNTDOWN, BRAVETRIAL_ATTACK, BRAVETRIAL_STATUS, BRAVETRIAL_UPDATE);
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

        if (true) {
            addErrResponse(getLang(Lang.user_function_closed));
            return;
        }

        if (user.getLevel() < CfgLimitFunction.config.level.braveTrial) {
            addErrResponse(String.format(getLang(Lang.user_function_level_required), CfgLimitFunction.config.level.braveTrial));
            return;
        }

        try {
            switch (actionId) {
                case BRAVETRIAL_COUNTDOWN:
                    countdown();
                    break;
                case BRAVETRIAL_STATUS:
                    trialStatus();
                    break;
                case BRAVETRIAL_UPDATE:
                    updateAfterAtk();
                    break;
                case BRAVETRIAL_ATTACK:
                    attack();
                    break;
                case BRAVETRIAL_OPEN_CHEST:
                    trialAward();
                    break;
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    //region Handle service
    void countdown() {
        addResponse(CommonProto.getCommonIntVectorProto(Arrays.asList(CfgTrial.inEvent() ? 0 : 1, CfgTrial.countdown()), null));
    }

    void trialStatus() {
        UserTrialEntity uTrial = getTrial();
        if (uTrial != null) {
            addResponse(BRAVETRIAL_STATUS, uTrial.protoStatus());
        }
    }

    void updateAfterAtk() {
        UserTrialEntity uTrial = getTrial();
        if (uTrial != null) {
            addResponse(BRAVETRIAL_STATUS, uTrial.protoUpdate());
        }
    }

    void attack() {
        UserTrialEntity uTrial = getTrial();
        if (uTrial != null) {
            List<Long> heroIds = CommonProto.parseCommonVector(requestData).getALongList();
            if (heroIds.size() != BattleConfig.TEAM_INPUT) {
                addErrResponse(getLang(Lang.err_params));
                return;
            }
            //
            HeroInfoEntity[] aMyTeam = new HeroInfoEntity[6];
            Map<Integer, HeroInfoEntity> mHero = uTrial.getMHero();
            boolean isOk = false;
            for (int i = 0; i < heroIds.size() - 1; i++) {
                HeroInfoEntity hero = mHero.get(heroIds.get(i).intValue());
                if (hero != null && hero.point.isAlive()) {
                    aMyTeam[i] = hero;
                    isOk = true;
                }
            }
            UserPetEntity uPet = mUser.getResources().getPet(heroIds.get(heroIds.size() - 1).intValue());
            if (!isOk) {
                addErrResponse(getLang(Lang.err_params));
                return;
            }

            UserTrialEntity.StageInfo stage = uTrial.getAStage().get(uTrial.getCurStage());
            BattleResultEntity battleResult = BattleUtil.battle(aMyTeam, new UserPetEntity[]{uPet}, stage.team.getAHero(), stage.team.getAPet());
            int addStage = battleResult.getMode().isAllOpponentDie() ? 1 : 0;
            battleResult.builder.setTeamWin(addStage == 1 ? 1 : 2);

            if (updateTrial(battleResult.getMode(), uTrial, stage, uTrial.getCurStage() + addStage)) {
                if (addStage > 0) { // winner
                    List<Long> aBonus = CfgTrial.getRandomAward();
                    for (Integer value : stage.award) aBonus.add((long) value);
                    battleResult.builder.addAllABonus(Bonus.receiveListItem(mUser, KEY_DATA + "_" + uTrial.getCurStage(), aBonus));
                    battleResult.builder.addAllAFakeBonus(CfgTrial.getRandomAward()).addAllAFakeBonus(CfgTrial.getRandomAward());
                    CfgChallenge.updateIfBetterChallenge(mUser, ChallengeType.BRAVE_TRIAL_WIN_LEVEL, uTrial.getCurStage());
                }

                String title = Lang.getTitle("title_brave_trial");
                addResponse(battleResult.toProto(mUser.getUser(), title + (uTrial.getCurStage() - addStage)).build());
            } else addErrResponse();
        }
    }

    void trialAward() {
        UserTrialEntity uTrial = getTrial();
        if (uTrial != null) {
            List<Integer> aChest = uTrial.getListReceivedChest();
            if (aChest.isEmpty()) {
                addErrResponse(getLang(Lang.err_params));
                return;
            }
            if (uTrial.updateChest(uTrial.getReceivedChest() + aChest.size())) {
                List<Long> aLong = new ArrayList<>();
                aLong.add((long) aChest.get(0));
                aLong.add((long) aChest.get(aChest.size() - 1));

                for (int i = 0; i < aChest.size(); i++) {
                    aLong.addAll(Bonus.receiveListItem(mUser, GsonUtil.parseJsonArray(CfgTrial.config.chestAward.get(i).toString()), "trial_chest_" + i));
                }
                addResponse(CommonProto.getCommonVectorProto(aLong, Arrays.asList()));
            }
        }
    }
    //endregion

    //region Logic
    boolean updateTrial(AMode mode, UserTrialEntity uTrial, UserTrialEntity.StageInfo stageInfo, int curStage) {
        { // team1
            List<HeroBattleEntity> battleTeam = mode.getAtkTeam();
            for (int i = 0; i < battleTeam.size(); i++) {
                HeroBattleEntity hero = battleTeam.get(i);
                if (hero.isHero()) {
                    HeroInfoEntity cacheHero = uTrial.getMHero().get(hero.id);
                    cacheHero.point.setStartHp(hero.point.getHP());
                    cacheHero.point.setPercentHp(hero.point.percentHpLong());
                    cacheHero.point.set(Point.REVIVED, hero.point.getRevived());
                }
            }
        }
        { // team2
            List<HeroBattleEntity> battleTeam = mode.getDefTeam();
            for (int i = 0; i < battleTeam.size(); i++) {
                HeroBattleEntity hero = battleTeam.get(i);
                if (hero.isHero()) {
                    HeroInfoEntity cacheHero = stageInfo.team.getAHero()[i];
                    cacheHero.point.setStartHp(hero.point.getHP());
                    cacheHero.point.setPercentHp(hero.point.percentHpLong());
                    cacheHero.point.set(Point.REVIVED, hero.point.getRevived());
                    if (hero.point.getHP() == 0) cacheHero.point.addHp(-cacheHero.point.getHP());
                }
            }
        }
        String strMyHeroes = new Gson().toJson(uTrial.getMHero()), stage = new Gson().toJson(uTrial.getAStage());

        if (DBJPA.update("user_trial", Arrays.asList("cur_stage", String.valueOf(curStage), "stage", stage, "my_heroes", strMyHeroes),
                Arrays.asList("user_id", String.valueOf(uTrial.getUserId())))) {
            uTrial.setStage(stage);
            uTrial.setMyHeroes(strMyHeroes);
            uTrial.setCurStage(curStage);
            return true;
        }
        return false;
    }

    UserTrialEntity getTrial() {
        UserTrialEntity uTrialEntity = (UserTrialEntity) mUser.getCache().get(KEY_DATA);
        if (uTrialEntity == null) { // get object UserTrailEntity
            uTrialEntity = dbGetUserTrail();
            if (uTrialEntity == null) {
                addErrResponse();
                return null;
            }
        }

        // reload data ???
        if (!DateTime.getDateyyyyMMdd(new Date()).equals(DateTime.getDateyyyyMMdd(uTrialEntity.getDateModified()))) {
            if (uTrialEntity.getCurStage() >= 15) { // clear all stage
                uTrialEntity = new UserTrialEntity(mUser.getUser().getId());
                DBJPA.update(uTrialEntity);
            } else {
                if (!genOldEnemy(uTrialEntity)) return null;
                return uTrialEntity;
            }
        }

        // Kiểm tra data
        if (uTrialEntity.getAStage().isEmpty() || uTrialEntity.getAStage().size() < 15) {
            if (!genNewEnemy(uTrialEntity)) {
                addErrResponse();
                return null;
            }
        }
        return uTrialEntity;
    }

    private boolean genOldEnemy(UserTrialEntity userTrialEntity) {
        // My heroes
        int highestStar = 5;
        Map<Integer, HeroInfoEntity> mHero = new HashMap<>();
        for (UserHeroEntity hero : mUser.getResources().heroes) {
            if (hero.getLevel() >= 40) {
                mHero.put(hero.getId(), hero.toHeroInfo());
                if (highestStar < hero.getStar()) highestStar = hero.getStar();
            }
        }

        //
        List<UserTrialEntity.StageInfo> aStage = userTrialEntity.getAStage();
        aStage.forEach(stage -> stage.team.recovery());

        String stage = new Gson().toJson(userTrialEntity.getAStage());
        String strMyHero = new Gson().toJson(mHero);
        if (DBJPA.update("user_trial", Arrays.asList("cur_stage", 0, "received_chest", 0, "stage", stage, "my_heroes", strMyHero), Arrays.asList("user_id", userTrialEntity.getUserId()))) {
            userTrialEntity.setCurStage(0);
            userTrialEntity.setReceivedChest(0);
            userTrialEntity.setStage(stage);
            userTrialEntity.setMyHeroes(strMyHero);
            return true;
        }
        return false;
    }

    private boolean genNewEnemy(UserTrialEntity userTrialEntity) {
        // My heroes
        int highestStar = 5;
        Map<Integer, HeroInfoEntity> mHero = new HashMap<>();
        for (UserHeroEntity hero : mUser.getResources().heroes) {
            if (hero.getLevel() >= 40) {
                mHero.put(hero.getId(), hero.toHeroInfo());
                if (highestStar < hero.getStar()) highestStar = hero.getStar();
            }
        }

        //
        List<UserTeamEntity> aUserTeam = findTrialEnemy();
        if (aUserTeam == null || aUserTeam.isEmpty()) return false;

        List<UserEntity> aUser = new UserDAO().getListUser(aUserTeam.stream().map(userTeamEntity -> String.valueOf(userTeamEntity.getUserId())).collect(Collectors.joining(",")));
        if (aUser == null || aUser.isEmpty()) return false;

        for (UserTeamEntity userTeam : aUserTeam) {
            for (int i = 0; i < aUser.size(); i++) {
                if (aUser.get(i).getId() == userTeam.getUserId()) {
                    userTrialEntity.addStage(aUser.get(i), userTeam);
                    break;
                }
            }
        }

        List<UserTrialEntity.StageInfo> aStage = userTrialEntity.getAStage();
        aStage.sort(Comparator.comparingLong(UserTrialEntity.StageInfo::getPower));

        Random rand = new Random();
        while (aStage.size() < 15) { // Bù lại chỗ thiếu người tìm kiếm
            int index = new Random().nextInt(aStage.size());
            aStage.add(index, aStage.get(index));
        }

        while (aStage.size() > 15) {
            aStage.remove(rand.nextInt(aStage.size()));
        }

        for (int i = 0; i < aStage.size(); i++) {
            aStage.get(i).award = CfgTrial.config.getStageAward(user.getLevel(), i);
        }

        // set weak enemy
        userTrialEntity.fakeEnemy(user.getPower(), highestStar);

        String stage = new Gson().toJson(userTrialEntity.getAStage());
        String strMyHero = new Gson().toJson(mHero);
        if (DBJPA.update("user_trial", Arrays.asList("stage", stage, "my_heroes", strMyHero), Arrays.asList("user_id", userTrialEntity.getUserId()))) {
            userTrialEntity.setStage(stage);
            userTrialEntity.setMyHeroes(strMyHero);
            return true;
        }
        return false;
    }
    //endregion

    //region Database
    UserTrialEntity dbGetUserTrail() {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            UserTrialEntity uTrailEntity = (UserTrialEntity) DBJPA.getUnique(session, "select * from user_trial where user_id=" + user.getId(), UserTrialEntity.class);
            if (uTrailEntity == null) {
                session.getTransaction().begin();
                uTrailEntity = new UserTrialEntity(user.getId());
                session.persist(uTrailEntity);
                session.getTransaction().commit();
            }
            return uTrailEntity;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return null;
    }

    public List<UserTeamEntity> findTrialEnemy() {
        EntityManager session = null;
        List<UserTeamEntity> aUser = new ArrayList<>();
        try {
            session = DBJPA.getEntityManager();
            List<UserTeamEntity> upUser = session.createNativeQuery("select * from user_team where server_id>4 and power >= " + user.getPower() + " and team_id=0 and user_id <> " + user.getId() + " order by power asc limit 10", UserTeamEntity.class).getResultList();
            List<UserTeamEntity> downUser = session.createNativeQuery("select * from user_team where server_id>4 and power < " + user.getPower() + " and team_id=0 and user_id <> " + user.getId() + " order by power desc limit 25", UserTeamEntity.class).getResultList();
            aUser.addAll(downUser);
            aUser.addAll(upUser);
            return aUser;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return null;
    }
    //endregion

}
