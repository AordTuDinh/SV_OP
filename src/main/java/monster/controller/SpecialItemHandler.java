package monster.controller;

import com.google.gson.JsonArray;
import grep.database.DBJPA;
import grep.helper.GsonUtil;
import grep.log.Logs;
import monster.config.CfgChallenge;
import monster.config.CfgHero;
import monster.config.CfgSpecialItem;
import monster.config.lang.Lang;
import monster.config.penum.ChallengeType;
import monster.dao.mapping.UserHeroEntity;
import monster.dao.mapping.main.ResHeroEntity;
import monster.protocol.CommonProto;
import monster.service.resource.ResHero;
import monster.service.user.Actions;
import monster.service.user.Bonus;
import protocol.Pbmethod;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;


/**
 * Hero special item
 */
public class SpecialItemHandler extends AHandler {
    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(SPECIAL_ITEM_UNLOCK, SPECIAL_ITEM_ENHANCE, SPECIAL_ITEM_UPGRADE, SPECIAL_ITEM_INFO, SPECIAL_ITEM_REUP);
        actions.forEach(action -> mHandler.put(action, this));
    }

    @Override
    public AHandler newInstance() {
        return new SpecialItemHandler();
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
                case SPECIAL_ITEM_UNLOCK:
                    unlock();
                    break;
                case SPECIAL_ITEM_ENHANCE:
                    enhance();
                    break;
                case SPECIAL_ITEM_UPGRADE:
                    upgrade();
                    break;
                case SPECIAL_ITEM_INFO:
                    info();
                    break;
                case SPECIAL_ITEM_REUP:
                    reup();
                    break;
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    //region Handle service
    void unlock() {
        //Declare
        int heroId = (int) CommonProto.parseCommonVector(requestData).getALong(0);
        UserHeroEntity uHero = mUser.getResources().getHero(heroId);
        ResHeroEntity resHero = ResHero.getHero(uHero.getHeroId());

        //Check level 140
        if (uHero == null || uHero.getLevel() < 140) {
            addErrResponse(getLang(Lang.special_item_required1, "140"));
            return;
        }

        //Not unlocked
        if (!isLocked(uHero)) {
            addErrResponse();
            return;
        }

        //Check lính chì
        if (CfgHero.isLinhChi(uHero.getHeroId())) {
            addErrResponse(getLang(Lang.hero_tin_soldier));
            return;
        }

        //Check rank
        if (resHero.getRank() < 5) {
            addErrResponse(getLang(Lang.special_item_required2, "S"));
            return;
        }

        //Lưu db
        if (!dbUpdateSpecialItem(uHero, CfgSpecialItem.getDefaultSpecialItem())) {
            addErrResponse();
            return;
        }

        //Unlock
        uHero.setSpecialItem(CfgSpecialItem.getDefaultSpecialItem());

        //Notify
        List<Long> notify = new ArrayList<>();
        for (int i = 0; i <= 1; i++) {
            notify.add(isNotify(uHero, i, true));
            notify.add(isNotify(uHero, i, false));
        }

        //Client
        addResponse(CfgSpecialItem.getAllInfoForClient(uHero)
                .addAVector(Pbmethod.CommonVector.newBuilder().addAllALong(notify))
                .addAVector(CfgSpecialItem.getMaxEnhanceUpgrade()).build());
        uHero.calculatePointHero(mUser);

        //
        Actions.save(user, "special_item", "unlock", "id", uHero.getId(), "heroId", uHero.getHeroId(),
                "special_item", uHero.getSpecialItem());
    }

    /**
     * id : heroId
     * hero_id : heroKey
     */
    void info() {
        //Declare
        int heroId = (int) CommonProto.parseCommonVector(requestData).getALong(0);
        UserHeroEntity uHero = mUser.getResources().getHero(heroId);

        //Check null
        if (uHero == null) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }

        //Not unlocked
        if (isLocked(uHero)) {
            addResponse(Pbmethod.ListCommonVector.newBuilder().addAVector(Pbmethod.CommonVector.newBuilder().addALong(0)).build());
            return;
        }

        //Notify
        List<Long> notify = new ArrayList<>();
        for (int i = 0; i <= 1; i++) {
            notify.add(isNotify(uHero, i, true));
            notify.add(isNotify(uHero, i, false));
        }

        //Unlocked
        addResponse(CfgSpecialItem.getAllInfoForClient(uHero)
                .addAVector(Pbmethod.CommonVector.newBuilder().addAllALong(notify))
                .addAVector(CfgSpecialItem.getMaxEnhanceUpgrade()).build());

//        //Event
//        CfgSpecialItem.loadEventLevel5(mUser,heroId);
    }

    void enhance() {
        //Declare
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int heroId = aLong.get(0).intValue();
        int typeSpecialItem = aLong.get(1).intValue();
        UserHeroEntity uHero = mUser.getResources().getHero(heroId);
        int levelEnhance = uHero.getLevelEnhance()[typeSpecialItem];
        List<Long> lock = CfgSpecialItem.getLock(uHero, typeSpecialItem);
        //Check null
        if (uHero == null || uHero.getSpecialsInt() == null || lock == null) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }

        //Check max
        if (levelEnhance >= CfgSpecialItem.getMaxEnhance()) {
            addErrResponse(getLang(Lang.err_max_level));
            return;
        }

        //Check lock max
        if (levelEnhance == lock.get(1) && uHero.getLevel() == lock.get(0)) {
            addErrResponse(getLang(Lang.err_max_level));
            return;
        }

        if (levelEnhance == lock.get(1)) {
            addErrResponse(getLang(Lang.special_item_lock1, lock.get(0)));
            return;
        }

        //Check fee
        JsonArray arrConvertPrice = GsonUtil.parseFromListLong(CfgSpecialItem.getEnhancePrice(uHero, typeSpecialItem));
        if (!mUser.checkPrice(this, arrConvertPrice)) return;

        //Trừ nguyên liệu
        List<Long> aBonus = Bonus.receiveListItem(mUser, arrConvertPrice, "enhance_special");

        //Check null
        if (aBonus.isEmpty()) {
            addErrResponse();
            return;
        }

        //Update db
        if (!dbUpdateSpecialItem(uHero, uHero.getNext(typeSpecialItem, true))) {
            //Trả lại nguyên liệu
            arrConvertPrice = GsonUtil.parseFromListLong(CfgSpecialItem.getEnhancePrice(uHero, typeSpecialItem));
            Bonus.receiveListItem(mUser, arrConvertPrice, "enhance_failed");

            addErrResponse();
            return;
        }

        //Enhance - Cường hóa
        uHero.setNext(typeSpecialItem, true);

        //Notify
        List<Long> notify = new ArrayList<>();
        for (int i = 0; i <= 1; i++) {
            notify.add(isNotify(uHero, i, true));
            notify.add(isNotify(uHero, i, false));
        }

        //Client
        addResponse(CfgSpecialItem.getNextFeeForClient(uHero, typeSpecialItem, true)
                .addAVector(Pbmethod.CommonVector.newBuilder().addAllALong(CfgSpecialItem.getNextInfo(uHero, typeSpecialItem, true)))
                .addAVector(Pbmethod.CommonVector.newBuilder().addAllALong(aBonus))
                .addAVector(Pbmethod.CommonVector.newBuilder().addAllALong(notify)).build());

        //Recalculate
        uHero.calculatePointHero(mUser);

        //
        Actions.save(user, "special_item", "enhance", "id", uHero.getId(), "heroId", uHero.getHeroId(),
                "item", uHero.getSpecialItem(), "lock_level", lock.get(0), "lock_enhance", lock.get(1));

        //Thành tựu
        for (int i = 0; i <= 1; i++) {
            if (uHero.getLevelEnhance()[i] > levelEnhance) {
                CfgChallenge.updateIfBetterChallenge(mUser, ChallengeType.GET_SPECIAL_ITEM_LEVEL, uHero.getLevelEnhance()[i]);
            }
        }

        //Event
        CfgSpecialItem.loadEventLevel5(mUser, heroId);
    }

    void upgrade() {
        //Declare
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int heroId = aLong.get(0).intValue();
        int typeSpecialItem = aLong.get(1).intValue();
        UserHeroEntity uHero = mUser.getResources().getHero(heroId);
        int tierUpgrade = uHero.getTierUpgrade()[typeSpecialItem];
        List<Long> upgradePrice = CfgSpecialItem.getUpgradePrice(uHero, typeSpecialItem);
        List<Long> lock = CfgSpecialItem.getLock(uHero, typeSpecialItem);

        //Check null
        if (uHero == null || uHero.getSpecialsInt() == null) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }

        //Check max
        if (tierUpgrade >= CfgSpecialItem.getMaxUpgrade()) {
            addErrResponse(getLang(Lang.special_item_max_tier));
            return;
        }

        if (tierUpgrade == lock.get(3)) {
            addErrResponse(getLang(Lang.special_item_lock2, lock.get(2)));
            return;
        }

        //Check fee
        JsonArray arrConvertPrice = GsonUtil.parseFromListLong(upgradePrice);
        if (!mUser.checkPrice(this, arrConvertPrice)) return;

        //Trừ nguyên liệu
        List<Long> aBonus = Bonus.receiveListItem(mUser, arrConvertPrice, "upgrade_special");

        //Check null
        if (aBonus.isEmpty()) {
            addErrResponse();
            return;
        }

        //Update db
        if (!dbUpdateSpecialItem(uHero, uHero.getNext(typeSpecialItem, false))) {
            //Trả lại nguyên liệu
            arrConvertPrice = GsonUtil.parseFromListLong(upgradePrice);
            Bonus.receiveListItem(mUser, arrConvertPrice, "upgrade_failed");

            addErrResponse();
            return;
        }

        //Upgrade - Nâng phẩm
        uHero.setNext(typeSpecialItem, false);

        //Notify
        List<Long> notify = new ArrayList<>();
        for (int i = 0; i <= 1; i++) {
            notify.add(isNotify(uHero, i, true));
            notify.add(isNotify(uHero, i, false));
        }

        //Client
        addResponse(CfgSpecialItem.getNextFeeForClient(uHero, typeSpecialItem, false)
                .addAVector(Pbmethod.CommonVector.newBuilder().addAllALong(CfgSpecialItem.getNextInfo(uHero, typeSpecialItem, false)))
                .addAVector(Pbmethod.CommonVector.newBuilder().addAllALong(aBonus))
                .addAVector(Pbmethod.CommonVector.newBuilder().addAllALong(notify)).build());

        //Recalculate
        uHero.calculatePointHero(mUser);

        //
        Actions.save(user, "special_item", "upgrade", "id", uHero.getId(), "heroId", uHero.getHeroId(),
                "item", uHero.getSpecialItem(), "lock_enhance", lock.get(2), "lock_tier", lock.get(3));

        //Thành tựu
        for (int i = 0; i <= 1; i++) {
            if (uHero.getTierUpgrade()[i] > tierUpgrade) {
                CfgChallenge.updateIfBetterChallenge(mUser, ChallengeType.GET_SPECIAL_ITEM_TIER, uHero.getTierUpgrade()[i]);
            }
        }
    }

    void reup() {
        //Declare
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int heroId = aLong.get(0).intValue();
        int typeSpecialItem = aLong.get(1).intValue();
        //boolean isReceive = aLong.get(2).intValue() == 1;
        UserHeroEntity uHero = mUser.getResources().getHero(heroId);

        //Check null
        if (uHero == null || uHero.getSpecialsInt() == null) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }
