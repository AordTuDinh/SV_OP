package monster.controller;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonPrimitive;
import grep.database.DBJPA;
import grep.helper.GUtil;
import grep.helper.GsonUtil;
import grep.helper.StringHelper;
import grep.log.Logs;
import monster.config.*;
import monster.config.lang.Lang;
import monster.config.penum.ChallengeType;
import monster.config.penum.EventType;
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
import monster.service.monitor.EventMonitor;
import monster.service.user.Actions;
import monster.service.user.Bonus;
import monster.util.DBHelper;
import monster.util.ValidateParam;
import protocol.Pbmethod;

import javax.persistence.EntityManager;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Tower of Oblivion
 */
public class BraveTrialNewFileHandler extends AHandler {
    private final String KEY_DATA = "brave_trial2";
    private final int BADGE_NUMBER = 0;
    private final int BADGE_FEE_BLESS = 2;
    private final int BADGE_FEE_HEAL = 3;
    private final int BADGE_FEE_REVIVE = 4;
    private final int BADGE_BLESS1 = 5;
    private final int BADGE_BLESS2 = 6;
    private final int BADGE_BLESS3 = 7;

    private UserTrialNewEntity uTrial;

    @Override
    public AHandler newInstance() {
        return new BraveTrialNewFileHandler();
    }

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(BRAVETRIAL2_BUY_BADGE, BRAVETRIAL2_COUNTDOWN, BRAVETRIAL2_ATTACK, BRAVETRIAL2_STATUS,
                BRAVETRIAL2_REVIVE_HERO, BRAVETRIAL2_HEAL_HERO, BRAVETRIAL2_BUFF_TEAM, BRAVETRIAL2_BUY_BOX);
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

        if (user.getLevel() < CfgLimitFunction.config.level.braveTrial) {
            addErrResponse(String.format(getLang(Lang.user_function_level_required), CfgLimitFunction.config.level.braveTrial));
            return;
        }

