package monster.config;

import com.google.gson.Gson;
import grep.database.DBJPA;
import grep.helper.GUtil;
import grep.log.Logs;
import monster.config.lang.Lang;
import monster.config.penum.Quest2Type;
import monster.config.penum.QuestType;
import monster.dao.UserDAO;
import monster.dao.mapping.UserCampaignEntity;
import monster.dao.mapping.UserEntity;
import monster.dao.mapping.UserOblivionEntity;
import monster.dao.mapping.UserQuestEntity;
import monster.dao.mapping.main.ResQuest2Entity;
import monster.object.MyUser;
import monster.protocol.CommonProto;
import monster.server.IAction;
import monster.service.user.Actions;
import net.sf.json.JSONObject;

import javax.persistence.EntityManager;
import java.util.*;

import static grep.database.SpringJPA.closeSession;

public class CfgDailyQuest {
    public static List<ResQuest2Entity> aQuest2;
    private static Map<Integer, ResQuest2Entity> mQuest2 = new HashMap<>();
    public static DataConfig config;

    public static void checkQuest2NotifyComplete(MyUser mUser, Quest2Type questType) {
        UserQuestEntity uQuest = CfgDailyQuest.getUserQuest(mUser);
        if (uQuest != null) {
            ResQuest2Entity resQuest = getResQuest(uQuest.getQuest2());
            if (resQuest != null && resQuest.getQuestType() == questType.value) {
                checkQuest2NotifyComplete(mUser, questType, uQuest, resQuest);
            }
        }
    }

    /**
     * Chú ý quest HERO_LEVEL -> cần hạn chế số lần check ntn bây giờ  : Tú: Em nghĩ nên để client check có cần update data hay k vì số lượng người
     * vào ra màn hình home nhiều, mà cứ ra là request, NV này có set theo type thì dựa vào type đó, client có thể biết được lúc nào cần gửi data, nếu k thì đọc
     * từ cache k cần ơhải request sv.
     * => cái này e đang query trực tiếp vào db nên khả năng là nặng :(
     *
     * @param mUser
     * @param questType
     * @param uQuest
     * @param resQuest
     */
    public static void checkQuest2NotifyComplete(MyUser mUser, Quest2Type questType, UserQuestEntity uQuest, ResQuest2Entity resQuest) {
        try {
            if (!uQuest.isNotifyCompleted() && getStatus(mUser, questType, uQuest, resQuest) == 2) {
                uQuest.setNotifyCompleted(true);
                if (mUser.getLang().isVi()) {
                    mUser.getMsgNotify().add(CommonProto.getPbAction(IAction.QUESST2_DONE, CommonProto.getErrorMsg("Hoàn thành nhiệm vụ tuần tự")));
                } else {
                    mUser.getMsgNotify().add(CommonProto.getPbAction(IAction.QUESST2_DONE, CommonProto.getErrorMsg("Quest completed")));
                }
            }
            int status = getStatus(mUser, questType, uQuest, resQuest);
            if (status == 2) uQuest.setQuest2Number(resQuest.getValue1());
            //protocol.Pbmethod.CommonVector.Builder builder = protocol.Pbmethod.CommonVector.newBuilder();
            // builder.addALong(status).addALong(uQuest.getQuest2()).addALong(uQuest.getQuest2number()).addALong(resQuest.getValue1());
            //mUser.getMsgNotify().add(CommonProto.getPbAction(IAction.QUEST2_STATUS, builder.build()));
        } catch (Exception ex) {
            Logs.error(mUser.getUser().getId() + ", type=" + questType.value + " -> " + new Gson().toJson(uQuest));
            throw ex;
        }
    }

    public static void upgradeQuest2Number(MyUser mUser, UserEntity user, Quest2Type type, int number) {
        // quest 2
        UserQuestEntity uQuest = CfgDailyQuest.getUserQuest(mUser);
        if (uQuest != null) {
            int quest2Number = uQuest.getQuest2number();
            ResQuest2Entity resQuest = mQuest2.get(uQuest.getQuest2());
            if (resQuest != null && resQuest.getQuestType() == type.value) {
                uQuest.setQuest2Number(quest2Number + number);
            }
            checkQuest2NotifyComplete(mUser, type, uQuest, getResQuest(uQuest.getQuest2()));
        }
    }

