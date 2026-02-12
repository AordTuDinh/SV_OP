package monster.controller;

import grep.database.DBJPA;
import grep.helper.GUtil;
import grep.log.Logs;
import monster.config.CfgChallenge;
import monster.config.CfgDailyQuest;
import monster.config.CfgUser;
import monster.config.lang.Lang;
import monster.config.penum.*;
import monster.dao.mapping.UserCampaignEntity;
import monster.dao.mapping.main.ResCampaignEntity;
import monster.object.BattleTeam;
import monster.protocol.CommonProto;
import monster.service.battle.dependence.BattleConfig;
import monster.service.battle.dependence.BattleResultEntityNew;
import monster.service.battle.dependence.BattleUtil;
import monster.service.monitor.EventMonitor;
import monster.service.monitor.TopMonitor;
import monster.service.resource.ResCampaign;
import monster.service.user.Bonus;
import monster.service.user.UserTeam;
import protocol.Pbmethod;

import javax.persistence.EntityManager;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Only campaign here
 */
public class CampaignHandler extends AHandler {

    final String KEY_DATA = "campaign";

    @Override
    public AHandler newInstance() {
        return new CampaignHandler();
    }

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(CAMPAIGN_STATUS, CAMPAIGN_EQUIP_TEAM, CAMPAIGN_GET_AWARDS, CAMPAIGN_GET_LOOTS,
                CAMPAIGN_TOP, CAMPAIGN_BATTLE, CAMPAIGN_SELECT_MAP_AUTO);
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
                case CAMPAIGN_STATUS:
                    status();
                    break;
                case CAMPAIGN_EQUIP_TEAM:
                    break;
                case CAMPAIGN_GET_AWARDS:
                    getAwards();
                    break;
                case CAMPAIGN_GET_LOOTS:
                    getLootsOld();
                    break;
                case CAMPAIGN_BATTLE:
                    attack();
                    break;
                case CAMPAIGN_TOP:
                    top();
                    break;
                case CAMPAIGN_SELECT_MAP_AUTO:
                    selectMap();
                    break;
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    //region Handle service
    void attack() {
        int oldLevel = user.getLevel();
        UserCampaignEntity campaign = getCampaign();
        if (campaign != null) {
            List<Long> heroIds = CommonProto.parseCommonVector(requestData).getALongList();
            if (campaign.getLevel() != campaign.getLevelAuto() || heroIds.size() != BattleConfig.TEAM_INPUT) {
                addErrResponse(getLang(Lang.err_params));
                return;
            }
            ResCampaignEntity resCampaign = ResCampaign.getCampaign(campaign.getLevel());
            if (user.getLevel() < resCampaign.getRequireLevel()) {
                addErrResponse(getLang(Lang.user_function_level_required, resCampaign.getRequireLevel()));
                return;
            }
            BattleTeam myTeam = BattleTeam.getInstance(mUser, heroIds);
            if (!myTeam.isOk()) {
                addErrResponse(getLang(Lang.err_team_invalid));
                return;
            }
            BattleResultEntityNew battleResult = BattleUtil.battleNew(myTeam.getAHero(), myTeam.getAPet(), resCampaign.getAMonster(), null);

            String title = Lang.getTitle("title_campaign");
            Pbmethod.PbListBattleResult.Builder builder = battleResult.toProto(user, title + campaign.getLevel());
            if (battleResult.isWin()) {
                List<Long> retBonus = Bonus.receiveListItem(mUser, "campaign_map", resCampaign.getWinBonus());
                if (retBonus.isEmpty()) {
                    addErrResponse();
                    return;
                }
                if (campaign.getLevel() == campaign.getLevelAuto()) {
                    CfgChallenge.updateIfBetterChallenge(mUser, ChallengeType.STRONG_HOLD, campaign.getLevel() / 10);
//                    if (campaign.getLevel() % 10 == 0) {
//                        DBJPA.updateNumber("user_campaign", Arrays.asList("level", 1), Arrays.asList("user_id", user.getId()));
//                        campaign.setLevel(campaign.getLevel() + 1);
//                    } else {
                    DBJPA.updateNumber("user_campaign", Arrays.asList("level", 1, "level_auto", 1), Arrays.asList("user_id", user.getId()));
                    campaign.setLevel(campaign.getLevel() + 1);
                    campaign.setLevelAuto(campaign.getLevelAuto() + 1);
//                    }
                }
                builder.addAllABonus(retBonus);
                EventMonitor.getInstance().addDropItem(user.getId(), EventType.CAMPAIGN_LEVEL, campaign.getLevel() - 1);
                CfgDailyQuest.checkQuest2NotifyComplete(mUser, Quest2Type.CAMPAIGN);
            }
            builder.setInfo(getCommonVector(campaign.getLevel()));
            addResponse(builder.build());

            UserTeam.saveOrUpdateUserTeam(user, TeamType.CAMPAIGN, myTeam, battleResult.atkPower);
        }
        if (user.getLevel() > oldLevel) {
            CfgChallenge.updateIfBetterChallenge(mUser, ChallengeType.UPGRADE_LEVEL, user.getLevel());
            addResponse(LEVEL_BONUS, getCommonVector(Bonus.receiveListItem(mUser, "level_up", Bonus.viewGem(10 * (user.getLevel() - oldLevel)))));
            EventMonitor.getInstance().addDropItem(user.getId(), EventType.USER_LEVEL_UP, user.getLevel());
            CfgDailyQuest.checkQuest2NotifyComplete(mUser, Quest2Type.USER_LEVEL);
        }
    }