        if (actionId == BRAVETRIAL2_COUNTDOWN) {
            countdown();
        } else {
            uTrial = getTrial();
            if (uTrial != null) {
                if (StringHelper.isEmpty(uTrial.getMarketItem())) uTrial.setMarketItem("[]");
                try {
                    switch (actionId) {
                        case BRAVETRIAL2_STATUS:
                            trialStatus();
                            break;
                        case BRAVETRIAL2_ATTACK:
                            attack();
                            break;
                        case BRAVETRIAL2_BUY_BADGE:
                            buyBadge();
                            break;
                        case BRAVETRIAL2_HEAL_HERO:
                            healHero();
                            break;
                        case BRAVETRIAL2_REVIVE_HERO:
                            reviveHero();
                            break;
                        case BRAVETRIAL2_BUFF_TEAM:
                            buffTeam();
                            break;
                        case BRAVETRIAL2_BUY_BOX:
                            buyBox();
                            break;
                    }
                } catch (Exception ex) {
                    Logs.error(String.format("userId=%s -> %s", user.getId(), GUtil.exToString(ex)));
                }
            } else addErrResponse();
        }
    }

    //region Handle service
    private void buyBox() {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int shopLevel = aLong.get(0).intValue(), itemIndex = aLong.get(1).intValue();
        List<UserTrialNewEntity.MarketItem> items = uTrial.getListMarketItem();
        int realItemIndex = -1;
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).level == shopLevel) {
                itemIndex--;
                if (itemIndex == 0) {
                    realItemIndex = i;
                    break;
                }
            }
        }
        if (realItemIndex == -1) {
            addErrResponse(getLang(Lang.err_box_not_found));
            return;
        }
        UserTrialNewEntity.MarketItem item = items.get(realItemIndex);
        items.remove(realItemIndex);

        List<Long> aBonus = new ArrayList<>();
        aBonus.addAll(GsonUtil.strToListLong(item.item));
        aBonus.addAll(GsonUtil.strToListLong(item.price));
        aBonus.set(aBonus.size() - 1, -aBonus.get(aBonus.size() - 1));

        String priceCheck = Bonus.checkMoney(mUser, aBonus);
        if (priceCheck != null) {
            addErrResponse(priceCheck);
            return;
        }

        String market = new Gson().toJson(items);
        if (DBJPA.update("user_trial_new", Arrays.asList("market_item", market),
                Arrays.asList("user_id", String.valueOf(uTrial.getUserId())))) {
            uTrial.setMarketItem(market);
            addResponse(getCommonVector(Bonus.receiveListItem(mUser, KEY_DATA + "_box_" + shopLevel, aBonus)));
        } else addErrResponse();
    }

    private void buffTeam() {
        JsonArray arrBadge = GsonUtil.parseJsonArray(uTrial.getBadge());
        int badgeNumber = arrBadge.get(BADGE_NUMBER).getAsInt();
        int feeBless = 1;

        if (badgeNumber < feeBless) {
            addErrResponse(getLang(Lang.err_not_enough_material));
            return;
        }
        int blessIndex = Arrays.asList(BADGE_BLESS1, BADGE_BLESS2, BADGE_BLESS3).get(new Random().nextInt(3));
        int curBless = arrBadge.get(blessIndex).getAsInt();
        arrBadge.set(BADGE_NUMBER, new JsonPrimitive(badgeNumber - feeBless));
        arrBadge.set(blessIndex, new JsonPrimitive(curBless + 1));
        if (DBJPA.update("user_trial_new", Arrays.asList("badge", arrBadge.toString()),
                Arrays.asList("user_id", String.valueOf(uTrial.getUserId())))) {
            uTrial.setBadge(arrBadge.toString());
            addResponse(getCommonVector(badgeNumber - feeBless, arrBadge.get(BADGE_BLESS1).getAsInt(),
                    arrBadge.get(BADGE_BLESS2).getAsInt(), arrBadge.get(BADGE_BLESS3).getAsInt()));
        } else {
            addErrResponse();
        }
    }

    private void healHero() {
        int heroId = (int) CommonProto.parseCommonVector(requestData).getALong(0);
        Map<Integer, HeroInfoEntity> mHero = uTrial.getMHero();
        if (mHero.containsKey(heroId)) {
            HeroInfoEntity hero = mHero.get(heroId);
            if (hero.point.getStartHpPercent() == 100) {
                addErrResponse(getLang(Lang.hero_full_hp));
                return;
            }
            JsonArray arrBadge = GsonUtil.parseJsonArray(uTrial.getBadge());
            int badgeNumber = arrBadge.get(BADGE_NUMBER).getAsInt();
            int badgeFeeHeal = arrBadge.get(BADGE_FEE_HEAL).getAsInt();
            if (badgeNumber < badgeFeeHeal) {
                addErrResponse(getLang(Lang.err_not_enough_material));
                return;
            }
            arrBadge.set(BADGE_NUMBER, new JsonPrimitive(badgeNumber - badgeFeeHeal));
            arrBadge.set(BADGE_FEE_HEAL, new JsonPrimitive(badgeFeeHeal + 1));

            float oldStartHpPercent = hero.point.getStartHpPercent();

            hero.point.setStartHpPercent(-1);
            String strMyHeroes = new Gson().toJson(mHero);
            if (DBJPA.update("user_trial_new", Arrays.asList("badge", arrBadge.toString()), Arrays.asList("user_id", String.valueOf(uTrial.getUserId())))) {
                // uTrial.setMyHeroes(strMyHeroes);
                uTrial.updateNewMyHeroes(strMyHeroes);
                uTrial.setBadge(arrBadge.toString());
                addResponse(getCommonVector(badgeNumber - badgeFeeHeal, badgeFeeHeal + 1));
            } else {
                addErrResponse();
                hero.point.setStartHpPercent(oldStartHpPercent);
            }
        } else addErrResponse(getLang(Lang.hero_not_found));
    }

    private void reviveHero() {
        int heroId = (int) CommonProto.parseCommonVector(requestData).getALong(0);
        Map<Integer, HeroInfoEntity> mHero = uTrial.getMHero();
        if (mHero.containsKey(heroId)) {
            HeroInfoEntity hero = mHero.get(heroId);
            if (hero.point.isAlive()) {
                addErrResponse(getLang(Lang.hero_not_dead));
                return;
            }
            JsonArray arrBadge = GsonUtil.parseJsonArray(uTrial.getBadge());
            int badgeNumber = arrBadge.get(BADGE_NUMBER).getAsInt();
            int badgeFeeRevive = arrBadge.get(BADGE_FEE_REVIVE).getAsInt();
            if (badgeNumber < badgeFeeRevive) {
                addErrResponse(getLang(Lang.err_not_enough_material));
                return;
            }
            arrBadge.set(BADGE_NUMBER, new JsonPrimitive(badgeNumber - badgeFeeRevive));
            arrBadge.set(BADGE_FEE_REVIVE, new JsonPrimitive(badgeFeeRevive + 1));

            float oldStartHpPercent = hero.point.getStartHpPercent();
            hero.point.setStartHpPercent(-1);
            String strMyHeroes = new Gson().toJson(mHero);
            if (DBJPA.update("user_trial_new", Arrays.asList("badge", arrBadge.toString()),
                    Arrays.asList("user_id", String.valueOf(uTrial.getUserId())))) {
//                uTrial.setMyHeroes(strMyHeroes);
                uTrial.updateNewMyHeroes(strMyHeroes);
                uTrial.setBadge(arrBadge.toString());
                addResponse(getCommonVector(badgeNumber - badgeFeeRevive, badgeFeeRevive + 1));
            } else {
                addErrResponse();
                hero.point.setStartHpPercent(oldStartHpPercent);
            }
        } else addErrResponse(getLang(Lang.hero_not_found));
    }

    private void buyBadge() {
        UserTrialNewEntity uTrial = getTrial();
        if (uTrial != null) {
            int number = (int) CommonProto.parseCommonVector(requestData).getALong(0);

            if (!ValidateParam.number(this, number)) return;
            if (number > 100) {
                addErrResponse(getLang(Lang.err_params));
                return;
            }
            int feeGem = number * 50;
            if (user.getGem() < feeGem) {
                addErrResponse(getLang(Lang.err_not_enough_gem));
                return;
            }
            JsonArray arrBadge = GsonUtil.parseJsonArray(uTrial.getBadge());
            arrBadge.set(0, new JsonPrimitive(arrBadge.get(0).getAsInt() + number));
            if (dbBuyBadge(arrBadge.toString(), feeGem)) {
                user.addGem(-feeGem);
                uTrial.setBadge(arrBadge.toString());
                addResponse(getCommonVector(user.getGem(), arrBadge.get(0).getAsLong()));
                Actions.logGem(user, KEY_DATA + "_buy_badge", -feeGem);
                Actions.save(user, KEY_DATA, "badge", "value", arrBadge.toString());
            }
        } else addErrResponse();
    }

    void countdown() {
        addResponse(CommonProto.getCommonIntVectorProto(Arrays.asList(CfgTrialNew.inEvent(mUser) ? 0 : 1, CfgTrialNew.countdown(mUser)), null));
    }

    void trialStatus() {
        addResponse(BRAVETRIAL2_STATUS, uTrial.protoStatus());
    }

    void setBuffMyHero(HeroInfoEntity hero) {
        JsonArray arrBadge = GsonUtil.parseJsonArray(uTrial.getBadge());
        if (arrBadge.get(BADGE_BLESS1).getAsInt() != 0) {
            long newDame = hero.point.getAttack() * (100 + arrBadge.get(BADGE_BLESS1).getAsInt() * 20) / 100;
            hero.point.set(Point.ATTACK, newDame);
        }
        if (arrBadge.get(BADGE_BLESS2).getAsInt() != 0) {
            long newHP = hero.point.getHP() * (100 + arrBadge.get(BADGE_BLESS2).getAsInt() * 30) / 100;
            hero.point.set(Point.HP, newHP);
        }
        if (arrBadge.get(BADGE_BLESS3).getAsInt() != 0) {
            long newSpeed = hero.point.getSpeed() + arrBadge.get(BADGE_BLESS3).getAsInt() * 50;
            hero.point.set(Point.SPEED, newSpeed);
        }
    }

    void attack() {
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
                HeroInfoEntity tmpHero = hero.cloneHero();
                setBuffMyHero(tmpHero);
                aMyTeam[i] = tmpHero;
                isOk = true;
            }
        }
        UserPetEntity uPet = mUser.getResources().getPet(heroIds.get(heroIds.size() - 1).intValue());
        if (!isOk) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }

        UserTrialNewEntity.StageInfo stage = uTrial.getStageObject();
        BattleResultEntity battleResult = BattleUtil.battle(aMyTeam, new UserPetEntity[]{uPet}, stage.team.getAHero(), stage.team.getAPet());
        int addStage = battleResult.getMode().isAllOpponentDie() ? 1 : 0;
