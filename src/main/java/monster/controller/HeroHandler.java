package monster.controller;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonPrimitive;
import grep.database.DBJPA;
import grep.helper.*;
import grep.log.Logs;
import monster.config.*;
import monster.config.lang.Lang;
import monster.config.penum.*;
import monster.dao.mapping.*;
import monster.dao.mapping.main.ResHeroEntity;
import monster.dao.mapping.main.ResHeroLinkEntity;
import monster.dao.mapping.main.ResItemEntity;
import monster.object.BattleTeam;
import monster.protocol.CommonProto;
import monster.service.Services;
import monster.service.battle.common.config.HeroType;
import monster.service.battle.common.entity.HeroInfoEntity;
import monster.service.battle.dependence.IMath;
import monster.service.monitor.EventMonitor;
import monster.service.resource.ResArtifact;
import monster.service.resource.ResHero;
import monster.service.resource.ResItem;
import monster.service.user.Actions;
import monster.service.user.Bonus;
import monster.service.user.UserTeam;
import monster.task.dbcache.HeroStarCache;
import net.sf.json.JSONArray;
import protocol.Pbmethod;

import javax.persistence.EntityManager;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Các service liên quan tới màn hình trang bị hero
 */
public class HeroHandler extends AHandler {
    private enum TypeItem {Preview, Receive}

    private String timeOpenE = "2021-10-15 10:00:00";