    void selectMap() {
        UserCampaignEntity campaign = getCampaign();
        if (campaign != null) {
            int mapLevel = (int) CommonProto.parseCommonVector(requestData).getALong(0);
            mapLevel = campaign.getLevel();
            if (mapLevel < 1 || mapLevel > campaign.getLevel()) {
                addErrResponse(getLang(Lang.err_params));
                return;
            } else if (mapLevel == campaign.getLevelAuto()) {
                addResponse(null);
                return;
            }
            if (DBJPA.update("user_campaign", Arrays.asList("level_auto", mapLevel), Arrays.asList("user_id", user.getId()))) {
                campaign.setLevelAuto(mapLevel);
                addResponse(null);
            } else addErrResponse();
        }
    }

    List<Long> getLoots() {
        UserCampaignEntity campaign = getCampaign();
        if (campaign != null) {
            List<Long> aLoot = campaign.getLoots();
//            if (aLoot.isEmpty()) addErrResponse("Chưa có phần thưởng");
//            else
            if (campaign.resetLoots()) {
                return Bonus.receiveListItem(mUser, "campaign_loots", aLoot);
//                List<Long> retBonus = Bonus.receiveListItem(mUser, "campaign_loots", aLoot);
//                addResponse(CAMPAIGN_GET_LOOTS, CommonProto.getCommonVectorProto(retBonus, null));
            }
//            else addErrResponse();
        }
        return new ArrayList<>();
    }

    void getLootsOld() {
        UserCampaignEntity campaign = getCampaign();
        if (campaign != null) {
            List<Long> aLoot = campaign.getLoots();
            if (aLoot.isEmpty()) addErrResponse(getLang(Lang.no_reward_yet));
            else if (campaign.resetLoots()) {
                List<Long> retBonus = Bonus.receiveListItem(mUser, "campaign_loots", aLoot);
                addResponse(CAMPAIGN_GET_LOOTS, CommonProto.getCommonVectorProto(retBonus, null));
            } else addErrResponse();
        }
    }

    void getAwards() {
        UserCampaignEntity campaign = getCampaign();
        if (campaign != null) {
            if (campaign.getGold() == 0) return;
            int oldLevel = user.getLevel();
            int vipPercent = CfgUser.getVipAutoCampaign(user.getVip());
            List<Long> aBonus = new ArrayList<>();
            aBonus.addAll(Bonus.view(Bonus.BONUS_GOLD, (int) (campaign.getGold() + campaign.getGold() * vipPercent / 100)));
            aBonus.addAll(Bonus.viewMaterial(MaterialType.SPIRIT, (int) (campaign.getSpirit() + campaign.getSpirit() * vipPercent / 100)));
            aBonus.addAll(Bonus.view(Bonus.BONUS_EXP, (int) (campaign.getExp() + campaign.getExp() * vipPercent / 100)));

            if (campaign.resetAwards()) {
                List<Long> retBonus = Bonus.receiveListItem(mUser, "campaign_awards", aBonus);
                if (retBonus.isEmpty()) {
                    addErrResponse();
                    return;
                }
                CfgDailyQuest.addQuest(mUser, QuestType.CAMPAIGN_REWARD);
                if (user.getLevel() > oldLevel) {
                    addResponse(LEVEL_BONUS, getCommonVector(Bonus.receiveListItem(mUser, "level_up", Bonus.viewGem(10 * (user.getLevel() - oldLevel)))));
                    CfgChallenge.updateIfBetterChallenge(mUser, ChallengeType.UPGRADE_LEVEL, user.getLevel());
                    EventMonitor.getInstance().addDropItem(user.getId(), EventType.USER_LEVEL_UP, user.getLevel());
                    CfgDailyQuest.checkQuest2NotifyComplete(mUser, Quest2Type.USER_LEVEL);
                }
                retBonus.addAll(getLoots());
                addResponse(CommonProto.getCommonVectorProto(retBonus, null));
                getLoots();
                EventMonitor.getInstance().addDropItem(user.getId(), EventType.CAMPAIGN_LOOT);
            } else addErrResponse();
        }
    }

    void status() {
        UserCampaignEntity campaign = getCampaign();
        if (campaign != null) {
            addResponse(campaign.toProto());
        }
    }

    void top() {
        addResponse(TopMonitor.getInstance().get(TopType.CAMPAIGN, String.valueOf(user.getServer())));
    }
    //endregion

    //region Logic
     UserCampaignEntity getCampaign() {
        UserCampaignEntity campaign = (UserCampaignEntity) mUser.getCache().get(KEY_DATA);
        if (campaign == null) {
            campaign = dbGetUserCampaign();
            if (campaign == null) {
                addErrResponse();
                return null;
            }
            mUser.getCache().set(KEY_DATA, campaign);
        }
        campaign.calculateReward();
        return campaign;
    }
    //endregion

    //region Database
     UserCampaignEntity dbGetUserCampaign() {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            List<UserCampaignEntity> aCampaign = session.createNativeQuery("select * from user_campaign where user_id=" + user.getId(), UserCampaignEntity.class).getResultList();
            if (aCampaign.isEmpty()) {
                UserCampaignEntity campaign = new UserCampaignEntity(user);
                session.getTransaction().begin();
                session.persist(campaign);
                session.getTransaction().commit();
                return campaign;
            }
            return aCampaign.get(0);
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return null;
    }
    //endregion
}