//        if (CfgServer.isTestServer()) addStage = 1;

        String newBadge = CfgTrialNew.updateBadgeAfterAtk(uTrial.getBadge(), addStage == 1);
        battleResult.builder.setTeamWin(addStage == 1 ? 1 : 2);

        List<UserTrialNewEntity.MarketItem> aMarketItem = uTrial.getListMarketItem();
        if (addStage == 1 && ((uTrial.getCurStage() + 1) % 3 == 0)) { // gen rương
            aMarketItem.add(uTrial.genNewMarketItem(uTrial.getCurStage()));
        }
        if (updateTrial(battleResult.getMode(), uTrial, stage, uTrial.getCurStage() + addStage, newBadge, new Gson().toJson(aMarketItem))) {
            if (addStage > 0) { // winner
                List<Long> aBonus = new ArrayList<>(); // CfgTrialNew.getRandomAward();
                for (Integer value : stage.award) aBonus.add((long) value);
                for (Integer value : stage.extraReward) aBonus.add((long) value);
                if (CfgBonus.isX2()) {
                    aBonus.addAll(aBonus);
                }

                battleResult.builder.addAllABonus(Bonus.receiveListItem(mUser, KEY_DATA + "_" + uTrial.getCurStage(), aBonus));
                CfgChallenge.updateIfBetterChallenge(mUser, ChallengeType.BRAVE_TRIAL_WIN_LEVEL, uTrial.getCurStage());
                if (uTrial.getCurStage() == 15)
                    EventMonitor.getInstance().addDropItem(user.getId(), EventType.BRAVE_TRIAL_DAY);
                else if (uTrial.getCurStage() == 30)
                    EventMonitor.getInstance().addDropItem(user.getId(), EventType.BRAVE_TRIAL_NIGHT);
            }

            String title = Lang.getTitle("title_brave_trial");
            addResponse(battleResult.toProto(mUser.getUser(), title + (uTrial.getCurStage() - addStage)).build());

        } else addErrResponse();

    }
    //endregion

    //region Logic
    boolean updateTrial(AMode mode, UserTrialNewEntity uTrial, UserTrialNewEntity.StageInfo stageInfo, int curStage, String curBadge, String marketItem) {
        long time = System.currentTimeMillis();
        { // team1
            List<HeroBattleEntity> battleTeam = mode.getAtkTeam();
            for (int i = 0; i < battleTeam.size(); i++) {
                HeroBattleEntity hero = battleTeam.get(i);
                if (hero.isHero()) {
                    float percentFloat = hero.point.percentHpFloat();
                    if (percentFloat == 0 && hero.point.getHP() > 0) percentFloat = 0.01f;

                    HeroInfoEntity cacheHero = uTrial.getMHero().get(hero.id);
                    cacheHero.point.setStartHpPercent(percentFloat);
                    cacheHero.point.set(Point.REVIVED, hero.point.getRevived());
                }
            }
        }
        { // team2
            List<HeroBattleEntity> battleTeam = mode.getDefTeam();
            for (int i = 0; i < battleTeam.size(); i++) {
                HeroBattleEntity hero = battleTeam.get(i);
                if (hero.isHero()) {
                    float percentFloat = hero.point.percentHpFloat();
                    if (percentFloat == 0 && hero.point.getHP() > 0) percentFloat = 0.01f;

                    HeroInfoEntity cacheHero = stageInfo.team.getAHero()[i];
                    cacheHero.point.setStartHpPercent(percentFloat);
                    cacheHero.point.set(Point.REVIVED, hero.point.getRevived());
                }
            }
        }

        String strMyHeroes = new Gson().toJson(uTrial.getMHero());
        String stage = new Gson().toJson(uTrial.getAStage());
        String stageNight = new Gson().toJson(uTrial.getAStageNight());

        if (DBJPA.update("user_trial_new", Arrays.asList("cur_stage", curStage, "badge", curBadge, "market_item", marketItem),
                Arrays.asList("user_id", String.valueOf(uTrial.getUserId())))) {
//            uTrial.setStage(stage);
//            uTrial.setMyHeroes(strMyHeroes);

            long time1 = System.currentTimeMillis() - time;
            long time2 = System.currentTimeMillis();
            uTrial.updateNewStage(stage);
            uTrial.updateNewStageNight(stageNight);
            uTrial.updateNewMyHeroes(strMyHeroes);
            time2 = System.currentTimeMillis() - time2;
            if (time1 > 1000 || time2 > 1000) {
                Logs.warn(String.format("%s %s %s", user.getId(), time1, time2));
            }
            uTrial.setCurStage(curStage);
            uTrial.setBadge(curBadge);
            uTrial.setMarketItem(marketItem);

            return true;
        }
        return false;
    }

    UserTrialNewEntity getTrial() {
        UserTrialNewEntity uTrialEntity = (UserTrialNewEntity) mUser.getCache().get(KEY_DATA);
        if (uTrialEntity == null) { // get object UserTrailEntity
            uTrialEntity = dbGetUserTrail();
            if (uTrialEntity == null || !uTrialEntity.getFileData()) {
                addErrResponse();
                return null;
            }
        }

        // reload data ???
        int curEventId = CfgTrialNew.getEventId(mUser);
        if (CfgTrialNew.inEvent(mUser) && curEventId != uTrialEntity.getEventId()) {
//            if (!DateTime.getDateyyyyMMdd(new Date()).equals(DateTime.getDateyyyyMMdd(uTrialEntity.getDateModified()))) {
            if (uTrialEntity.getCurStage() >= 30) { // clear all stage
                uTrialEntity = new UserTrialNewEntity(mUser.getUser().getId(), uTrialEntity.getBadgeInfo().get(0));
                uTrialEntity.setEventId(curEventId);
                DBJPA.update(uTrialEntity);
            } else {
                if (!genOldEnemy(uTrialEntity, curEventId)) return null;
                if (uTrialEntity.getAStage().isEmpty()) {
                    if (!genNewEnemy(uTrialEntity)) {
                        addErrResponse();
                        return null;
                    }
                }
                return uTrialEntity;
            }
//            }
        }

        // Kiểm tra data
        if (uTrialEntity.getAStage().isEmpty() || uTrialEntity.getAStageNight().isEmpty()) { // bắt đầu setup sự kiện
            if (!(setMyHero(uTrialEntity))) {
                addErrResponse();
                return null;
            }
            if (!genNewEnemy(uTrialEntity)) {
                addErrResponse();
                return null;
            }
        }
//        else if (uTrialEntity.getCurStage() < 30) { // đã qua ải, tìm ải mới
//            if ((uTrialEntity.getCurStage() >= 15 && uTrialEntity.getAStageNight().size() == uTrialEntity.getCurStage() - 15)
//                    || (uTrialEntity.getCurStage() < 15 && uTrialEntity.getAStage().size() == uTrialEntity.getCurStage())) {
//                if (findNextStage(uTrialEntity)) {
//                    addErrResponse();
//                    return null;
//                }
//            }
//        }
        return uTrialEntity;
    }

    private boolean genOldEnemy(UserTrialNewEntity trialEntity, int curEventId) {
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
        List<UserTrialNewEntity.StageInfo> aStage = trialEntity.getAStage();
        aStage.forEach(stage -> stage.team.recovery());

        List<UserTrialNewEntity.StageInfo> aStageNight = trialEntity.getAStageNight();
        aStageNight.forEach(stage -> stage.team.recovery());

        trialEntity.resetBadge();
        String stage = new Gson().toJson(trialEntity.getAStage());
        String stageNight = new Gson().toJson(trialEntity.getAStageNight());
        String strMyHero = new Gson().toJson(mHero);
        if (DBJPA.update("user_trial_new", Arrays.asList("event_id", curEventId, "badge", trialEntity.getBadge(), "cur_stage", 0, "received_chest", 0, "market_item", "[]"), Arrays.asList("user_id", trialEntity.getUserId()))) {
            trialEntity.setCurStage(0);
            trialEntity.setEventId(curEventId);
            trialEntity.setMarketItem("[]");
//            trialEntity.setStage(stage);
//            trialEntity.setMyHeroes(strMyHero);
            trialEntity.updateNewStage(stage);
            trialEntity.updateNewStageNight(stageNight);
            trialEntity.updateNewMyHeroes(strMyHero);
            return true;
        }
        return false;
    }

    private boolean genNewEnemy(UserTrialNewEntity uTrial) {
        long myPower = mUser.getUser().getPower();
        List<UserTeamEntity> aUserTeam = dbFindTrialEnemy(myPower);
        if (aUserTeam == null || aUserTeam.isEmpty()) return false;

        while (aUserTeam.size() < 30) {
            int index = new Random().nextInt(aUserTeam.size());
            aUserTeam.add(index, aUserTeam.get(index));
        }
        while (aUserTeam.size() > 30) {
            int index = new Random().nextInt(aUserTeam.size());
            aUserTeam.remove(index);
        }
        Collections.sort(aUserTeam, Comparator.comparingLong(UserTeamEntity::getPower));

        List<UserEntity> aUser = new UserDAO().getListUser(aUserTeam.stream().map(userTeamEntity -> String.valueOf(userTeamEntity.getUserId())).collect(Collectors.joining(",")));
        if (aUser == null || aUser.isEmpty()) return false;

        // add ngay -> 30 phat
        int index = 0;
        for (UserTeamEntity userTeam : aUserTeam) {
            for (int i = 0; i < aUser.size(); i++) {
                if (aUser.get(i).getId() == userTeam.getUserId()) {
                    int powerPercent = CfgTrialNew.getPercentPower().get(index++);
                    uTrial.addAndEditPowerStage(aUser.get(i), userTeam, powerPercent);
                    break;
                }
            }
        }

        Random rand = new Random();
        while (uTrial.getAStage().size() < 15) {
            int num = rand.nextInt(uTrial.getAStage().size());
            UserTrialNewEntity.StageInfo stage = uTrial.getAStage().get(num);
            uTrial.getAStage().add(num, stage);
        }
        while (uTrial.getAStageNight().size() < 15) {
            int num = rand.nextInt(uTrial.getAStageNight().size());
            UserTrialNewEntity.StageInfo stage = uTrial.getAStageNight().get(num);
            uTrial.getAStageNight().add(num, stage);
        }

        for (int i = 0; i < uTrial.getAStage().size(); i++) {
            uTrial.getAStage().get(i).award = CfgTrialNew.config.getStageAward(i);
            uTrial.getAStage().get(i).extraReward = CfgTrialNew.config.getStageExtraAward(i);
            uTrial.getAStageNight().get(i).award = CfgTrialNew.config.getStageAward(i);
            uTrial.getAStageNight().get(i).extraReward = CfgTrialNew.config.getStageExtraAward(i);
        }

        String stage = new Gson().toJson(uTrial.getAStage());
        String stageNight = new Gson().toJson(uTrial.getAStageNight());
//        if (DBJPA.update("user_trial_new", Arrays.asList("stage", stage, "stage_night", stageNight), Arrays.asList("user_id", user.getId()))) {
//            uTrial.setStage(stage);
//            uTrial.setStageNight(stageNight);
//            return true;
//        }
//        return false;
        uTrial.updateNewStage(stage);
        uTrial.updateNewStageNight(stageNight);
        return true;
    }

    private boolean findNextStage(UserTrialNewEntity uTrial) {
//        // find team
//        if (uTrial.getCurStage() >= 30) return true;
//
//        List<UserTeamEntity> aUserTeam = dbFindTrialEnemy(user.getPower());
//        if (aUserTeam == null || aUserTeam.isEmpty()) return false;
//        if (uTrial.getCurStage() >= 15) { // night mode
//            List<UserTrialNewEntity.StageInfo> aStage = new ArrayList<>(uTrial.getAStageNight());
//            if (aStage.size() > uTrial.getCurStage() - 15) return true;
//            for (UserTeamEntity userTeam : aUserTeam) {
//                UserEntity dbUser = UserOnline.getDbUser(userTeam.getUserId());
//                if (dbUser != null) {
//                    aStage.add(uTrial.newStageInstance(dbUser, userTeam));
//                    break;
//                }
//            }
//            String stage = new Gson().toJson(aStage);
//            if (DBJPA.update("user_trial_new", Arrays.asList("stage_night", stage), Arrays.asList("user_id", uTrial.getUserId()))) {
//                uTrial.setStageNight(stage);
//                uTrial.setAStageNight(aStage);
//                return true;
//            }
//            return false;
//        }
//
//        // day mode
//        List<UserTrialNewEntity.StageInfo> aStage = new ArrayList<>(uTrial.getAStage());
//        if (aStage.size() > uTrial.getCurStage()) return true;
//
//        for (UserTeamEntity userTeam : aUserTeam) {
//            UserEntity dbUser = UserOnline.getDbUser(userTeam.getUserId());
//            if (dbUser != null) {
//                aStage.add(uTrial.newStageInstance(dbUser, userTeam));
//                break;
//            }
//        }
//        String stage = new Gson().toJson(aStage);
//        if (DBJPA.update("user_trial_new", Arrays.asList("stage", stage), Arrays.asList("user_id", uTrial.getUserId()))) {
//            uTrial.setStage(stage);
//            uTrial.setAStage(aStage);
//            return true;
//        }
        return false;
    }

    private boolean setMyHero(UserTrialNewEntity uTrial) {
        Map<Integer, HeroInfoEntity> mHero = new HashMap<>();
        for (UserHeroEntity hero : mUser.getResources().heroes) {
            if (hero.getLevel() >= 40) {
                mHero.put(hero.getId(), hero.toHeroInfo());
            }
        }
        String strMyHero = new Gson().toJson(mHero);
//        if (DBJPA.update("user_trial_new", Arrays.asList("my_heroes", strMyHero), Arrays.asList("user_id", uTrial.getUserId()))) {
//            uTrial.setMyHeroes(strMyHero);
//            return true;
//        }
//        return false;
        uTrial.updateNewMyHeroes(strMyHero);
        return true;
    }
    //endregion

    //region Database
    UserTrialNewEntity dbGetUserTrail() {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            UserTrialNewEntity uTrailEntity = (UserTrialNewEntity) DBJPA.getUnique(session, "select * from user_trial_new where user_id=" + user.getId(), UserTrialNewEntity.class);
            if (uTrailEntity == null) {
                session.getTransaction().begin();
                uTrailEntity = new UserTrialNewEntity(user.getId());
                session.persist(uTrailEntity);
                session.getTransaction().commit();
            } else if (!StringHelper.isEmpty(uTrailEntity.getStage()) || !StringHelper.isEmpty(uTrailEntity.getStageNight()) || !StringHelper.isEmpty(uTrailEntity.getMyHeroes())) {
                uTrailEntity.updateNewMyHeroes(uTrailEntity.getMyHeroes());
                uTrailEntity.updateNewStage(uTrailEntity.getStage());
                uTrailEntity.updateNewStageNight(uTrailEntity.getStageNight());
                session.getTransaction().begin();
                session.createNativeQuery("update user_trial_new set stage='', stage_night='', my_heroes='' where user_id=" + user.getId()).executeUpdate();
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

    public List<UserTeamEntity> dbFindTrialEnemy(long power) {
        EntityManager session = null;
        long powerNormal = (long) (0.8 * power);
        long powerHard = (long) (1.2 * power);
        try {
            session = DBJPA.getEntityManager();
            List<UserTeamEntity> upUser = session.createNativeQuery("select * from user_team where server_id>=4 and power <= " + powerNormal + " and team_id=0" + " order by power desc limit 25", UserTeamEntity.class).getResultList();

            while (!upUser.isEmpty() && upUser.size() < 15) { // Bù lại chỗ thiếu người tìm kiếm
                int index = new Random().nextInt(upUser.size());
                upUser.add(index, upUser.get(index));
            }

            List<UserTeamEntity> downUser = session.createNativeQuery("select * from user_team where server_id>=4 and power >= " + powerHard + " and team_id=0" + " order by power asc limit 25", UserTeamEntity.class).getResultList();
            if (!downUser.isEmpty() && downUser.size() < 15) {
                int size = 15 - downUser.size();
                List<UserTeamEntity> downUserFilter = session.createNativeQuery("select * from user_team where server_id>=4 and power <= " + powerHard + " and team_id=0" + " order by power desc limit " + size, UserTeamEntity.class).getResultList();
                downUser.addAll(downUserFilter);
            }
            while (downUser.size() < 15 && !downUser.isEmpty()) { // Bù lại chỗ thiếu người tìm kiếm
                int index = new Random().nextInt(upUser.size());
                downUser.add(index, downUser.get(index));
            }

            List<UserTeamEntity> aUser = new ArrayList<>();
            aUser.addAll(upUser);
            aUser.addAll(downUser);
            return aUser;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return null;
    }

    public boolean dbBuyBadge(String badge, int feeGem) {
        EntityManager session = null;
        List<UserTeamEntity> aUser = new ArrayList<>();
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            session.createNativeQuery(DBHelper.sqlGem(user.getId(), -feeGem)).executeUpdate();
            session.createNativeQuery("update user_trial_new set badge=:badge where user_id=" + user.getId()).setParameter("badge", badge).executeUpdate();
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