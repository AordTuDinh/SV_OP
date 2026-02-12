package monster.controller;

import grep.database.DBJPA;
import grep.helper.GUtil;
import grep.log.Logs;
import monster.config.*;
import monster.config.lang.Lang;
import monster.config.penum.*;
import monster.dao.mapping.UserDataEntity;
import monster.dao.mapping.UserHeroEntity;
import monster.dao.mapping.UserMaterialEntity;
import monster.dao.mapping.main.ResHeroEntity;
import monster.protocol.CommonProto;
import monster.service.battle.common.config.HeroType;
import monster.service.monitor.EventMonitor;
import monster.service.resource.ResHero;
import monster.service.user.Actions;
import monster.service.user.Bonus;
import monster.util.ValidateParam;
import protocol.Pbmethod;

import javax.persistence.EntityManager;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Prophet Tree
 */
public class ProphetTreeHandler extends AHandler {
    public static String KEY_REPLACE_HERO = "prophet_replace:";
    public static String KEY_LOGS = "prophet";


    @Override
    public AHandler newInstance() {
        return new ProphetTreeHandler();
    }

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(PROPHET_TREE_SUMMON, PROPHET_REPLACE_HERO, PROPHET_CANCEL_NEW_HERO, PROPHET_REPLACE_STATUS);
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
                case PROPHET_TREE_SUMMON:
                    summon();
                    break;
                case PROPHET_REPLACE_HERO:
                    replaceHero();
                    break;
                case PROPHET_CANCEL_NEW_HERO:
                    cancelNewHero();
                    break;
                case PROPHET_REPLACE_STATUS:
                    replaceStatus();
                    break;
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    //region Handle Service
    private void replaceStatus() {
        addResponse(getCommonVector(CfgTree.config.replacePrice[0], CfgTree.config.replacePrice[1]));
    }

    private void summon() {
        Pbmethod.CommonVector cmm = CommonProto.parseCommonVector(requestData);
        int number = (int) cmm.getALong(0);
        String heroFaction = cmm.getAString(0);
        HeroType faction = HeroType.get(heroFaction);
        if (!ValidateParam.number(this, number)) return;

        UserMaterialEntity materialEntity = mUser.getResources().getMaterial(MaterialType.PROPHET_ORB);
        if (materialEntity == null || materialEntity.getNumber() == 0 || materialEntity.getNumber() < number) {
            addErrResponse(getLang(Lang.err_not_enough_material));
            return;
        }
        int numberSummon = mUser.getSummonCounter().getOrbNumber(faction);
        int numberNoSS = mUser.getSummonCounter().getOrbNumberNoss(faction);
        Actions.save(user, "prophet_summon", "noss", "number", numberNoSS);
        List<List<Integer>> results = new ArrayList<>();
        for (int i = 0; i < number; i++) {
            numberSummon++;
            List<Integer> fragmentHero = CfgSummonRate.summonFragmentHero(CfgSummonSS.getOrbSummonType(faction, numberSummon));
            /**
             * Trong 100 lần quay phải có 1 con rank ss
             * nếu quay ra ss thì reset bộ đếm
             */
            ResHeroEntity resHero = fragmentHero.get(0) < 1000 ? ResHero.getHero(fragmentHero.get(0)) : null;
            if (resHero != null && resHero.getRank() == ResHero.RANK_SS) {
                numberNoSS = 0;
            } else if (++numberNoSS == 100) { // đây là lần quay thứ 100 ko có tướng ss
                numberNoSS = 0;
                fragmentHero = CfgSummonRate.summonFragmentHero(CfgSummonSS.getOrbNoSS100SummonType(faction));
            }
            //
            results.add(fragmentHero);
        }
        if (!mUser.getSummonCounter().updateNoSSCounter(faction, numberNoSS)) {
            addErrResponse();
            return;
        }
        List<Integer> heroKey5Star = new ArrayList<>();
        List<Long> aBonus = new ArrayList<>();
        aBonus.addAll(Bonus.viewMaterial(MaterialType.PROPHET_ORB, -number));
        aBonus.addAll(Bonus.viewMaterial(MaterialType.PROPHET_BLESSING, CfgTree.getBlessingReward(number)));
        int hero5StarNormal = 0, hero5StarRare = 0;
        for (int i = 0; i < results.size(); i++) {
            aBonus.addAll(Bonus.view(Bonus.BONUS_MATERIAL, MaterialType.TYPE_HERO_SHARD, results.get(i).get(0), results.get(i).get(1)));
            if (results.get(i).get(0) < 10000) {
                ResHeroEntity resHero = ResHero.getHero(results.get(i).get(0));
                hero5StarNormal += resHero.getRank() == 6 && HeroType.factionNormal.contains(resHero.getHeroFaction().value) ? 1 : 0;
                hero5StarRare += resHero.getRank() == 6 && HeroType.factionRare.contains(resHero.getHeroFaction().value) ? 1 : 0;

                if (resHero != null && resHero.getStar() == 5) {
                    heroKey5Star.add(resHero.getId());
                }
            }
        }

        aBonus.addAll(CfgSummonSS.getRewardNormal(hero5StarNormal));
        aBonus.addAll(CfgSummonSS.getRewardRare(hero5StarRare));

        List<Long> aResult = Bonus.receiveListItem(mUser, "prophet_summon", aBonus);
        if (aResult.isEmpty()) {
            addErrResponse();
            return;
        }

        CfgChallenge.addChallenge(mUser, ChallengeType.PROPHET_SUMMON, number);
        EventMonitor.getInstance().addDropItem(user.getId(), EventType.PROPHET_SUMMON, number);
        CfgDailyQuest.upgradeQuest2Number(mUser, user, Quest2Type.HERO_SUMMON, number);
        addResponse(getCommonVector(aResult));
        mUser.getSummonCounter().setOrbNumber(faction, numberSummon).update();
        if (!heroKey5Star.isEmpty()) EventMonitor.getInstance().addProphetSummon(user.getId(), heroKey5Star);
    }

