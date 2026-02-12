package monster.controller;

import grep.database.DBJPA;
import grep.helper.DateTime;
import grep.helper.GUtil;
import grep.log.Logs;
import monster.cache.memcached.MCache;
import monster.config.*;
import monster.config.lang.Lang;
import monster.config.penum.*;
import monster.dao.mapping.UserEntity;
import monster.dao.mapping.UserMaterialEntity;
import monster.dao.mapping.main.ResHeroEntity;
import monster.object.UserInt;
import monster.protocol.CommonProto;
import monster.service.battle.common.config.HeroType;
import monster.service.monitor.EventMonitor;
import monster.service.resource.ResHero;
import monster.service.user.Actions;
import monster.service.user.Bonus;
import protocol.Pbmethod;

import javax.persistence.EntityManager;
import java.util.*;

/**
 * Summon Circle
 */
public class SummonCircleHandler extends AHandler {

    @Override
    public AHandler newInstance() {
        return new SummonCircleHandler();
    }

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(SUMMON_CIRCLE_STATUS, SUMMON_CIRCLE_SUMMON, SUMMON_CIRCLE_ENERGY);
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
                case SUMMON_CIRCLE_STATUS:
                    status();
                    break;
                case SUMMON_CIRCLE_SUMMON:
                    summon();
                    break;
                case SUMMON_CIRCLE_ENERGY:
                    if (CfgUser.enoughHeroSlot(this, mUser, 1)) {
                        summonEnergy();
                    }
                    break;
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    //region Handle Service
    void summonEnergy() {
        if (user.getVip() < CfgLimitFunction.config.vip.energySummon) {
            addErrResponse(String.format(getLang(Lang.user_function_vip_required), CfgLimitFunction.config.vip.energySummon));
            return;
        }
        UserInt uInt = mUser.getUData().getUInt();
        int curEnergy = uInt.getValue(UserInt.SUMMON_ENERGY);
        if (curEnergy < CfgSummon.config.maxEnergy) addErrResponse(getLang(Lang.hero_summon_point_err));
        else {
            uInt.setValue(UserInt.SUMMON_ENERGY, curEnergy - CfgSummon.config.maxEnergy);
            if (uInt.update(user.getId())) {
                int numberSummon = mUser.getSummonCounter().getHeroicGod();
                int heroKey = CfgSummonRate.summonHero(CfgSummonSS.config.heroicGod.getSummonType(numberSummon + 1)); // CfgSummonRate.summon(SummonType.HERO_STAR5);
                List<Long> aBonus = Bonus.receiveListItem(mUser, "summon_energy", Bonus.view(Bonus.BONUS_HERO, heroKey));
                if (!aBonus.isEmpty()) {
                    addResponse(Pbmethod.CommonVector.newBuilder().addALong(uInt.getValue(UserInt.SUMMON_ENERGY)).addAllALong(aBonus).build());
                    Actions.save(user, "summon", "energy", "energy", uInt.getValue(UserInt.SUMMON_ENERGY));
                    mUser.getSummonCounter().setHeroicGod(numberSummon + 1).update();
                } else {
                    uInt.setValue(UserInt.SUMMON_ENERGY, curEnergy + CfgSummon.config.maxEnergy);
                    uInt.update(user.getId());
                    addErrResponse();
                }
            } else {
                uInt.setValue(UserInt.SUMMON_ENERGY, curEnergy + CfgSummon.config.maxEnergy);
                addErrResponse();
            }
        }
    }