    @Override
    public AHandler newInstance() {
        return new HeroHandler();
    }

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(HERO_LIST, HERO_EQUIP_ITEM, HERO_EQUIP_ARTIFACT, HERO_EQUIP_AUTO, HERO_LEVEL_UP, HERO_LEVEL_UP_NEW, HERO_TIER_UP, HERO_AWAKEN,
                HERO_UPDATE_INFO, HERO_REMOVE_ITEM, HERO_ALTAR, HERO_BUY_SLOT, HERO_ALTAR_PREVIEW, HERO_POINT_TIER_UP, HERO_LOCK_UNLOCK,
                HERO_REPLACE, HERO_DECAY, HERO_CHOOSE_ESKILL, REUP_HERO, REUP_HERO_PREVIEW, ENABLE_OPEN_E, HERO_UNLOCK_ALL);
        actions.forEach(action -> mHandler.put(action, this));
    }

    @Override
    public void handle(Pbmethod.ResponseData.Builder response, String session, int actionId, byte[] requestData) {
        super.handle(response, session, actionId, requestData);
        if (!validateSession(session)) {
            if (actionId != 249) {
                addResponse(LOGIN_REQUIRE, null);
                return;
            }
        }
        checkTimeMonitor("s");
        if (actionId == HERO_DECAY) { // || actionId == HERO_REPLACE
            addPopupResponse(getLang(Lang.user_function_not_open));
            return;
        }
        try {
            switch (actionId) {
                case HERO_LIST:
                    heroList();
                    break;
                case HERO_EQUIP_ITEM:
                    equipItem();
                    break;
                case HERO_EQUIP_ARTIFACT:
                    equipArtifact();
                    break;
                case HERO_EQUIP_AUTO:
                    equipAuto();
                    break;
                case HERO_LEVEL_UP:
                    levelUp();
                    break;
                case HERO_LEVEL_UP_NEW:
                    levelUpNew();
                    break;
                case HERO_TIER_UP:
                    tierUp();
                    break;
                case HERO_AWAKEN:
                    awaken();
                    break;
                case ENABLE_OPEN_E:
                    openE();
                    break;
                case HERO_UPDATE_INFO:
                    heroInfo();
                    break;
                case HERO_REMOVE_ITEM:
                    removeItem();
                    break;
                case HERO_ALTAR:
                    altar();
                    break;
                case HERO_ALTAR_PREVIEW:
                    altarPreview();
                    break;
                case HERO_BUY_SLOT:
                    buySlot();
                    break;
                case HERO_POINT_TIER_UP:
                    pointAfterTierUp();
                    break;
                case HERO_LOCK_UNLOCK:
                    changeLockStatus();
                    break;
                case HERO_REPLACE:
                    replace();
                    break;
                case HERO_DECAY:
                    decay();
                    break;
                case HERO_CHOOSE_ESKILL:
                    chooseESkill();
                    break;
                case REUP_HERO:
                    ReupHero(TypeItem.Receive);
                    break;
                case REUP_HERO_PREVIEW:
                    ReupHero(TypeItem.Preview);
                    break;
                case HERO_UNLOCK_ALL:
                    unlockAll();
                    break;
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    //region Handle Service
    private void unlockAll() {
        int idHero = (int) CommonProto.parseCommonVector(requestData).getALong(0);
        UserHeroEntity uHero = mUser.getResources().getHero(idHero);
        if (uHero == null) {
            addErrResponse(getLang(Lang.hero_not_own));
            return;
        }
        int lock = uHero.getLocked();
        { // lock
            if (lock == 1) {
                if (DBJPA.update("user_hero", Arrays.asList("locked", 0), Arrays.asList("id", idHero, "user_id", user.getId()))) {
                    lock = 0;
                    uHero.setLocked(0);
                    Actions.save(user, "hero", "unlock_all", "id", idHero, "status", 0);
                }
            }
        }
        int lockedCrystal = uHero.getLockedCrystal();
        { // lock arena crystal
            if (uHero.getLockedCrystal() == 1) {
                if (DBJPA.update("user_hero", Arrays.asList("locked_crystal", 0), Arrays.asList("id", idHero, "user_id", user.getId()))) {
                    lockedCrystal = 0;
                    uHero.setLockedCrystal(0);
                    Actions.save(user, "hero", "unlock_all_crystal", "id", idHero, "status", 0);
                    //
                    UserArenaCrystalEntity userArena = CfgArenaCrystal.getArenaCrystal(user.getServer(), user.getId());
                    if (userArena != null) {
                        BattleTeam defTeam = userArena.getDefTeamEntity();
                        if (defTeam != null && defTeam.getAHero() != null) {
                            HeroInfoEntity[] aHeroInfo = defTeam.getAHero();
                            for (int i = 0; i < aHeroInfo.length; i++) {
                                if (aHeroInfo[i] != null && aHeroInfo[i].id == idHero) {
                                    aHeroInfo[i] = null;
                                    long power = Stream.of(aHeroInfo).filter(hero -> hero != null).mapToLong(hero -> IMath.getPower(hero.point)).sum();
                                    String strDefTeam = new Gson().toJson(defTeam);
                                    if (DBJPA.update("user_arena_crystal", Arrays.asList("def_team", strDefTeam, "power", power), Arrays.asList("user_id", user.getId()))) {
                                        userArena.setDefTeam(strDefTeam);
                                        userArena.setPower(power);
                                        UserTeam.saveOrUpdateUserTeam(mUser.getUser(), TeamType.ARENA_CRYSTAL_DEF, defTeam, 0);
                                    }
                                    break;
                                }
                            }
                        }
                    }
                }
            }
        }
        int lockedTrial = uHero.getLockedTrial();
        { // lock arena trial
            if (uHero.getLockedTrial() == 1) {
                if (DBJPA.update("user_hero", Arrays.asList("locked_trial", 0), Arrays.asList("id", idHero, "user_id", user.getId()))) {
                    lockedTrial = 0;
                    uHero.setLockedTrial(0);
                    Actions.save(user, "hero", "unlock_all_trial", "id", idHero, "status", 0);
                    //
                    UserArenaTrialEntity userArena = CfgArenaTrial.getArenaTrial(user.getServer(), user.getId());
                    if (userArena != null) {
                        BattleTeam defTeam = userArena.getDefTeamEntity();
                        if (defTeam != null && defTeam.getAHero() != null) {
                            HeroInfoEntity[] aHeroInfo = defTeam.getAHero();
                            for (int i = 0; i < aHeroInfo.length; i++) {
                                if (aHeroInfo[i] != null && aHeroInfo[i].id == idHero) {
                                    aHeroInfo[i] = null;
                                    long power = Stream.of(aHeroInfo).filter(hero -> hero != null).mapToLong(hero -> IMath.getPower(hero.point)).sum();
                                    String strDefTeam = new Gson().toJson(defTeam);
                                    if (DBJPA.update("user_arena_trial", Arrays.asList("def_team", strDefTeam, "power", power), Arrays.asList("user_id", user.getId()))) {
                                        userArena.setDefTeam(strDefTeam);
                                        userArena.setPower(power);
                                        UserTeam.saveOrUpdateUserTeam(mUser.getUser(), TeamType.ARENA_TRIAL_DEF, defTeam, 0);
                                    }
                                    break;
                                }
                            }
                        }
                    }
                }
            }
        }
        int lockedSwap = uHero.getLockedVodau();
        { // lock arena swap
            if (uHero.getLockedVodau() == 1) {
                if (DBJPA.update("user_hero", Arrays.asList("locked_vodau", 0), Arrays.asList("id", idHero, "user_id", user.getId()))) {
                    lockedSwap = 0;
                    uHero.setLockedVodau(0);
                    Actions.save(user, "hero", "unlock_all_swap", "id", idHero, "status", 0);
                    //
                    UserArenaSwapEntity userArena = CfgArenaSwap.getArenaSwap(user.getServer(), user.getId());
                    if (userArena != null) {
                        BattleTeam defTeam = userArena.getDefTeamEntity();
                        if (defTeam != null && defTeam.getAHero() != null) {
                            HeroInfoEntity[] aHeroInfo = defTeam.getAHero();
                            for (int i = 0; i < aHeroInfo.length; i++) {
                                if (aHeroInfo[i] != null && aHeroInfo[i].id == idHero) {
                                    aHeroInfo[i] = null;
                                    long power = Stream.of(aHeroInfo).filter(hero -> hero != null).mapToLong(hero -> IMath.getPower(hero.point)).sum();
                                    String strDefTeam = new Gson().toJson(defTeam);
                                    if (DBJPA.update("user_arena_swap", Arrays.asList("def_team", strDefTeam, "power", power), Arrays.asList("user_id", user.getId()))) {
                                        userArena.setDefTeam(strDefTeam);
                                        userArena.setPower(power);
                                        UserTeam.saveOrUpdateUserTeam(mUser.getUser(), TeamType.ARENA_SWAP_DEF, defTeam, 0);
                                    }
                                    break;
                                }
                            }
                        }
                    }
                }
            }
        }
        addResponse(getCommonVector(lock, lockedCrystal, lockedTrial, lockedSwap));
    }

    private void chooseESkill() {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int idHero = aLong.get(0).intValue(), eIndex = aLong.get(1).intValue() - 1, skillIndex = aLong.get(2).intValue();

        UserHeroEntity uHero = mUser.getResources().getHero(idHero);
        if (uHero == null) {
            addErrResponse(getLang(Lang.hero_not_own));
            return;
        }

        if (eIndex < 0 || eIndex >= uHero.getStar() - 10 || skillIndex < 0) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }

        List<Integer> skills = uHero.getListSkills();
        skills.set(eIndex, skillIndex);
        if (uHero.update("skills", skills.toString())) {
            uHero.setSkills(skills.toString());
            uHero.calculatePointHero(mUser);
            addResponse(null);
        } else addErrResponse();
    }

    /**
     * Đổi tướng 10 sao sang con khác
     * - tướng nguồn là 10 sao
     * - đủ đá chuyển tướng
     * - cùng hệ
     * - tướng đích được lên 10 sao
     * - đủ số lượng, không bị lock
     * - trả lại tài nguyên và đồ
     */
    private void replace() {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        UserHeroEntity replaceHero = mUser.getResources().getHero(aLong.get(0).intValue());
        if (replaceHero.isLocked()) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }

        if (CfgHero.isLinhChi(replaceHero.getHeroId())) {
            addErrResponse(getLang(Lang.hero_tin_soldier));
            return;
        }

        if (replaceHero.getStar() < 10) { // Tướng nguồn 10 sao
            addErrResponse(getLang(Lang.hero_replace_err1));
            return;
        }

        UserMaterialEntity userMaterial = mUser.getResources().getMaterial(MaterialType.REPLACE_STONE);
        if (userMaterial == null || userMaterial.getNumber() < CfgHero.getFeeReplaceHero(replaceHero)) { // Đủ nguyên liệu chuyển tướng
            addErrResponse(getLang(Lang.err_not_enough_material));
            return;
        }

        // Cùng hệ
        UserHeroEntity uHero = mUser.getResources().getHero(aLong.get(1).intValue());
        ResHeroEntity resHero = ResHero.getHero(uHero.getHeroId());
        if (resHero.getHeroFaction() != ResHero.getHero(replaceHero.getHeroId()).getHeroFaction()) {
            addErrResponse(getLang(Lang.hero_replace_err2));
            return;
        }

        // chỉ được chuyển tướng có void sang tướng có void khác
        if (replaceHero.isVoidUpgraded()) { // tướng nguồn đã upgrade void
            if (ResHero.getHero(resHero.getHeroId10Star()).getVoidEnable() != 1) { // tướng đích chưa được vào void
                addErrResponse(getLang(Lang.void_replace_hero_err));
                return;
            }
        }

        // Có khả năng lên trên 10 sao không
        ResHeroEntity resHero10 = ResHero.getHero(resHero.getHeroId10Star());
        if (resHero.getRank() <= 4 || resHero10 == null) { //  || resHero10.getRelease() == 0
            addErrResponse(getLang(Lang.hero_replace_err3));
            return;
        }

        //Tướng lắp ở nột thất thuyền ko được đổi
        List<UserInteriorHeroEntity> aUIHero = mUser.getCache().getUIHero(this, mUser);
        for (UserInteriorHeroEntity uIHero : aUIHero) {
            if (uIHero.getHeroId() == uHero.getId() || uIHero.getHeroId() == replaceHero.getId()) {
                addErrResponse(getLang(Lang.hero_altar_err5));
                return;
            }
        }

        // Đủ số lượng để chuyển và không bị lock
//        int numberRequired = Arrays.asList(5, 6, 7, 7, 8, 9).get(replaceHero.getStar() - 10);
        CfgHero.AwakenObject aDecay = CfgHero.config.mDecay.get(replaceHero.getStar());
        int numberRequired = aDecay.sameHero;
        List<UserHeroEntity> aUsedHero = new ArrayList<>();
        for (int i = 1; i < aLong.size(); i++) {
            UserHeroEntity tmpHero = mUser.getResources().getHero(aLong.get(i).intValue());
            if (tmpHero != null && tmpHero.getStar() == 5 && !tmpHero.isLocked()) {
                aUsedHero.add(tmpHero);
            }
        }
        if (aUsedHero.size() != numberRequired) {
            addErrResponse(getLang(Lang.hero_replace_err4));
            return;
        }

        // Trả lại tài nguyên
        List<Long> aBonus = Bonus.receiveListItem(mUser, "replace_hero", Bonus.viewMaterial(MaterialType.REPLACE_STONE, -CfgHero.getFeeReplaceHero(replaceHero)));
        if (aBonus.isEmpty()) {
            addErrResponse();
            return;
        }
        List<Long> returnResource = CfgHero.getSacrificeBonus(aUsedHero);
        aBonus.addAll(Bonus.receiveListItem(mUser, "replace_hero", CfgSpecialItem.getBonusUsedMaterial(replaceHero)));
        if (dbReplace(replaceHero, aUsedHero, resHero10.getId())) {
            int oldKey = replaceHero.getHeroId();
            replaceHero.setHeroId(resHero10.getId());
            replaceHero.calculatePointHero(mUser);
            aUsedHero.forEach(hero -> mUser.getResources().removeHero(hero.getId())); // Xóa tướng và trả lại item
            aBonus.addAll(Bonus.receiveListItem(mUser, "replace_hero", returnResource)); // Trả lại nguyên liệu up tướng
//            aBonus.addAll(Bonus.view(Bonus.BONUS_HERO, replaceHero.getId(), replaceHero.getHeroId()));
//            addResponse(getCommonVector(aBonus));

            Pbmethod.ListCommonVector.Builder aBuilder = Pbmethod.ListCommonVector.newBuilder();
//            aBonus.clear();
            aBuilder.addAVector(getCommonVector(replaceHero.getId(), replaceHero.getHeroId(), replaceHero.getLevel(), replaceHero.getStar(), replaceHero.getTier()));
            aBuilder.addAVector(getCommonVector(aBonus));
            addResponse(HERO_REPLACE_INFO, aBuilder.build());
            replaceHero.setSpecialItem(CfgSpecialItem.getDefaultSpecialItem());
            String usedIds = aUsedHero.stream().map(hero -> String.valueOf(hero.getId())).collect(Collectors.joining(","));
            String usedKeys = aUsedHero.stream().map(hero -> String.valueOf(hero.getHeroId())).collect(Collectors.joining(","));
            String usedStars = aUsedHero.stream().map(hero -> String.valueOf(hero.getStar())).collect(Collectors.joining(","));
            Actions.save(user, "hero", "replace", "heroId", replaceHero.getId(), "heroKey", oldKey, "star", replaceHero.getStar(),
                    "usedIds", usedIds, "usedKeys", usedKeys, "usedStars", usedStars);

            HeroStarCache.getInstance().addValue(user.getId(), replaceHero.getHeroId(), replaceHero.getStar());
            if (replaceHero.getStar() >= 10) {
                ResHeroEntity newResHero = ResHero.getHero(replaceHero.getHeroId());
                HeroStarCache.getInstance().addValue(user.getId(), newResHero.getHero6Star(), 6);
                HeroStarCache.getInstance().addValue(user.getId(), newResHero.getHero6Star(), 9);
            }
//            DBJPA.rawSQL(String.format("insert into user_hero_star values(%s,%s,%s,1) on DUPLICATE KEY update number=number+1", user.getId(), replaceHero.getHeroId(), replaceHero.getStar()));
            CfgHeroExpert.checkUpdateLevel(mUser, replaceHero.getHeroId(), replaceHero.getLevel());
        } else {
            Bonus.receiveListItem(mUser, "replace_hero_return", Bonus.viewMaterial(MaterialType.REPLACE_STONE, CfgHero.getFeeReplaceHero(replaceHero)));
            addErrResponse();
        }
    }

    /**
     * Phân rã tướng 10 sao
     * - tướng nguồn là 10 sao
     * - đủ đá phân rã tướng
     * - trả lại tài nguyên và đồ
     */
    private void decay() {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        UserHeroEntity decayHero = mUser.getResources().getHero(aLong.get(0).intValue());

        if (decayHero.getStar() < 10) { // Tướng nguồn 10 sao
            addErrResponse(getLang(Lang.hero_decay_err1));
            return;
        }

        if (CfgHero.isLinhChi(decayHero.getHeroId())) {
            addErrResponse(getLang(Lang.hero_tin_soldier));
            return;
        }

        if (decayHero.isLocked()) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }

        //Tướng lắp ở nột thất thuyền ko được xóa
        List<UserInteriorHeroEntity> aUIHero = mUser.getCache().getUIHero(this, mUser);
        for (UserInteriorHeroEntity uIHero : aUIHero) {
            if (uIHero.getHeroId() == decayHero.getId()) {
                addErrResponse(getLang(Lang.hero_altar_err5));
                return;
            }
        }

        UserMaterialEntity userMaterial = mUser.getResources().getMaterial(MaterialType.REPLACE_STONE);
        if (userMaterial == null || userMaterial.getNumber() < CfgHero.getFeeReplaceHero(decayHero)) { // Đủ nguyên liệu phân rã tướng
            addErrResponse(getLang(Lang.err_not_enough_material));
            return;
        }

        CfgHero.AwakenObject config = CfgHero.config.mDecay.get(decayHero.getStar());
        ResHeroLinkEntity heroLinkEntity = ResHero.getHeroLink(decayHero.getHeroId());

        if (!CfgUser.enoughHeroSlot(this, mUser, config.totalSpace() - 1)) {
            return;
        }

        List<Long> aBonus = Bonus.receiveListItem(mUser, "decay_hero", Bonus.viewMaterial(MaterialType.REPLACE_STONE, -CfgHero.getFeeReplaceHero(decayHero)));
        if (aBonus.isEmpty()) {
            addErrResponse();
            return;
        }

        HeroType decayType = ResHero.getHero(decayHero.getHeroId()).getHeroFaction();
        List<Long> tmpBonus = new ArrayList<>();
        for (int i = 0; i < config.sameHero; i++) {
            tmpBonus.addAll(Bonus.view(Bonus.BONUS_HERO, heroLinkEntity.getId_5star()));
        }
        for (int i = 0; i < config.star9; i++) {
            tmpBonus.addAll(Bonus.view(Bonus.BONUS_HERO, HeroType.getLinhChi9(decayType)));
        }
        for (int i = 0; i < config.star10; i++) {
            tmpBonus.addAll(Bonus.view(Bonus.BONUS_HERO, HeroType.getLinhChi10(decayType)));
        }

        tmpBonus.addAll(CfgHero.getSacrificeBonus(Arrays.asList(decayHero)));
        if (dbDecay(decayHero)) {
            aBonus.addAll(Bonus.receiveListItem(mUser, "decay_hero", tmpBonus));
            addResponse(getCommonVector(aBonus));
            mUser.getResources().removeHero(decayHero.getId());
            Actions.save(user, "hero", "decay", "heroId", decayHero.getId(), "heroKey", decayHero.getHeroId(), "star", decayHero.getStar());
        } else addErrResponse();

    }

    void changeLockStatus() {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int idHero = aLong.get(0).intValue(), lockStatus = aLong.get(1).intValue();
        if (lockStatus != 0 && lockStatus != 1) lockStatus = 0;
        //
        UserHeroEntity uHero = mUser.getResources().getHero(idHero);
        if (uHero == null) addErrResponse(getLang(Lang.err_params));
        else if (DBJPA.update("user_hero", Arrays.asList("locked", lockStatus), Arrays.asList("id", idHero, "user_id", user.getId()))) {
            uHero.setLocked(lockStatus);
            addResponse(getCommonVector(idHero, lockStatus));
            Actions.save(user, "hero", "locked", "id", idHero, "status", lockStatus);

        } else addErrResponse();
    }

    void pointAfterTierUp() {
        int heroId = (int) CommonProto.parseCommonVector(requestData).getALong(0);
        try {
            Gson gson = new Gson();
            UserHeroEntity uHero = gson.fromJson(gson.toJson(mUser.getResources().getHero(heroId)), UserHeroEntity.class);
            uHero.setTier(uHero.getTier() + 1);
            uHero.calculatePointHero(mUser);
            addResponse(CommonProto.getCommonVectorProto(uHero.getPoint().getListValues()));
        } catch (Exception ex) {
            Logs.error(String.format("pointAfterTierUp -> userId=%s, heroId=%s -> %s", user.getId(), heroId, GUtil.exToString(ex)));
        }
    }

    void buySlot() {
        int curHeroSlot = mUser.getUData().getHeroSlot();
        int feeAddSlot = CfgHero.getFeeBuySlot(mUser);
        if (user.getGem() < feeAddSlot) addErrResponse(getLang(Lang.err_not_enough_gem));
        else {
            List<Long> aBonus = Bonus.receiveListItem(mUser, "buy_slot", Bonus.viewGem(-feeAddSlot));
            if (aBonus.isEmpty()) addErrResponse();
            else if (mUser.getUData().update("hero_slot", curHeroSlot + 5)) {
                mUser.getUData().setHeroSlot(curHeroSlot + 5);
                addResponse(Pbmethod.CommonVector.newBuilder().addALong(feeAddSlot + CfgHero.config.heroFeeSlotStep)
                        .addALong(CfgHero.getMaxHeroSlot(mUser)).addAllALong(aBonus).build());
            } else {
                Bonus.receiveListItem(mUser, "buy_slot_error", Bonus.viewGem(feeAddSlot));
                addErrResponse();
            }
        }
    }

    void altarPreview() {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        aLong = aLong.stream().distinct().collect(Collectors.toList());
        List<UserHeroEntity> aHero = new ArrayList<>();
        for (Long heroId : aLong) {
            if (!mUser.getResources().hasHero(heroId.intValue())) {
                addErrResponse(getLang(Lang.err_params));
                return;
            }
            aHero.add(mUser.getResources().getHero(heroId.intValue()));
        }
        addResponse(getCommonVector(CfgHero.getAltarBonus(aHero)));
    }

    void altar() {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        aLong = aLong.stream().distinct().collect(Collectors.toList());
        List<UserHeroEntity> aHero = new ArrayList<>();
        for (Long heroId : aLong) {
            UserHeroEntity uHero = mUser.getResources().getHero(heroId.intValue());
            if (uHero == null || uHero.isLocked()) {
                addErrResponse(getLang(Lang.err_params));
                return;
            }
            if (uHero.getStar() == 5 && user.getLevel() < 70) {
                addErrResponse(getLang(Lang.hero_altar_err1));
                return;
            }
            if (uHero.getStar() > 5) {
                addErrResponse(getLang(Lang.hero_altar_err3));
                return;
            }
            if (uHero.getStar() == 9 && user.getLevel() < 130) {
                addErrResponse(getLang(Lang.hero_altar_err4));
                return;
            }
            if (uHero.getStar() >= 10) {
                addErrResponse(getLang(Lang.hero_altar_err2));
                return;
            }

            //Tướng lắp ở nột thất thuyền ko được xóa
            List<UserInteriorHeroEntity> aUIHero = mUser.getCache().getUIHero(this, mUser);
            for (UserInteriorHeroEntity uIHero : aUIHero) {
                if (uIHero.getHeroId() == uHero.getId()) {
                    addErrResponse(getLang(Lang.hero_altar_err5));
                    return;
                }
            }

            aHero.add(mUser.getResources().getHero(heroId.intValue()));
        }
        if (dbAltarHero(aLong)) {
            String heroKey = aHero.stream().map(hero -> String.valueOf(hero.getHeroId())).collect(Collectors.joining(","));
            String heroStar = aHero.stream().map(hero -> String.valueOf(hero.getStar())).collect(Collectors.joining(","));
            for (Long heroId : aLong) mUser.getResources().removeHero(heroId.intValue());
            Actions.save(user, "hero", "altar", "heroId", NumberUtil.joiningListLong(aLong), "heroKey", heroKey, "heroStar", heroStar);
            CfgChallenge.addChallenge(mUser, ChallengeType.DISASSEMBLE_HERO, aHero.size());
            addResponse(CommonProto.getCommonVectorProto(Bonus.receiveListItem(mUser, "altar", CfgHero.getAltarBonus(aHero)), null));
            //
            int hero3Star = (int) aHero.stream().filter(hero -> hero.getStar() == 3).count();
            if (hero3Star > 0) {
                EventMonitor.getInstance().addDropItem(mUser.getUser().getId(), EventType.HUYET_TE_3_SAO, hero3Star);
            }
            // quest2
            CfgDailyQuest.upgradeQuest2Number(mUser, user, Quest2Type.HERO_ALTAR, aLong.size());
            EventMonitor.getInstance().addDropItem(user.getId(), EventType.HERO_ALTAR, aLong.size());
        } else addErrResponse();
    }

    void ReupHero(TypeItem type) {
//        if (user.getServer() >= 4) {
//            addErrResponse(getLang(Lang.user_function_maintain));
//            return;
//        }
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int idHero = aLong.get(0).intValue();
        UserHeroEntity uHero = mUser.getResources().getHero(idHero);
        if (uHero == null) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }
        if (uHero.getLevel() <= 1) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }

        if (CfgHero.isLinhChi(uHero.getHeroId())) {
            addErrResponse(getLang(Lang.hero_tin_soldier));
            return;
        }

        if (uHero.isSuperLocked(this, mUser)) {
            return;
        }

        //Tướng lắp ở nột thất thuyền ko được xóa
        List<UserInteriorHeroEntity> aUIHero = mUser.getCache().getUIHero(this, mUser);
        for (UserInteriorHeroEntity uIHero : aUIHero) {
            if (uIHero.getHeroId() == uHero.getId()) {
                addErrResponse(getLang(Lang.hero_altar_err5));
                return;
            }
        }

