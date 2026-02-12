package monster.controller;

import com.google.gson.JsonArray;
import com.google.gson.JsonPrimitive;
import grep.database.DBJPA;
import grep.helper.GsonUtil;
import grep.log.Logs;
import monster.config.*;
import monster.config.lang.Lang;
import monster.config.penum.EventType;
import monster.config.penum.MaterialType;
import monster.config.penum.Quest2Type;
import monster.dao.mapping.ClanEntity;
import monster.dao.mapping.UserClanEntity;
import monster.dao.mapping.UserMaterialEntity;
import monster.protocol.CommonProto;
import monster.service.battle.common.config.HeroType;
import monster.service.monitor.ClanMonitor;
import monster.service.monitor.EventMonitor;
import monster.service.resource.ResHero;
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

public class ClanSkillHandler extends AHandler {
    static final String KEY_DATA = "user_clan";
    UserClanEntity userClan;
    ClanEntity clan;

    @Override
    public AHandler newInstance() {
        return new ClanSkillHandler();
    }

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(CLAN_SKILL_STATUS, CLAN_SKILL_UPGRADE, CLAN_SKILL_RESET, CLAN_SKILL_RESET_FEE);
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

        clan = ClanMonitor.getClan(user.getClan());
        if (clan == null) {
            addErrResponse(getLang(Lang.no_permission));
            return;
        }
        userClan = mUser.getCache().getUserClan(this, mUser);
        if (userClan == null) return;

