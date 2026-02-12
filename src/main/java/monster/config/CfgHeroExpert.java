package monster.config;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import grep.database.DBJPA;
import grep.database.DBJPA2;
import grep.helper.GsonUtil;
import grep.log.Logs;
import monster.config.lang.Lang;
import monster.config.penum.ExpertQuestType;
import monster.dao.mapping.UserDataEntity;
import monster.dao.mapping.UserHeroExpertEntity;
import monster.dao.mapping.UserMailEntity;
import monster.dao.mapping.UserPetEntity;
import monster.dao.mapping.main.ResExpertEntity;
import monster.dao.mapping.main.ResExpertQuestEntity;
import monster.object.BattleTeam;
import monster.object.ExpertAnalysis;
import monster.object.MyUser;
import monster.service.battle.common.entity.HeroInfoEntity;
import monster.service.battle.dependence.BattleResultEntity;
import monster.service.battle.dependence.BattleResultEntityNew;
import monster.service.battle.dependence.entity.SimulateHero;
import monster.service.battle.dependence.entity.SimulateResult;
import monster.service.resource.ResHero;
import monster.task.dbcache.MailCreatorCache;
import monster.util.DBHelper;
import protocol.Pbmethod;

import java.util.*;
import java.util.stream.Collectors;

@SuppressWarnings({"rawtypes", "unchecked"})
public class CfgHeroExpert {
    public static DataConfig config;
    public static Map<Integer, ResExpertQuestEntity> mExpertQuest = new HashMap<>();
    public static Map<Integer, ResExpertEntity> mExpert = new HashMap<>();
    public static List<ResExpertEntity> aExpert;

    /**
     * Số lần chiến thắng celestial
     *
     * @param mUser
     * @param heroId
     */
    public static void checkUpdate(ExpertQuestType questType, MyUser mUser, int heroId, int value) {
        if (mUser.getUser().getServer() < 4000) {
            try {
                int hero5Star = ResHero.getHero(heroId).getHero5Star();
                List<UserHeroExpertEntity> aHeroExpert = getListUserExpert(mUser);
                if (aHeroExpert != null) {
                    UserHeroExpertEntity heroExpert = aHeroExpert.stream().filter(expert -> expert.getHeroId() == hero5Star).findFirst().orElse(null);
                    if (heroExpert != null) {
                        heroExpert.checkUpdate(questType, value);
                    }
                }
            } catch (Exception ex) {
                Logs.error(ex);
            }
        }
    }

    /**
     * đạt cấp X ở hero Y
     *
     * @param mUser
     * @param heroId
     */
    public static void checkUpdateLevel(MyUser mUser, int heroId, int heroLevel) {
        if (mUser.getUser().getServer() < 4000) {
            try {
                int hero5Star = ResHero.getHero(heroId).getHero5Star();
                List<UserHeroExpertEntity> aHeroExpert = getListUserExpert(mUser);
                if (aHeroExpert != null) {
                    UserHeroExpertEntity heroExpert = aHeroExpert.stream().filter(expert -> expert.getHeroId() == hero5Star).findFirst().orElse(null);
                    if (heroExpert != null) {
                        heroExpert.checkUpdate(ExpertQuestType.HERO_LEVEL, heroLevel);
                    }
                }
            } catch (Exception ex) {
                Logs.error(ex);
            }
        }
    }