//        if (uHero.getStar() > 9) {
//            addErrResponse("Tính năng chỉ áp dụng cho tướng 9 sao trở xuống");
//            return;
//        }
        int gem = CfgHero.getFeeReUpGem(uHero);
        int stone = CfgHero.GetFeeReUpStone(uHero);
        if (type == TypeItem.Preview) {
            List<Long> aBonus = Bonus.view(Bonus.BONUS_GEM, gem);
            aBonus.addAll(Bonus.viewMaterial(MaterialType.REPLACE_STONE, stone));
            aBonus.addAll(Bonus.merge(CfgSpecialItem.getBonusUsedMaterial(uHero), CfgHero.ViewReupBonus(uHero)));
            addResponse(getCommonVector(aBonus));
        } else {
            List<Long> aBonus = Bonus.view(Bonus.BONUS_GEM, -gem);
            aBonus.addAll(Bonus.viewMaterial(MaterialType.REPLACE_STONE, -stone));
            String msg = Bonus.checkMoney(mUser, aBonus);
            if (msg != null) {
                addErrResponse(msg);
            } else {
                aBonus.addAll(Bonus.merge(CfgSpecialItem.getBonusUsedMaterial(uHero), CfgHero.ViewReupBonus(uHero)));
                if (uHero.getStar() <= 5) {
                    if (dbDecay(uHero)) {
                        mUser.getResources().removeHero(uHero.getId());
                        uHero.calculatePointHero(mUser);
                        addResponse(CommonProto.getCommonVectorProto(Bonus.receiveListItem(mUser, "reupHero", aBonus), null));
                        Actions.save(user, "hero", "level", "id", uHero.getId(), "key", uHero.getHeroId(), "level", uHero.getLevel(), "tier", uHero.getTier());
                    }
                } else {
                    if (dbDecay(uHero)) {
                        addResponse(CommonProto.getCommonVectorProto(Bonus.receiveListItem(mUser, "reupHero", aBonus), null));
                        mUser.getResources().removeHero(uHero.getId());
                        uHero.calculatePointHero(mUser);
                        Actions.save(user, "hero", "decay", "heroId", uHero.getId(), "heroKey", uHero.getHeroId(), "star", uHero.getStar());
                    }
                }
            }
        }
    }


    void removeItem() {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int idHero = aLong.get(0).intValue(), typeRemove = aLong.get(1).intValue();
        UserHeroEntity uHero = mUser.getResources().getHero(idHero);
        if (typeRemove < 0 || typeRemove > 5 || uHero == null) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }
        JsonArray oldItem = GsonUtil.parseJsonArray(uHero.getItem()), newItem = GsonUtil.parseJsonArray(uHero.getItem());
        if (typeRemove == 0) { // remove all item
            for (int i = 0; i < newItem.size(); i++) newItem.set(i, new JsonPrimitive(0));
        } else { // remove one of item
            newItem.set(typeRemove - 1, new JsonPrimitive(0));
            if (typeRemove == 5) newItem.set(typeRemove, new JsonPrimitive(0));
        }
        if (DBJPA.update("user_hero", Arrays.asList("item", newItem.toString()), Arrays.asList("id", idHero))) {
            uHero.setItem(newItem.toString());
            uHero.calculatePointHero(mUser);
            if (typeRemove == 0) {
                for (int i = 0; i < ResArtifact.SLOT_ID; i++) {
                    UserItemEntity uItem = mUser.getResources().getItem(oldItem.get(i).getAsInt());
                    if (uItem != null) uItem.release();
                }
                UserArtifactEntity userArtifactEntity = mUser.getResources().getArtifact(oldItem);
                if (userArtifactEntity != null) userArtifactEntity.release();
            } else if (typeRemove < 5) {
                UserItemEntity uItem = mUser.getResources().getItem(oldItem.get(typeRemove - 1).getAsInt());
                if (uItem != null) uItem.release();
            } else {
                UserArtifactEntity userArtifactEntity = mUser.getResources().getArtifact(oldItem);
                if (userArtifactEntity != null) userArtifactEntity.release();
            }
            addResponse(null);
        } else addErrResponse();
    }

    void heroInfo() {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        Map<Integer, UserHeroEntity> mHero = mUser.getResources().getMHero();

        Pbmethod.PbListHero.Builder builder = Pbmethod.PbListHero.newBuilder();
        aLong.forEach(idHero -> {
            if (mHero.containsKey(idHero.intValue())) {
                builder.addAHero(mHero.get(idHero.intValue()).toProto());
            }
        });
        addResponse(builder.build());
        Services.userService.checkTotalPower(mUser);
    }

    private void heroList() {
        List<UserHeroEntity> aHero = mUser.getResources().getHeroes();
        Pbmethod.PbListHero.Builder builder = Pbmethod.PbListHero.newBuilder();
        aHero.forEach(hero -> builder.addAHero(hero.toProto()));
        int countHeroE5 = (int) mUser.getResources().getHeroes().stream().filter(hero -> hero.getStar() == 15).count();
        if (mUser.getUData().getCountHeroE5() < countHeroE5) { // chỉ update trong trường hợp tăng số lượng tướng E5
            mUser.getUData().updateCountHeroStarE5(countHeroE5);
            UserMarketEntity.updateUserShopCry(mUser);
        }

        addResponse(builder.build());

        if (aHero.size() < 3) return;

        List<UserInteriorItemEntity> interiorInventory = mUser.getCache().getUInteriorItem(mUser);
        UserHeroEntity strongestHero;
        UserHeroEntity strongest2ndHero;

        //Hero mạnh nhất và mạnh nhì ở hiện tại
        if (CfgAbyss.isStrongerHero(aHero.get(0), aHero.get(1), interiorInventory)) {
            strongestHero = aHero.get(0);
            strongest2ndHero = aHero.get(1);
        } else {
            strongestHero = aHero.get(1);
            strongest2ndHero = aHero.get(0);
        }
        for (int i = 2; i < aHero.size(); i++) {
            UserHeroEntity uHero = aHero.get(i);

            if (CfgAbyss.isStrongerHero(uHero, strongestHero, interiorInventory)) {
                strongest2ndHero = strongestHero;
                strongestHero = uHero;
            } else if (CfgAbyss.isStrongerHero(uHero, strongest2ndHero, interiorInventory)) strongest2ndHero = uHero;
        }

        //So sánh với trước đó nếu mạnh hơn thì update hero top
        List<UserHeroTopEntity> allHeroTop = mUser.getCache().getUserHeroTop(null, mUser);
        if (CfgAbyss.isStrongerHero(strongestHero, getHeroTop(allHeroTop, 1), interiorInventory) ||
                CfgAbyss.isStrongerHero(strongest2ndHero, getHeroTop(allHeroTop, 2), interiorInventory)) {
            dbUpdateHeroTop(strongestHero, strongest2ndHero);
        }
    }

    private void levelUp() {
        mUser.getUserSync().heroLevelUp(this, requestData);
    }

    private void levelUpNew() {
        mUser.getUserSync().heroLevelUpNew(this, requestData);
    }

    private void tierUp() {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int idHero = aLong.get(0).intValue();
        UserHeroEntity uHero = mUser.getResources().getHero(idHero);
        if (uHero == null || uHero.getLevel() == 0) {
            addErrResponse(getLang(Lang.hero_not_own));
            return;
        }
        int maxTier = CfgHero.getMaxTier(uHero.getStar());
        if (uHero.getTier() >= maxTier) {
            addErrResponse(getLang(Lang.hero_max_tier));
            return;
        }
        int maxLevel = CfgHero.config.tierLevels.get(uHero.getTier());
        if (uHero.getLevel() < maxLevel) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }
        int gold = CfgHero.config.tierGolds.get(uHero.getTier());
        int stone = CfgHero.config.tierStones.get(uHero.getTier());

        List<Long> aBonus = Bonus.view(Bonus.BONUS_GOLD, -gold);
        aBonus.addAll(Bonus.viewMaterial(MaterialType.PROMOTION_STONE, -stone));

        String msg = Bonus.checkMoney(mUser, aBonus);
        if (msg != null) {
            addErrResponse(msg);
        } else {
            List<Long> aResult = Bonus.receiveListItem(mUser, "hero_tier_up", aBonus);
            if (aResult.isEmpty()) {
                addErrResponse();
            } else if (DBJPA.updateNumber("user_hero", Arrays.asList("tier", 1), Arrays.asList("id", idHero))) {
                uHero.setTier(uHero.getTier() + 1);
                uHero.calculatePointHero(mUser);
                addResponse(CommonProto.getCommonVectorProto(aResult, null));
                Actions.save(user, "hero", "tier", "id", uHero.getId(), "heroId", uHero.getHeroId(), "tier", uHero.getTier());
            } else {
                addErrResponse();
                aBonus = Bonus.view(Bonus.BONUS_GOLD, gold);
                aBonus.addAll(Bonus.viewMaterial(MaterialType.PROMOTION_STONE, stone));
                Bonus.receiveListItem(mUser, "hero_tier_up", aBonus);
            }
        }
    }

    private void openE() {
        long isOpen = 0; // DateTime.beforeDate(timeOpenE) ? 0 : 1;
        addResponse(Pbmethod.CommonVector.newBuilder().addALong(isOpen).build());
    }

    private void awaken() {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        Map<Integer, UserHeroEntity> mHero = mUser.getResources().getMHero();
        List<Integer> idHeroes = aLong.stream().distinct().filter(value -> mHero.containsKey(value.intValue()))
                .map(Long::intValue).collect(Collectors.toList());
        if (aLong.size() != idHeroes.size()) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }

        UserHeroEntity awakenUserHeroEntity = mHero.get(idHeroes.get(0));
        if (CfgHero.isLinhChi(awakenUserHeroEntity.getHeroId())) {
            addErrResponse(getLang(Lang.hero_tin_soldier));
            return;
        }
        idHeroes.remove(0);
        if (awakenUserHeroEntity.getStar() < 6 || awakenUserHeroEntity.getTier() < 6) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }

        if (awakenUserHeroEntity.getStar() >= 15) {
            addErrResponse(getLang(Lang.hero_max_star));
            return;
        }

        if (CfgServer.isRealServer() && !CfgHero.isIndo()) {
            if (awakenUserHeroEntity.getStar() >= 10 && StringHelper.convertVersion2Int("1.0.1") >= StringHelper.convertVersion2Int(mUser.getVersion())) {
                addErrResponse("Hãy cập nhật phiên bản mới để nâng cấp tiếp");
                return;
            }
        }

        if (awakenUserHeroEntity.getStar() >= Math.max(CfgHero.getRealMaxHeroStar(user.getServer()), mUser.getUData().getStarHeroOpened())) { // Trên 10 sao dùng service khác
            //addErrResponse(getLang(Lang.hero_max_star));
            int countHero = 0;
            for (Map.Entry<Integer, UserHeroEntity> entry : mHero.entrySet()) {
                if (entry.getValue().getStar() == awakenUserHeroEntity.getStar() && !CfgHero.isLinhChi(entry.getValue().getHeroId())) {
                    countHero++;
                }
            }

            if (countHero < CfgHero.config.countForAwaken) {
                addErrResponse(CfgHero.getNextDayOpenStar(this, user.getServer(), awakenUserHeroEntity.getStar()));
                return;
            }

            if (!DBJPA.update("user_data", Arrays.asList("star_hero_opened", awakenUserHeroEntity.getStar() + 1), Arrays.asList("user_id", user.getId()))) {
                addErrResponse();
                return;
            }

            mUser.getUData().setStarHeroOpened(CfgHero.getNextStarOpened(awakenUserHeroEntity.getStar()));
        }
