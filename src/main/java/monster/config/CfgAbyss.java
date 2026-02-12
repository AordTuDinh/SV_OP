package monster.config;

import com.google.common.collect.ImmutableList;
import com.google.gson.Gson;
import grep.database.DBJPA;
import grep.helper.GUtil;
import grep.helper.GsonUtil;
import grep.helper.LogicUtil;
import grep.helper.StringHelper;
import grep.log.Logs;
import lombok.Getter;
import monster.dao.mapping.UserHeroEntity;
import monster.dao.mapping.UserHeroTopEntity;
import monster.dao.mapping.UserInteriorItemEntity;
import monster.dao.mapping.main.*;
import monster.service.db.DBResource;

import java.text.SimpleDateFormat;
import java.util.*;

public class CfgAbyss {
    public static DataConfig config;
    public static Map<Integer, ResAbyssQuestEntity> resQuestMapByQuestId = new HashMap<>();
    public static Map<Integer, ResAbyssHeroTypeEntity> resAbyssHeroTypeMapByTypeId = new HashMap<>();
    public static Map<Integer, ResAbyssFormationEntity> resAbyssFormationMapById = new HashMap<>();
    public static Map<Integer, List<ResAbyssQuestEntity>> resAbyssQuestMapByTypeId = new HashMap<>();
    public static Map<Integer, QuestData> questDataMapByPosition = new HashMap<>();
    public static List<ResAbyssRewardEntity> listResAbyssReward;
    public static Map<Integer, ResAbyssRewardEntity> resAbyssRewardMapById = new HashMap<>();
    public static String defaultUserAbyssStatus = "";
    public static final int STYLE_NUMBER = 1;
    public static final int STYLE_FACTION = 2;
    public static final int STYLE_CLASS = 3;
    public static final int STYLE_HERO_KEY = 4;

    public static final int WIN = 1;
    public static final int WIN_WITH_NUM_FACTION = 2;
    public static final int WIN_ALL_IN_1_FACTION = 3;
    public static final int KILL_FRONT_NUM = 4;
    public static final int KILL_BACK_NUM = 5;
    public static final int WIN_WITHOUT_FACTION_X2 = 6;
    public static final int WIN_WITH_HERO_KEY_X2 = 7;
    public static final int WIN_WITH_HERO_NUM_FACTION_X2 = 8;
    public static final int WIN_WITH_ALL_DIFF_FACTION = 9;
    public static final int WIN_WITH_ROUND_NUM = 10;
    public static final int WIN_WITHOUT_CLASS_X2 = 11;
    public static final int WIN_WITHOUT_DEAD_HERO_NUM = 12;

    public static void loadConfig(String strJson) {
        config = new Gson().fromJson(strJson, DataConfig.class);
        config.init();

        List<ResAbyssQuestEntity> aResQuest = DBResource.instance.getList(CfgServer.DB_MAIN + "res_abyss_quest", ResAbyssQuestEntity.class);
        if (aResQuest == null || aResQuest.isEmpty()) throw new NullPointerException();
        resQuestMapByQuestId.clear();
        for (ResAbyssQuestEntity resQuest : aResQuest) {
            resQuestMapByQuestId.put(resQuest.getQuestId(), resQuest);
        }

        List<ResAbyssHeroTypeEntity> aResHeroType = DBJPA.getList(CfgServer.DB_MAIN + "res_abyss_hero_type", ResAbyssHeroTypeEntity.class);
        if (aResHeroType == null || aResHeroType.isEmpty()) throw new NullPointerException();
        resAbyssHeroTypeMapByTypeId.clear();
        for (ResAbyssHeroTypeEntity resHeroType : aResHeroType) {
            resAbyssHeroTypeMapByTypeId.put(resHeroType.getTypeId(), resHeroType);
        }

        List<ResAbyssFormationEntity> aResFormation = DBJPA.getList(CfgServer.DB_MAIN + "res_abyss_formation", ResAbyssFormationEntity.class);
        if (aResFormation == null || aResFormation.isEmpty()) throw new NullPointerException();
        resAbyssFormationMapById.clear();
        for (ResAbyssFormationEntity resFormation : aResFormation) {
            resAbyssFormationMapById.put(resFormation.getId(), resFormation);
        }

        listResAbyssReward = DBResource.instance.getList(CfgServer.DB_MAIN + "res_abyss_reward", ResAbyssRewardEntity.class);
        if (listResAbyssReward == null || listResAbyssReward.isEmpty()) throw new NullPointerException();
        resAbyssRewardMapById.clear();
        for (ResAbyssRewardEntity resAbyssReward : listResAbyssReward) {
            resAbyssRewardMapById.put(resAbyssReward.getId(), resAbyssReward);
        }

        List<ResAbyssQuestTypeEntity> aResQuestType = DBResource.instance.getList(CfgServer.DB_MAIN + "res_abyss_quest_type", ResAbyssQuestTypeEntity.class);
        if (aResQuestType == null || aResQuestType.isEmpty()) throw new NullPointerException();

        for (ResAbyssQuestTypeEntity resQuestType : aResQuestType) {
            for (ResAbyssQuestEntity resQuest : aResQuest) {
                if (resQuest.getTypeId() != resQuestType.getTypeId()) continue;
                if (!resAbyssQuestMapByTypeId.containsKey(resQuest.getTypeId())) {
                    resAbyssQuestMapByTypeId.put(resQuest.getTypeId(), new ArrayList<>(Collections.singletonList(resQuest)));
                } else {
                    List<ResAbyssQuestEntity> aResQuestByType = resAbyssQuestMapByTypeId.get(resQuest.getTypeId());
                    aResQuestByType.add(resQuest);
                }
            }
        }

        questDataMapByPosition.clear();
        List<List<Integer>> aQuestStatus = new ArrayList<>();
        for (int i = 0; i < config.questData.size(); i++) {
            QuestData questData = config.questData.get(i);
            questDataMapByPosition.put(i, questData);

            List<Integer> questStatus = new ArrayList<>();
            for (int questId : questData.getAllQuestId()) {
                questStatus.add(questId);
                questStatus.add(0);
            }
            aQuestStatus.add(questStatus);
        }
        defaultUserAbyssStatus = StringHelper.toDBString(aQuestStatus);
    }

