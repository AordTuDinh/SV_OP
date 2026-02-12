package monster.object;

import com.google.gson.JsonArray;
import grep.database.DBJPA;
import grep.helper.GsonUtil;
import lombok.Data;
import monster.config.CfgDailyQuest;
import monster.config.CfgHero;
import monster.config.CfgHeroExpert;
import monster.config.CfgSpecialItem;
import monster.config.lang.Lang;
import monster.config.penum.MaterialType;
import monster.config.penum.Quest2Type;
import monster.controller.AHandler;
import monster.dao.mapping.UserHeroEntity;
import monster.protocol.CommonProto;
import monster.service.user.Actions;
import monster.service.user.Bonus;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Data
public class UserSync {

    public synchronized void heroLevelUp(AHandler handler, byte[] requestData) {
        MyUser mUser = handler.getMUser();
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int idHero = aLong.get(0).intValue();
        int numberLevelUp = aLong.size() > 1 ? aLong.get(1).intValue() : 1;
        UserHeroEntity uHero = mUser.getResources().getHero(idHero);
        if (uHero == null || uHero.getLevel() == 0) {
            handler.addErrResponse(handler.getLang(Lang.hero_not_own));
            return;
        }
        if (CfgHero.isLinhChi(uHero.getHeroId())) {
            handler.addErrResponse(handler.getLang(Lang.hero_tin_soldier));
            return;
        }
        int maxLevel = CfgHero.getMaxLevel(uHero);
        if (uHero.getLevel() >= maxLevel) {
            handler.addErrResponse(handler.getLang(Lang.hero_max_level));
            return;
        }
        if (numberLevelUp + uHero.getLevel() >= maxLevel)
            numberLevelUp = maxLevel - uHero.getLevel();
        int gold = 0, spirit = 0;
        for (int i = 0; i < numberLevelUp; i++) {
            gold += CfgHero.config.levelGolds.get(uHero.getLevel() + i);
            spirit += CfgHero.config.levelSpirits.get(uHero.getLevel() + i);
        }
        List<Long> aBonus = Bonus.view(Bonus.BONUS_GOLD, -gold);
        aBonus.addAll(Bonus.viewMaterial(MaterialType.SPIRIT, -spirit));

        String msg = Bonus.checkMoney(mUser, aBonus);
        if (msg != null) {
            handler.addErrResponse(msg);
        } else {
            List<Long> aResult = Bonus.receiveListItem(mUser, "hero_level_up", aBonus);
            if (aResult.isEmpty()) {
                handler.addErrResponse();
            } else if (DBJPA.updateNumber("user_hero", Arrays.asList("level", numberLevelUp), Arrays.asList("id", idHero))) {
                uHero.setLevel(uHero.getLevel() + numberLevelUp);
                uHero.calculatePointHero(mUser);
                handler.addResponse(CommonProto.getCommonVectorProto(aResult, null));
                Actions.save(mUser.getUser(), "hero", "level", "id", uHero.getId(), "key", uHero.getHeroId(), "level", uHero.getLevel());
                CfgDailyQuest.checkQuest2NotifyComplete(mUser, Quest2Type.HERO_LEVEL);
                CfgHeroExpert.checkUpdateLevel(mUser, uHero.getHeroId(), uHero.getLevel());
            } else {
                handler.addErrResponse();
                aBonus = Bonus.view(Bonus.BONUS_GOLD, gold);
                aBonus.addAll(Bonus.viewMaterial(MaterialType.SPIRIT, spirit));
                Bonus.receiveListItem(mUser, "hero_level_up", aBonus);
            }
        }
    }