    public static int getStatus(MyUser mUser, Quest2Type questType, UserQuestEntity uQuest, ResQuest2Entity resQuest) {
        if (resQuest == null) return 0;

        UserEntity user = mUser.getUser();
        switch (questType) {
            case TOWER1: {
                UserOblivionEntity userO = getOblivion(mUser);
                int curLevel = userO.getLevel();
                uQuest.setQuest2Number(curLevel);
                return curLevel >= resQuest.getValue1() ? 2 : 1;
            }
            case HERO_LEVEL: {
                int curLevel = (int) mUser.getResources().getMHero().entrySet().stream().filter(hero -> hero.getValue().getLevel() >= resQuest.getValue2()).count();
                uQuest.setQuest2Number(curLevel);
                return curLevel >= resQuest.getValue1() ? 2 : 1;
            }
            case CAMPAIGN: {
                try {
                    UserCampaignEntity userCam = getCampaign(mUser);
                    int curLevel = userCam.getLevel();
                    uQuest.setQuest2Number(curLevel - 1);
                    return curLevel > resQuest.getValue1() ? 2 : 1;
                } catch (Exception ex) {
                    Logs.error(mUser.getUser().getId() + " -> type=" + questType.value + " " + resQuest + " " + uQuest.getQuest2());
                    throw ex;
                }
            }
            case USER_LEVEL: {
                int userLevel = user.getLevel();
                uQuest.setQuest2Number(userLevel);
                return userLevel >= resQuest.getValue1() ? 2 : 1;
            }
            case UPGRADE_TREASURE:
            case UPGRADE_CLAN_SKILL:
            case CELESTIAL_ATTACK:
            case HERO_SUMMON:
            case HERO_ALTAR:
            case BUY_EVENT_RAID_TURN: {
                return uQuest.getQuest2number() >= resQuest.getValue1() ? 2 : 1;
            }
        }
        return 0;
    }

    static UserCampaignEntity getCampaign(MyUser mUser) {
        UserEntity user = mUser.getUser();
        String KEY_DATA = "campaign";
        UserCampaignEntity campaign = (UserCampaignEntity) mUser.getCache().get(KEY_DATA);
        if (campaign == null) {
            campaign = dbGetUserCampaign(user);
            if (campaign == null) {
                return null;
            }
            mUser.getCache().set(KEY_DATA, campaign);
        }
        campaign.calculateReward();
        return campaign;
    }

    static UserCampaignEntity dbGetUserCampaign(UserEntity user) {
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

    static UserOblivionEntity getOblivion(MyUser mUser) {
        UserEntity user = mUser.getUser();
        String KEY_DATA = "oblivion";
        UserOblivionEntity oblivion = (UserOblivionEntity) mUser.getCache().get(KEY_DATA);
        if (oblivion == null) {
            oblivion = dbGetUserOblivion(user);
            if (oblivion == null) {
                return null;
            }
            mUser.getCache().set(KEY_DATA, oblivion);
        }
        oblivion.checkCountdown();
        return oblivion;
    }

    static UserOblivionEntity dbGetUserOblivion(UserEntity user) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            List<UserOblivionEntity> aOblivion = session.createNativeQuery("select * from user_oblivion where user_id=" + user.getId(), UserOblivionEntity.class).getResultList();
            if (aOblivion.isEmpty()) {
                UserOblivionEntity oblivion = new UserOblivionEntity(user);
                session.getTransaction().begin();
                session.persist(oblivion);
                session.getTransaction().commit();
                return oblivion;
            }
            return aOblivion.get(0);
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return null;
    }

    public static void addQuest(MyUser mUser, QuestType quest) {
        addQuest(mUser, quest, 1);
    }

    public static void addQuest(MyUser mUser, QuestType quest, int number) {
        try {
            UserQuestEntity userQuest = getUserQuest(mUser);
            if (userQuest != null) {
                userQuest.addQuest(mUser, quest, number);
            } else {
                Actions.debug(mUser.getUser(), "quest", "userquest", "null");
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    public static ResQuest2Entity getResQuest(int id) {
        return mQuest2.get(id);
    }

    public static UserQuestEntity getUserQuest(MyUser mUser) {
        UserQuestEntity quest = (UserQuestEntity) mUser.getCache().get("daily_quest");
        Actions.debug(mUser.getUser(), "quest", "questBefore", new Gson().toJson(quest));
        if (quest == null) {
            quest = new UserDAO().getQuest(mUser.getUser().getId());
            if (quest != null) mUser.getCache().set("daily_quest", quest);
        }
        if (quest != null) quest.checkData(mUser);
        Actions.debug(mUser.getUser(), "quest", "questAfter", new Gson().toJson(quest));
        return quest;
    }

    public static void loadConfig(String strJson) {
        config = new Gson().fromJson(strJson, DataConfig.class);

        aQuest2 = DBJPA.getList(CfgServer.DB_MAIN + "res_quest2", ResQuest2Entity.class);
        if (aQuest2.isEmpty()) throw new NullPointerException();
        mQuest2.clear();
        for (ResQuest2Entity quest : aQuest2) mQuest2.put(quest.getId(), quest);
    }

    public class DataConfig {
        private String finishTitle, finishTitleEn;
        public List<Long> finishBonus;
        public List<QuestObject> quests;

        public String getTitle(Lang lang) {
            return lang.get(Lang.complete_all_daily_task);
        }
    }

    public class QuestObject {
        public int id, number;
        private String title, titleEn;
        public List<Long> bonus;
        public int[] range;

        public String getTitle(Lang lang) {
            return lang.get(String.format("config_daily_quest_%s", id));
        }

        public List<Long> getBonus() {
            if (range == null) return new ArrayList<>(bonus);

            List<Long> tmp = new ArrayList<>(bonus);
            tmp.add((long) (range[0] + new Random().nextInt(range[1] - range[0])) * 1000);
            return tmp;
        }
    }
}