    public class DataConfig {
        @Getter
        private int numberPosition;
        @Getter
        private String open;
        @Getter
        private String close;
        private List<QuestData> questData;
        private List<Integer> formation;

        public ImmutableList<QuestData> getQuestData() {
            return ImmutableList.copyOf(questData);
        }

        private List<Integer> getFormation() {
            return ImmutableList.copyOf(formation);
        }

        public void init() {
        }
    }


    public class QuestData {
        private List<Integer> allQuestId;
        private List<List<Long>> allQuestBonus;

        public ImmutableList<Integer> getAllQuestId() {
            return ImmutableList.copyOf(allQuestId);
        }

        public ImmutableList<ImmutableList<Long>> getAllQuestBonus() {
            return GsonUtil.toImmutable(allQuestBonus);
        }

        public List<Long> getBonusInfoForClient(){
            List<Long> bonusInfoForClient = new ArrayList<>();
            for (int i = 0; i < allQuestBonus.size(); i++) {
                if (i != 0) bonusInfoForClient.add(-1L);
                bonusInfoForClient.addAll(allQuestBonus.get(i));
            }

            return bonusInfoForClient;
        }
    }

    public static Date getOpenDate() {
        try {
            return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(config.open);
        } catch (Exception e) {
            Logs.error(GUtil.exToString(e));
        }

        return null;
    }

    public static Date getCloseDate() {
        try {
            return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(config.open);
        } catch (Exception e) {
            Logs.error(GUtil.exToString(e));
        }

        return null;
    }

    public boolean isOpen() {
        return new Date().after(getOpenDate()) && new Date().before(getCloseDate());
    }

    public boolean isClose() {
        return !isOpen();
    }