    public synchronized void heroLevelUpNew(AHandler handler, byte[] requestData) {
        MyUser mUser = handler.getMUser();
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int idHero = aLong.get(0).intValue();
        int numberLevelUp = aLong.size() > 1 ? aLong.get(1).intValue() : 1;
        UserHeroEntity uHero = mUser.getResources().getHero(idHero);
        if (uHero == null || uHero.getLevel() == 0) {
            handler.addErrResponse(handler.getLang(Lang.hero_not_own));
            return;
        }
        if (CfgHero.isLinhChi(uHero.getHeroId())) {
            handler.addErrResponse(handler.getLang(Lang.hero_tin_soldier));
            return;
        }
        int maxLevel = CfgHero.getMaxLevel(uHero);
        if (uHero.getLevel() >= maxLevel) {
            handler.addErrResponse(handler.getLang(Lang.hero_max_level));
            return;
        }
        if (numberLevelUp + uHero.getLevel() >= maxLevel)
            numberLevelUp = maxLevel - uHero.getLevel();
        int gold = 0, spirit = 0;
        for (int i = 0; i < numberLevelUp; i++) {
            gold += CfgHero.config.levelGolds.get(uHero.getLevel() + i);
            spirit += CfgHero.config.levelSpirits.get(uHero.getLevel() + i);
        }
        List<Long> aBonus = Bonus.view(Bonus.BONUS_GOLD, -gold);
        aBonus.addAll(Bonus.viewMaterial(MaterialType.SPIRIT, -spirit));

        String msg = Bonus.checkMoney(mUser, aBonus);
        if (msg != null) {
            handler.addErrResponse(msg);
        } else {
            List<Long> aResult = Bonus.receiveListItem(mUser, "hero_level_up", aBonus);
            if (aResult.isEmpty()) {
                handler.addErrResponse();
            } else if (DBJPA.updateNumber("user_hero", Arrays.asList("level", numberLevelUp), Arrays.asList("id", idHero))) {
                uHero.setLevel(uHero.getLevel() + numberLevelUp);
                uHero.calculatePointHero(mUser);
                //Notify special item
                List<Long> notify = new ArrayList<>();
                for (int i = 0; i <= 1; i++) {
                    notify.add(isNotify(uHero, i, true, handler));
                    notify.add(isNotify(uHero, i, false, handler));
                }
                aResult.addAll(notify);
                handler.addResponse(CommonProto.getCommonVectorProto(aResult, null));
                Actions.save(mUser.getUser(), "hero", "level", "id", uHero.getId(), "key", uHero.getHeroId(), "level", uHero.getLevel());
                CfgDailyQuest.checkQuest2NotifyComplete(mUser, Quest2Type.HERO_LEVEL);
                CfgHeroExpert.checkUpdateLevel(mUser, uHero.getHeroId(), uHero.getLevel());
            } else {
                handler.addErrResponse();
                aBonus = Bonus.view(Bonus.BONUS_GOLD, gold);
                aBonus.addAll(Bonus.viewMaterial(MaterialType.SPIRIT, spirit));
                Bonus.receiveListItem(mUser, "hero_level_up", aBonus);
            }
        }
    }

    private long isNotify(UserHeroEntity uHero, int typeSpecialItem, boolean isEnhance, AHandler handler) {
        MyUser mUser = handler.getMUser();
        JsonArray arrConvertPrice;
        List<Long> lock = CfgSpecialItem.getLock(uHero, typeSpecialItem);
        if (isEnhance) {
            if (uHero.getLevelEnhance()[typeSpecialItem] == CfgSpecialItem.getMaxEnhance()) return 0; // Nếu max
            if (uHero.getLevelEnhance()[typeSpecialItem] == lock.get(1)) return 0; // Nếu max theo lock
            arrConvertPrice = GsonUtil.parseFromListLong(CfgSpecialItem.getEnhancePrice(uHero, typeSpecialItem));
        } else {
            if (uHero.getTierUpgrade()[typeSpecialItem] == CfgSpecialItem.getMaxUpgrade()) return 0; // Nếu max
            if (uHero.getTierUpgrade()[typeSpecialItem] == lock.get(3)) {
                return 0; // Nếu max theo lock
            }
            arrConvertPrice = GsonUtil.parseFromListLong(CfgSpecialItem.getUpgradePrice(uHero, typeSpecialItem));
        }
        if (mUser.checkPrice(handler, arrConvertPrice, true)) return 1;
        else return 0;
    }
}