    private void summonBackup() {
        Pbmethod.CommonVector cmm = CommonProto.parseCommonVector(requestData);
        int number = (int) cmm.getALong(0);
        String heroFaction = cmm.getAString(0);
        if (!ValidateParam.number(this, number)) return;

        UserMaterialEntity materialEntity = mUser.getResources().getMaterial(MaterialType.PROPHET_ORB);
        if (materialEntity == null || materialEntity.getNumber() == 0 || materialEntity.getNumber() < number) {
            addErrResponse(getLang(Lang.err_not_enough_material));
            return;
        }
        UserDataEntity uData = mUser.getUData();
        List<List<Integer>> results = new ArrayList<>();
        for (int i = 0; i < number; i++) {
            if (heroFaction.equals(HeroType.FACTION_ABYSS.name)) {
                results.add(CfgSummonRate.summonFragmentHeroBackup(SummonType.PROPHET_ORB_ABYSS, mUser));
            } else if (heroFaction.equals(HeroType.FACTION_FOREST.name)) {
                results.add(CfgSummonRate.summonFragmentHeroBackup(SummonType.PROPHET_ORB_FOREST, mUser));
            } else if (heroFaction.equals(HeroType.FACTION_FORTRESS.name)) {
                results.add(CfgSummonRate.summonFragmentHeroBackup(SummonType.PROPHET_ORB_FORTRESS, mUser));
            } else if (heroFaction.equals(HeroType.FACTION_SHADOW.name)) {
                results.add(CfgSummonRate.summonFragmentHeroBackup(SummonType.PROPHET_ORB_SHADOW, mUser));
            } else {
                results.add(CfgSummonRate.summonFragmentHeroBackup(SummonType.PROPHET_ORB_DARK_LIGHT, mUser));
            }
        }
        List<Long> aBonus = new ArrayList<>();
        aBonus.addAll(Bonus.viewMaterial(MaterialType.PROPHET_ORB, -number));
        aBonus.addAll(Bonus.viewMaterial(MaterialType.PROPHET_BLESSING, CfgTree.getBlessingReward(number)));
        for (int i = 0; i < results.size(); i++) {
            aBonus.addAll(Bonus.view(Bonus.BONUS_MATERIAL, MaterialType.TYPE_HERO_SHARD, results.get(i).get(0), results.get(i).get(1)));
        }
        List<Long> aResult = Bonus.receiveListItem(mUser, "prophet_summon", aBonus);
        if (aResult.isEmpty()) {
            addErrResponse();
            return;
        }
        CfgChallenge.addChallenge(mUser, ChallengeType.PROPHET_SUMMON, number);
        EventMonitor.getInstance().addDropItem(user.getId(), EventType.PROPHET_SUMMON, number);
        CfgDailyQuest.upgradeQuest2Number(mUser, user, Quest2Type.HERO_SUMMON, number);
        addResponse(getCommonVector(aResult));

//        if (heroFaction.equals(HeroType.FACTION_ABYSS.name)) {
//            uData.setProphetAbyss(uData.getProphetAbyss() + number);
//            uData.update("prophet_abyss", uData.getProphetAbyss());
//        } else if (heroFaction.equals(HeroType.FACTION_FOREST.name)) {
//            uData.setProphetAbyss(uData.getProphetAbyss() + number);
//            uData.update("prophet_abyss", uData.getProphetAbyss());
//        } else if (heroFaction.equals(HeroType.FACTION_FORTRESS.name)) {
//            uData.setProphetAbyss(uData.getProphetAbyss() + number);
//            uData.update("prophet_abyss", uData.getProphetAbyss());
//        } else if (heroFaction.equals(HeroType.FACTION_SHADOW.name)) {
//            uData.setProphetAbyss(uData.getProphetAbyss() + number);
//            uData.update("prophet_abyss", uData.getProphetAbyss());
//        }
    }

