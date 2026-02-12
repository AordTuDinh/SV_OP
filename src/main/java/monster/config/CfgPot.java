package monster.config;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import grep.database.DBJPA;
import grep.helper.GsonUtil;
import grep.helper.LogicUtil;
import grep.helper.StringHelper;
import lombok.Getter;
import monster.dao.mapping.main.*;
import monster.service.db.DBResource;

import java.util.*;
import java.util.stream.Collectors;

public class CfgPot {
    public static DataConfig config;
    public static Map<Integer, ResPotMapEntity> mPotMap = new HashMap<>();
    public static List<Integer> aMapId = new ArrayList<>();
    public static Map<Integer, List<Long>> mBonus = new HashMap<>();
    private static Map<Integer, List<ResRelicEntity>> mRelicByRank = new HashMap<>();
    private static Map<Integer, ResRelicEntity> mRelic = new HashMap<>();

    public static void loadConfig(String strJson) {
        config = new Gson().fromJson(strJson, DataConfig.class);
        config.init();

        List<ResPotMapEntity> aResMap = DBJPA.getList(CfgServer.DB_MAIN + "res_pot_map", ResPotMapEntity.class);
        if (aResMap == null) throw new NullPointerException();
        mPotMap.clear();
        aMapId.clear();
        for (ResPotMapEntity resMap : aResMap) {
            aMapId.add(resMap.getMapId());
            mPotMap.put(resMap.getMapId(), resMap);
        }

        List<ResPotBonusEntity> aResBonus = DBJPA.getList(CfgServer.DB_MAIN + "res_pot_bonus", ResPotBonusEntity.class);
        if (aResBonus == null) throw new NullPointerException();
        mBonus.clear();
        for (ResPotBonusEntity resBonus : aResBonus) {
            mBonus.put(resBonus.getBonusId(), resBonus.getABonus());
        }

        mRelicByRank.clear();
        List<ResRelicEntity> aRelic = DBResource.getInstance().getList(CfgServer.DB_MAIN + "res_relic", Arrays.asList("finish", 1), "", ResRelicEntity.class);
        for (ResRelicEntity relic : aRelic) {
            relic.init();
            if (!mRelicByRank.containsKey(relic.getRrank())) mRelicByRank.put(relic.getRrank(), new ArrayList<>());
            mRelicByRank.get(relic.getRrank()).add(relic);
            mRelic.put(relic.getId(), relic);
        }

    }

    @Getter
    public class DataConfig {
        private int numberMap;
        private RankMonster rankMonster;
        private List<Integer> cloneHeroIds;

        public void init() {


        }
    }

    @Getter
    public class RankMonster {
        private List<Integer> rank, xPower;
    }

    public static JsonArray getMap(int mapId, int mapMode) {
        ResPotMapEntity resMap = mPotMap.get(mapId);
        return GsonUtil.parseJsonArray(resMap.getData());
    }

    public static int getXPower(int monsterRank) {
        List<Integer> aRank = config.getRankMonster().rank;
        List<Integer> aXPower = config.getRankMonster().xPower;
        for (int i = 0; i < aRank.size(); i++) {
           if (aRank.get(i) == monsterRank) return aXPower.get(i);
        }

        return 0;
    }