//        JsonArray arrConvertPrice = GsonUtil.parseFromListLong(CfgSpecialItem.getBonusReupFee(uHero));
//        if (mUser.checkPrice(this, arrConvertPrice)) {
//            if (!isReceive) {
//                addResponse(CfgSpecialItem.getPreviewReupForClient(uHero, typeSpecialItem).build());
//            } else {
//                List<Long> aBonus = Bonus.receiveListItem(mUser, arrConvertPrice, "reup_special");
//                if (aBonus.isEmpty()) {
//                    addErrResponse();
//                    return;
//                }
//                if (!dbUpdateSpecialItem(uHero, uHero.getSpecialItem())) {
//                    addErrResponse();
//                    return;
//                }
//                uHero.setNewSpecialItem(typeSpecialItem);
//                //Notify
//                List<Long> notify = new ArrayList<>();
//                for (int i = 0; i <= 1; i++) notify.add(isNotify(uHero, i));
//
//                addResponse(CfgSpecialItem.getAllInfoForClient(uHero)
//                        .addAVector(Pbmethod.CommonVector.newBuilder().addAllALong(aBonus).build())
//                        .addAVector(Pbmethod.CommonVector.newBuilder().addAllALong(notify).build()).build());
//                uHero.calculatePointHero(mUser);
//                Actions.save(user, "special_item", "reup", "id", uHero.getId(), "heroId", uHero.getHeroId(),
//                        "special_item", uHero.getSpecialItem());
//            }
//        }
//        //Check reup
//        if ("[1,1,1,1]".equals(uHero.getSpecialItem()) || "[1,1,0,0]".equals(uHero.getSpecialItem()) || "[0,0,1,1]".equals(uHero.getSpecialItem())) {
//            addErrResponse("Không có gì để hoàn trả");
//            return;
//        }

        //Check nguyên liệu
        List<Long> usedMaterial = CfgSpecialItem.getBonusUsedMaterial(uHero, typeSpecialItem);
        if (usedMaterial.isEmpty()) {
            addErrResponse();
            return;
        }

        //Reup
        uHero.setNewSpecialItem(typeSpecialItem);

        //Update db
        if (!dbUpdateSpecialItem(uHero, uHero.getSpecialItem())) {
            addErrResponse();
            return;
        }

        //Notify
        List<Long> notify = new ArrayList<>();
        for (int i = 0; i <= 1; i++) {
            notify.add(isNotify(uHero, i, true));
            notify.add(isNotify(uHero, i, false));
        }

        //Client
        addResponse(CfgSpecialItem.getAllInfoForClient(uHero)
                .addAVector(Pbmethod.CommonVector.newBuilder().addAllALong(usedMaterial))
                .addAVector(Pbmethod.CommonVector.newBuilder().addAllALong(Bonus.receiveListItem(mUser, "reup_special", usedMaterial)))
                .addAVector(Pbmethod.CommonVector.newBuilder().addAllALong(notify))
                .addAVector(CfgSpecialItem.getMaxEnhanceUpgrade()).build());

        //Recalculate
        uHero.calculatePointHero(mUser);

        //
        Actions.save(user, "special_item", "reup", "id", uHero.getId(), "heroId", uHero.getHeroId(),
                "special_item", uHero.getSpecialItem());
    }
    //endregion

    //region Logic
    private boolean isLocked(UserHeroEntity uHero) {
        List<Integer> aInt = GsonUtil.strToListInt(uHero.getSpecialItem());
        for (Integer num : aInt) {
            if (num == 0) return true;
        }
        return false;
    }

    private long isNotify(UserHeroEntity uHero, int typeSpecialItem, boolean isEnhance) {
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
        if (mUser.checkPrice(this, arrConvertPrice, true)) return 1;
        else return 0;
    }

    //endregion

    //region Database
    boolean dbUpdateSpecialItem(UserHeroEntity uHero, String specialItem) {
        return DBJPA.update("user_hero", Arrays.asList("special_item", specialItem), Arrays.asList("user_id", user.getId(), "id", uHero.getId()));
    }
    //endregion
}