        try {
            switch (actionId) {
                case CLAN_SKILL_STATUS:
                    status();
                    break;
                case CLAN_SKILL_UPGRADE:
                    upgrade();
                    break;
                case CLAN_SKILL_RESET:
                    reset();
                    break;
                case CLAN_SKILL_RESET_FEE:
                    resetStatus();
                    break;
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    //region Handle service
    void status() {
        Pbmethod.ListCommonVector.Builder builder = Pbmethod.ListCommonVector.newBuilder();
        JSONArray arrSkills = JSONArray.fromObject(userClan.getSkills());
        for (int indexClass = 0; indexClass < arrSkills.size(); indexClass++) {
            CfgClanSkill.BuffInfo buffClass = CfgClanSkill.buffOrder[indexClass];
            JSONArray arr = arrSkills.getJSONArray(indexClass);
            for (int indexLevel = 0; indexLevel < arr.size(); indexLevel++) {
                int skillLevel = arr.getInt(indexLevel);
                Pbmethod.CommonVector.Builder cmm = Pbmethod.CommonVector.newBuilder();
                cmm.addALong(arr.getInt(indexLevel)).addALong(CfgClanSkill.config.feeUpgrade[indexLevel].gold.length - 1);
                cmm.addALong(CfgClanSkill.config.feeUpgrade[indexLevel].getGoldRequired(skillLevel)).addALong(CfgClanSkill.config.feeUpgrade[indexLevel].getCoinRequired(skillLevel));

                CfgClanSkill.PointInfo pointInfo = buffClass.buffs[indexLevel];
//                cmm.addAString(buffClass.name + " " + pointInfo.name).addAString(pointInfo.getDescription(buffClass.name, arr.getInt(indexLevel)));
                cmm.addAString(pointInfo.getName(mUser.getLang())).addAString(pointInfo.getDescription(mUser.getLang(), buffClass.name, arr.getInt(indexLevel)));
                if (indexLevel == 0 || arr.getInt(indexLevel - 1) >= 10) cmm.addAString("");
                else cmm.addAString(getLang(Lang.clan_skill_message_1));
                builder.addAVector(cmm);
            }
        }
        addResponse(builder.build());
    }

    void upgrade() {
//        if (CfgServer.maintain(this)) {
//            return;
//        }
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int classIndex = aLong.get(0).intValue(), skillIndex = aLong.get(1).intValue();
        JSONArray arrSkills = JSONArray.fromObject(userClan.getSkills());
        JSONArray arrLevel = arrSkills.getJSONArray(classIndex);
        int skillLevel = arrLevel.getInt(skillIndex);
        int feeGold = CfgClanSkill.config.feeUpgrade[skillIndex].getGoldRequired(skillLevel);
        int feeCoin = CfgClanSkill.config.feeUpgrade[skillIndex].getCoinRequired(skillLevel);
        if (feeCoin == -1 || feeGold == -1) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }
        UserMaterialEntity userMaterial = mUser.getResources().getMaterial(MaterialType.GUILD_COIN);
        if (user.getGold() < feeGold) {
            addErrResponse(getLang(Lang.err_not_enough_gold));
            return;
        }
        if (userMaterial == null || userMaterial.getNumber() < feeCoin) {
            addErrResponse(getLang(Lang.err_not_enough_material));
            return;
        }

        if (skillIndex > 0 && arrLevel.getInt(skillIndex - 1) < 10) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }

        arrLevel.set(skillIndex, skillLevel + 1);
        arrSkills.set(classIndex, arrLevel);

        List<Long> viewBonus = new ArrayList<>();
        viewBonus.addAll(Bonus.viewGold(-feeGold));
        viewBonus.addAll(Bonus.viewMaterial(MaterialType.GUILD_COIN, -feeCoin));
        List<Long> aBonus = Bonus.receiveListItem(mUser, "clan_skill", viewBonus);
        if (aBonus.isEmpty()) {
            addErrResponse();
            return;
        }

        if (dbUpgradeSkill(arrSkills.toString())) {
            userClan.setSkills(arrSkills.toString());

            CfgClanSkill.BuffInfo buffClass = CfgClanSkill.buffOrder[classIndex];
            String className = buffClass.name;

            Pbmethod.CommonVector.Builder cmm = Pbmethod.CommonVector.newBuilder();
            cmm.addALong(skillLevel + 1).addALong(CfgClanSkill.config.feeUpgrade[skillIndex].gold.length - 1);
            cmm.addALong(CfgClanSkill.config.feeUpgrade[skillIndex].getGoldRequired(skillLevel + 1)).addALong(CfgClanSkill.config.feeUpgrade[skillIndex].getCoinRequired(skillLevel + 1));
            cmm.addALong(user.getGold()).addALong(userMaterial.getNumber());
            cmm.addALong(skillLevel + 1 >= 10 ? 1 : 0);

            CfgClanSkill.PointInfo pointInfo = buffClass.buffs[skillIndex];
            cmm.addAString(pointInfo.getName(mUser.getLang())).addAString(pointInfo.getDescription(mUser.getLang(), className, skillLevel + 1));
            cmm.addAString("");
            addResponse(cmm.build());

            HeroType heroClass = CfgClanSkill.mIndexToClass.get(classIndex);
            mUser.getResources().heroes.stream()
                    .filter(hero -> ResHero.getHero(hero.getHeroId()).getHeroClass() == heroClass)
                    .forEach(hero -> hero.calculatePointHero(mUser));
            Actions.save(user, "clan_skill", "upgrade", "classIndex", classIndex, "level", arrLevel.toString());
            EventMonitor.getInstance().addDropItem(user.getId(), EventType.UPGRADE_SKILL_CLAN);
            // quest 2
            CfgDailyQuest.upgradeQuest2Number(mUser, user, Quest2Type.UPGRADE_CLAN_SKILL, 1);
        } else addErrResponse();
    }

    void resetStatus() {
        String skillsReset = userClan.getSkillsReset();
        if (skillsReset == null || skillsReset.length() < 5) skillsReset = "[0,0,0,0,0,0]";
        JsonArray arr = GsonUtil.parseJsonArray(skillsReset);

        Pbmethod.CommonVector.Builder builder = Pbmethod.CommonVector.newBuilder();
        for (int i = 0; i < arr.size(); i++) builder.addALong(arr.get(i).getAsLong() == 0 ? 0 : 2000);

        addResponse(builder.build());
    }