    public static List<Integer> getRandomRelic(int mapType) {
        int rarePercent = 0, epicPercent = 0, legendPercent = 100;
//        if (mapType == LabyrinthMapType.BROWN_FLAG.id) { // 80 rare, 20 epic
//            rarePercent = 80;
//            epicPercent = 100;
//            legendPercent = 0;
//        } else if (mapType == LabyrinthMapType.RED_FLAG.id) { // 80 epic, 20 leg
//            rarePercent = 0;
//            epicPercent = 80;
//            legendPercent = 100;
//        } else if (mapType == LabyrinthMapType.MINI_BOSS.id) {
//            return new ArrayList<>();
//        }

        List<Integer> rate = new ArrayList<>(Arrays.asList(50,30,20));
        List<Integer> aRelicRankId = new ArrayList<>(Arrays.asList(1,2,3));
        int relicRankId = LogicUtil.getRandomByRate(aRelicRankId,rate);
//                Random rand = new Random();
//        int typePercent = rand.nextInt(100), relicRankId = 1;
//        if (typePercent < rarePercent) relicRankId = 1;
//        else if (relicRankId < epicPercent) relicRankId = 2;
//        else if (relicRankId < legendPercent) relicRankId = 3;

        List<Integer> ids = new ArrayList<>();
        List<ResRelicEntity> aRelic = mRelicByRank.get(relicRankId);

        if (aRelic.size() < 3) return aRelic.stream().map(ResRelicEntity::getId).collect(Collectors.toList());
        while (ids.size() < 3) {
            int newId = LogicUtil.getRandom(aRelic).getId();
            if (!ids.contains(newId)) ids.add(newId);
        }
        return ids;
    }

    public static ResRelicEntity getRelic(int relicId) {
        return mRelic.get(relicId);
    }

    public static Map<Integer, PotAbstractObject> getSuperObjectFromJsonMappedById(JsonArray values){
        Map<Integer, PotAbstractObject> mObject = new HashMap<>();
        for (int i = 0; i < values.size(); i++) {
            JsonObject obj = values.get(i).getAsJsonObject();
            String type = obj.get("type").getAsString();
            int objId = obj.get("id").getAsInt();
            switch (type) {
                case "portal":
                    mObject.put(objId, new Gson().fromJson(obj.toString(), PotPortalObject.class));
                    break;
                case "switchDoor":
                    mObject.put(objId, new Gson().fromJson(obj.toString(), PotSwitchDoorObject.class));
                    break;
                case "door":
                    mObject.put(objId, new Gson().fromJson(obj.toString(), PotDoorObject.class));
                    break;
                case "switchBlock":
                    mObject.put(objId, new Gson().fromJson(obj.toString(), PotSwitchBlockObject.class));
                    break;
                case "block":
                    mObject.put(objId, new Gson().fromJson(obj.toString(), PotBlockObject.class));
                    break;
                case "turret":
                    mObject.put(objId, new Gson().fromJson(obj.toString(), PotTurretObject.class));
                    break;
                case "rail":
                    mObject.put(objId, new Gson().fromJson(obj.toString(), PotRailObject.class));
                    break;
                case "jumpGateEntrance":
                    mObject.put(objId, new Gson().fromJson(obj.toString(), PotJumpGateEntranceObject.class));
                    break;
                case "jumpGateExit":
                    mObject.put(objId, new Gson().fromJson(obj.toString(), PotJumpGateExitObject.class));
                    break;
                case "collapseGround":
                    mObject.put(objId, new Gson().fromJson(obj.toString(), PotCollapseGroundObject.class));
                    break;
                case "monster":
                    mObject.put(objId, new Gson().fromJson(obj.toString(), PotMonsterObject.class));
                    break;
                case "chest":
                    mObject.put(objId, new Gson().fromJson(obj.toString(), PotChestObject.class));
                    break;
                case "reviveJar":
                    mObject.put(objId, new Gson().fromJson(obj.toString(), PotReviveJarObject.class));
                    break;
                case "supportStation":
                    mObject.put(objId, new Gson().fromJson(obj.toString(), PotSupportStationObject.class));
                    break;
                case "healingRice":
                    mObject.put(objId, new Gson().fromJson(obj.toString(), PotHealingRiceObject.class));
                    break;
            }
        }

        return mObject;
    }

    public static String toJson(Map<Integer, PotAbstractObject> objectsMapById){
        String json = "[";
        int i = 1;
        for (PotAbstractObject obj : objectsMapById.values()) {
            if (obj == null) continue;
            String str = i != objectsMapById.values().size() ? "," : "";
            json += obj.toJson() + str;
            i++;
        }
        json += "]";

        return json;
    }
}
