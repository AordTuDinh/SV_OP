package monster.controller;

import grep.database.DBJPA;
import grep.helper.DateTime;
import grep.helper.GUtil;
import grep.helper.StringHelper;
import grep.log.Logs;
import monster.config.CfgLimitFunction;
import monster.config.CfgPet;
import monster.config.lang.Lang;
import monster.config.penum.MaterialType;
import monster.dao.mapping.UserInteriorHeroEntity;
import monster.dao.mapping.UserInteriorItemEntity;
import monster.dao.mapping.UserPetEntity;
import monster.dao.mapping.main.ResPetEntity;
import monster.protocol.CommonProto;
import monster.server.IAction;
import monster.service.resource.ResMonster;
import monster.service.user.Actions;
import monster.service.user.Bonus;
import protocol.Pbmethod;

import javax.persistence.EntityManager;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * User pet
 */
public class PetHandler extends AHandler {

    @Override
    public AHandler newInstance() {
        return new PetHandler();
    }

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(PET_LIST, PET_UNLOCK, PET_EVOLVE, PET_LEVEL_UP, PET_PASSIVE_UP, PET_RESET,
                PET_RUNE_LEVEL_UP);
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
        if (actionId != IAction.PET_LIST && user.getLevel() < CfgLimitFunction.config.level.petMonster) {
            addErrResponse(String.format(getLang(Lang.user_function_level_required), CfgLimitFunction.config.level.petMonster));
            return;
        }

