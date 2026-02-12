package monster.controller;

import com.google.gson.JsonArray;
import grep.database.DBJPA;
import grep.helper.GsonUtil;
import grep.log.Logs;
import monster.config.CfgDailyQuest;
import monster.config.CfgHero;
import monster.config.lang.Lang;
import monster.config.penum.Quest2Type;
import monster.dao.mapping.UserHeroEntity;
import monster.dao.mapping.main.ResTreasureEntity;
import monster.protocol.CommonProto;
import monster.service.battle.common.config.HeroType;
import monster.service.resource.ResHero;
import monster.service.resource.ResTreasure;
import monster.service.user.Actions;
import monster.service.user.Bonus;
import protocol.Pbmethod;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Hero treasure
 */
public class TreasureHandler extends AHandler {

    @Override
    public AHandler newInstance() {
        return new TreasureHandler();
    }

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(HERO_TREASURE_UNLOCK, HERO_TREASURE_UPGRADE, HERO_TREASURE_CONVERT, HERO_TREASURE_INFO, HERO_TREASURE_SAVE_CONVERT);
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
                case HERO_TREASURE_UNLOCK:
                    unlock();
                    break;
                case HERO_TREASURE_UPGRADE:
                    upgrade();
                    break;
                case HERO_TREASURE_CONVERT:
                    convert();
                    break;
                case HERO_TREASURE_INFO:
                    info();
                    break;
                case HERO_TREASURE_SAVE_CONVERT:
                    saveConvert();
                    break;
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    //region Handle service
    void info() {
        int heroId = (int) CommonProto.parseCommonVector(requestData).getALong(0);
        UserHeroEntity uHero = mUser.getResources().getHero(heroId);
        if (uHero == null || uHero.getTreasure() <= 0) addErrResponse(getLang(Lang.err_params));
        else {
            addResponse(Pbmethod.CommonVector.newBuilder().addAString(ResTreasure.getDescription(uHero))
                    .addAString(ResTreasure.getNextLockDescription(uHero)).build());
        }
    }

    void saveConvert() {
        String key = "treasure_convert";
        List<Integer> convertInfo = (List<Integer>) mUser.getCache().get(key);
        if (convertInfo == null) addErrResponse(getLang(Lang.err_params));
        else {
            int heroId = convertInfo.get(0);
            UserHeroEntity uHero = mUser.getResources().getHero(heroId);
            if (uHero == null) {
                addErrResponse(getLang(Lang.err_params));
                mUser.getCache().del(key);
                return;
            }
            if (!dbConvertTreasure(uHero, convertInfo.get(1), convertInfo.get(2))) addErrResponse();
            else {
                mUser.getCache().del(key);
                uHero.setTreasure(uHero.getTreasure());
                uHero.setTreasureEffect(convertInfo.get(1));
                uHero.setTreasureIndex(convertInfo.get(2));
                addResponse(Pbmethod.CommonVector.newBuilder().addALong(uHero.getTreasure()).addAString(ResTreasure.getDescription(uHero)).build());
                uHero.calculatePointHero(mUser);
                Actions.save(user, "treasure", "save", "id", uHero.getId(), "heroId", uHero.getHeroId(),
                        "treasure", uHero.getTreasure(), "treasure_effect", uHero.getTreasureEffect(), "treasure_index", uHero.getTreasureIndex());
            }
        }
    }

    void convert() {
        int heroId = (int) CommonProto.parseCommonVector(requestData).getALong(0);
        UserHeroEntity uHero = mUser.getResources().getHero(heroId);
        if (uHero == null || uHero.getTreasure() <= 0) addErrResponse(getLang(Lang.err_params));
        else {
            ResTreasureEntity treasureEntity = ResTreasure.getTreasure(uHero.getTreasure());
            JsonArray arrConvertPrice = GsonUtil.parseFromListLong(treasureEntity.getConvertPrice());
            if (mUser.checkPrice(this, arrConvertPrice)) {
                List<Long> aBonus = Bonus.receiveListItem(mUser, arrConvertPrice, "treasure_convert");
                if (aBonus.isEmpty()) {
                    addErrResponse();
                    return;
                }
                int[] newTreasureInfo = ResTreasure.getNewTreasureId(uHero.getTreasure());
                while (newTreasureInfo[0] == uHero.getTreasureEffect() && newTreasureInfo[1] == uHero.getTreasureIndex()) {
                    newTreasureInfo = ResTreasure.getNewTreasureId(uHero.getTreasure());
                }
                addResponse(Pbmethod.CommonVector.newBuilder().addALong(uHero.getTreasure()).addAllALong(aBonus)
                        .addAString(ResTreasure.getDescription(uHero.getTreasure(), newTreasureInfo[0], newTreasureInfo[1])).build());
                mUser.getCache().set("treasure_convert", Arrays.asList(uHero.getId(), newTreasureInfo[0], newTreasureInfo[1]));
                Actions.save(user, "treasure", "convert", "id", uHero.getId(), "heroId", uHero.getHeroId(),
                        "treasure", uHero.getTreasure(), "treasure_effect", newTreasureInfo[0], "treasure_index", newTreasureInfo[1]);
            }
        }
    }