    void summonEnergyBackup() {
        if (user.getVip() < CfgLimitFunction.config.vip.energySummon) {
            addErrResponse(String.format(getLang(Lang.user_function_vip_required), CfgLimitFunction.config.vip.energySummon));
            return;
        }
        UserInt uInt = mUser.getUData().getUInt();
        int curEnergy = uInt.getValue(UserInt.SUMMON_ENERGY);
        if (curEnergy < CfgSummon.config.maxEnergy) addErrResponse(getLang(Lang.hero_summon_point_err));
        else {
            uInt.setValue(UserInt.SUMMON_ENERGY, curEnergy - CfgSummon.config.maxEnergy);
            if (uInt.update(user.getId())) {
                int numberSummon = mUser.getSummonCounter().getHeroicGod();
                int heroKey = CfgSummonRate.summon(SummonType.HERO_GOD); // CfgSummonRate.summon(SummonType.HERO_STAR5);
                List<Long> aBonus = Bonus.receiveListItem(mUser, "summon_energy", Bonus.view(Bonus.BONUS_HERO, heroKey));
                if (!aBonus.isEmpty()) {
                    addResponse(Pbmethod.CommonVector.newBuilder().addALong(uInt.getValue(UserInt.SUMMON_ENERGY)).addAllALong(aBonus).build());
                    Actions.save(user, "summon", "energy", "energy", uInt.getValue(UserInt.SUMMON_ENERGY));
                    mUser.getSummonCounter().setHeroicGod(numberSummon + 1).update();
                } else {
                    uInt.setValue(UserInt.SUMMON_ENERGY, curEnergy + CfgSummon.config.maxEnergy);
                    uInt.update(user.getId());
                    addErrResponse();
                }
            } else {
                uInt.setValue(UserInt.SUMMON_ENERGY, curEnergy + CfgSummon.config.maxEnergy);
                addErrResponse();
            }
        }
    }

    void status() {
        UserInt uInt = mUser.getUData().getUInt();
        Pbmethod.CommonVector.Builder builder = Pbmethod.CommonVector.newBuilder();
        builder.addALong(CfgSummon.basicCountdown(uInt.getValue(UserInt.SUMMON_BASIC))).addALong(CfgSummon.heroicCountdown(uInt.getValue(UserInt.SUMMON_HEROIC)));
        builder.addALong(CfgSummon.config.heroicFee1).addALong(CfgSummon.config.heroicFee10);
        builder.addALong(mUser.getResources().getMaterial(MaterialType.HEART).getNumber()).addALong(CfgSummon.config.friendship1).addALong(CfgSummon.config.friendship10);
        builder.addALong(uInt.getValue(UserInt.SUMMON_ENERGY)).addALong(CfgSummon.config.maxEnergy);
        addResponse(SUMMON_CIRCLE_STATUS, builder.build());
    }

    void summon() {
        int type = (int) CommonProto.parseCommonVector(requestData).getALong(0);
        switch (type) {
            case 1:
                if (CfgUser.enoughHeroSlot(this, mUser, 1))
                    basicSummon(1, true);
                break;
            case 2:
                if (CfgUser.enoughHeroSlot(this, mUser, 1))
                    basicSummon(1, false);
                break;
            case 3:
                if (CfgUser.enoughHeroSlot(this, mUser, 10))
                    basicSummon(10, false);
                break;
            case 4:
                if (CfgUser.enoughHeroSlot(this, mUser, 1))
                    heroicSummon(1, true);
                break;
            case 5:
                if (CfgUser.enoughHeroSlot(this, mUser, 1))
                    heroicSummon(1, false);
                break;
            case 6:
                if (CfgUser.enoughHeroSlot(this, mUser, 10))
                    heroicSummon(10, false);
                break;
            case 7:
                if (CfgUser.enoughHeroSlot(this, mUser, 1))
                    heroicGemSummon(1);
                break;
            case 8:
                if (CfgUser.enoughHeroSlot(this, mUser, 10))
                    heroicGemSummon(10);
                break;
//            case 9:
//                if (CfgUser.enoughHeroSlot(this, mUser, 1))
//                    heartSummon(1);
//                break;
//            case 10:
//                if (CfgUser.enoughHeroSlot(this, mUser, 10))
//                    heartSummon(10);
//                break;
        }
    }