//        if (awakenUserHeroEntity.getStar() >= CfgHero.getMaxHeroStar(user.getServer())) { // Trên 10 sao dùng service khác
//            addErrResponse(getLang(Lang.hero_max_star));
//            return;
//        }

        int promotionStone = Arrays.asList(2000, 3000, 4000, 10000, 15000, 20000, 25000, 30000, 35000).get(awakenUserHeroEntity.getStar() - 6);
        UserMaterialEntity materialEntity = mUser.getResources().getMaterial(MaterialType.PROMOTION_STONE);
        if (materialEntity == null || materialEntity.getNumber() < promotionStone) {
            addErrResponse(getLang(Lang.err_not_enough_material));
            return;
        }
        for (Integer idHero : idHeroes) {
            if (mHero.get(idHero).isLocked()) {
                addErrResponse(getLang(Lang.err_params));
                return;
            }
        }
        ResHeroEntity resHero = ResHero.getHero(awakenUserHeroEntity.getHeroId());
        // if (!resHero.isRelease() || (resHero.getHeroId10Star() == 0 && awakenUserHeroEntity.getStar() == 9)) { // TODO chưa ra || không có tướng 10 sao
        if ((resHero.getHeroId10Star() == 0 && awakenUserHeroEntity.getStar() == 9)) { // TODO chưa ra || không có tướng 10 sao
            addErrResponse(getLang(Lang.hero_max_star));
            return;
        }
        if (awakenUserHeroEntity.getStar() == 9) { // TODO có tướng 10 sao fake + không ra
            ResHeroEntity resHero10 = ResHero.getHero(resHero.getHeroId10Star());
//            if (resHero10 == null || !resHero10.isRelease()) {
            if (resHero10 == null) {
                addErrResponse(getLang(Lang.hero_max_star));
                return;
            }
        }
        Integer sameHeroId = resHero.getHero5Star();
        CfgHero.AwakenObject awaken = CfgHero.config.mAwaken.get(awakenUserHeroEntity.getStar());
        if (sameHeroId == null || awaken == null) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }
        List<Integer> usedIds = new ArrayList<>();
        List<Integer> usedKeys = new ArrayList<>();
        List<Integer> usedStars = new ArrayList<>();
        for (int i = 0; i < awaken.sameHero; i++) {
            for (int index = idHeroes.size() - 1; index >= 0; index--) {
                UserHeroEntity uHero = mHero.get(idHeroes.get(index));
                if (uHero.getHeroId() == sameHeroId) {
                    ListUtil.moveIntElement(idHeroes, usedIds, index);
                    usedKeys.add(sameHeroId);
                    usedStars.add(uHero.getStar());
                    break;
                }
            }
        }
        for (int i = 0; i < awaken.star5; i++) {
            for (int index = idHeroes.size() - 1; index >= 0; index--) {
                UserHeroEntity uHero = mHero.get(idHeroes.get(index));
                if (uHero.getStar() == 5 && ResHero.getHero(uHero.getHeroId()).getHeroFaction() == resHero.getHeroFaction()) {
                    ListUtil.moveIntElement(idHeroes, usedIds, index);
                    usedKeys.add(uHero.getHeroId());
                    usedStars.add(uHero.getStar());
                    break;
                }
            }
        }
        for (int i = 0; i < awaken.star6; i++) {
            for (int index = idHeroes.size() - 1; index >= 0; index--) {
                UserHeroEntity uHero = mHero.get(idHeroes.get(index));
                if (uHero.getStar() == 6 && ResHero.getHero(uHero.getHeroId()).getHeroFaction() == resHero.getHeroFaction()) {
                    ListUtil.moveIntElement(idHeroes, usedIds, index);
                    usedKeys.add(uHero.getHeroId());
                    usedStars.add(uHero.getStar());
                    break;
                }
            }
        }
        for (int i = 0; i < awaken.star9; i++) {
            for (int index = idHeroes.size() - 1; index >= 0; index--) {
                UserHeroEntity uHero = mHero.get(idHeroes.get(index));
                if (uHero.getStar() == 9) {
                    ListUtil.moveIntElement(idHeroes, usedIds, index);
                    usedKeys.add(uHero.getHeroId());
                    usedStars.add(uHero.getStar());
                    break;
                }
            }
        }
        for (int i = 0; i < awaken.star10; i++) {
            for (int index = idHeroes.size() - 1; index >= 0; index--) {
                UserHeroEntity uHero = mHero.get(idHeroes.get(index));
                if (uHero.getStar() == 10) {
                    ListUtil.moveIntElement(idHeroes, usedIds, index);
                    usedKeys.add(uHero.getHeroId());
                    usedStars.add(uHero.getStar());
                    break;
                }
            }
        }
        if (usedIds.size() != awaken.sameHero + awaken.star5 + awaken.star6 + awaken.star9 + awaken.star10) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }

        for (int usedId : usedIds) {
            //Tướng lắp ở nột thất thuyền ko được xóa
            List<UserInteriorHeroEntity> aUIHero = mUser.getCache().getUIHero(this, mUser);
            UserHeroEntity uHero = mHero.get(usedId);
            for (UserInteriorHeroEntity uIHero : aUIHero) {
                if (uIHero.getHeroId() == uHero.getId()) {
                    addErrResponse(getLang(Lang.hero_altar_err5));
                    return;
                }
            }
        }

        List<Long> aBonus = Bonus.receiveListItem(mUser, "awaken_fee", Bonus.viewMaterial(MaterialType.PROMOTION_STONE, -promotionStone));
        if (aBonus.isEmpty()) {
            addErrResponse();
            return;
        }

        if (dbAwaken(awakenUserHeroEntity, usedIds, resHero.getHeroId10Star())) {
            if (awakenUserHeroEntity.getStar() + 1 == 10) {
                awakenUserHeroEntity.setHeroId(resHero.getHeroId10Star());
            } else if (awakenUserHeroEntity.getStar() + 1 > 10) { // choose default E skill

            }

            awakenUserHeroEntity.addStar();
            awakenUserHeroEntity.calculatePointHero(mUser);
            List<UserHeroEntity> removeHeroes = new ArrayList<>();
            for (int i = 0; i < usedIds.size(); i++) {
                removeHeroes.add(mUser.getResources().removeHero(usedIds.get(i)));
            }

            if (awakenUserHeroEntity.getStar() == 9) {
                CfgChallenge.addChallenge(mUser, ChallengeType.GET_HERO_9STAR);
                EventMonitor.getInstance().addDropItem(user.getId(), EventType.FUSE_9STAR);
            } else if (awakenUserHeroEntity.getStar() == 10) {
                CfgChallenge.addChallenge(mUser, ChallengeType.GET_HERO_10STAR);
                EventMonitor.getInstance().addDropItem(user.getId(), EventType.FUSE_10STAR);
            } else if (awakenUserHeroEntity.getStar() == 7) {
                CfgChallenge.addChallenge(mUser, ChallengeType.GET_HERO_7STAR);
                EventMonitor.getInstance().addDropItem(user.getId(), EventType.FUSE_7STAR);
            } else if (awakenUserHeroEntity.getStar() == 8) {
                CfgChallenge.addChallenge(mUser, ChallengeType.GET_HERO_8STAR);
                EventMonitor.getInstance().addDropItem(user.getId(), EventType.FUSE_8STAR);
            } else if (awakenUserHeroEntity.getStar() == 11) {
                EventMonitor.getInstance().addDropItem(user.getId(), EventType.GET_HERO_E1);
            } else if (awakenUserHeroEntity.getStar() == 12) {
                EventMonitor.getInstance().addDropItem(user.getId(), EventType.GET_HERO_E2);
            } else if (awakenUserHeroEntity.getStar() == 13) {
                EventMonitor.getInstance().addDropItem(user.getId(), EventType.GET_HERO_E3);
            } else if (awakenUserHeroEntity.getStar() == 14) {
                EventMonitor.getInstance().addDropItem(user.getId(), EventType.GET_HERO_E4);
//                CfgChallenge.addChallenge(mUser, ChallengeType.GET_HERO_13STAR);
            } else if (awakenUserHeroEntity.getStar() == 15) {
//                CfgChallenge.addChallenge(mUser, ChallengeType.GET_HERO_15STAR);
                EventMonitor.getInstance().addDropItem(user.getId(), EventType.GET_HERO_E5);
            }

            aBonus.addAll(Bonus.receiveListItem(mUser, "awaken_return", CfgHero.getSacrificeBonus(removeHeroes)));
            aBonus.addAll(Bonus.receiveListItem(mUser, "awaken_return", CfgSpecialItem.getBonusUsedMaterial(removeHeroes))); // trả lại nguyên liệu trang bị đặc thù
            addResponse(getCommonVector(aBonus));
            Actions.save(user, "hero", "awaken", "heroId", awakenUserHeroEntity.getId(), "heroKey", awakenUserHeroEntity.getHeroId(), "star", awakenUserHeroEntity.getStar(),
                    "usedIds", NumberUtil.joiningListInt(usedIds), "usedKeys", NumberUtil.joiningListInt(usedKeys), "usedStars", NumberUtil.joiningListInt(usedStars));
        } else {
            Bonus.receiveListItem(mUser, "awaken_fee_return", Bonus.viewMaterial(MaterialType.PROMOTION_STONE, promotionStone));
            addErrResponse();
        }
    }

    private void equipArtifact() {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int idHero = aLong.get(0).intValue();
        int artifactId = aLong.get(1).intValue();
        int artifactStar = aLong.get(2).intValue();
        UserHeroEntity uHero = mUser.getResources().getHero(idHero);
        UserArtifactEntity uArtifact = mUser.getResources().getArtifact(artifactId, artifactStar);
        if (uHero == null || uHero.getLevel() == 0) {
            addErrResponse(getLang(Lang.hero_not_own));
            return;
        }
        if (uArtifact == null) {
            addErrResponse(getLang(Lang.item_not_own));
            return;
        }
        if (!uArtifact.isAvailable()) {
            addErrResponse(getLang(Lang.item_is_unavailable));
            return;
        }
        JsonArray arrItem = GsonUtil.parseJsonArray(uHero.getItem());
        UserArtifactEntity oldUserArtifact = mUser.getResources().getArtifact(arrItem.get(ResArtifact.SLOT_ID).getAsInt(), arrItem.get(ResArtifact.SLOT_STAR).getAsInt());
        arrItem.set(ResArtifact.SLOT_ID, new JsonPrimitive(artifactId));
        arrItem.set(ResArtifact.SLOT_STAR, new JsonPrimitive(artifactStar));
        if (dbEquipArtifact(idHero, arrItem.toString())) {
            uArtifact.using();
            uHero.setItem(arrItem.toString());
            uHero.calculatePointHero(mUser);
            addResponse(null);
            if (oldUserArtifact != null) oldUserArtifact.release();
        } else {
            addErrResponse();
        }
    }

    private void equipItem() {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int idHero = aLong.get(0).intValue();
        int idItem = aLong.get(1).intValue();
        UserHeroEntity uHero = mUser.getResources().getHero(idHero);
        UserItemEntity uItem = mUser.getResources().getItem(idItem);
        if (uHero == null || uHero.getLevel() == 0) {
            addErrResponse(getLang(Lang.hero_not_own));
            return;
        }
        if (uItem == null) {
            addErrResponse(getLang(Lang.item_not_own));
            return;
        }
        if (!uItem.isAvailable()) {
            addErrResponse(getLang(Lang.item_is_unavailable));
            return;
        }
        JsonArray arrItem = GsonUtil.parseJsonArray(uHero.getItem());
        UserItemEntity oldUserItem = mUser.getResources().getItem(arrItem.get(ResItem.getItem(idItem).getType()).getAsInt());
        arrItem.set(ResItem.getItem(idItem).getType(), new JsonPrimitive(uItem.getItemId()));
        if (dbEquipItem(user.getId(), idHero, arrItem.toString())) {
            uItem.using();
            uHero.setItem(arrItem.toString());
            uHero.calculatePointHero(mUser);
            addResponse(null);
            if (oldUserItem != null) oldUserItem.release();
        } else {
            addErrResponse();
        }
    }

    private void equipAuto() {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int idHero = aLong.get(0).intValue();
        UserHeroEntity uHero = mUser.getResources().getHero(idHero);
        if (uHero == null || uHero.getLevel() == 0) {
            addErrResponse(getLang(Lang.hero_not_own));
            return;
        }
        JSONArray arrItem = JSONArray.fromObject(uHero.getItem());
        JSONArray arrNewItem = JSONArray.fromObject(uHero.getItem());
        String clazz = ResHero.getHero(uHero.getHeroId()).getClazz();

        for (int i = 0; i < ResArtifact.SLOT_ID; i++) {
            ResItemEntity resOldItem = ResItem.getItem(arrItem.getInt(i));
            if (resOldItem != null && resOldItem.getClazz().equals(clazz)) { // đang mặc đồ theo hệ rồi
                arrNewItem.set(i, arrItem.getInt(i));
            } else {
                UserItemEntity newItem = getMaxValueItem(mUser.getResources().items, i, clazz);
                if (newItem != null) {
                    ResItemEntity resNewItem = ResItem.getItem(newItem.getItemId());
                    if (resNewItem != null && resNewItem.getClazz().equals(clazz)) { // đồ mới cùng hệ
                        arrNewItem.set(i, newItem.getItemId());
                    } else if (newItem != null && newItem.getItemId() > arrItem.getInt(i)) { // có đồ mới và lớn hơn oldId
                        arrNewItem.set(i, newItem.getItemId());
                    } else arrNewItem.set(i, arrItem.getInt(i));
                } else arrNewItem.set(i, arrItem.getInt(i));
            }
        }
        int slotId = arrItem.getInt(ResArtifact.SLOT_ID), slotStar = arrItem.getInt(ResArtifact.SLOT_STAR);
        UserArtifactEntity newArtifact = getMaxValueArtifact(mUser.getResources().artifacts);

        // default là xài artifact cũ
        arrNewItem.set(ResArtifact.SLOT_ID, slotId);
        arrNewItem.set(ResArtifact.SLOT_STAR, slotStar);

        if (newArtifact != null) {
            try {
                if (slotId == 0
                        || (ResArtifact.getArtifact(newArtifact.getArtifactId()).getQuality() > ResArtifact.getArtifact(slotId).getQuality())
                        || (ResArtifact.getArtifact(newArtifact.getArtifactId()).getQuality() == ResArtifact.getArtifact(slotId).getQuality() && newArtifact.getStar() > slotStar)) {
                    arrNewItem.set(ResArtifact.SLOT_ID, newArtifact.getArtifactId());
                    arrNewItem.set(ResArtifact.SLOT_STAR, newArtifact.getStar());
                }
            } catch (Exception ex) {
                Logs.error(user.getId() + " " + newArtifact.getArtifactId() + " " + slotId + " -> " + GUtil.exToString(ex));
            }
        }
        uHero.setItem(arrNewItem.toString());
        if (DBJPA.update(uHero)) {
            for (int i = 0; i < ResArtifact.SLOT_ID; i++) {
                if (arrItem.getInt(i) > 0) mUser.getResources().releaseItem(arrItem.getInt(i));
                if (arrNewItem.getInt(i) > 0) mUser.getResources().usingItem(arrNewItem.getInt(i));
            }
            if (arrItem.getInt(ResArtifact.SLOT_ID) > 0)
                mUser.getResources().releaseArtifact(arrItem.getInt(ResArtifact.SLOT_ID), arrItem.getInt(ResArtifact.SLOT_STAR));
            if (arrNewItem.getInt(ResArtifact.SLOT_ID) > 0)
                mUser.getResources().usingArtifact(arrNewItem.getInt(ResArtifact.SLOT_ID), arrNewItem.getInt(ResArtifact.SLOT_STAR));

            uHero.calculatePointHero(mUser);
            addResponse(null);
        } else {
            uHero.setItem(arrItem.toString());
            addErrResponse();
        }
    }
    //endregion

    //region Logic
    private UserItemEntity getMaxValueItem(List<UserItemEntity> aUItem, int itemType, String clazz) {
        UserItemEntity userItem = aUItem.stream().filter(item -> ResItem.getItem(item.getItemId()).getType() == itemType && item.isAvailable()
                && ResItem.getItem(item.getItemId()).getClazz().equals(clazz)).findFirst().orElse(null);

        if (userItem != null) return userItem;

        return aUItem.stream().filter(item -> ResItem.getItem(item.getItemId()).getType() == itemType && item.isAvailable())
                .reduce((x, y) -> x.getItemId() < y.getItemId() ? y : x).orElse(null);
    }

    private UserArtifactEntity getMaxValueArtifact(List<UserArtifactEntity> aUArtifact) {
        try {
            return aUArtifact.stream().filter(artifact -> artifact.isAvailable() && artifact.getArtifactId() > 0).reduce((x, y) -> {
                int xQuality = ResArtifact.getArtifact(x.getArtifactId()).getQuality();
                int yQuality = ResArtifact.getArtifact(y.getArtifactId()).getQuality();
                if (xQuality < yQuality) return y;
                if (xQuality == yQuality) {
                    if (x.getStar() < y.getStar()) return y;
                }
                return x;
            }).orElse(null);
        } catch (Exception ex) {
            Logs.error(String.format("getMaxValueArtifact userId=%s -> %s", user.getId(), GUtil.exToString(ex)));
        }
        return null;
    }

    private UserHeroTopEntity getHeroTop(List<UserHeroTopEntity> allHeroTop, int top) {
        if (allHeroTop == null) return null;
        for (UserHeroTopEntity heroTop : allHeroTop) {
            if (heroTop.getTop() == top) return heroTop;
        }

        return null;
    }
    //endregion

    //region Database
    private boolean dbDecay(UserHeroEntity decayHero) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            session.createNativeQuery("delete from user_hero where user_id=" + user.getId() + " and id=" + decayHero.getId()).executeUpdate();
            session.getTransaction().commit();
            return true;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return false;
    }

    private boolean dbReplace(UserHeroEntity replaceHero, List<UserHeroEntity> removeHeroes, int heroIdNew) {
        String strIdHeroes = removeHeroes.stream().map(hero -> String.valueOf(hero.getId())).collect(Collectors.joining(","));
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            session.createNativeQuery("update user_hero set special_item = '[1,1,1,1]' " + " where user_id=" + user.getId() + " and id=" + replaceHero.getId()).executeUpdate();
            session.createNativeQuery("update user_hero set hero_id=" + heroIdNew + " where user_id=" + user.getId() + " and id=" + replaceHero.getId()).executeUpdate();
            session.createNativeQuery("delete from user_hero where user_id=" + user.getId() + " and id in (" + strIdHeroes + ")").executeUpdate();
            session.getTransaction().commit();
            return true;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return false;
    }

    private boolean dbAwaken(UserHeroEntity awakenHero, List<Integer> idHeroes, int heroId10Star) {
        String strIdHeroes = ListUtil.joinElement(idHeroes);
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            if (awakenHero.getStar() == 9) { // lên tướng 10 sao, đổi heroId
                session.createNativeQuery("update user_hero set star=star+1,hero_id=" + heroId10Star + " where user_id=" + user.getId() + " and id=" + awakenHero.getId()).executeUpdate();
            } else {
                session.createNativeQuery("update user_hero set star=star+1 where user_id=" + user.getId() + " and id=" + awakenHero.getId()).executeUpdate();
            }
            session.createNativeQuery("delete from user_hero where user_id=" + user.getId() + " and id in (" + strIdHeroes + ")").executeUpdate();
            session.getTransaction().commit();
            return true;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return false;
    }

    private boolean dbAltarHero(List<Long> aHeroId) {
        String idHeroes = aHeroId.stream().map(value -> String.valueOf(value)).collect(Collectors.joining(","));
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            session.createNativeQuery("delete from user_hero where user_id=" + user.getId() + " and id in (" + idHeroes + ")").executeUpdate();
            session.getTransaction().commit();
            return true;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return false;
    }

    private boolean dbEquipArtifact(int idHero, String strItem) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            session.createNativeQuery("update user_hero set item=:item where id=:idHero").setParameter("item", strItem).setParameter("idHero", idHero).executeUpdate();
            session.getTransaction().commit();
            return true;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return false;
    }

    private boolean dbEquipItem(int userId, int idHero, String strItem) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            session.createNativeQuery("update user_hero set item=:item where id=:idHero").setParameter("item", strItem).setParameter("idHero", idHero).executeUpdate();
            session.getTransaction().commit();
            return true;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return false;
    }

    private boolean dbUpdateHeroTop(UserHeroEntity strongestHero, UserHeroEntity strongest2ndHero) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            session.createNativeQuery("delete from user_hero_top where user_id=:userId").setParameter("userId", user.getId()).executeUpdate();
            session.persist(strongestHero.toHeroTop(1));
            session.persist(strongest2ndHero.toHeroTop(2));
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