    void unlock() {
        int heroId = (int) CommonProto.parseCommonVector(requestData).getALong(0);
        UserHeroEntity uHero = mUser.getResources().getHero(heroId);
        if (uHero == null || uHero.getLevel() < 40 || uHero.getTreasure() > 0) addErrResponse(getLang(Lang.err_params));
        else {
            if (CfgHero.isLinhChi(uHero.getHeroId())) {
                addErrResponse(getLang(Lang.hero_tin_soldier));
                return;
            }
            int[] treasureInfo = ResTreasure.getNewTreasureId(1);
            if (!dbUpdateTreasure(uHero, treasureInfo[0], treasureInfo[1])) addErrResponse();
            else {
                uHero.setTreasure(uHero.getTreasure() + 1);
                uHero.setTreasureEffect(treasureInfo[0]);
                uHero.setTreasureIndex(treasureInfo[1]);
                addResponse(Pbmethod.CommonVector.newBuilder().addALong(uHero.getTreasure()).addAString(ResTreasure.getDescription(uHero)).build());
                uHero.calculatePointHero(mUser);
            }
        }
    }

    void upgrade() {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int heroId = aLong.get(0).intValue();
        boolean isLock = aLong.get(1) == 1L;
        UserHeroEntity uHero = mUser.getResources().getHero(heroId);
        if (uHero == null || uHero.getTreasure() <= 0 || uHero.getTreasure() >= ResTreasure.getMaxLevel())
            addErrResponse(getLang(Lang.err_params));
        else {
            if (CfgHero.isLinhChi(uHero.getHeroId())) {
                addErrResponse(getLang(Lang.hero_tin_soldier));
                return;
            }
            HeroType heroFaction = ResHero.getHero(uHero.getHeroId()).getHeroFaction();
            ResTreasureEntity treasureEntity = ResTreasure.getTreasure(uHero.getTreasure());
            JsonArray arrConvertPrice = GsonUtil.parseFromListLong(treasureEntity.getUpgradePrice(isLock, heroFaction));
            if (mUser.checkPrice(this, arrConvertPrice)) {
                List<Long> aBonus = Bonus.receiveListItem(mUser, arrConvertPrice, "treasure_upgrade");
                if (aBonus.isEmpty()) {
                    addErrResponse();
                    return;
                }
                int[] newTreasureInfo = isLock ? new int[]{uHero.getTreasureEffect(), uHero.getTreasureIndex()} : ResTreasure.getNewTreasureId(uHero.getTreasure() + 1);
                if (!dbUpdateTreasure(uHero, newTreasureInfo[0], newTreasureInfo[1])) {
                    addErrResponse();
                    arrConvertPrice = GsonUtil.parseFromListLong(treasureEntity.getUpgradePrice(isLock, heroFaction));
                    Bonus.receiveListItem(mUser, arrConvertPrice, "treasure_upgrade_fail");
                } else {
                    uHero.setTreasure(uHero.getTreasure() + 1);
                    uHero.setTreasureEffect(newTreasureInfo[0]);
                    uHero.setTreasureIndex(newTreasureInfo[1]);
                    addResponse(Pbmethod.CommonVector.newBuilder().addALong(uHero.getTreasure()).addAllALong(aBonus)
                            .addAString(ResTreasure.getDescription(uHero)).addAString(ResTreasure.getNextLockDescription(uHero)).build());
                    uHero.calculatePointHero(mUser);
                    Actions.save(user, "treasure", "upgrade", "id", uHero.getId(), "heroId", uHero.getHeroId(),
                            "treasure", uHero.getTreasure(), "treasure_index", uHero.getTreasureIndex(), "treasure_effect", uHero.getTreasureEffect());
                    // quest 2
                    CfgDailyQuest.upgradeQuest2Number(mUser, user, Quest2Type.UPGRADE_TREASURE, 1);
                }
            }
        }
    }
    //endregion

    //region Logic
    //endregion

    //region Database
    boolean dbConvertTreasure(UserHeroEntity uHero, int treasureEffect, int treasureIndex) {
        return DBJPA.update("user_hero", Arrays.asList("treasure_effect", treasureEffect, "treasure_index", treasureIndex), Arrays.asList("user_id", user.getId(), "id", uHero.getId()));
    }

    boolean dbUpdateTreasure(UserHeroEntity uHero, int treasureEffect, int treasureIndex) {
        return DBJPA.update("user_hero", Arrays.asList("treasure", uHero.getTreasure() + 1,
                "treasure_effect", treasureEffect, "treasure_index", treasureIndex), Arrays.asList("user_id", user.getId(), "id", uHero.getId()));
    }
    //endregion

}