    void basicSummon(int number, boolean isFree) {
        UserInt uInt = mUser.getUData().getUInt();
        long basicCountdown = CfgSummon.basicCountdown(uInt.getValue(UserInt.SUMMON_BASIC));
        if (isFree && basicCountdown > 0) {
            status();
            return;
        }
        if (number == 1 && !isFree && basicCountdown == 0) {
            status();
            return;
        }
        UserMaterialEntity basicScroll = mUser.getResources().getMaterial(MaterialType.BASIC_SUMMON);
        if (!isFree && (basicScroll == null || basicScroll.getNumber() < number)) {
            addErrResponse(getLang(Lang.err_not_enough_material));
            return;
        }
        if (isFree) {
            int lastReward = uInt.getValue(UserInt.SUMMON_BASIC);
            uInt.setValue(UserInt.SUMMON_BASIC, (int) (System.currentTimeMillis() / 1000));
            if (!uInt.update(user.getId())) {
                uInt.setValue(UserInt.SUMMON_BASIC, lastReward);
                addErrResponse();
                return;
            }
        }
        List<Long> aBonus = new ArrayList<>();
        if (!isFree) {
            aBonus.addAll(Bonus.viewMaterial(MaterialType.BASIC_SUMMON, -number));
        }
        int heroId = 0, hero5Star = 0, hero4Star = 0, first_hero_basic = 202;
        int hero5StarNormal = 0, hero5StarRare = 0;
        for (int i = 0; i < number; i++) {
            if (mUser.getUData().checkFirstSummonBasic()) {
                aBonus.addAll(Bonus.view(Bonus.BONUS_HERO, first_hero_basic));
                mUser.getUData().updateFirstSummonBasic();
                // con nay la tuong 3 sao nen khong can check
            } else {
                heroId = CfgSummonRate.summon(SummonType.BASIC_SUMMON);
                aBonus.addAll(Bonus.view(Bonus.BONUS_HERO, CfgSummonRate.summon(SummonType.BASIC_SUMMON)));
                ResHeroEntity resHero = ResHero.getHero(heroId);
                hero5Star += resHero.getStar() == 5 ? 1 : 0;
                hero4Star += resHero.getStar() == 4 ? 1 : 0;
                hero5StarNormal += resHero.getRank() == 6 && HeroType.factionNormal.contains(resHero.getHeroFaction().value) ? 1 : 0;
                hero5StarRare += resHero.getRank() == 6 && HeroType.factionRare.contains(resHero.getHeroFaction().value) ? 1 : 0;
            }
        }


        aBonus.addAll(CfgSummonSS.getRewardNormal(hero5StarNormal));
        aBonus.addAll(CfgSummonSS.getRewardRare(hero5StarRare));

        List<Long> retBonus = Bonus.receiveListItem(mUser, "basic_summon", aBonus);
        if (retBonus.isEmpty()) {
            addErrResponse();
            return;
        }
        CfgDailyQuest.addQuest(mUser, QuestType.BASIC_SUMMON);
        addResponse(CommonProto.getCommonVectorProto(retBonus, null));
        checkAvatar(heroId);
        if (hero5Star > 0)
            EventMonitor.getInstance().addDropItem(mUser.getUser().getId(), EventType.GET_HERO_5STAR, hero5Star);
        if (hero4Star > 0)
            EventMonitor.getInstance().addDropItem(mUser.getUser().getId(), EventType.GET_HERO_4STAR, hero4Star);
        // quest2
        CfgDailyQuest.upgradeQuest2Number(mUser, user, Quest2Type.HERO_SUMMON, number);
    }