        try {
            switch (actionId) {
                case PET_LIST:
                    list();
                    break;
                case PET_UNLOCK:
                    unlock();
                    break;
                case PET_LEVEL_UP:
                    levelUp();
                    break;
                case PET_EVOLVE:
                    evolve();
                    break;
                case PET_PASSIVE_UP:
                    passiveUp();
                    break;
                case PET_RESET:
                    resetPet();
                    break;
                case PET_RUNE_LEVEL_UP:
                    if (DateTime.beforeDate("2019-10-15 10:00:00")) {
                        addErrResponse(getLang(Lang.user_function_not_open));
                    } else runeUp();
                    break;
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    //region Handle service -> Monster soul + Chaos Stone
    private void runeUp() {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int petId = aLong.get(0).intValue();
        int runeIndex = aLong.get(1).intValue();

        ResPetEntity resPet = ResMonster.getPet(petId);
        if (resPet == null) return;

        UserPetEntity uPet = mUser.getResources().getPet(petId);
        if (uPet == null) {
            addErrResponse(getLang(Lang.pet_not_own));
            return;
        }

        if (uPet.getPassive1() < 30 || uPet.getPassive2() < 30 || uPet.getPassive3() < 30 || uPet.getPassive4() < 30) {
            addErrResponse(getLang(Lang.pet_required_runeup));
            return;
        }

        if (uPet.isMaxRuneLevel(runeIndex)) {
            addErrResponse(getLang(Lang.pet_max_skill));
            return;
        }

        List<Long> requiredRes = CfgPet.getResRune(uPet.getRune(runeIndex));
        String error = Bonus.checkMoney(mUser, requiredRes);
        if (StringHelper.isEmpty(error)) {
            List<Long> aBonus = Bonus.receiveListItem(mUser, "pet_rune", requiredRes);
            if (aBonus.isEmpty()) addErrResponse();
            else {
                uPet.increaseRune(runeIndex, 1);
                if (DBJPA.update(uPet)) {
                    addResponse(Pbmethod.CommonVector.newBuilder().addALong(petId).addALong(runeIndex).addALong(uPet.getRune(runeIndex)).addAllALong(aBonus).build());
                    Actions.save(user, "user", "pet_rune", "id", petId, "index", runeIndex, "rune", uPet.getRune(runeIndex));
                } else {
                    uPet.increaseRune(runeIndex, -1);
                    addErrResponse();
                }
            }
        } else addErrResponse(error);
    }

    private void resetPet() {
        int petId = (int) CommonProto.parseCommonVector(requestData).getALong(0);
        ResPetEntity resPet = ResMonster.getPet(petId);
        if (resPet == null) return;

        UserPetEntity uPet = mUser.getResources().getPet(petId);
        if (uPet == null) {
            addErrResponse(getLang(Lang.pet_not_own));
            return;
        }

        if (uPet.getLevel() == 1 && uPet.getPassive1() == 1) {
            addErrResponse(getLang(Lang.pet_lowest_level));
            return;
        }

        List<UserInteriorItemEntity> interiorInventory = mUser.getCache().getUInteriorItem(this, mUser);
        List<UserInteriorHeroEntity> aUIHero = mUser.getCache().getUIHero(this, mUser);

        for (UserInteriorItemEntity uIItem : interiorInventory){
            if (uIItem.getShipId() == petId){
                addErrResponse("Không thể tái tạo chiến hạm đã lắp đồ nội thất");
                return;
            }
        }

        for (UserInteriorHeroEntity uIHero : aUIHero){
            if (uIHero.getShipId() == petId){
                addErrResponse("Đang có thuyền viên trên chiến hạm");
                return;
            }
        }

        List<Long> aLong = CfgPet.getResetRes(uPet);
        if (DBJPA.update("user_pet",
                Arrays.asList("level", "1", "tier", "1", "passive1", "1", "passive2", "0", "passive3", "0", "passive4", "0", "rune1", "0", "rune2", "0", "rune3", "0"),
                Arrays.asList("user_id", user.getId(), "pet_id", petId))) {
            uPet.setLevel(1);
            uPet.setTier(1);
            uPet.setPassive1(1);
            uPet.setPassive2(0);
            uPet.setPassive3(0);
            uPet.setPassive4(0);
            uPet.setRune1(0);
            uPet.setRune2(0);
            uPet.setRune3(0);
            addResponse(getCommonVector(Bonus.receiveListItem(mUser, "pet_reset_" + petId, aLong)));
        } else addErrResponse();
    }

    private void list() {
        Pbmethod.ListCommonVector.Builder builder = Pbmethod.ListCommonVector.newBuilder();
        mUser.getResources().getMPet().forEach((key, value) -> {
            if (value.isMaxPassive()
                    && (value.getRune1() == 0 || value.getRune2() == 0 || value.getRune3() == 0)) {
                if (value.getRune1() == 0) value.setRune1(1);
                if (value.getRune2() == 0) value.setRune2(1);
                if (value.getRune3() == 0) value.setRune3(1);
                DBJPA.update(value);
            }
            builder.addAVector(value.toProto());
        });
        addResponse(builder.build());
    }

    private void unlock() {
        int petId = (int) CommonProto.parseCommonVector(requestData).getALong(0);
        ResPetEntity resPet = ResMonster.getPet(petId);
        if (resPet == null) return;
        if (mUser.getResources().getMaterial(MaterialType.MONSTER_SOUL).getNumber() < resPet.getFeeUnlock()) {
            addErrResponse(getLang(Lang.err_not_enough_material));
            return;
        }
        if (mUser.getResources().getPet(petId) != null) {
            addErrResponse(getLang(Lang.pet_already_unlock));
            return;
        }
        List<Long> aLong = Bonus.receiveListItem(mUser, "pet_unlock", Bonus.viewMaterial(MaterialType.MONSTER_SOUL, -resPet.getFeeUnlock()));
        if (aLong.isEmpty()) {
            addErrResponse();
            return;
        }
        UserPetEntity uPet = UserPetEntity.builder().userId(user.getId()).petId(petId).build();
        if (DBJPA.save(uPet)) {
            mUser.getResources().addPet(uPet);
            addResponse(Pbmethod.CommonVector.newBuilder().addALong(petId).addAllALong(aLong).build());
            Actions.save(user, "user", "pet_unlock", "id", petId);
        } else addErrResponse();
    }

    private void levelUp() {
        int petId = (int) CommonProto.parseCommonVector(requestData).getALong(0);
        ResPetEntity resPet = ResMonster.getPet(petId);
        if (resPet == null) return;

        UserPetEntity uPet = mUser.getResources().getPet(petId);
        if (uPet == null) {
            addErrResponse(getLang(Lang.pet_not_own));
            return;
        }

        int maxLevel = DateTime.beforeDate("2019-10-15 10:00:00") ? 120 : 180;
        if (uPet.getLevel() >= maxLevel || CfgPet.isMaxLevel(uPet.getLevel(), uPet.getTier())) {
            addErrResponse(getLang(Lang.pet_max_level));
            return;
        }
        List<Long> requiredRes = CfgPet.getResLevel(uPet.getLevel());
        String error = Bonus.checkMoney(mUser, requiredRes);
        if (StringHelper.isEmpty(error)) {
            List<Long> aLong = Bonus.receiveListItem(mUser, "pet_level", requiredRes);
            if (aLong.isEmpty()) addErrResponse();
            else {
                uPet.setLevel(uPet.getLevel() + 1);
                if (DBJPA.update(uPet)) {
                    addResponse(Pbmethod.CommonVector.newBuilder().addALong(petId).addALong(uPet.getLevel()).addAllALong(aLong).build());
                    Actions.save(user, "user", "pet_level", "id", petId, "level", uPet.getLevel());
                } else {
                    uPet.setLevel(uPet.getLevel() - 1);
                    addErrResponse();
                }
            }
        } else addErrResponse(error);
    }

    private void evolve() {
        int petId = (int) CommonProto.parseCommonVector(requestData).getALong(0);
        ResPetEntity resPet = ResMonster.getPet(petId);
        if (resPet == null) return;

        UserPetEntity uPet = mUser.getResources().getPet(petId);
        if (uPet == null) {
            addErrResponse(getLang(Lang.pet_not_own));
            return;
        }
        List<Long> requiredRes = CfgPet.getResEvolve(uPet.getLevel(), uPet.getTier());
        if (requiredRes == null) {
            addErrResponse(getLang(Lang.pet_max_tier));
            return;
        }

        String error = Bonus.checkMoney(mUser, requiredRes);
        if (StringHelper.isEmpty(error)) {
            List<Long> aLong = Bonus.receiveListItem(mUser, "pet_evolve", requiredRes);
            if (aLong.isEmpty()) addErrResponse();
            else {
                if (uPet.increaseTier()) {
                    addResponse(Pbmethod.CommonVector.newBuilder().addALong(petId).addALong(uPet.getTier()).addAllALong(aLong).build());
                    Actions.save(user, "user", "pet_evolve", "id", petId, "tier", uPet.getTier());
                } else addErrResponse();
            }
        } else addErrResponse(error);
    }

    private void passiveUp() {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int petId = aLong.get(0).intValue();
        int passiveIndex = aLong.get(1).intValue();

        ResPetEntity resPet = ResMonster.getPet(petId);
        if (resPet == null) return;

        UserPetEntity uPet = mUser.getResources().getPet(petId);
        if (uPet == null) {
            addErrResponse(getLang(Lang.pet_not_own));
            return;
        }

        if (passiveIndex > uPet.getTier()) {
            addErrResponse(getLang(Lang.pet_required_evolution));
            return;
        }
        List<Long> requiredRes = null;
        switch (passiveIndex) {
            case 1:
                requiredRes = CfgPet.getResPassive1(uPet.getPassive1());
                break;
            case 2:
                requiredRes = CfgPet.getResPassive2(uPet.getPassive2());
                break;
            case 3:
                requiredRes = CfgPet.getResPassive3(uPet.getPassive3());
                break;
            case 4:
                requiredRes = CfgPet.getResPassive4(uPet.getPassive4());
                break;
        }
        if (requiredRes == null) {
            addErrResponse(getLang(Lang.pet_max_skill));
            return;
        }

        String error = Bonus.checkMoney(mUser, requiredRes);
        if (StringHelper.isEmpty(error)) {
            List<Long> aBonus = Bonus.receiveListItem(mUser, "pet_passive", requiredRes);
            if (aBonus.isEmpty()) addErrResponse();
            else {
                uPet.increasePassive(passiveIndex, 1);
                if (uPet.isMaxPassive()) {
                    uPet.setRune1(1);
                    uPet.setRune2(1);
                    uPet.setRune3(1);
                }
                if (DBJPA.update(uPet)) {
                    addResponse(Pbmethod.CommonVector.newBuilder().addALong(petId).addALong(passiveIndex).addALong(uPet.getPassive(passiveIndex)).addAllALong(aBonus).build());
                    Actions.save(user, "user", "pet_evolve", "id", petId, "tier", uPet.getTier());
                } else {
                    uPet.increasePassive(passiveIndex, -1);
                    uPet.setRune1(0);
                    uPet.setRune2(0);
                    uPet.setRune3(0);
                    addErrResponse();
                }
            }
        } else addErrResponse(error);
    }
    //endregion

    //region Logic
    //endregion

    //region Database
    private boolean dbTest() {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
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