    public static boolean isStrongerHero(UserHeroEntity uHero, UserHeroTopEntity uHeroTop, List<UserInteriorItemEntity> interiorInventory) {
        if (uHeroTop == null) return true;
        int totalGermaLevel = LogicUtil.getSumInt(GsonUtil.strToListInt(uHero.getHeroVoid()));
        int numberMaxQualityInteriorItem = interiorInventory == null || interiorInventory.isEmpty() ? 0 : CfgInterior.getAllUserInteriorItemByHeroKey(interiorInventory, uHero.getHeroId()).size();
        int totalSpecialItemLevel = LogicUtil.getSumInt(GsonUtil.strToListInt(uHero.getSpecialItem()));
        int heroStar = uHero.getStar();
        int heroLevel = uHero.getLevel();
        int treasureLevel = uHero.getTreasureInfo()[0];
        List<Integer> allInfoOfHero = new ArrayList<>(Arrays.asList(totalGermaLevel, numberMaxQualityInteriorItem, totalSpecialItemLevel,
                heroStar, heroLevel, treasureLevel));

        int anotherTotalGermaLevel = LogicUtil.getSumInt(GsonUtil.strToListInt(uHeroTop.getHeroVoid()));
        int anotherNumberMaxQualityInteriorItem = interiorInventory == null || interiorInventory.isEmpty() ? 0 : CfgInterior.getAllUserInteriorItemByHeroKey(interiorInventory, uHeroTop.getHeroId()).size();
        int anotherTotalSpecialItemLevel = LogicUtil.getSumInt(GsonUtil.strToListInt(uHeroTop.getSpecialItem()));
        int anotherHeroStar = uHeroTop.getStar();
        int anotherHeroLevel = uHeroTop.getLevel();
        int anotherTreasureLevel = uHeroTop.getTreasureInfo()[0];

        List<Integer> allInfoOfAnotherHero = new ArrayList<>(Arrays.asList(anotherTotalGermaLevel, anotherNumberMaxQualityInteriorItem, anotherTotalSpecialItemLevel,
                anotherHeroStar, anotherHeroLevel, anotherTreasureLevel));

        return isStrongerHero(allInfoOfHero, allInfoOfAnotherHero);
    }

    public static boolean isStrongerHero(UserHeroEntity uHero, UserHeroEntity anotherUHero, List<UserInteriorItemEntity> interiorInventory) {
        if (anotherUHero == null) return true;
        int totalGermaLevel = LogicUtil.getSumInt(GsonUtil.strToListInt(uHero.getHeroVoid()));
        int numberMaxQualityInteriorItem = interiorInventory == null || interiorInventory.isEmpty() ? 0 : CfgInterior.getAllUserInteriorItemByHeroKey(interiorInventory, uHero.getHeroId()).size();
        int totalSpecialItemLevel = LogicUtil.getSumInt(GsonUtil.strToListInt(uHero.getSpecialItem()));
        int heroStar = uHero.getStar();
        int heroLevel = uHero.getLevel();
        int treasureLevel = uHero.getTreasureInfo()[0];
        List<Integer> allInfoOfHero = new ArrayList<>(Arrays.asList(totalGermaLevel, numberMaxQualityInteriorItem, totalSpecialItemLevel,
                heroStar, heroLevel, treasureLevel));

        int anotherTotalGermaLevel = LogicUtil.getSumInt(GsonUtil.strToListInt(anotherUHero.getHeroVoid()));
        int anotherNumberMaxQualityInteriorItem = interiorInventory == null || interiorInventory.isEmpty() ? 0 : CfgInterior.getAllUserInteriorItemByHeroKey(interiorInventory, anotherUHero.getHeroId()).size();
        int anotherTotalSpecialItemLevel = LogicUtil.getSumInt(GsonUtil.strToListInt(anotherUHero.getSpecialItem()));
        int anotherHeroStar = anotherUHero.getStar();
        int anotherHeroLevel = anotherUHero.getLevel();
        int anotherTreasureLevel = anotherUHero.getTreasureInfo()[0];

        List<Integer> allInfoOfAnotherHero = new ArrayList<>(Arrays.asList(anotherTotalGermaLevel, anotherNumberMaxQualityInteriorItem, anotherTotalSpecialItemLevel,
                anotherHeroStar, anotherHeroLevel, anotherTreasureLevel));

        return isStrongerHero(allInfoOfHero, allInfoOfAnotherHero);
    }

    private static boolean isStrongerHero(List<Integer> allInfoOfHero, List<Integer> allInfoOfAnotherHero) {
        for (int i = 0; i < allInfoOfHero.size(); i++) {
            int infoOfHero = allInfoOfHero.get(i);
            int infoOfAnotherHero = allInfoOfAnotherHero.get(i);

            if (infoOfHero > infoOfAnotherHero) return true;
            if (infoOfHero < infoOfAnotherHero) return false;
        }

        return true;
    }

    public static ResAbyssFormationEntity getAbyssFormationForPosition(int positionIndex) {
        return resAbyssFormationMapById.get(config.getFormation().get(positionIndex));
    }

    public static String getDefaultChosenReward() {
        List<Integer> listChosenReward = new ArrayList<>();
        for (ResAbyssRewardEntity resAbyssReward : listResAbyssReward) {
            listChosenReward.add(resAbyssReward.getId());
            listChosenReward.add(0);
        }

        return StringHelper.toDBString(listChosenReward);
    }

    public static boolean canReceiveReward(ResAbyssRewardEntity resAbyssReward, int tower2Level) {
        return tower2Level >= resAbyssReward.getTarget();
    }
}