    /**
     * Update theo battle gọi từ server simulate
     * ArenaType
     * 1: đơn đấu
     * 2: liên đấu
     * 3: thiên hạ võ đấu
     * ! trong trường hợp 2 win trận cuối ko thắng vẫn tính cho tướng
     *
     * @param mUser
     * @param aSimulateResult
     */
    public static void checkUpdate(MyUser mUser, List<SimulateResult> aSimulateResult, BattleTeam myTeam, int arenaType) { // HeroInfoEntity[] aHero
        if (mUser.getUser().getServer() < 4000) {
            try {
                HeroInfoEntity[] aHero = myTeam.getAHero();
                UserPetEntity[] aPet = myTeam.getAPet();

                int team1Win = 0, team2Win = 0;
                for (SimulateResult simulateResult : aSimulateResult) {
                    if (simulateResult.teamWin == 1) team1Win++;
                    else team2Win++;
                }
                boolean isWin = team1Win > team2Win;

                List<UserHeroExpertEntity> aHeroExpert = getListUserExpert(mUser);
                if (aHeroExpert != null) {
                    ExpertAnalysis analysis = new ExpertAnalysis(isWin, arenaType);
                    for (SimulateResult result : aSimulateResult) {
                        List<Integer> heroIds = result.team1.stream().map(hero -> ResHero.getHero(hero.heroId).getHero5Star()).collect(Collectors.toList());
                        int petId = result.atkPet == null ? 0 : result.atkPet.heroId;

                        for (SimulateHero simulateHero : result.team1) {
                            analysis.addHero(simulateHero, heroIds, petId);
                        }
                    }
                    if (aSimulateResult.size() == 2 && aHero.length == 18) { // 2 trận thắng luôn
                        List<Integer> heroIds = new ArrayList<>();
                        for (int i = 12; i < aHero.length; i++) {
                            if (aHero[i] != null && aHero[i].heroId > 0)
                                heroIds.add(ResHero.getHero(aHero[i].heroId).getHero5Star());
                        }
                        int petId = aPet.length == 3 && aPet[2] != null ? aPet[2].getPetId() : 0;

                        for (int i = 12; i < aHero.length; i++) {
                            if (aHero[i] != null && aHero[i].heroId > 0)
                                analysis.addHero(new SimulateHero(aHero[i].heroId), heroIds, petId);
                        }
                    }
                    analysis.update(aHeroExpert);
                }
            } catch (Exception ex) {
                Logs.error(ex);
            }
        }
    }

    /**
     * Update theo battle trực tiếp
     *
     * @param mUser
     * @param battleResult
     */
    public static void checkUpdate(MyUser mUser, BattleResultEntity battleResult) {
//        try {
//            List<UserHeroExpertEntity> aHeroExpert = getListUserExpert(mUser);
//            if (aHeroExpert != null) {
//                for (AMode mode : battleResult.aMode) {
//                    for (HeroBattleEntity heroEntity : mode.getAtkTeam()) {
//                        UserHeroExpertEntity heroExpert = aHeroExpert.stream().filter(expert -> expert.getHeroId() == heroEntity.heroId).findFirst().orElse(null);
//                        if (heroExpert != null) {
//                            heroExpert.checkUpdateArena(battleResult.isWin(), heroEntity.numberKill, heroEntity.logDamage);
//                        }
//                    }
//                }
//            }
//        } catch (Exception ex) {
//            Logs.error(ex);
//        }
    }

    public static List<UserHeroExpertEntity> getListUserExpert(MyUser mUser) {
        List<UserHeroExpertEntity> aExpert = (List<UserHeroExpertEntity>) mUser.getCache().get("hero_expert");
        if (aExpert == null) {
            aExpert = DBJPA.getList("user_hero_expert", Arrays.asList("user_id", mUser.getUser().getId()), "", UserHeroExpertEntity.class);
            if (aExpert == null) {
                return null;
            }
            { // check data
                for (ResExpertEntity resExpertEntity : CfgHeroExpert.aExpert) {
                    if (!resExpertEntity.isDisable()) {
                        UserHeroExpertEntity userHeroExpert = aExpert.stream().filter(expert -> expert.getHeroId() == resExpertEntity.getHeroId()).findFirst().orElse(null);
                        if (userHeroExpert == null) {
                            userHeroExpert = new UserHeroExpertEntity(mUser.getUser().getId(), resExpertEntity);
                            if (DBJPA.save(userHeroExpert)) {
                                aExpert.add(userHeroExpert);
                            }
                        }
                    }
                }
            }
            mUser.getCache().set("hero_expert", aExpert);
        }
        return aExpert;
    }

    public static JsonArray getQuestId(int heroId, int questGroup) {
//        if (mExpert.get(heroId) == null) System.out.println("-----------" + heroId + "---------");
        return GsonUtil.parseJsonArray(mExpert.get(heroId).getQuestData()).get(questGroup).getAsJsonArray();
    }

