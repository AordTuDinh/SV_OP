package monster.controller;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.reflect.TypeToken;
import grep.database.DBJPA;
import grep.helper.GUtil;
import grep.helper.GsonUtil;
import grep.helper.StringHelper;
import grep.log.Logs;
import monster.config.CfgDungeon;
import monster.config.CfgLimitFunction;
import monster.config.lang.Lang;
import monster.config.penum.MaterialType;
import monster.config.penum.TopType;
import monster.dao.mapping.UserDungeonEntity;
import monster.dao.mapping.UserHeroEntity;
import monster.dao.mapping.UserMaterialEntity;
import monster.dao.mapping.main.ResMonsterEntity;
import monster.protocol.CommonProto;
import monster.service.battle.common.entity.HeroBattleEntity;
import monster.service.battle.common.entity.HeroInfoEntity;
import monster.service.battle.dependence.BattleResultEntity;
import monster.service.battle.dependence.BattleUtil;
import monster.service.battle.dependence.Point;
import monster.service.monitor.TopMonitor;
import monster.service.user.Actions;
import monster.service.user.Bonus;
import net.sf.json.JSONArray;
import protocol.Pbmethod;

import javax.persistence.EntityManager;
import javax.persistence.Query;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class AspenDungeonHandler extends AHandler {

    final String KEY_DATA = "dungeon";
    final int RESULT_MERCHANT = 1, RESULT_PORTION = 2, RESULT_BONUS = 3;
    int eventId;
    UserDungeonEntity userDungeon;

    @Override
    public AHandler newInstance() {
        return new AspenDungeonHandler();
    }

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(ASPEN_STATUS, ASPEN_REQUIRED_SELECT_HERO, ASPEN_SELECT_HERO, ASPEN_FIRST_BONUS,
                ASPEN_BATTLE, ASPEN_BUY_IN_BATTLE, ASPEN_MERCHANT_LIST, ASPEN_MERCHANT_BUY, ASPEN_RANK, ASPEN_USED_PORTION);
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

        if (user.getLevel() < CfgLimitFunction.config.level.dungeon) {
            addErrResponse(String.format(getLang(Lang.user_function_level_required), CfgLimitFunction.config.level.dungeon));
            return;
        }

        eventId = CfgDungeon.getEventId(mUser);
        if (eventId == 0) {
            addResponse(ASPEN_CLOSED, getCommonVector(CfgDungeon.countdown(mUser)));
            return;
        }
        if (!getUserDungeon()) return;
        if (userDungeon.getDataHero() == null && actionId != ASPEN_SELECT_HERO) {
            addResponse(ASPEN_REQUIRED_SELECT_HERO, null);
            return;
        }
        try {
            switch (actionId) {
                case ASPEN_STATUS:
                    status();
                    break;
                case ASPEN_SELECT_HERO:
                    selectHero();
                    break;
                case ASPEN_FIRST_BONUS:
                    break;
                case ASPEN_BATTLE:
                    battle();
                    break;
                case ASPEN_BUY_IN_BATTLE:
                    buyShopBattle();
                    break;
                case ASPEN_MERCHANT_LIST:
                    merchantList();
                    break;
                case ASPEN_MERCHANT_BUY:
                    merchantBuy();
                    break;
                case ASPEN_RANK:
                    rank();
                    break;
                case ASPEN_USED_PORTION:
                    usePortion();
                    break;
            }
        } catch (Exception ex) {
            Logs.error(user.getUsername() + " -> " + GUtil.exToString(ex));
        }
    }

    //region Handle service
    void merchantList() {
        List<UserDungeonEntity.ItemInfo> shop = new Gson().fromJson(userDungeon.getDataHiddenShop(), new TypeToken<List<UserDungeonEntity.ItemInfo>>() {
        }.getType());
        if (shop == null) addErrResponse(getLang(Lang.shop_empty));
        else {
            int merchantId = (int) CommonProto.parseCommonVector(requestData).getALong(0);
            Pbmethod.ListCommonVector.Builder builder = Pbmethod.ListCommonVector.newBuilder();
            int index = 0;
            for (int i = 0; i < shop.size(); i++) {
                UserDungeonEntity.ItemInfo info = shop.get(i);
                if (info.merchantId == merchantId) {
                    builder.addAVector(Pbmethod.CommonVector.newBuilder().addALong(index++).addAllALong(info.price).addALong(-1).addAllALong(info.item).build());
                }
            }
            addResponse(builder.build());
        }
    }

    void merchantBuy() {
        List<UserDungeonEntity.ItemInfo> shop = new Gson().fromJson(userDungeon.getDataHiddenShop(), new TypeToken<List<UserDungeonEntity.ItemInfo>>() {
        }.getType());
        if (shop == null) addErrResponse(getLang(Lang.shop_empty));
        int merchantId = (int) CommonProto.parseCommonVector(requestData).getALong(0);
        int id = (int) CommonProto.parseCommonVector(requestData).getALong(1);
        int index = 0;
        UserDungeonEntity.ItemInfo info = null;
        for (int i = 0; i < shop.size(); i++) {
            if (shop.get(i).merchantId == merchantId) {
                if (index++ == id) {
                    info = shop.get(i);
                    shop.remove(i);
                    break;
                }
            }
        }
        if (info == null) {
            addErrResponse(getLang(Lang.err_not_enough_material));
            return;
        }

        JsonArray aBonus = GsonUtil.parseJsonArray(info.price.toString());
        if (!mUser.checkPrice(this, aBonus)) return;
        for (Long value : info.item) aBonus.add(value);

        String hiddenShop = new Gson().toJson(shop);
        if (dbUpdateHiddenShop(hiddenShop)) {
            userDungeon.setDataHiddenShop(hiddenShop);
            addResponse(getCommonVector(Bonus.receiveListItem(mUser, aBonus, KEY_DATA + "_shop")));
        } else addErrResponse();
    }

    void rank() {
        addResponse(TopMonitor.getInstance().get(TopType.ASPEN_DUNGEON));
    }

    void usePortion() {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int heroIndex = aLong.get(0).intValue(), portionIndex = aLong.get(1).intValue();
        if (portionIndex < 0 || portionIndex > 2) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }
        List<HeroInfoEntity> aHero = userDungeon.getMyHero();
        if (heroIndex < 0 || heroIndex >= aHero.size()) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }
        HeroInfoEntity hero = aHero.get(heroIndex);
        if (hero.point.getHP() <= 0) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }
        JSONArray arrPortion = JSONArray.fromObject(userDungeon.getDataItem());
        if (arrPortion.getInt(portionIndex) <= 0) {
            addErrResponse(getLang(Lang.err_not_enough_material));
            return;
        }
        int healPercent = 100;
        if (portionIndex == 1) healPercent = 50;
        else if (portionIndex == 2) healPercent = 25;

        float percent = hero.point.getStartHpPercent() + healPercent;
        if (percent > 100) percent = 100;
        hero.point.setStartHpPercent(percent);
        hero.point.setPercentHp((long) percent);