    void heroicSummon(int number, boolean isFree) {
        SummonType summonType = SummonType.HEROIC_SUMMON;//isSummonHeroicEvent() ? SummonType.EVENT_HEROIC_SUMMON : SummonType.HEROIC_SUMMON;
        UserInt uInt = mUser.getUData().getUInt();
        long basicCountdown = CfgSummon.heroicCountdown(uInt.getValue(UserInt.SUMMON_HEROIC));
        if (isFree && basicCountdown > 0) {
            status();
            return;
        }
        checkTimeMonitor("h1");
        if (number == 1 && !isFree && basicCountdown == 0) {
            status();
            return;
        }
        UserMaterialEntity basicScroll = mUser.getResources().getMaterial(MaterialType.HEROIC_SUMMON);
        if (!isFree && (basicScroll == null || basicScroll.getNumber() < number)) {
            addErrResponse(getLang(Lang.err_not_enough_material));
            return;
        }
        checkTimeMonitor("h2");
        {
            int lastReward = uInt.getValue(UserInt.SUMMON_HEROIC);
            int lastEnergy = uInt.getValue(UserInt.SUMMON_ENERGY);
            if (isFree) uInt.setValue(UserInt.SUMMON_HEROIC, (int) (System.currentTimeMillis() / 1000));
            uInt.addValue(UserInt.SUMMON_ENERGY, 10 * number);
            if (!uInt.update(user.getId())) {
                uInt.setValue(UserInt.SUMMON_HEROIC, lastReward);
                uInt.setValue(UserInt.SUMMON_ENERGY, lastEnergy);
                addErrResponse();
                return;
            }
        }
        checkTimeMonitor("h3");
        List<Long> aBonus = new ArrayList<>();
        if (!isFree) {
            aBonus.addAll(Bonus.view(Bonus.BONUS_MATERIAL, MaterialType.TYPE_USED_ITEM, MaterialType.HEROIC_SUMMON.id, -number));
        }
        List<Integer> heroKeys = new ArrayList<>();
        List<List<Long>> aBonusHero = new ArrayList<>();
        int numberHeroic = mUser.getUData().getNumberHeroic();
        int heroId = 0, hero5Star = 0, hero4Star = 0, first_hero_heroic = 190, last_hero_heroic = 155;
        int hero5StarNormal = 0, hero5StarRare = 0;
        checkTimeMonitor("h4");
        for (int i = 0; i < number; i++) {
            numberHeroic++;
//            heroId = checkBonusHero(user, numberHeroic); // bỏ chỗ này làm cơ chế mới
//            if (heroId == 0)
            heroId = CfgSummonRate.summon(summonType);
            if (mUser.getUData().checkFirstSummonHeroic()) {
                heroId = first_hero_heroic;
                aBonusHero.add(Bonus.view(Bonus.BONUS_HERO, first_hero_heroic));
                heroKeys.add(first_hero_heroic);
                mUser.getUData().updateCountSummonHeroic(1);
                ResHeroEntity resHero = ResHero.getHero(first_hero_heroic);
                hero5Star += resHero.getStar() == 5 ? 1 : 0;
                hero4Star += resHero.getStar() == 4 ? 1 : 0;
                hero5StarNormal += resHero.getStar() == 5 && HeroType.factionNormal.contains(resHero.getHeroFaction().value) ? 1 : 0;
                hero5StarRare += resHero.getStar() == 5 && HeroType.factionRare.contains(resHero.getHeroFaction().value) ? 1 : 0;
            } else if (mUser.getUData().checkSummonedASecondTime()) {
                aBonusHero.add(Bonus.view(Bonus.BONUS_HERO, last_hero_heroic));
                heroKeys.add(last_hero_heroic);
                mUser.getUData().updateCountSummonHeroic(2);
                ResHeroEntity resHero = ResHero.getHero(last_hero_heroic);
                hero5Star += resHero.getStar() == 5 ? 1 : 0;
                hero4Star += resHero.getStar() == 4 ? 1 : 0;
                hero5StarNormal += resHero.getStar() == 5 && HeroType.factionNormal.contains(resHero.getHeroFaction().value) ? 1 : 0;
                hero5StarRare += resHero.getStar() == 5 && HeroType.factionRare.contains(resHero.getHeroFaction().value) ? 1 : 0;
            } else {
                aBonusHero.add(Bonus.view(Bonus.BONUS_HERO, heroId));
                heroKeys.add(heroId);
                ResHeroEntity resHero = ResHero.getHero(heroId);
                hero5Star += resHero.getStar() == 5 ? 1 : 0;
                hero4Star += resHero.getStar() == 4 ? 1 : 0;
                hero5StarNormal += resHero.getRank() == 6 && HeroType.factionNormal.contains(resHero.getHeroFaction().value) ? 1 : 0;
                hero5StarRare += resHero.getRank() == 6 && HeroType.factionRare.contains(resHero.getHeroFaction().value) ? 1 : 0;
            }
        }
        checkTimeMonitor("h5");
        // shuffle
        Collections.shuffle(aBonusHero);
        aBonusHero.forEach(values -> aBonus.addAll(values));

        aBonus.addAll(CfgSummonSS.getRewardNormal(hero5StarNormal));
        aBonus.addAll(CfgSummonSS.getRewardRare(hero5StarRare));

        if (mUser.getUData().update("number_heroic", numberHeroic)) {
            checkTimeMonitor("h6");
            mUser.getUData().setNumberHeroic(numberHeroic);
            List<Long> retBonus = Bonus.receiveListItem(mUser, "heroic_summon", aBonus);
            if (retBonus.isEmpty()) {
                addErrResponse();
                return;
            }
            CfgDailyQuest.addQuest(mUser, QuestType.HEROIC_SUMMON);
            CfgChallenge.addChallenge(mUser, ChallengeType.HEROIC_SUMMON, number);
            addResponse(CommonProto.getCommonVectorProto(retBonus, null));
            checkTimeMonitor("h7");
            EventMonitor.getInstance().addDropItem(user.getId(), EventType.HEROIC_SUMMON, number);
            EventMonitor.getInstance().addHeroicSummon(user.getId(), heroKeys);
            checkTimeMonitor("h8");
            checkAvatar(heroId);
            checkTimeMonitor("h9");
            Actions.save(user, "user", "heroic", "vip", user.getVip(), "number", numberHeroic, "dateCreated", DateTime.getDateyyyyMMdd(user.getDateCreated()));
            //
            checkTimeMonitor("h10");
            if (hero5Star > 0)
                EventMonitor.getInstance().addDropItem(mUser.getUser().getId(), EventType.GET_HERO_5STAR, hero5Star);
            if (hero4Star > 0)
                EventMonitor.getInstance().addDropItem(mUser.getUser().getId(), EventType.GET_HERO_4STAR, hero4Star);
            CfgDailyQuest.upgradeQuest2Number(mUser, user, Quest2Type.HERO_SUMMON, number);
            checkTimeMonitor("h11");
        } else addErrResponse();
    }