    /**
     * Mảng gồm 2 phần tử
     * 1: số point hiện tại của user
     * 2: mốc phần thưởng chưa nhận -> bắt đầu từ 0
     */
    public static List<Long> getPoint(MyUser mUser) {
        String pointData = mUser.getUData().getHeroExpert();
        if (pointData == null || pointData.length() < 5) {
            pointData = "[0,0]";
        }
        return GsonUtil.strToListLong(pointData);
    }

    public static void addPoint(MyUser mUser, int addPoint) {
        try {
            List<Long> aLong = getPoint(mUser);
            aLong.set(0, aLong.get(0) + addPoint);
            mUser.getUData().setHeroExpert(aLong.toString());
            mUser.getUData().update("hero_expert", aLong.toString());
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    public static boolean addPointIndex(MyUser mUser, int addPoint) {
        return true;
    }

    public static int getPointStatus(MyUser mUser) {
        List<Long> pointStatus = getPoint(mUser);
        {
            checkPointReward(mUser.getUData(), pointStatus);
        }
        int index = pointStatus.get(1).intValue();
        if (index < config.finalPoint.size()) {
            if (config.finalPoint.get(index) < pointStatus.get(0)) return 1;
        }
        return 0;
    }

    /**
     * pointStatus[0] -> point
     * pointStatus[1] -> mốc reward
     *
     * @param pointStatus
     */
    private static void checkPointReward(UserDataEntity uData, List<Long> pointStatus) {
        int point = pointStatus.get(0).intValue(), rewardIndex = pointStatus.get(1).intValue();
        List<Long> finalPoint = CfgHeroExpert.config.finalPoint;
        List<List<Long>> finalBonus = CfgHeroExpert.config.finalBonus;

        List<UserMailEntity> aMail = new ArrayList<>();
        while (rewardIndex < finalPoint.size() && point >= finalPoint.get(rewardIndex)) {
            List<Long> bonus = finalBonus.get(rewardIndex);
            pointStatus.set(1, (long) rewardIndex + 1);
            if (uData.update("hero_expert", pointStatus.toString())) {
                uData.setHeroExpert(pointStatus.toString());

//                sqls.add(DBHelper.sqlMail(uData.getUserId(), String.format(Lang.getTitle("title_hero_expert"), finalPoint.get(rewardIndex)), "", bonus.toString()));
                aMail.add(UserMailEntity.builder().userId(uData.getUserId())
                        .title(String.format(Lang.getTitle("title_hero_expert"), finalPoint.get(rewardIndex))).bonus(bonus.toString())
                        .build());
            }
            rewardIndex++;
        }
//        DBJPA2.rawSQL(sqls);
        MailCreatorCache.sendMail(aMail);
    }

    /**
     * Kiểm tra notify ở màn hình home
     */
    public static boolean hasCacheNotify(MyUser mUser) {
        List<UserHeroExpertEntity> aHeroExpert = getListUserExpert(mUser);
        if (aHeroExpert != null) {
            for (UserHeroExpertEntity heroExpert : aHeroExpert) {
                if (heroExpert.isNotify()) return true;
            }
        }
        if (getPointStatus(mUser) == 1) return true;
        return false;
    }

    public static void loadConfig(String strJson) {
        config = new Gson().fromJson(strJson, DataConfig.class);

        aExpert = DBJPA.getList(CfgServer.DB_MAIN + "res_expert", ResExpertEntity.class);

        if (CfgServer.isRealServer())
            aExpert = DBJPA.getList(CfgServer.DB_MAIN + "res_expert", ResExpertEntity.class);
        else
            aExpert = DBJPA.getList(CfgServer.DB_MAIN + "res_expert_test", ResExpertEntity.class);

        mExpert.clear();
        aExpert.forEach(expert -> mExpert.put(expert.getHeroId(), expert));

        List<ResExpertQuestEntity> aExpertQuest = DBJPA.getList(CfgServer.DB_MAIN + "res_expert_quest", ResExpertQuestEntity.class);
        mExpertQuest.clear();
        aExpertQuest.forEach(quest -> mExpertQuest.put(quest.getId(), quest));
    }

    public class DataConfig {
        public List<Long> finalPoint;
        public List<List<Long>> finalBonus;
    }

}
