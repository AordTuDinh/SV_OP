package monster.controller;

import com.google.gson.JsonArray;
import com.google.gson.JsonPrimitive;
import grep.database.DBJPA;
import grep.helper.DateTime;
import grep.helper.GUtil;
import grep.helper.GsonUtil;
import grep.log.Logs;
import monster.config.*;
import monster.config.lang.Lang;
import monster.config.penum.EventType;
import monster.config.penum.MaterialType;
import monster.config.penum.QuestType;
import monster.config.penum.SummonType;
import monster.dao.mapping.*;
import monster.dao.mapping.main.*;
import monster.protocol.CommonProto;
import monster.service.db.DBConfig;
import monster.service.monitor.EventMonitor;
import monster.service.resource.ResArtifact;
import monster.service.resource.ResCampaign;
import monster.service.resource.ResHero;
import monster.service.resource.ResItem;
import monster.service.user.Actions;
import monster.service.user.Bonus;
import monster.util.ValidateParam;
import org.hibernate.Session;
import protocol.Pbmethod;

import javax.persistence.EntityManager;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * Item and material
 */
public class ItemHandler extends AHandler {

    @Override
    public AHandler newInstance() {
        return new ItemHandler();
    }

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(ITEM_LIST, MATERIAL_LIST, FORGE_ITEM, ARTIFACT_LIST, USED_MATERIAL, UPGRADE_ARTIFACT,
                SELL_ITEM, SELL_ARTIFACT, SELL_USED_ITEM);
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
                case ITEM_LIST:
                    listItem();
                    break;
                case MATERIAL_LIST:
                    listMaterial();
                    break;
                case FORGE_ITEM:
                    forgeItem();
                    break;
                case ARTIFACT_LIST:
                    listArtifact();
                    break;
                case USED_MATERIAL:
                    usedMaterial();
                    break;
                case UPGRADE_ARTIFACT:
                    upgradeArtifact();
                    break;
                case SELL_ITEM:
                    sellItem();
                    break;
                case SELL_ARTIFACT:
                    sellArtifact();
                    break;
                case SELL_USED_ITEM:
                    sellUsedItem();
                    break;
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    //region Handle service
    private void sellUsedItem() {

    }

    private void sellArtifact() {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int artifactId = aLong.get(0).intValue();
        int artifactStar = aLong.get(1).intValue();
        int number = aLong.get(2).intValue();

        UserArtifactEntity artifact = mUser.getResources().getArtifact(artifactId, artifactStar);
        if (artifact == null || artifact.getNumber() - artifact.getNumberUsing() < number)
            addErrResponse(getLang(Lang.err_params));
        else {
            List<Long> aBonus = Bonus.view(Bonus.BONUS_ARTIFACT, artifactId, artifactStar, -number);
            aBonus.addAll(Bonus.viewGold(number * ResArtifact.getArtifact(artifactId).getPrice(artifactStar)));
            aBonus = Bonus.receiveListItem(mUser, "sell_artifact", aBonus);
            if (aBonus.isEmpty()) addErrResponse();
            else {
                addResponse(getCommonVector(aBonus));
            }
        }
    }

    private void sellItem() {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int itemId = aLong.get(0).intValue(), number = aLong.get(1).intValue();
        UserItemEntity uItem = mUser.getResources().getItem(itemId);
        if (uItem == null || uItem.getNumber() - uItem.getNumberUsing() < number)
            addErrResponse(getLang(Lang.err_params));
        else {
            List<Long> aBonus = Bonus.view(Bonus.BONUS_ITEM, uItem.getItemId(), -number);
            aBonus.addAll(Bonus.viewGold(number * ResItem.getItem(itemId).getSellPrice()));
            aBonus = Bonus.receiveListItem(mUser, "sell_item", aBonus);
            if (aBonus.isEmpty()) addErrResponse();
            else addResponse(getCommonVector(aBonus));
        }
    }