    void reset() {
//        if (true) {
//            addErrResponse(getLang(Lang.user_function_maintain));
//            return;
//        }
        int classIndex = (int) CommonProto.parseCommonVector(requestData).getALong(0);

        // TODO tinh fee reset
        String skillsReset = userClan.getSkillsReset();
        if (skillsReset == null || skillsReset.length() < 5) skillsReset = "[0,0,0,0,0,0]";
        JsonArray arr = GsonUtil.parseJsonArray(skillsReset);

        int feeGem = arr.get(classIndex).getAsInt() == 0 ? 0 : 2000;
        arr.set(classIndex, new JsonPrimitive(1));

        if (user.getGem() < feeGem) {
            addErrResponse(getLang(Lang.err_not_enough_gem));
            return;
        }

        JsonArray arrSkills1 = GsonUtil.parseJsonArray(userClan.getSkills());
        List<Long> aLong1 = CfgClanSkill.calculateReturnResource(arrSkills1.get(classIndex).getAsJsonArray());
        if (aLong1 == null) {
            addErrResponse(getLang(Lang.clan_skill_reset_error));
            return;
        }

        JsonArray arrSkills2 = GsonUtil.parseJsonArray(userClan.getSkills2());
        List<Long> aLong2 = CfgClanSkill2.calculateReturnResource(arrSkills2.get(classIndex).getAsJsonArray());
        if (aLong2 == null) {
            addErrResponse(getLang(Lang.clan_skill_reset_error));
            return;
        }
        List<Long> aLong = Bonus.merge(aLong1, aLong2);

        arrSkills1.set(classIndex, GsonUtil.parseJsonArray("[0,0,0,0,0,0,0,0]"));
        arrSkills2.set(classIndex, GsonUtil.parseJsonArray("[0,0,0,0,0,0,0,0]"));
        if (dbResetSkill(arrSkills1.toString(), arrSkills2.toString(), -feeGem, arr.toString())) {
            user.addGem(-feeGem);
            aLong = Bonus.receiveListItem(mUser, "reset_skill_" + classIndex, aLong);
            aLong.add((long) Bonus.BONUS_GEM);
            aLong.add(user.getGem());
            aLong.add((long) -feeGem);
            Actions.logGem(user, "reset_skill_" + classIndex, -feeGem);

            userClan.setSkills(arrSkills1.toString());
            userClan.setSkills2(arrSkills2.toString());
            userClan.setSkillsReset(arr.toString());

            addResponse(getCommonVector(aLong));

            HeroType heroClass = CfgClanSkill.mIndexToClass.get(classIndex);
            mUser.getResources().heroes.stream()
                    .filter(hero -> ResHero.getHero(hero.getHeroId()).getHeroClass() == heroClass)
                    .forEach(hero -> hero.calculatePointHero(mUser));
        } else addErrResponse();
    }
    //endregion

    //region Logic
    //endregion

    //region Database Access
    boolean dbResetSkill(String skill1Data, String skill2Data, int gemRequired, String resetSkills) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();

            Query query = session.createNativeQuery("update user_clan set skills=:skill, skills2=:skill2, skills_reset=:resetSkills where user_id=" + user.getId());
            query.setParameter("skill", skill1Data);
            query.setParameter("skill2", skill2Data);
            query.setParameter("resetSkills", resetSkills);
            query.executeUpdate();

            session.createNativeQuery("update user set gem=gem+(" + gemRequired + ") where id=" + user.getId()).executeUpdate();

            session.getTransaction().commit();
            return true;
        } catch (Exception ex) {
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
        return false;
    }

    boolean dbUpgradeSkill(String skillData) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();

            Query query = session.createNativeQuery("update user_clan set skills=:skill where user_id=" + user.getId());
            query.setParameter("skill", skillData);
            query.executeUpdate();

            session.getTransaction().commit();
            return true;
        } catch (Exception ex) {
            Logs.error(ex);
        } finally {
            closeSession(session);
        }
        return false;
    }
    //endregion

}