    void heroicGemSummon(int number) {
        SummonType summonType = SummonType.HEROIC_SUMMON;//isSummonHeroicEvent() ? SummonType.EVENT_HEROIC_SUMMON : SummonType.HEROIC_SUMMON;
        UserInt uInt = mUser.getUData().getUInt();
        long basicCountdown = CfgSummon.heroicCountdown(uInt.getValue(UserInt.SUMMON_HEROIC));
        if (number == 1 && basicCountdown == 0) {
            status();
            return;
        }
        int gemRequired = number == 1 ? CfgSummon.config.heroicFee1 : CfgSummon.config.heroicFee10;
        if (mUser.getUser().getGem() < gemRequired) {
            addErrResponse(getLang(Lang.err_not_enough_gem));
            return;
        }
        List<Long> aBonus = new ArrayList<>();
        aBonus.addAll(Bonus.view(Bonus.BONUS_GEM, -gemRequired));

        List<Integer> heroKeys = new ArrayList<>();
        List<List<Long>> aBonusHero = new ArrayList<>();
        int numberHeroic = mUser.getUData().getNumberHeroic();
        int heroId = 0, hero5Star = 0, hero4Star = 0;
        int hero5StarNormal = 0, hero5StarRare = 0;

        for (int i = 0; i < number; i++) {
            numberHeroic++;
//            heroId = checkBonusHero(user, numberHeroic);
//            if (heroId == 0)
            heroId = CfgSummonRate.summon(summonType);
            aBonusHero.add(Bonus.view(Bonus.BONUS_HERO, heroId));
            heroKeys.add(heroId);
            //
            ResHeroEntity resHero = ResHero.getHero(heroId);
            hero5Star += resHero.getStar() == 5 ? 1 : 0;
            hero4Star += resHero.getStar() == 4 ? 1 : 0;
            hero5StarNormal += resHero.getRank() == 6 && HeroType.factionNormal.contains(resHero.getHeroFaction().value) ? 1 : 0;
            hero5StarRare += resHero.getStar() == 6 && HeroType.factionRare.contains(resHero.getHeroFaction().value) ? 1 : 0;
        }

        // shuffle
        Collections.shuffle(aBonusHero);
        aBonusHero.forEach(values -> aBonus.addAll(values));

        aBonus.addAll(CfgSummonSS.getRewardNormal(hero5StarNormal));
        aBonus.addAll(CfgSummonSS.getRewardRare(hero5StarRare));

        if (mUser.getUData().update("number_heroic", numberHeroic)) {
            mUser.getUData().setNumberHeroic(numberHeroic);
            List<Long> retBonus = Bonus.receiveListItem(mUser, "heroic_gem_summon", aBonus);
            if (retBonus.isEmpty()) {
                addErrResponse();
                return;
            }
            {
                uInt.addValue(UserInt.SUMMON_ENERGY, 10 * number);
                uInt.update(user.getId());
            }
            CfgDailyQuest.addQuest(mUser, QuestType.HEROIC_SUMMON);
            CfgChallenge.addChallenge(mUser, ChallengeType.HEROIC_SUMMON, number);
            addResponse(CommonProto.getCommonVectorProto(retBonus, null));
            EventMonitor.getInstance().addDropItem(user.getId(), EventType.HEROIC_SUMMON, number);
            EventMonitor.getInstance().addHeroicSummon(user.getId(), heroKeys);
            Actions.save(user, "user", "heroic", "vip", user.getVip(), "number", numberHeroic, "dateCreated", DateTime.getDateyyyyMMdd(user.getDateCreated()));
            //
            if (hero5Star > 0)
                EventMonitor.getInstance().addDropItem(mUser.getUser().getId(), EventType.GET_HERO_5STAR, hero5Star);
            if (hero4Star > 0)
                EventMonitor.getInstance().addDropItem(mUser.getUser().getId(), EventType.GET_HERO_4STAR, hero4Star);
            CfgDailyQuest.upgradeQuest2Number(mUser, user, Quest2Type.HERO_SUMMON, number);
        } else addErrResponse();
    }