    void upgradeArtifact() {
        List<Long> aBonus = new ArrayList<>();
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int heroId = aLong.get(0).intValue(), artifactId = aLong.get(1).intValue(), artifactStar = aLong.get(2).intValue();
        if (artifactId == 1) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }
        UserArtifactEntity artifact = mUser.getResources().getArtifact(artifactId, artifactStar);
        UserHeroEntity uHero = mUser.getResources().getHero(heroId);
        if (artifact == null || uHero == null || !uHero.useThisArtifact(artifactId, artifactStar) || aLong.size() < 6) {
            addErrResponse(getLang(Lang.err_params));
        } else {
            int quality = ResArtifact.getArtifact(artifactId).getQuality() - 1;
            int maxUpgrade = CfgArtifact.config.maxUpgrade[quality], upgradeCost = CfgArtifact.config.upgradeCost[quality];
            if (maxUpgrade <= artifactStar) {
                addErrResponse();
                return;
            }
            int totalUserPoint = 0;
            List<String> aSql = new ArrayList<>();
            aSql.add(String.format("update user_artifact set number=number-1 where user_id=%s and artifact_id=%s and star=%s", user.getId(), artifactId, artifactStar));
            List<UserArtifactEntity> aArtifact = new ArrayList<>();
            for (int i = 3; i < aLong.size(); i += 3) {
                UserArtifactEntity uArtifact = mUser.getResources().getArtifact(aLong.get(i).intValue(), aLong.get(i + 1).intValue());
                if (uArtifact.getNumber() - uArtifact.getNumberUsing() < aLong.get(i + 2)) {
                    addErrResponse(getLang(Lang.err_params));
                    return;
                }
                if (aArtifact.contains(uArtifact)) {
                    addErrResponse(getLang(Lang.err_params));
                    return;
                }
                aArtifact.add(uArtifact);
                totalUserPoint += CfgArtifact.getUpgradePoint(uArtifact.getArtifactId(), uArtifact.getStar()) * aLong.get(i + 2);
                aSql.add(String.format("update user_artifact set number=number-" + aLong.get(i + 2) + " where user_id=%s and artifact_id=%s and star=%s", user.getId(), uArtifact.getArtifactId(), uArtifact.getStar()));
            }
            if (totalUserPoint < upgradeCost) {
                addErrResponse(getLang(Lang.err_not_enough_material));
                return;
            }
            int addAfterglow = (totalUserPoint - upgradeCost) / 10;
            if (addAfterglow > 0) {
                UserArtifactEntity uArtifact = mUser.getResources().getArtifact(1, 1);
                aSql.add(String.format("update user_artifact set number=number+" + addAfterglow + " where user_id=%s and artifact_id=%s and star=%s", user.getId(), uArtifact.getArtifactId(), uArtifact.getStar()));
            }

            UserArtifactEntity newArtifact = mUser.getResources().getArtifact(artifactId, artifactStar + 1);
            if (newArtifact == null) addErrResponse();
            else {
                aSql.add(String.format("update user_artifact set number=number+1 where user_id=%s and artifact_id=%s and star=%s", user.getId(), newArtifact.getArtifactId(), newArtifact.getStar()));
                JsonArray arrItem = GsonUtil.parseJsonArray(uHero.getItem());
                arrItem.set(ResArtifact.SLOT_STAR, new JsonPrimitive(artifactStar + 1));
                aSql.add(String.format("update user_hero set item='%s' where id=" + uHero.getId(), arrItem.toString()));
                if (dbUpgradeArtifact(aSql)) {
                    for (int i = 3; i < aLong.size(); i += 3) {
                        UserArtifactEntity tmp = aArtifact.get(i / 3 - 1);
                        tmp.add(-aLong.get(i + 2).intValue());
                        Actions.save(user, "artifact", "upgrade", "id", tmp.getArtifactId(), "star", tmp.getStar(), "number", tmp.getNumber(), "add", -aLong.get(i + 2).intValue());
                        aBonus.addAll(Bonus.receiveViewArtifact(tmp, -aLong.get(i + 2).intValue()));
                    }
                    if (addAfterglow > 0) {
                        UserArtifactEntity tmp = mUser.getResources().getArtifact(1, 1);
                        tmp.add(addAfterglow); // afterGlow
                        Actions.save(user, "artifact", "upgrade", "id", tmp.getArtifactId(), "star", tmp.getStar(), "number", tmp.getNumber(), "add", addAfterglow);
                        aBonus.addAll(Bonus.receiveViewArtifact(tmp, addAfterglow));
                    }
                    artifact.add(-1); // current artifact
                    artifact.release();
                    aBonus.addAll(Bonus.receiveViewArtifact(artifact, -1));
                    Actions.save(user, "artifact", "upgrade", "id", artifact.getArtifactId(), "star", artifact.getStar(), "number", artifact.getNumber(), "add", -1);
                    newArtifact.add(1);
                    newArtifact.using();
                    aBonus.addAll(Bonus.receiveViewArtifact(newArtifact, 1));
                    Actions.save(user, "artifact", "upgrade", "id", newArtifact.getArtifactId(), "star", newArtifact.getStar(), "number", newArtifact.getNumber(), "add", 1);
                    uHero.setItem(arrItem.toString());
                    uHero.calculatePointHero(mUser);
                    addResponse(getCommonVector(aBonus));
                }
            }
        }
    }

    void usedMaterial() {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int typeId = aLong.get(0).intValue(), materialId = aLong.get(1).intValue(), number = aLong.get(2).intValue();
        if (!ValidateParam.number(this, number)) return;
        switch (typeId) {
            case MaterialType.TYPE_USED_ITEM: {
                if (materialId == MaterialType.ITEM_UP_HERO_SLOT.id) {
                    usedItemUpHeroSLot(number);
                } else if (ResItem.getItemUsed(materialId).getType() == 3) {
                    usedSelectItem(materialId, number, aLong.get(3).intValue());
                } else if (ResItem.getItemUsed(materialId).getType() == 4 ||
                        (materialId >= 60 && materialId <= 71)) { // vp mục đích đặc biệt
                    usedSpecialItem(materialId, number);
                } else if (materialId == MaterialType.FREE_HAND_CARD.id) {
                    usedItemFreeHandCard(number);
                } else usedRandomItem(materialId, number);
                break;
            }
            case MaterialType.TYPE_HERO_SHARD:
                if (mUser.getResources().heroes.size() + number > CfgHero.getMaxHeroSlot(mUser)) {
                    number = Math.abs(CfgHero.getMaxHeroSlot(mUser) - mUser.getResources().heroes.size());
                }
                number = number == 0 ? 1 : number;
                if (CfgUser.enoughHeroSlot(this, mUser, number)) {
                    summonHeroShard(materialId, number);
                }
                break;
            case MaterialType.TYPE_ARTIFACT_SHARD:
                summonArtifactShard(materialId, number);
                break;
        }
    }

    void usedItemUpHeroSLot(int number) {
        int curHeroSlot = mUser.getUData().getHeroSlot(); // Số hero slot
        int curUsedUpHeroSlot = mUser.getUData().getUsedItemUpHeroSlot(); // Số lần đã sử dụng item UpHeroSlot
        if (!ValidateParam.number(this, number)) {
            return;
        }
        UserMaterialEntity userMaterial = mUser.getResources().getMaterial(MaterialType.ITEM_UP_HERO_SLOT);
        if (userMaterial.getNumber() < number) {
            addErrResponse(getLang(Lang.err_not_enough_material));
            return;
        }
        // Giảm số lượng item UpHeroSlot
        List<Long> aBonus = Bonus.receiveListItem(mUser, "item_slot", Bonus.viewMaterial(MaterialType.ITEM_UP_HERO_SLOT, -number));
        if (aBonus.isEmpty()) {
            addErrResponse();
            return;
        }

        // Update data
        if (mUser.getUData().update("hero_slot", curHeroSlot + number, "used_item_up_hero_slot", curUsedUpHeroSlot + number)) {
            mUser.getUData().setHeroSlot(curHeroSlot + number);
            mUser.getUData().setUsedItemUpHeroSlot(curUsedUpHeroSlot + number);
            addResponse(getCommonVector(aBonus));
            addResponse(UPDATE_NUMBER_HERO_SLOT, getCommonVector(CfgHero.getMaxHeroSlot(mUser)));
            addErrResponse(String.format(getLang(Lang.user_number_hero_slot), CfgHero.getMaxHeroSlot(mUser)));
        } else {
            addErrResponse();
            return;
        }
    }

    void usedItemFreeHandCard(int number) {
        if (!ValidateParam.number(this, number)) {
            return;
        }

        //Check số thẻ rảnh tay
        JsonArray arrConvertPrice = GsonUtil.parseFromListLong(Bonus.viewMaterial(MaterialType.FREE_HAND_CARD, number));
        if (!mUser.checkPrice(this, arrConvertPrice)) {
            return;
        }

        //Trừ xúc xắc
        List<Long> aBonus = Bonus.receiveListItem(mUser, arrConvertPrice, "use_vip_card");
        if (aBonus.isEmpty()) {
            addErrResponse();
            return;
        }

        Date currentTime = mUser.getUData().hasVipPrivilege() ? mUser.getUData().getTimeVipPrivilege() : new Date();
        Date newTime = new Date(currentTime.getTime() + CfgUser.config.numberDayVipPrivilege * DateTime.DAY_MILLI_SECOND);
        SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        String strNewTime = df.format(newTime);

        //Update db, trả lại xx nếu update fail
        if (!mUser.getUData().update("time_vip_privilege", strNewTime)) {
            arrConvertPrice = GsonUtil.parseFromListLong(Bonus.viewMaterial(MaterialType.FREE_HAND_CARD, number));
            Bonus.receiveListItem(mUser, arrConvertPrice, "use_vip_card_fail");
            addErrResponse();
            return;
        }

        mUser.getUData().setTimeVipPrivilege(newTime);
        addResponse(getCommonVector(aBonus));
        addErrResponse(String.format("Kích hoạt thành công. Thời hạn đến %s", strNewTime));
    }

    void usedSelectItem(int materialId, int number, int index) {
        ResItemUseEntity usedItem = ResItem.getItemUsed(materialId);
        if (usedItem == null) addErrResponse();
        else {
            List<List<Long>> aSelectBonus = usedItem.getListBonus();
            if (aSelectBonus == null || aSelectBonus.size() <= index) {
                addErrResponse(getLang(Lang.err_params));
                return;
            }
            UserMaterialEntity userMaterial = mUser.getResources().getMaterial(MaterialType.TYPE_USED_ITEM, materialId);
            if (userMaterial.getNumber() < number) {
                addErrResponse(getLang(Lang.err_not_enough_material));
                return;
            }

            List<Long> aBonus = Bonus.view(Bonus.BONUS_MATERIAL, MaterialType.TYPE_USED_ITEM, materialId, -number);

            List<Long> itemBonus = aSelectBonus.get(index);
            List<Long> itemBonus1 = aSelectBonus.get(index);
            for (int i = 0; i < number - 1; i++) {
                itemBonus = Bonus.merge(itemBonus, itemBonus1);
            }
            aBonus.addAll(itemBonus);

            addResponse(getCommonVector(Bonus.receiveListItem(mUser, "select_used_item_" + index, aBonus)));
        }
    }

    void usedSpecialItem(int materialId, int number) {
        if (!ValidateParam.number(this, number)) {
            return;
        }
        UserMaterialEntity userMaterial = mUser.getResources().getMaterial(MaterialType.TYPE_USED_ITEM, materialId);
        if (userMaterial.getNumber() < number) {
            addErrResponse(getLang(Lang.err_not_enough_material));
            return;
        }
        if (userMaterial.getMaterialId() >= 60 && userMaterial.getMaterialId() <= 65) { // gold
            UserCampaignEntity uCampaign = (UserCampaignEntity) DBJPA.getUnique("user_campaign", UserCampaignEntity.class, "user_id", user.getId());
            if (uCampaign == null) addErrResponse();
            else {
                ResCampaignEntity resCampaign = ResCampaign.getCampaign(uCampaign.getLevelAuto());
                if (resCampaign == null) addErrResponse();
                else {
                    long gold = (long) (resCampaign.getGold() * MaterialType.getUsedItem(materialId).rate * DateTime.HOUR_SECOND / 5);
                    List<Long> aBonus = Bonus.view(Bonus.BONUS_MATERIAL, MaterialType.TYPE_USED_ITEM, materialId, -number);
                    aBonus.addAll(Bonus.viewGold(gold * number));
                    addResponse(getCommonVector(Bonus.receiveListItem(mUser, "used_item", aBonus)));
                }
            }
        } else if (userMaterial.getMaterialId() >= 66 && userMaterial.getMaterialId() <= 71) { // spirit
            UserCampaignEntity uCampaign = (UserCampaignEntity) DBJPA.getUnique("user_campaign", UserCampaignEntity.class, "user_id", user.getId());
            if (uCampaign == null) addErrResponse();
            else {
                ResCampaignEntity resCampaign = ResCampaign.getCampaign(uCampaign.getLevelAuto());
                if (resCampaign == null) addErrResponse();
                else {
                    long addValue = (long) (resCampaign.getSoul() * MaterialType.getUsedItem(materialId).rate * DateTime.HOUR_SECOND / 5);
                    //Check addValue vượt quá 3 tỉ
                    if (Math.abs(addValue * number) > Integer.MAX_VALUE) {
                        addErrResponse(getLang(Lang.err_material_too_many));
                        return;
                    }
                    List<Long> aBonus = Bonus.view(Bonus.BONUS_MATERIAL, MaterialType.TYPE_USED_ITEM, materialId, -number);
                    aBonus.addAll(Bonus.viewMaterial(MaterialType.SPIRIT, addValue * number));
                    addResponse(getCommonVector(Bonus.receiveListItem(mUser, "used_item", aBonus)));
                }
            }
        } else addErrResponse(getLang(Lang.item_can_not_use));
    }

    void usedRandomItem(int materialId, int number) {
        if (!ValidateParam.number(this, number)) {
            return;
        }
        List<ResItemUseRandomEntity> randomCfg = DBConfig.getInstance().getListRandomItem(materialId);
        if (randomCfg == null) addErrResponse();
        else if (!randomCfg.isEmpty()) { // random item
            number = Math.min(number, 100); //1 lần mở tối đa được 100
            UserMaterialEntity userMaterial = mUser.getResources().getMaterial(MaterialType.TYPE_USED_ITEM, materialId);
            if (userMaterial.getNumber() < number) {
                addErrResponse(getLang(Lang.err_not_enough_material));
                return;
            }
            for (int i = 1; i < randomCfg.size(); i++) randomCfg.get(i).addRate(randomCfg.get(i - 1).getRate());

            List<Long> aBonus = Bonus.view(Bonus.BONUS_MATERIAL, MaterialType.TYPE_USED_ITEM, materialId, -number);
            Random rand = new Random();
            for (int i = 0; i < number; i++) {
                float rate = rand.nextFloat() * 100;
                ResItemUseRandomEntity randBonus = randomCfg.stream().filter(cfg -> rate < cfg.getRate()).findFirst().orElse(null);
                if (randBonus != null) aBonus.addAll(randBonus.getBonus());
            }

            addResponse(getCommonVector(Bonus.receiveListItem(mUser, "random_used_item", aBonus)));
        } else addErrResponse();
    }

    void summonHeroShard(int shardId, int number) {
        int[] dataRequired = new int[]{20, 30, 50};
        UserMaterialEntity material = mUser.getResources().getMaterial(MaterialType.TYPE_HERO_SHARD, shardId);
        if (material == null) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }
        int requiredFragment = 0;
        if (shardId < 10000) { // specific hero
            requiredFragment = dataRequired[ResHero.getHero(shardId).getStar() - 3];
        } else if (shardId >= 40000 && shardId <= 40015) {
            requiredFragment = 50;
        } else { // random hero
            requiredFragment = dataRequired[shardId / 10000 - 1];
        }
        if (requiredFragment < 20 || requiredFragment > 50 || material.getNumber() < requiredFragment * number) {
            addErrResponse(getLang(Lang.err_not_enough_material));
            return;
        }

        if (shardId == MaterialType.HERO_SS_L1.id || shardId == MaterialType.HERO_SS_L2.id) {
            number = 1;
        }

        List<Integer> aHeroKey = new ArrayList<>();
        // 1 số mảnh đặc biệt lấy id theo số lần đã quay
        int numberSummon = 0;
        if (shardId == MaterialType.HERO_SS_L1.id) {
            numberSummon = mUser.getSummonCounter().getSsl1();
            for (int i = 0; i < number; i++) {
                aHeroKey.add(CfgSummonRate.summonHero(CfgSummonSS.config.ssl1.getSummonType(++numberSummon)));
            }
        } else if (shardId == MaterialType.HERO_SS_L2.id) {
            numberSummon = mUser.getSummonCounter().getSsl2();
            for (int i = 0; i < number; i++) {
                aHeroKey.add(CfgSummonRate.summonHero(CfgSummonSS.config.ssl2.getSummonType(++numberSummon)));
            }
        } else if (shardId == MaterialType.HERO_SHARD_GOD.id) {
            numberSummon = mUser.getSummonCounter().getShardGod();
            for (int i = 0; i < number; i++) {
                aHeroKey.add(CfgSummonRate.summonHero(CfgSummonSS.config.shardGod.getSummonType(++numberSummon)));
            }
        } else {
            for (int i = 0; i < number; i++)
                aHeroKey.add(shardId < 10000 ? shardId : getHeroKey(shardId));
        }

        List<Long> aLong = Bonus.receiveListItem(mUser, "hero_shard", Bonus.view(Bonus.BONUS_MATERIAL, material.getTypeId(), material.getMaterialId(), -requiredFragment * number));
        if (aLong.isEmpty()) {
            addErrResponse();
            return;
        }
        List<UserHeroEntity> aHero = dbSummonHero(aHeroKey);
        if (aHero == null) {
            addErrResponse();
            Bonus.receiveListItem(mUser, "hero_shard_return", Bonus.view(Bonus.BONUS_MATERIAL, material.getTypeId(), material.getMaterialId(), requiredFragment * number));
        } else {
            List<Integer> aHeroId = new ArrayList<>();
            List<Long> bonus = new ArrayList<>();
            bonus.addAll(Arrays.asList((long) Bonus.BONUS_MATERIAL, (long) material.getTypeId(), (long) material.getMaterialId(), (long) material.getNumber(), (long) (-requiredFragment * number)));
            int hero5Star = 0, hero4Star = 0;
            for (UserHeroEntity hero : aHero) {
                mUser.getResources().addHero(hero);
                bonus.addAll(Arrays.asList((long) Bonus.BONUS_HERO, (long) hero.getId(), (long) hero.getHeroId()));
                Bonus.checkEventHero(mUser, hero.getStar(), ResHero.getHero(hero.getHeroId()).getHeroFaction());
                aHeroId.add(hero.getId());
                //
                hero5Star += hero.getStar() == 5 ? 1 : 0;
                hero4Star += hero.getStar() == 4 ? 1 : 0;
            }
            addResponse(getCommonVector(bonus));
            Actions.save(mUser.getUser(), "hero_shard", "summon", "heroKeys", aHeroKey.toString(), "heroIds", aHeroId.toString());
            //
            if (shardId == MaterialType.HERO_SS_L1.id) {
                mUser.getSummonCounter().setSsl1(numberSummon).update();
            } else if (shardId == MaterialType.HERO_SS_L2.id) {
                mUser.getSummonCounter().setSsl2(numberSummon).update();
            } else if (shardId == MaterialType.HERO_SHARD_GOD.id) {
                mUser.getSummonCounter().setShardGod(numberSummon).update();
            }
            //
            if (hero5Star > 0)
                EventMonitor.getInstance().addDropItem(mUser.getUser().getId(), EventType.GET_HERO_5STAR, hero5Star);
            if (hero4Star > 0)
                EventMonitor.getInstance().addDropItem(mUser.getUser().getId(), EventType.GET_HERO_4STAR, hero4Star);
        }
    }

    void summonArtifactShard(int materialId, int number) {
        if (number < 1) number = 1;
        MaterialType materialType = MaterialType.getArtifactShard(materialId);
        UserMaterialEntity uMaterial = mUser.getResources().getMaterial(materialType);
        int numberRequired = 0;
        SummonType summonType = SummonType.FRAGMENT_GREEN;
        switch (materialType) {
            case ARTIFACT_SHARD_ORANGE:
                summonType = SummonType.FRAGMENT_ORANGE;
                numberRequired = 50;
                break;
            case ARTIFACT_SHARD_RED_EXCLUSIVE:
                summonType = SummonType.FRAGMENT_RED_EXCLUSIVE;
                numberRequired = 50;
                break;
            case ARTIFACT_SHARD_RED:
                summonType = SummonType.FRAGMENT_RED;
                numberRequired = 50;
                break;
            case ARTIFACT_SHARD_GREEN:
                summonType = SummonType.FRAGMENT_GREEN;
                numberRequired = 30;
                break;
            case ARTIFACT_SHARD_PURPLE:
                summonType = SummonType.FRAGMENT_PURPLE;
                numberRequired = 20;
                break;
            case ARTIFACT_SHARD_ORANGE_EXCLUSIVE:
                summonType = SummonType.FRAGMENT_ORANGE_EXCLUSIVE;
                numberRequired = 50;
                break;
        }
        if (uMaterial.getNumber() < numberRequired * number || numberRequired == 0)
            addErrResponse(getLang(Lang.err_not_enough_material));
        else {
            List<Long> aLong = new ArrayList<>();
            for (int i = 0; i < number; i++) {
                ResArtifactEntity resArtifact = ResArtifact.getArtifact(CfgSummonRate.summon(summonType));
                UserArtifactEntity uArtifact = mUser.getResources().getArtifact(resArtifact.getId(), 1);
                if (uArtifact == null) {
                    addErrResponse();
                    return;
                }
                uArtifact.add(1);
                List<Long> aLongNew = Bonus.receiveListItem(mUser, "unlock_artifact",
                        Bonus.view(Bonus.BONUS_MATERIAL, uMaterial.getTypeId(), uMaterial.getMaterialId(), -numberRequired));
                if (aLongNew.isEmpty()) {
                    addErrResponse();
                    return;
                }
                if (dbAddArtifact(uArtifact)) {
                    aLong.addAll(Arrays.asList((long) Bonus.BONUS_MATERIAL, (long) MaterialType.TYPE_ARTIFACT_SHARD, (long) uMaterial.getMaterialId(), (long) uMaterial.getNumber(), (long) -numberRequired));
                    aLong.addAll(Arrays.asList((long) Bonus.BONUS_ARTIFACT, (long) uArtifact.getArtifactId(), (long) uArtifact.getStar(), (long) uArtifact.getNumber(), 1L));
                    Actions.logArtifact(user, "unlock_artifact", uArtifact, 1);
                } else {
                    uArtifact.add(-1);
                    Bonus.receiveListItem(mUser, "unlock_artifact_return", Bonus.view(Bonus.BONUS_MATERIAL, uMaterial.getTypeId(), uMaterial.getMaterialId(), numberRequired));
                    break;
                }
            }
            if (aLong.isEmpty()) addErrResponse();
            else addResponse(getCommonVector(aLong));
        }
    }

    private void listArtifact() {
        Pbmethod.CommonVector.Builder builder = Pbmethod.CommonVector.newBuilder();
        mUser.getResources().artifacts.forEach(artifact -> builder.addALong(artifact.getArtifactId()).addALong(artifact.getStar())
                .addALong(artifact.getNumber()).addALong(artifact.getNumberUsing()));
        addResponse(builder.build());
    }

    private void listItem() {
        Pbmethod.CommonVector.Builder builder = Pbmethod.CommonVector.newBuilder();
        mUser.getResources().items.forEach(item -> builder.addALong(item.getItemId()).addALong(item.getNumber()).addALong(item.getNumberUsing()));
        addResponse(builder.build());
    }

    private void listMaterial() {
        Pbmethod.CommonVector.Builder builder = Pbmethod.CommonVector.newBuilder();
        mUser.getResources().getMaterials().forEach(material -> {
            builder.addALong(material.getTypeId()).addALong(material.getMaterialId()).addALong(material.getNumber());
        });
        addResponse(builder.build());
    }

    private void forgeItem() {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int itemId = aLong.get(0).intValue(), number = aLong.get(1).intValue();
        if (number <= 0) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }
        if (number > 100) {
            addErrResponse(getLang(Lang.item_forge_err1));
            return;
        }
        ResItemEntity resItem = ResItem.getItem(itemId);

        UserItemEntity sourceItem = mUser.getResources().getItem(resItem.getForgeMaterial());
        if (sourceItem == null || sourceItem.getNumber() < number * resItem.getMaterialNumber()) {
            addErrResponse(getLang(Lang.err_not_enough_material));
            return;
        }

        int goldRequired = number * resItem.getForgeCost();
        if (mUser.getUser().getGold() < goldRequired || goldRequired < 0) {
            addErrResponse(getLang(Lang.err_not_enough_gold));
            return;
        }
        List<Long> aBonus = Bonus.view(Bonus.BONUS_ITEM, sourceItem.getItemId(), -number * resItem.getMaterialNumber());
        aBonus.addAll(Bonus.view(Bonus.BONUS_ITEM, itemId, number));
        aBonus.addAll(Bonus.view(Bonus.BONUS_GOLD, -goldRequired));

        List<Long> aResult = Bonus.receiveListItem(mUser, "forge_item", aBonus);
        if (aResult.isEmpty()) {
            addErrResponse();
            return;
        }
        addResponse(CommonProto.getCommonVectorProto(aResult, null));
        CfgDailyQuest.addQuest(mUser, QuestType.BLACKSMITH, number);
        EventMonitor.getInstance().addDropItem(user.getId(), EventType.FORGE_ITEM, number);
    }
    //endregion

    //region Logic
    int getHeroKey(int shardId) {
        if (shardId >= 40001 && shardId <= 40015) {
            return CfgSummonRate.summon(SummonType.get(42 + shardId - 40001), mUser);
        }
        SummonType summonType = null;
        switch (MaterialType.getHeroShard(shardId)) {
            case HERO_SHARD_3:
                summonType = SummonType.HERO_STAR3;
                break;
            case HERO_SHARD_4:
                summonType = SummonType.HERO_STAR4;
                break;
            case HERO_SHARD_4SHADOW:
                summonType = SummonType.HERO_STAR4_SHADOW;
                break;
            case HERO_SHARD_4ABYSS:
                summonType = SummonType.HERO_STAR4_ABYSS;
                break;
            case HERO_SHARD_4FORTRESS:
                summonType = SummonType.HERO_STAR4_FORTRESS;
                break;
            case HERO_SHARD_4FOREST:
                summonType = SummonType.HERO_STAR4_FOREST;
                break;
            case HERO_SHARD_4DARK:
                summonType = SummonType.HERO_STAR4_DARK;
                break;
            case HERO_SHARD_4LIGHT:
                summonType = SummonType.HERO_STAR4_LIGHT;
                break;
            case HERO_SHARD_5:
                summonType = SummonType.HERO_STAR5;
                break;
            case HERO_SHARD_5SHADOW:
                summonType = SummonType.HERO_STAR5_SHADOW;
                break;
            case HERO_SHARD_5ABYSS:
                summonType = SummonType.HERO_STAR5_ABYSS;
                break;
            case HERO_SHARD_5FORTRESS:
                summonType = SummonType.HERO_STAR5_FORTRESS;
                break;
            case HERO_SHARD_5FOREST:
                summonType = SummonType.HERO_STAR5_FOREST;
                break;
            case HERO_SHARD_5DARK:
                summonType = SummonType.HERO_STAR5_DARK;
                break;
            case HERO_SHARD_5LIGHT:
                summonType = SummonType.HERO_STAR5_LIGHT;
                break;
            case HERO_SHARD_GOD:
                summonType = SummonType.HERO_GOD;
                break;
        }
        if (summonType != null) return CfgSummonRate.summon(summonType);
        return new Random().nextInt(20) + 1;
    }
    //endregion

    //region Database
    private boolean dbAddArtifact(UserArtifactEntity uArtifact) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            session.unwrap(Session.class).update(uArtifact);
            session.getTransaction().commit();
            return true;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return false;
    }

    private boolean dbUpgradeArtifact(List<String> aSql) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            for (String sql : aSql)
                session.createNativeQuery(sql).executeUpdate();
            session.getTransaction().commit();
            return true;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return false;
    }

    private List<UserHeroEntity> dbSummonHero(List<Integer> aHeroKey) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            List<UserHeroEntity> aHero = new ArrayList<>();
            session.getTransaction().begin();
            for (Integer heroKey : aHeroKey) {
                UserHeroEntity uHero = new UserHeroEntity(user.getId(), ResHero.getHero(heroKey));
                session.persist(uHero);
                aHero.add(uHero);
            }
            session.getTransaction().commit();
            return aHero;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return null;
    }
    //endregion

}