    private void replaceHero() {
        int idHero = (int) CommonProto.parseCommonVector(requestData).getALong(0);
        UserHeroEntity uHero = mUser.getResources().getHero(idHero);
        if (uHero == null) {
            addErrResponse(getLang(Lang.hero_not_own));
            return;
        }
        // chặn không cho select hero có tướng 5 sao trở lên
        ResHeroEntity rHero = ResHero.getHero(uHero.getHeroId());
        if (rHero.getRank() > 5) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }
        if (uHero.getStar() != 5 && uHero.getStar() != 4) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }
        int numberUseBlessing = CfgTree.config.replacePrice[uHero.getStar() == 5 ? 1 : 0];
        UserMaterialEntity userMaterial = mUser.getResources().getMaterial(MaterialType.PROPHET_BLESSING);
        if (userMaterial == null || userMaterial.getNumber() < numberUseBlessing) {
            addErrResponse(getLang(Lang.err_not_enough_material));
            return;
        }
        SummonType summonType = null;
        HeroType heroType = ResHero.getHero(uHero.getHeroId()).getHeroFaction();
        switch (heroType) {
            case FACTION_ABYSS:
                summonType = uHero.getStar() == 5 ? SummonType.REPLACE_5STAR_ABYSS : SummonType.REPLACE_4STAR_ABYSS;
                break;
            case FACTION_SHADOW:
                summonType = uHero.getStar() == 5 ? SummonType.REPLACE_5STAR_SHADOW : SummonType.REPLACE_4STAR_SHADOW;
                break;
            case FACTION_FOREST:
                summonType = uHero.getStar() == 5 ? SummonType.REPLACE_5STAR_FOREST : SummonType.REPLACE_4STAR_FOREST;
                break;
            case FACTION_FORTRESS:
                summonType = uHero.getStar() == 5 ? SummonType.REPLACE_5STAR_FORTRESS : SummonType.REPLACE_4STAR_FORTRESS;
                break;
        }
        if (summonType == null) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }
//        userMaterial.add(-numberUseBlessing);
        int newHeroId = CfgSummonRate.summon(summonType);
        while (newHeroId == uHero.getHeroId()) newHeroId = CfgSummonRate.summon(summonType);

        List<Long> resultBonus = Bonus.receiveListItem(mUser, "replace_hero",
                Bonus.viewMaterial(MaterialType.PROPHET_BLESSING, -numberUseBlessing));
        if (resultBonus.isEmpty()) {
            addErrResponse();
            return;
        }

        if (dbReplaceHero(user.getId(), idHero, newHeroId)) {
            int oldHeroId = uHero.getHeroId();
            mUser.getCache().set(KEY_REPLACE_HERO, Arrays.asList(idHero, uHero.getHeroId()));
            uHero.setHeroId(newHeroId);
            uHero.calculatePointHero(mUser);
            addResponse(getCommonVector((long) newHeroId, (long) Bonus.BONUS_MATERIAL, (long) MaterialType.PROPHET_BLESSING.type,
                    (long) MaterialType.PROPHET_BLESSING.id, userMaterial.getNumber(), (long) -numberUseBlessing));
            Actions.save(user, KEY_LOGS, "replace", "blessing", userMaterial.getNumber(), "add", -numberUseBlessing,
                    "oldHeroId", uHero.getId(), "oldHero", oldHeroId, "newHero", newHeroId);
            EventMonitor.getInstance().addDropItem(user.getId(), EventType.PROPHET_REPLACE);
        } else {
//            userMaterial.add(numberUseBlessing);
            Bonus.receiveListItem(mUser, "replace_hero_return",
                    Bonus.viewMaterial(MaterialType.PROPHET_BLESSING, numberUseBlessing));
            addErrResponse();
        }
    }

    private void cancelNewHero() {
        List<Integer> aInt = (List<Integer>) mUser.getCache().get(KEY_REPLACE_HERO);
        if (aInt == null || aInt.size() < 2) {
            addResponse(null);
            return;
        }
        UserHeroEntity uHero = mUser.getResources().getHero(aInt.get(0));
        if (uHero == null) {
            addResponse(null);
            return;
        }
        if (dbCancelNewHero(aInt.get(0), aInt.get(1))) {
            uHero.setHeroId(aInt.get(1));
            addResponse(CommonProto.getCommonIntVectorProto(aInt));
            mUser.getCache().del(KEY_REPLACE_HERO);
        } else {
            addErrResponse();
        }
    }
    //endregion

    //region Logic
    //endregion

    //region Database
    boolean dbCancelNewHero(int idHero, int oldHeroId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            session.createNativeQuery("update user_hero set hero_id=" + oldHeroId + " where id=" + idHero).executeUpdate();
            session.getTransaction().commit();
            return true;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return false;
    }

    boolean dbReplaceHero(int userId, int sourceIdHero, int newHeroId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            session.createNativeQuery("update user_hero set hero_id=" + newHeroId + " where id=" + sourceIdHero).executeUpdate();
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
