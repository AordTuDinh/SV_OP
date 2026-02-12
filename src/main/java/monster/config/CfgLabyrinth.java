package monster.config;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import grep.database.DBJPA;
import grep.helper.DateTime;
import grep.helper.GsonUtil;
import grep.helper.NumberUtil;
import monster.config.penum.LabyrinthMapType;
import monster.dao.mapping.UserHeroEntity;
import monster.dao.mapping.UserLabyrinthEntity;
import monster.dao.mapping.main.ResLabyrinthMapEntity;
import monster.dao.mapping.main.ResRelicEntity;
import monster.object.BattleTeam;
import monster.object.LabyrinthHero;
import monster.object.LabyrinthMap;
import monster.object.MyUser;
import monster.service.battle.common.entity.HeroInfoEntity;
import monster.service.battle.dependence.BattleBuilder;
import monster.service.db.DBResource;

import java.util.*;
import java.util.stream.Collectors;

@SuppressWarnings({"rawtypes", "unchecked"})
public class CfgLabyrinth {
    public static DataConfig config;
    public static final int maxFloor = 3, mapModeEasy = 1, mapModeHard = 2;
    private static Map<String, List<ResLabyrinthMapEntity>> mMap = new HashMap<>();
    private static Map<Integer, List<ResRelicEntity>> mRelicByRank = new HashMap<>();
    private static Map<Integer, ResRelicEntity> mRelic = new HashMap<>();

    public static int getCloneHeroId() {
        return config.cloneHeroIds.get(NumberUtil.getRandom(config.cloneHeroIds.size()));
    }

    public static long getCountdown() {
        long timeEndDay = DateTime.secondsUntilEndDay();
//        if (true) return timeEndDay;
        int dayPass = (int) DateTime.numberDayPassed(config.startDate);
        if (dayPass % 2 == 0) return timeEndDay;
        return timeEndDay + DateTime.DAY_SECOND;
    }

    public static int getEventId() {
        int numberDayPassed = (int) DateTime.numberDayPassed(config.startDate, new Date());
//        if (true) return numberDayPassed;
        return numberDayPassed / 2;
    }

    public static JsonArray getMap(int floor, int mapMode) {
        List<ResLabyrinthMapEntity> aMap = mMap.get((floor + 1) + "_" + mapMode);
        return GsonUtil.parseJsonArray(aMap.get(new Random().nextInt(aMap.size())).getData());
    }

    public static ResRelicEntity getRelic(int relicId) {
        return mRelic.get(relicId);
    }

    public static List<Integer> getRandomRelic(int mapType) {
        int rarePercent = 0, epicPercent = 0, legendPercent = 100;
        if (mapType == LabyrinthMapType.BROWN_FLAG.id) { // 80 rare, 20 epic
            rarePercent = 80;
            epicPercent = 100;
            legendPercent = 0;
        } else if (mapType == LabyrinthMapType.RED_FLAG.id) { // 80 epic, 20 leg
            rarePercent = 0;
            epicPercent = 80;
            legendPercent = 100;
        } else if (mapType == LabyrinthMapType.MINI_BOSS.id) {
            return new ArrayList<>();
        }
        Random rand = new Random();
        int typePercent = rand.nextInt(100), relicRankId = 1;
        if (typePercent < rarePercent) relicRankId = 1;
        else if (relicRankId < epicPercent) relicRankId = 2;
        else if (relicRankId < legendPercent) relicRankId = 3;

        List<Integer> ids = new ArrayList<>();
        List<ResRelicEntity> aRelic = mRelicByRank.get(relicRankId);

        if (aRelic.size() < 3) return aRelic.stream().map(ResRelicEntity::getId).collect(Collectors.toList());
        while (ids.size() < 3) {
            int newId = aRelic.get(rand.nextInt(aRelic.size())).getId();
            if (!ids.contains(newId)) ids.add(newId);
        }
        return ids;
    }

    /**
     * lấy top hero của người chơi rồi đổi Id
     *
     * @param cloneHero : top tướng mạnh nhất của người chơi
     */
    public static BattleTeam getMiniBoss(MyUser mUser, LabyrinthHero cloneHero) {

        HeroInfoEntity[] aMiniBoss = new HeroInfoEntity[]{null, null, null, null, null, null};
        for (int i = 0; i < 3; i++) {
            Random rand = new Random();
            int bossId = config.miniBossId.get(rand.nextInt(config.miniBossId.size()));

            HeroInfoEntity bossHero = null;
            if (cloneHero.id > 0) {
                bossHero = mUser.getResources().getHero(cloneHero.id).toHeroInfo();
            } else {
                bossHero = cloneHero.hero.cloneHero();
            }
            bossHero.heroId = bossId;
            bossHero.point.setStartHpPercent(-1);
            aMiniBoss[i + 2] = bossHero;
        }

        return BattleTeam.builder().aHero(aMiniBoss).build();
    }

    public static void loadConfig(String strJson) {
        config = new Gson().fromJson(strJson, DataConfig.class);
        config.init();

        mMap.clear();
        List<ResLabyrinthMapEntity> maps = DBResource.getInstance().getList(CfgServer.DB_MAIN + "res_labyrinth_map", ResLabyrinthMapEntity.class);
        for (ResLabyrinthMapEntity map : maps) {
            if (!mMap.containsKey(map.getK())) mMap.put(map.getK(), new ArrayList<>());
            mMap.get(map.getK()).add(map);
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

    public class DataConfig {
        public String strStartDate;
        public List<Integer> cloneHeroIds;
        public List<List<Long>> levelBonus, miniBossBonus;
        public List<Integer> xPower, miniBossId;
        public int hardModeXBonus, hardModeXPower, miniBossXPower;
        public Date startDate;

        public void init() {
            try {
                startDate = DateTime.get_yyyyMMdd().parse(strStartDate);
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }

        public int getXPower(int floor, int row) {
            return xPower.get(floor * 10 + row - 1);
        }

        public List<Long> getLevelBonus(int floor, int row) {
            int levelIndex = floor * 10 + row - 1;
            if (config.levelBonus.size() > levelIndex) return config.levelBonus.get(levelIndex);
            return new ArrayList<>();
        }

        public List<Long> getMiniBossBonus() {
            return config.miniBossBonus.get(new Random().nextInt(config.miniBossBonus.size()));
        }
    }

}