    void heartSummon(int number) {
        UserInt uInt = mUser.getUData().getUInt();
        int numberHeart = number == 1 ? CfgSummon.config.friendship1 : CfgSummon.config.friendship10;
        long curHeart = mUser.getResources().getMaterial(MaterialType.HEART).getNumber();
        if (curHeart < numberHeart) {
            addErrResponse(getLang(Lang.err_not_enough_material));
            return;
        }
        List<Long> resultBonus = Bonus.receiveListItem(mUser, "heart", Bonus.viewMaterial(MaterialType.HEART, -numberHeart));
        if (resultBonus.isEmpty()) {
            addErrResponse();
            return;
        }
        List<Long> aBonus = new ArrayList<>();
        for (int i = 0; i < number; i++) {
            aBonus.addAll(Bonus.view(Bonus.BONUS_HERO, CfgSummonRate.summon(SummonType.FRIEND_SUMMON)));
        }
        List<Long> retBonus = Bonus.receiveListItem(mUser, "heart_summon", aBonus);
        if (retBonus.isEmpty()) {
            addErrResponse();
            return;
        }
        CfgDailyQuest.upgradeQuest2Number(mUser, user, Quest2Type.HERO_SUMMON, number);
        addResponse(CommonProto.getCommonVectorProto(retBonus, null));
    }
    //endregion

    //region Logic
    private int checkBonusHero(UserEntity user, int numberHeroic) {
        try {
            Date startDate = DateTime.yyyyMMddCross.parse("2019-07-24");
            if (user.getDateCreated().after(startDate)) {
                Random rand = new Random();
                switch (numberHeroic) {
                    case 10:
                        if (user.getVip() >= 2 && user.getVip() <= 6)
                            return CfgHero.HEROIC_10_VIP6.get(rand.nextInt(CfgHero.HEROIC_10_VIP6.size()));
                        if (user.getVip() >= 7)
                            return CfgHero.HEROIC_10_VIP7.get(rand.nextInt(CfgHero.HEROIC_10_VIP7.size()));
                        break;
                    case 20:
                        if (user.getVip() >= 2 && user.getVip() <= 6)
                            return CfgHero.HEROIC_20_VIP6.get(rand.nextInt(CfgHero.HEROIC_20_VIP6.size()));
                        if (user.getVip() >= 7)
                            return CfgHero.HEROIC_20_VIP7.get(rand.nextInt(CfgHero.HEROIC_20_VIP7.size()));
                        break;
                }
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
        return 0;
    }

    private void checkAvatar(int heroId) {
        if (user.getAvatar() == 0 && user.getAvatarType() == 0) {
            if (DBJPA.update("user", Arrays.asList("avatar_type", 0, "avatar", String.valueOf(heroId)), Arrays.asList("id", String.valueOf(user.getId())))) {
                user.setAvatar(heroId);
                user.setAvatarType(0);
                addResponse(AVATAR_CHOOSE, getCommonVector(0, heroId));
            }
        }
    }

    public boolean isSummonHeroicEvent() {
        String key = String.format("%s:heroic_summon", user.getServer());
        Integer value = MCache.getInstance().getInt(key);
        if (value != null) return value == 1;

        value = 0;
        List<String> results = dbGetConfigEvent();
        if (results != null) {
            for (String serverIds : results) {
                if (serverIds == null || serverIds.contains(";" + user.getServer() + ";")) value = 1;
            }
        }
//        5-Calendar.getInstance().get(Calendar.MINUTE)%5-1
//        60-Calendar.getInstance().get(Calendar.SECOND)
        MCache.getInstance().set(key, value, MCache.EXPIRE_5M);
        return value == 1;
    }
    //endregion

    //region Database
    List<String> dbGetConfigEvent() {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            return session.createNativeQuery("select server_ids from config_event WHERE type_id=1003 and NOW() BETWEEN from_time AND to_time").getResultList();
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return null;
    }
    //endregion
}