//        hero.point.addHp(hero.point.get(Point.BASE_HP) * healPercent / 100);
//        hero.point.setStartHp(hero.point.getHP());

        String strHero = new Gson().toJson(aHero);
        arrPortion.set(portionIndex, arrPortion.getInt(portionIndex) - 1);
        if (dbUsedPortion(strHero, arrPortion.toString())) {
            userDungeon.setDataHero(strHero);
            userDungeon.setDataItem(arrPortion.toString());
            addResponse(getCommonVector((int) percent, arrPortion.getInt(portionIndex)));
        } else addErrResponse();
    }

    void battle() {
        if (userDungeon.hasShop()) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }
        if (CfgDungeon.isMaxLevel(userDungeon.getLevel())) {
            addErrResponse(getLang(Lang.max_level));
            return;
        }
        int heroIndex = (int) CommonProto.parseCommonVector(requestData).getALong(0);
        List<HeroInfoEntity> aHero = userDungeon.getMyHero();
        if (heroIndex < 0 || heroIndex >= aHero.size()) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }
        HeroInfoEntity hero = aHero.get(heroIndex);
        if (hero.point.getStartHpPercent() <= 0) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }
        ResMonsterEntity[] oppMonster = userDungeon.getOppHero();

        BattleResultEntity battleResult = BattleUtil.battle(new HeroInfoEntity[]{null, hero, null, null, null, null}, oppMonster);

        String title = Lang.getTitle("title_aspen_dungeon");
        Pbmethod.PbListBattleResult.Builder builder = battleResult.toProto(user, title + userDungeon.getLevel());

        boolean isWin = battleResult.getMode().isAllOpponentDie();
        updateHeroInBattle(hero, oppMonster, battleResult.getMode().getAtkTeam(), battleResult.getMode().getDefTeam());

        int addLevel = 0;
        int addGold = 0, addGem = 0, addMaterial = 0, materialId = 0;
        int portionIndex = -1, portionAdd = 0;
        String dataShop = "";
        if (isWin) {
            addLevel = 1;
            int bonusIndex = CfgDungeon.config.drops.getBonusIndex();
            if (bonusIndex == 0) addGold = CfgDungeon.config.drops.getBonusValue(userDungeon.getLevel(), bonusIndex);
            else if (bonusIndex == 2)
                addGem = CfgDungeon.config.drops.getBonusValue(userDungeon.getLevel(), bonusIndex);
            else if (bonusIndex < 5) {
                addMaterial = CfgDungeon.config.drops.getBonusValue(userDungeon.getLevel(), bonusIndex);
                if (bonusIndex == 1)
                    materialId = MaterialType.PROMOTION_STONE.id;
                else if (bonusIndex == 3)
                    materialId = MaterialType.MONSTER_SOUL.id;
                else if (bonusIndex == 4)
                    materialId = MaterialType.CHAOS_STONE.id;
            } else if (bonusIndex == 11) { // shop
                dataShop = new Gson().toJson(CfgDungeon.config.getShopItem(userDungeon));
            } else { // portion
                portionAdd = CfgDungeon.config.drops.getBonusValue(userDungeon.getLevel(), bonusIndex);
                portionIndex = bonusIndex - 5;
            }
        }
        if (addLevel == 1) {
            oppMonster = CfgDungeon.getMonster(userDungeon.getLevel() + 1);
        }

        JSONArray arrPortion = JSONArray.fromObject(userDungeon.getDataItem());
        if (portionIndex >= 0) {
            arrPortion.set(portionIndex, arrPortion.getInt(portionIndex) + portionAdd);
            if (portionIndex >= 3 && arrPortion.getInt(portionIndex) > 20) {
                arrPortion.set(portionIndex, 20);
            }
        }
        Gson gson = new Gson();
        String dataHero = gson.toJson(aHero), dataOpponent = gson.toJson(oppMonster);
        List<Long> aBonus = new ArrayList<>();
        {
            List<Long> bonus = new ArrayList<>();
            if (addGold > 0) bonus.addAll(Bonus.viewGold(addGold));
            if (addGem > 0) bonus.addAll(Bonus.viewGem(addGem));
            if (materialId > 0)
                bonus.addAll(Bonus.view(Bonus.BONUS_MATERIAL, MaterialType.TYPE_USED_ITEM, materialId, addMaterial));
            if (!bonus.isEmpty()) {
                aBonus = Bonus.receiveListItem(mUser, KEY_DATA + "_battle", bonus);
                if (aBonus.isEmpty()) {
                    addErrResponse();
                    return;
                }
            }
        }
        if (dbUpdateBattleResult(dataHero, dataOpponent, heroIndex, addLevel, arrPortion.toString(), dataShop)) {
            userDungeon.setSelectedHero(heroIndex);
            userDungeon.setLevel(userDungeon.getLevel() + addLevel);
            userDungeon.setDataHero(dataHero);
            userDungeon.setDataOpponent(dataOpponent);
            userDungeon.setDataItem(arrPortion.toString());
            userDungeon.setDataShop(dataShop);
            // add Info
            if (portionAdd > 0) {
                builder.setInfo(Pbmethod.CommonVector.newBuilder().addALong(RESULT_PORTION).addAllALong(getListPortion(portionIndex, portionAdd)).build());
                if (portionIndex >= 3) {
                    addPortion(portionIndex, portionAdd);
                    dbUpdateMyHero();
                }
            } else if (!StringHelper.isEmpty(dataShop)) {
                UserDungeonEntity.ItemInfo itemInfo = userDungeon.getItemInfo();
                Pbmethod.CommonVector.Builder cmm = Pbmethod.CommonVector.newBuilder();
                cmm.addALong(RESULT_MERCHANT).addALong(itemInfo.merchantId).addAllALong(itemInfo.price);
                cmm.addALong(-1).addAllALong(itemInfo.item);
                builder.setInfo(cmm);
            } else if (!aBonus.isEmpty()) {
                builder.setInfo(Pbmethod.CommonVector.newBuilder().addALong(RESULT_BONUS).addAllALong(aBonus).build());
            }
            addResponse(builder.build());
            Actions.save(user, KEY_DATA, "battle", "level", userDungeon.getLevel(), "addLevel", addLevel);
            if (mUser.getUData().getDungeonLevel() < userDungeon.getLevel())
                mUser.getUData().updateDungeonLevel(userDungeon.getLevel());
        } else {
            userDungeon.setAMyHero(null);
            userDungeon.setAOppHero(null);
            addErrResponse();
        }
    }

    void buyShopBattle() {
        if (!userDungeon.hasShop()) {
            addResponse(Pbmethod.CommonVector.newBuilder().build());
            return;
        }
        boolean isBuy = CommonProto.parseCommonVector(requestData).getALong(0) == 1L;
        if (isBuy) {
            UserDungeonEntity.ItemInfo item = userDungeon.getItemInfo();
            List<Long> aBonus = new ArrayList<>();
            aBonus.addAll(item.price);
            aBonus.set(aBonus.size() - 1, -aBonus.get(aBonus.size() - 1));
            String checkMoneyResult = Bonus.checkMoney(mUser, aBonus);
            if (checkMoneyResult == null) {
                aBonus.addAll(item.item);
                if (dbBuyBattleShop()) {
                    userDungeon.setDataShop("");
                    userDungeon.setItemInfo(null);
                    addResponse(getCommonVector(Bonus.receiveListItem(mUser, KEY_DATA + "_shop", aBonus)));
                } else addErrResponse();
            } else addErrResponse(checkMoneyResult);
        } else if (dbBuyBattleShop()) {
            userDungeon.setDataShop("");
            userDungeon.setItemInfo(null);
            addResponse(Pbmethod.CommonVector.newBuilder().build());
        } else addErrResponse();
    }

    void status() {
        Pbmethod.ListCommonVector.Builder builder = Pbmethod.ListCommonVector.newBuilder();
        {
            Pbmethod.CommonVector.Builder cmm = Pbmethod.CommonVector.newBuilder();
            cmm.addALong(CfgDungeon.countdown(mUser)).addALong(userDungeon.getLevel());
            cmm.addALong(userDungeon.getDataHiddenShop() != null ? 1 : 0);
            if (!userDungeon.hasShop()) cmm.addALong(0);
            else {
                UserDungeonEntity.ItemInfo info = userDungeon.getItemInfo();
                cmm.addALong(info.merchantId).addAllALong(info.price);
                cmm.addALong(-1).addAllALong(info.item);
            }
            builder.addAVector(cmm);
        }

        {
            Pbmethod.CommonVector.Builder cmm = Pbmethod.CommonVector.newBuilder();
            cmm.addALong(userDungeon.getSelectedHero());
            ResMonsterEntity[] aHeroInfo = userDungeon.getOppHero();
            if (aHeroInfo != null) {
                for (ResMonsterEntity resMonster : aHeroInfo) {
                    if (resMonster != null) {
                        int percent = (resMonster.getPoint().getStartHpPercent() > 0 && resMonster.getPoint().getStartHpPercent() < 1) ? 1 : (int) resMonster.getPoint().getStartHpPercent();
                        cmm.addALong(resMonster.getId()).addALong(resMonster.getStar()).addALong(resMonster.getLevelShow()).addALong(percent);
                    }
                }
            }
            builder.addAVector(cmm);
        }

        {
            Pbmethod.CommonVector.Builder cmm = Pbmethod.CommonVector.newBuilder();
            List<HeroInfoEntity> aHeroInfo = userDungeon.getMyHero();
            aHeroInfo.forEach(hero -> {
                int percent = (hero.point.getStartHpPercent() > 0 && hero.point.getStartHpPercent() < 1) ? 1 : (int) hero.point.getStartHpPercent();
                if (hero.point.getRealPercentHp() == 0) percent = 0;
                cmm.addALong(hero.heroId).addALong(hero.star).addALong(hero.level).addALong(percent);
            });
            builder.addAVector(cmm);
        }

        {
            Pbmethod.CommonVector.Builder cmm = Pbmethod.CommonVector.newBuilder();

            JSONArray arr = JSONArray.fromObject(userDungeon.getDataItem());
            for (int i = 0; i < 3; i++) cmm.addALong(arr.getInt(i));
            for (int i = 3; i < 6; i++) cmm.addALong(arr.getInt(i)).addALong(20);
            Arrays.asList(String.format(getLang(Lang.heal_percent_hp), "100"), String.format(getLang(Lang.heal_percent_hp), "50"), String.format(getLang(Lang.heal_percent_hp), "20"),
                    String.format(getLang(Lang.increase_speed), arr.getInt(3) * 10),
                    String.format(getLang(Lang.increase_percent_attack), arr.getInt(4) * 1.5f ),
                    String.format(getLang(Lang.increase_percent_crit), arr.getInt(5) * 2)).forEach(value -> cmm.addAString(value));
            builder.addAVector(cmm);
        }

        addResponse(ASPEN_STATUS, builder.build());
        if (CfgDungeon.isMaxLevel(userDungeon.getLevel())) addErrResponse(getLang(Lang.max_level));
    }

    void selectHero() {
        if (userDungeon.getDataHero() != null) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }
        List<Long> aHeroId = CommonProto.parseCommonVector(requestData).getALongList();
        UserHeroEntity[] aUserHero = mUser.getResources().getTeam(aHeroId);
        List<HeroInfoEntity> aHeroInfo = new ArrayList<>();
        for (int i = 0; i < aUserHero.length; i++) {
            if (aUserHero[i] != null) aHeroInfo.add(aUserHero[i].toHeroInfo());
        }
        while (aHeroInfo.size() > 5) aHeroInfo.remove(0);
        if (aHeroInfo.isEmpty()) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }
        JsonArray arrBase = new JsonArray();
        aHeroInfo.forEach(hero -> arrBase.add(hero.point.getAttack()));

        int startLevel = 1;
        // TODO smash tại level 51 101 151 201 ...
        if (mUser.getUData().getDungeonLevel() > 50 && !CfgDungeon.noSmashId(user.getId())) {
            startLevel = 50 * ((mUser.getUData().getDungeonLevel() - 1) / 50) + 1;
        }
        String strData = new Gson().toJson(aHeroInfo);
        if (!dbInitGame(strData, startLevel, arrBase.toString())) addErrResponse();
        userDungeon.setDataHeroBase(arrBase.toString());
        userDungeon.setLevel(startLevel);
        userDungeon.setDataHero(strData);
        userDungeon.setAMyHero(aHeroInfo);
        addResponse(null);
        if (startLevel > 50 && !CfgDungeon.noSmashId(user.getId())) {
            smashToLevel(startLevel);
        }
        status();
    }
    //endregion

    //region Logic
    void smashToLevel(int level) {
        int numberShopItem = 0;
        int addGold = 0, addGem = 0;
        int promotionStone = 0, monsterSoul = 0, chaosStone = 0;
        int[] portion = new int[6];
        List<UserDungeonEntity.ItemInfo> shop = new ArrayList<>();
        shop.add(CfgDungeon.config.getShopItem(userDungeon));
        for (int i = 2; i < level; i++) {
            int bonusIndex = CfgDungeon.config.drops.getBonusIndex();
            if (bonusIndex == 0)
                addGold += CfgDungeon.config.drops.getBonusValue(userDungeon.getLevel(), bonusIndex);
            else if (bonusIndex == 2)
                addGem += CfgDungeon.config.drops.getBonusValue(userDungeon.getLevel(), bonusIndex);
            else if (bonusIndex < 5) {
                if (bonusIndex == 1)
                    promotionStone += CfgDungeon.config.drops.getBonusValue(userDungeon.getLevel(), bonusIndex);
                else if (bonusIndex == 3)
                    monsterSoul += CfgDungeon.config.drops.getBonusValue(userDungeon.getLevel(), bonusIndex);
                else if (bonusIndex == 4)
                    chaosStone += CfgDungeon.config.drops.getBonusValue(userDungeon.getLevel(), bonusIndex);
            } else if (bonusIndex == 11) { // shop
                if (numberShopItem++ < 50) shop.add(CfgDungeon.config.getShopItem(userDungeon));
            } else { // portion
                portion[bonusIndex - 5]++;
                if (bonusIndex - 5 >= 3 && portion[bonusIndex - 5] > 20) portion[bonusIndex - 5] = 20;
            }
        }
        List<Long> aBonus = new ArrayList<>();
        if (addGold > 0) aBonus.addAll(Bonus.viewGold(addGold));
        if (addGem > 0) aBonus.addAll(Bonus.viewGem(addGem));
        if (promotionStone > 0) aBonus.addAll(Bonus.viewMaterial(MaterialType.PROMOTION_STONE, promotionStone));
        if (monsterSoul > 0) aBonus.addAll(Bonus.viewMaterial(MaterialType.MONSTER_SOUL, monsterSoul));
        if (chaosStone > 0) aBonus.addAll(Bonus.viewMaterial(MaterialType.CHAOS_STONE, chaosStone));

        String hiddenShop = new Gson().toJson(shop);
        String strPortion = new Gson().toJson(portion);
        String dataOpponent = new Gson().toJson(CfgDungeon.getMonster(level));
        if (dbSmashBonus(hiddenShop, strPortion, dataOpponent)) {
            userDungeon.setDataHiddenShop(hiddenShop);
            userDungeon.setDataItem(strPortion);
            userDungeon.setDataOpponent(dataOpponent);

            List<Long> result = Bonus.receiveListItem(mUser, KEY_DATA + "_smash", aBonus);
            Pbmethod.ListCommonVector.Builder builder = Pbmethod.ListCommonVector.newBuilder();
            builder.addAVector(getCommonVector(result));
            builder.addAVector(Pbmethod.CommonVector.newBuilder().addALong(portion[0]).addALong(portion[1]).addALong(portion[2]).build());
            builder.addAVector(Pbmethod.CommonVector.newBuilder().addALong(portion[3]).addALong(portion[4]).addALong(portion[5]).build());
            addResponse(ASPEN_FIRST_BONUS, builder.build());

            // buff portion
            addPortion(3, portion[3]);
            addPortion(4, portion[4]);
            addPortion(5, portion[5]);
            dbUpdateMyHero();
        }
    }

    private void addPortion(int portionIndex, int number) {
        JsonArray arrBase = GsonUtil.parseJsonArray(userDungeon.getDataHeroBase());
        for (int i = 0; i < userDungeon.getMyHero().size(); i++) {
            HeroInfoEntity hero = userDungeon.getAMyHero().get(i);
            switch (portionIndex) {
                case 3: // speed
                    hero.point.add(Point.SPEED, number * 10);
                    break;
                case 4:  // atk
                    hero.point.add(Point.ATTACK, (int) (number * arrBase.get(i).getAsInt() * 1.5f / 100));
                    break;
                case 5: // crit
                    hero.point.add(Point.CRIT, number * 20);
                    break;
            }
        }
    }

    void updateHeroInBattle(HeroInfoEntity hero, ResMonsterEntity[] oppMonster, List<HeroBattleEntity> atkTeam, List<HeroBattleEntity> defTeam) {
        for (HeroBattleEntity heroBattle : atkTeam) {
            if (heroBattle.id == hero.id) {
                float percentFloat = heroBattle.point.percentHpFloat();
                if (percentFloat == 0 && heroBattle.point.getHP() > 0) percentFloat = 0.01f;

//                hero.point.set(Point.HP, heroBattle.point.getHP());
//                hero.point.setStartHp(heroBattle.point.getHP());
                hero.point.setStartHpPercent(percentFloat);
                hero.point.setPercentHp(heroBattle.point.percentHpLong());
                hero.point.set(Point.ANGER, heroBattle.point.getAnger());
                hero.point.set(Point.REVIVED, heroBattle.point.getRevived());
            }
        }
        for (int i = 0; i < oppMonster.length; i++) {
            if (oppMonster[i] != null) {
                for (HeroBattleEntity heroBattle : defTeam) {
                    if (heroBattle.id == oppMonster[i].getId() && heroBattle.position == i) {
                        float percentFloat = heroBattle.point.percentHpFloat();
                        if (percentFloat == 0 && heroBattle.point.getHP() > 0) percentFloat = 0.01f;

//                        oppMonster[i].getPoint().set(Point.HP, heroBattle.point.getHP());
//                        oppMonster[i].getPoint().setStartHp(heroBattle.point.getHP());

                        oppMonster[i].getPoint().setStartHpPercent(percentFloat);
                        oppMonster[i].getPoint().setPercentHp(heroBattle.point.percentHpLong());
                        oppMonster[i].getPoint().set(Point.ANGER, heroBattle.point.getAnger());
                        oppMonster[i].getPoint().set(Point.REVIVED, heroBattle.point.getRevived());
                    }
                }
            }
        }
    }

    boolean getUserDungeon() {
        userDungeon = (UserDungeonEntity) mUser.getCache().get(KEY_DATA);
        if (userDungeon == null) {
            userDungeon = dbGetUserDungeon();
            if (userDungeon == null) {
                addErrResponse();
                return false;
            }
            mUser.getCache().set(KEY_DATA, userDungeon);
        }
        return true;
    }

    public List<Long> getListPortion(int portionIndex, int portionAdd) {
        List<Long> aLong = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            aLong.add(i == portionIndex ? (long) portionAdd : 0);
        }
        return aLong;
    }
    //endregion

    //region Database Access
    boolean dbUsedPortion(String myHeroes, String dataPortion) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            Query query = session.createNativeQuery("update user_dungeon set data_hero=:dataHero,data_item=:dataItem where user_id=" + user.getId() + " and event_id=" + eventId);
            query.setParameter("dataHero", myHeroes);
            query.setParameter("dataItem", dataPortion);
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

    boolean dbUpdateBattleResult(String myHeroes, String oppHeroes, int heroIndex, int addLevel, String portion, String dataShop) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            Query query = session.createNativeQuery("update user_dungeon set selected_hero=" + heroIndex + ",data_hero=:dataHero,data_opponent=:dataOpponent,data_item=:dataItem, data_shop=:dataShop, level=level+" + addLevel
                    + " where user_id=" + user.getId() + " and event_id=" + eventId);
            query.setParameter("dataHero", myHeroes);
            query.setParameter("dataOpponent", oppHeroes);
            query.setParameter("dataItem", portion);
            query.setParameter("dataShop", dataShop);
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

    boolean dbUpdateHiddenShop(String data) {
        return DBJPA.update("user_dungeon", Arrays.asList("data_hidden_shop", data), Arrays.asList("user_id", user.getId(), "event_id", eventId));
    }

    boolean dbBuyBattleShop() {
        return DBJPA.update("user_dungeon", Arrays.asList("data_shop", ""), Arrays.asList("user_id", user.getId(), "event_id", eventId));
    }

    boolean dbUpdateMyHero() {
        String strDataHero = new Gson().toJson(userDungeon.getMyHero());
        if (DBJPA.update("user_dungeon", Arrays.asList("data_hero", strDataHero), Arrays.asList("user_id", user.getId(), "event_id", eventId))) {
            userDungeon.setDataHero(strDataHero);
            return true;
        }
        return false;
    }

    boolean dbInitGame(String strHeroData, int level, String heroBase) {
        return DBJPA.update("user_dungeon", Arrays.asList("data_hero", strHeroData, "level", level, "data_hero_base", heroBase),
                Arrays.asList("user_id", user.getId(), "event_id", eventId));
    }

    boolean dbSmashBonus(String hiddenShop, String item, String dataOpponent) {
        return DBJPA.update("user_dungeon", Arrays.asList("data_hidden_shop", hiddenShop, "data_item", item, "data_opponent", dataOpponent),
                Arrays.asList("user_id", user.getId(), "event_id", eventId));
    }

    UserDungeonEntity dbGetUserDungeon() {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            List<UserDungeonEntity> aDungeon = session.createNativeQuery("select * from user_dungeon where user_id=" + user.getId() + " and event_id=" + eventId, UserDungeonEntity.class).getResultList();
            if (aDungeon.isEmpty()) {
                UserDungeonEntity dungeon = new UserDungeonEntity(user, eventId);
                session.getTransaction().begin();
                session.persist(dungeon);
                session.getTransaction().commit();
                return dungeon;
            }
            return aDungeon.get(0);
        } catch (Exception ex) {
            ex.printStackTrace();
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return null;
    }
    //endregion

}