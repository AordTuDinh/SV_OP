package monster.controller;

import grep.database.DBJPA;
import grep.log.Logs;
import monster.config.CfgClanSkill;
import monster.config.CfgClanSkill2;
import monster.config.CfgDailyQuest;
import monster.config.CfgServer;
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

public class ClanSkill2Handler extends AHandler {
    static final String KEY_DATA = "user_clan";
    UserClanEntity userClan;
    ClanEntity clan;

    @Override
    public AHandler newInstance() {
        return new ClanSkill2Handler();
    }

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(CLAN_SKILL2_STATUS, CLAN_SKILL2_UPGRADE);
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

//        if (CfgServer.isRealServer()) {
//            addErrResponse(getLang(Lang.user_function_not_open));
//            return;
//        }

        clan = ClanMonitor.getClan(user.getClan());
        if (clan == null) {
            addErrResponse(getLang(Lang.no_permission));
            return;
        }
        userClan = mUser.getCache().getUserClan(this, mUser);
        if (userClan == null) return;

        try {
            switch (actionId) {
                case CLAN_SKILL2_STATUS:
                    status();
                    break;
                case CLAN_SKILL2_UPGRADE:
                    upgrade();
                    break;
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    //region Handle service
    void status() {
        Pbmethod.ListCommonVector.Builder builder = Pbmethod.ListCommonVector.newBuilder();
        JSONArray arrSkills = JSONArray.fromObject(userClan.getSkills2());

        for (int indexClass = 0; indexClass < arrSkills.size(); indexClass++) {
            CfgClanSkill2.BuffInfo buffClass = CfgClanSkill2.buffOrder[indexClass];
            JSONArray arr = arrSkills.getJSONArray(indexClass);
            for (int indexLevel = 0; indexLevel < arr.size(); indexLevel++) {
                int skillLevel = arr.getInt(indexLevel);
                Pbmethod.CommonVector.Builder cmm = Pbmethod.CommonVector.newBuilder();
                cmm.addALong(arr.getInt(indexLevel)).addALong(CfgClanSkill2.config.feeUpgrade[indexLevel].gold.length - 1);
                cmm.addALong(CfgClanSkill2.config.feeUpgrade[indexLevel].getGoldRequired(skillLevel)).addALong(CfgClanSkill2.config.feeUpgrade[indexLevel].getCoinRequired(skillLevel));

                CfgClanSkill2.PointInfo pointInfo = buffClass.buffs[indexLevel];
                cmm.addAString(pointInfo.getName(mUser.getLang())).addAString(pointInfo.getDescription(mUser.getLang(), buffClass.name, arr.getInt(indexLevel)));
                cmm.addAString("");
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
        if (!isSkill1Max(classIndex)) {
            addErrResponse(getLang(Lang.clan_skill_upgrade));
            return;
        }
        JSONArray arrSkills = JSONArray.fromObject(userClan.getSkills2());
        JSONArray arrLevel = arrSkills.getJSONArray(classIndex);
        int skillLevel = arrLevel.getInt(skillIndex);
        int feeGold = CfgClanSkill2.config.feeUpgrade[skillIndex].getGoldRequired(skillLevel);
        int feeCoin = CfgClanSkill2.config.feeUpgrade[skillIndex].getCoinRequired(skillLevel);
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

        arrLevel.set(skillIndex, skillLevel + 1);
        arrSkills.set(classIndex, arrLevel);
        List<Long> viewBonus = new ArrayList<>();
        viewBonus.addAll(Bonus.viewGold(-feeGold));
        viewBonus.addAll(Bonus.viewMaterial(MaterialType.GUILD_COIN, -feeCoin));
        List<Long> aBonus = Bonus.receiveListItem(mUser, "clan_skill2", viewBonus);
        if (aBonus.isEmpty()) {
            addErrResponse();
            return;
        }
        if (dbUpgradeSkill(arrSkills.toString())) {
            userClan.setSkills2(arrSkills.toString());

            CfgClanSkill2.BuffInfo buffClass = CfgClanSkill2.buffOrder[classIndex];
            String className = buffClass.name;

            Pbmethod.CommonVector.Builder cmm = Pbmethod.CommonVector.newBuilder();
            cmm.addALong(skillLevel + 1).addALong(CfgClanSkill2.config.feeUpgrade[skillIndex].gold.length - 1);
            cmm.addALong(CfgClanSkill2.config.feeUpgrade[skillIndex].getGoldRequired(skillLevel + 1)).addALong(CfgClanSkill2.config.feeUpgrade[skillIndex].getCoinRequired(skillLevel + 1));
            cmm.addALong(user.getGold()).addALong(userMaterial.getNumber());
            cmm.addALong(skillLevel + 1 >= 10 ? 1 : 0);

            CfgClanSkill2.PointInfo pointInfo = buffClass.buffs[skillIndex];
            cmm.addAString(pointInfo.getName(mUser.getLang())).addAString(pointInfo.getDescription(mUser.getLang(), className, skillLevel + 1));
            cmm.addAString("");
            addResponse(cmm.build());

            HeroType heroClass = CfgClanSkill2.mIndexToClass.get(classIndex);
            mUser.getResources().heroes.stream()
                    .filter(hero -> ResHero.getHero(hero.getHeroId()).getHeroClass() == heroClass)
                    .forEach(hero -> hero.calculatePointHero(mUser));
            Actions.save(user, "clan_skill2", "upgrade", "classIndex", classIndex, "level", arrLevel.toString());
            EventMonitor.getInstance().addDropItem(user.getId(), EventType.UPGRADE_SKILL_CLAN);
            CfgDailyQuest.upgradeQuest2Number(mUser, user, Quest2Type.UPGRADE_CLAN_SKILL, 1);
        } else addErrResponse();
    }

    //endregion

    //region Logic
    private boolean isSkill1Max(int classIndex) {
        JSONArray arrLevel = JSONArray.fromObject(userClan.getSkills()).getJSONArray(classIndex);
        for (int i = 0; i < arrLevel.size(); i++) {
            if (CfgClanSkill.config.feeUpgrade[i].getGoldRequired(arrLevel.getInt(i)) > 0)
                return false;
        }
        return true;
    }
    //endregion

    //region Database Access
    boolean dbUpgradeSkill(String skillData) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();

            Query query = session.createNativeQuery("update user_clan set skills2=:skill where user_id=" + user.getId());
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
