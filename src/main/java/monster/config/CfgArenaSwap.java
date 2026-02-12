package monster.config;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.google.gson.Gson;
import grep.database.DBJPA;
import grep.database.DBJPA2;
import grep.helper.DateTime;
import grep.helper.GUtil;
import grep.log.Logs;
import monster.config.lang.Lang;
import monster.config.penum.BattleType;
import monster.dao.ArenaDAO;
import monster.dao.mapping.UserArenaSwapEntity;
import monster.dao.mapping.UserArenaSwapFinalEntity;
import monster.dao.mapping.UserEntity;
import monster.object.BattleTeam;
import monster.object.RewardEntity;
import monster.service.battle.dependence.BattleResultEntity;
import monster.service.battle.dependence.BattleUtil;
import monster.service.monitor.UserOnline;
import monster.util.DBHelper;

import javax.persistence.EntityManager;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@SuppressWarnings({"rawtypes", "unchecked"})
public class CfgArenaSwap {
    public static int STATE_CLOSED = 0, STATE_SWAP = 1, STATE_FINAL = 2;
    public static DataConfig config;
    public static Map<Integer, Integer> mCluster = new HashMap<>(); // danh sách sv id được tham gia thvđ thuộc cluster nào
    public static Set<String> mAvailableCluster = new HashSet<>();

    public static boolean isServerEnable(int serverId) {
        Date dateOpen = CfgHero.dateOpenServer.get(serverId);
        if (dateOpen == null) return false;
        Calendar ca = Calendar.getInstance();
        ca.add(Calendar.DATE, -28);
        return dateOpen.before(ca.getTime());
    }

    /**
     * @return state của sự kiện
     * - đóng
     * - đánh đổi chỗ
     * - chuẩn bị chung kết
     */
    public static int getState() {
        return getState(Calendar.getInstance());
    }

    public static int getState(Calendar ca) {
        if (CfgServer.isTestServer()) {
            return STATE_SWAP;
        }
        int numberDayPassed = (int) DateTime.numberDayPassed(config.startDate, ca.getTime());
        int numberEventDay = numberDayPassed % 14;
        if (numberEventDay == 0 && Calendar.getInstance().get(Calendar.HOUR_OF_DAY) < 10) return STATE_CLOSED;
        if (numberEventDay < 3) return STATE_SWAP; // Đánh đổi chỗ 3 ngày
        if (numberEventDay == 3) {
            if (ca.get(Calendar.HOUR_OF_DAY) < 10) return STATE_SWAP;
            else return STATE_FINAL;
        }
        if (numberEventDay == 4) {
            return STATE_FINAL;
//            if (ca.get(Calendar.HOUR_OF_DAY) < 22)
//            return STATE_CLOSED;
        }
        return STATE_CLOSED;
    }

    //region Cache UserArena
    private static Map<Integer, LoadingCache<Integer, UserArenaSwapEntity>> mCache = new HashMap<>();

    private static synchronized LoadingCache<Integer, UserArenaSwapEntity> getCache(int serverId) {
        int cluster = getCluster(serverId);
        if (!mCache.containsKey(cluster)) {
            mAvailableCluster.add(String.valueOf(cluster));
            mCache.put(cluster, CacheBuilder.newBuilder().maximumSize(3000).expireAfterAccess(1, TimeUnit.HOURS).build(new CacheLoader<Integer, UserArenaSwapEntity>() {
                @Override
                public UserArenaSwapEntity load(Integer userId) throws Exception {
                    int eventId = getEventId();
                    UserArenaSwapEntity userArena = dbGetUserArena(eventId, userId);
                    if (userArena != null) {
                        if (userArena.getUserId() == -1) { // chưa đăng ký
                            userArena = genNewSwapArena(eventId, userId, UserOnline.getDbUser(userId).getServer());
                        }
                        return userArena;
                    }
                    return null;
                }
            }));
        }
        return mCache.get(cluster);
    }

    private static synchronized UserArenaSwapEntity genNewSwapArena(int eventId, int userId, int serverId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            int cluster = getCluster(serverId);
            Object obj = session.createNativeQuery(String.format("select max(`user_rank`) from user_arena_swap where cluster=%s and event_id=%s", cluster, eventId)).getSingleResult();
            int maxRank = obj == null ? 0 : new Integer(obj.toString());

            UserArenaSwapEntity userArena = new UserArenaSwapEntity(userId, serverId);
            userArena.setCluster(cluster);
            userArena.setEventId(eventId);
            userArena.setRank(maxRank + 1);

            session.getTransaction().begin();
            session.persist(userArena);
            session.getTransaction().commit();
            return userArena;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }
        return null;
    }

    private static UserArenaSwapEntity dbGetUserArena(int eventId, int userId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            List<UserArenaSwapEntity> aUserArena = session.createNativeQuery("select * from user_arena_swap where user_id=" + userId + " and event_id=" + eventId, UserArenaSwapEntity.class).getResultList();
            return aUserArena.isEmpty() ? new UserArenaSwapEntity(-1, -1) : aUserArena.get(0);
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }
        return null;
    }

    public static UserArenaSwapEntity getArenaSwap(int serverId, int userId) {
        try {
            return getCache(serverId).get(userId);
        } catch (Exception ex) {
            Logs.error(ex);
        }
        return null;
    }

    public static void clearCache() {
        mCache.forEach((key, value) -> value.invalidateAll());
    }
    //endregion

    //region final round
    public static void setupFinalRound() {
        ArenaDAO dao = new ArenaDAO();
        int eventId = getEventId();
        List<Integer> clusterIds = dao.getListCluster(eventId);
        for (Integer clusterId : clusterIds) {
            List<UserArenaSwapEntity> aUserArena = DBJPA.getList("user_arena_swap", Arrays.asList("cluster", clusterId, "event_id", eventId), "order by point desc limit 16", UserArenaSwapEntity.class);
            if (aUserArena != null && aUserArena.size() == 16) {
                Collections.shuffle(aUserArena);
                for (int i = 0; i < aUserArena.size(); i += 2) {
                    DBJPA.save(UserArenaSwapFinalEntity.builder().cluster(clusterId).eventId(eventId).userId1(aUserArena.get(i).getUserId()).userId2(aUserArena.get(i + 1).getUserId()).build());
                }
            }
        }
    }

    /**
     * @param roundIndex 1 -> 8 trận
     *                   2 tứ kết -> 4 trận
     *                   3 bán kết -> 2 trận
     *                   4 chung kết -> 1 trận
     */
    public static void processFinalRound(int roundIndex) {
        int numberMatch = Arrays.asList(8, 4, 2, 1).get(roundIndex - 1);
        int numberPreviousMatch = Arrays.asList(0, 8, 12, 14).get(roundIndex - 1);
        ArenaDAO dao = new ArenaDAO();
        int eventId = getEventId();
        List<Integer> clusterIds = dao.getListCluster(eventId);
        for (Integer clusterId : clusterIds) {
            List<UserArenaSwapFinalEntity> aUserArenaFinal = DBJPA.getList("user_arena_swap_final", Arrays.asList("cluster", clusterId, "event_id", eventId, "event_round", roundIndex), "order by id asc", UserArenaSwapFinalEntity.class);
            if (aUserArenaFinal != null && aUserArenaFinal.size() == numberMatch) {
                for (int i = 0; i < aUserArenaFinal.size(); i++)
                    processMatch(aUserArenaFinal.get(i), numberPreviousMatch + i);
                if (roundIndex < 4) processNextRound(clusterId, eventId, aUserArenaFinal, roundIndex + 1);
                else { // Xử lý xong chung kết thì trao thưởng luôn
                    sendAwardFinalRound(eventId, clusterId);
                }
            }
        }
    }

    public static void processFinalRound() {
        ArenaDAO dao = new ArenaDAO();
        int eventId = getEventId();
        List<Integer> clusterIds = dao.getListCluster(eventId);
        for (Integer clusterId : clusterIds) {
            List<UserArenaSwapFinalEntity> aUserArenaFinal = DBJPA.getList("user_arena_swap_final", Arrays.asList("cluster", clusterId, "event_id", eventId, "event_round", 1), "order by id asc", UserArenaSwapFinalEntity.class);
            if (aUserArenaFinal != null && aUserArenaFinal.size() == 8) {
                // round 1
                for (int i = 0; i < aUserArenaFinal.size(); i++) processMatch(aUserArenaFinal.get(i), i);

                // round 2
                aUserArenaFinal = processNextRound(clusterId, eventId, aUserArenaFinal, 2);
                for (int i = 0; i < aUserArenaFinal.size(); i++) processMatch(aUserArenaFinal.get(i), i + 8);

                // round 3
                aUserArenaFinal = processNextRound(clusterId, eventId, aUserArenaFinal, 3);
                for (int i = 0; i < aUserArenaFinal.size(); i++) processMatch(aUserArenaFinal.get(i), i + 12);

                // round 4
                aUserArenaFinal = processNextRound(clusterId, eventId, aUserArenaFinal, 4);
                for (int i = 0; i < aUserArenaFinal.size(); i++) processMatch(aUserArenaFinal.get(i), i + 14);

                // Trao thưởng
                sendAwardFinalRound(eventId, clusterId);
            }
        }
    }

    private static List<UserArenaSwapFinalEntity> processNextRound(int clusterId, int eventId, List<UserArenaSwapFinalEntity> aUserArenaFinal, int round) {
        List<UserArenaSwapFinalEntity> aUserSwapFinal = new ArrayList<>();
        for (int i = 0; i < aUserArenaFinal.size(); i += 2) {
            UserArenaSwapFinalEntity userSwap = UserArenaSwapFinalEntity.builder().cluster(clusterId).eventId(eventId).userId1(aUserArenaFinal.get(i).getWinUserId())
                    .userId2(aUserArenaFinal.get(i + 1).getWinUserId()).eventRound(round).build();
            DBJPA.save(userSwap);
            aUserSwapFinal.add(userSwap);
        }
        return aUserSwapFinal;
    }

    private static void processMatch(UserArenaSwapFinalEntity swapFinal, int matchIndex) {
        UserEntity user1 = UserOnline.getDbUser(swapFinal.getUserId1());
        UserEntity user2 = UserOnline.getDbUser(swapFinal.getUserId2());

        System.out.println("process match = " + user1.getId() + " " + user2.getId());
        if (swapFinal.getBattleId() > 0) {
            System.out.println("match already done");
            return;
        }

        UserArenaSwapEntity userArena1 = getArenaSwap(user1.getServer(), user1.getId());
        UserArenaSwapEntity userArena2 = getArenaSwap(user2.getServer(), user2.getId());
        if (user1 != null && user2 != null && userArena1 != null && userArena2 != null) {
            String title = Lang.getTitle("title_corrida_fight");
//            String title = Lang.instance().isVi() ? "Đấu trường CORRIDA: %s vs %s" : "CORRIDA Arena: %s vs %s";

            BattleTeam team1 = userArena1.getDefTeamEntity(), team2 = userArena2.getDefTeamEntity();
            if (team1 != null) team1.fakedOdd();
            if (team2 != null) team2.fakedOdd();

            if (team1 == null || team2 == null) {
                if (team1 == null) {
                    if (DBJPA.update("user_arena_swap_final", Arrays.asList("win1", 0, "win2", 2, "battle_id", -1, "number", 0), Arrays.asList("id", swapFinal.getId()))) {
                        DBJPA.rawSQL(String.format("update user_arena_swap_bet set result=if(bet_number=%s,1,2) where event_id=%s and match_index=%s and cluster_id=%s",
                                2, userArena1.getEventId(), matchIndex, swapFinal.getCluster()));
                        swapFinal.setWin1(0);
                        swapFinal.setWin2(2);
                        swapFinal.setBattleId(-1);
                    }
                } else {
                    if (DBJPA.update("user_arena_swap_final", Arrays.asList("win1", 2, "win2", 0, "battle_id", -1, "number", 0), Arrays.asList("id", swapFinal.getId()))) {
                        DBJPA.rawSQL(String.format("update user_arena_swap_bet set result=if(bet_number=%s,1,2) where event_id=%s and match_index=%s and cluster_id=%s",
                                2, userArena1.getEventId(), matchIndex, swapFinal.getCluster()));
                        swapFinal.setWin1(2);
                        swapFinal.setWin2(0);
                        swapFinal.setBattleId(-1);
                    }
                }
            } else if (userArena1.getPower() >= userArena2.getPower()) {
                BattleResultEntity battleResult = BattleUtil.battle(BattleType.CORRIDA, team1.getAHero(), team1.getAPet(), team2.getAHero(), team1.getAPet()).setBattleType(BattleType.CORRIDA);
                battleResult.toProto(user1, user2, String.format(title, user1.getName(), user2.getName()));
                if (DBJPA.update("user_arena_swap_final", Arrays.asList("win1", battleResult.results[0], "win2", battleResult.results[1],
                        "battle_id", battleResult.battleId, "number", battleResult.getHighestDamage()), Arrays.asList("id", swapFinal.getId()))) {
                    DBJPA.rawSQL(String.format("update user_arena_swap_bet set result=if(bet_number=%s,1,2) where event_id=%s and match_index=%s and cluster_id=%s",
                            battleResult.getHighestDamage() % 2 == 0 ? 2 : 1, userArena1.getEventId(), matchIndex, swapFinal.getCluster()));
                    swapFinal.setWin1(battleResult.results[0]);
                    swapFinal.setWin2(battleResult.results[1]);
                    swapFinal.setBattleId((int) battleResult.battleId);
                }
            } else {
                BattleResultEntity battleResult = BattleUtil.battle(BattleType.CORRIDA, team2.getAHero(), team2.getAPet(), team1.getAHero(), team1.getAPet()).setBattleType(BattleType.CORRIDA);
                battleResult.toProto(user2, user1, String.format(title, user2.getName(), user1.getName()));

                if (DBJPA.update("user_arena_swap_final", Arrays.asList("win1", battleResult.results[1], "win2", battleResult.results[0],
                        "battle_id", battleResult.battleId, "number", battleResult.getHighestDamage()), Arrays.asList("id", swapFinal.getId()))) {
                    DBJPA.rawSQL(String.format("update user_arena_swap_bet set result=if(bet_number=%s,1,2) where event_id=%s and match_index=%s and cluster_id=%s",
                            battleResult.getHighestDamage() % 2 == 0 ? 2 : 1, userArena1.getEventId(), matchIndex, swapFinal.getCluster()));
                    swapFinal.setWin1(battleResult.results[1]);
                    swapFinal.setWin2(battleResult.results[0]);
                    swapFinal.setBattleId((int) battleResult.battleId);
                }
            }
        }
    }

    public static void sendAwardFinalRound(int eventId, int clusterId) {
        List<UserArenaSwapFinalEntity> aFinal = DBJPA.getList("user_arena_swap_final", Arrays.asList("event_id", eventId, "cluster", clusterId), "", UserArenaSwapFinalEntity.class);
        if (aFinal != null) {
            List<String> sqls = new ArrayList<>();
            // round 1
            aFinal.stream().filter(arena -> arena.getEventRound() == 1).forEach(arena -> {
                int userId = arena.getLooseUserId();
                List<Long> bonus = config.getBonusFinal(9);
                sqls.add(DBHelper.sqlMail(userId, Lang.getTitle("title_corrida_final"), Lang.getTitle("content_corrida_final") + 16, bonus.toString()));
//                sqls.add(DBHelper.sqlMail(userId, "Đấu trường CORRIDA", "Chúc mừng bạn đã lọt vào top 16", bonus.toString()));
            });

            // round 2
            aFinal.stream().filter(arena -> arena.getEventRound() == 2).forEach(arena -> {
                int userId = arena.getLooseUserId();
                List<Long> bonus = config.getBonusFinal(5);
                sqls.add(DBHelper.sqlMail(userId, Lang.getTitle("title_corrida_final"), Lang.getTitle("content_corrida_final") + 8, bonus.toString()));
//                sqls.add(DBHelper.sqlMail(userId, "Đấu trường CORRIDA", "Chúc mừng bạn đã lọt vào top 8", bonus.toString()));
            });

            // round 3
            aFinal.stream().filter(arena -> arena.getEventRound() == 3).forEach(arena -> {
                int userId = arena.getLooseUserId();
                List<Long> bonus = config.getBonusFinal(3);
                sqls.add(DBHelper.sqlMail(userId, Lang.getTitle("title_corrida_final"), Lang.getTitle("content_corrida_final") + 4, bonus.toString()));
//                sqls.add(DBHelper.sqlMail(userId, "Đấu trường CORRIDA", "Chúc mừng bạn đã lọt vào top 4", bonus.toString()));
            });

            // round 4
            aFinal.stream().filter(arena -> arena.getEventRound() == 4).forEach(arena -> {
                sqls.add(DBHelper.sqlMail(arena.getLooseUserId(), Lang.getTitle("title_corrida_final"), Lang.getTitle("content_corrida_final") + 2, config.getBonusFinal(2).toString()));
                sqls.add(DBHelper.sqlMail(arena.getWinUserId(), Lang.getTitle("title_corrida_final"), Lang.getTitle("content_corrida_final_top1"), config.getBonusFinal(1).toString()));
//                sqls.add(DBHelper.sqlMail(arena.getLooseUserId(), "Đấu trường CORRIDA", CfgTitle.getTitle("content_corrida_final") + 2, config.getBonusFinal(2).toString()));
//                sqls.add(DBHelper.sqlMail(arena.getWinUserId(), "Đấu trường CORRIDA", "Chúc mừng bạn đã vô địch Đấu trường CORRIDA", config.getBonusFinal(1).toString()));
            });

            sqls.forEach(System.out::println);
            DBJPA2.rawSQL(sqls);
        }
    }
    //endregion

    public static void main(String[] args) {
        for (int i = 0; i < 300; i++) {
            System.out.println(i + " " + getCluster(i));
        }
    }

    public static int getCluster(int serverId) {
        int clusterId = (serverId - 4) / config.numberServerInGroup;
        return clusterId + 1;
//        Integer clusterId = mCluster.get(serverId);
//        return clusterId == null ? 0 : clusterId;
    }

    public static String getAvailableCluster() {
        try {
            return mAvailableCluster.stream().collect(Collectors.joining(","));
        } catch (Exception ex) {
            Logs.error(ex);
        }
        return null;
    }

    /**
     * @return eventId hiện tại hoặc quá khứ gần nhất
     * edit: 2 tuần đánh 1 lần, chỉ đánh khi eventId chẵn
     */
    public static int getEventId() {
        if (CfgServer.isTestServer()) return 1;
        int numberDayPassed = (int) DateTime.numberDayPassed(config.startDate, new Date());
        return numberDayPassed / 14;
    }

    /**
     * @return thời gian tới lần thay đổi state tiếp theo
     */
    public static long getCountdown() {
//        if (CfgServer.isRealServer()) return DateTime.DAY_SECOND * 30;

        Calendar ca = Calendar.getInstance();
        int numberDayPassed = (int) DateTime.numberDayPassed(config.startDate, ca.getTime());
        int numberEventDay = numberDayPassed % 14;
        if (numberEventDay == 0 && Calendar.getInstance().get(Calendar.HOUR_OF_DAY) < 10) {
            int hour = 9 - ca.get(Calendar.HOUR_OF_DAY);
            int min = 60 - ca.get(Calendar.MINUTE) - 1;
            int sec = 60 - ca.get(Calendar.SECOND);
            return hour * 3600 + min * 60 + sec;
        } else if (numberEventDay < 3) { // thời gian đánh đổi chỗ
            int hour = 24 - ca.get(Calendar.HOUR_OF_DAY) - 1 - 14;
            int min = 60 - ca.get(Calendar.MINUTE) - 1;
            int sec = 60 - ca.get(Calendar.SECOND);
            return hour * 3600 + min * 60 + sec + (3 - numberEventDay) * DateTime.DAY_SECOND;
        } else if (numberEventDay == 3) {
            if (ca.get(Calendar.HOUR_OF_DAY) < 10) { // ngày cuối đánh tới 10h sáng
                int hour = 9 - ca.get(Calendar.HOUR_OF_DAY);
                int min = 60 - ca.get(Calendar.MINUTE) - 1;
                int sec = 60 - ca.get(Calendar.SECOND);
                return hour * 3600 + min * 60 + sec;
            }
            int hour = 24 - ca.get(Calendar.HOUR_OF_DAY) - 1;
            int min = 60 - ca.get(Calendar.MINUTE) - 1;
            int sec = 60 - ca.get(Calendar.SECOND);
            return hour * 3600 + min * 60 + sec + DateTime.HOUR_SECOND * 19;
        } else if (numberEventDay == 4) {
            if (ca.get(Calendar.HOUR_OF_DAY) < 19) { // countdown to 8 team
                int hour = 19 - ca.get(Calendar.HOUR_OF_DAY) - 1;
                int min = 60 - ca.get(Calendar.MINUTE) - 1;
                int sec = 60 - ca.get(Calendar.SECOND);
                return hour * 3600 + min * 60 + sec;
            } else if (ca.get(Calendar.HOUR_OF_DAY) < 20) { // countdown to tư kết
                int hour = 20 - ca.get(Calendar.HOUR_OF_DAY) - 1;
                int min = 60 - ca.get(Calendar.MINUTE) - 1;
                int sec = 60 - ca.get(Calendar.SECOND);
                return hour * 3600 + min * 60 + sec;
            } else if (ca.get(Calendar.HOUR_OF_DAY) < 21) { // countdown to bán kết
                int hour = 21 - ca.get(Calendar.HOUR_OF_DAY) - 1;
                int min = 60 - ca.get(Calendar.MINUTE) - 1;
                int sec = 60 - ca.get(Calendar.SECOND);
                return hour * 3600 + min * 60 + sec;
            } else if (ca.get(Calendar.HOUR_OF_DAY) < 22) { // countdown to chung kết
                int hour = 22 - ca.get(Calendar.HOUR_OF_DAY) - 1;
                int min = 60 - ca.get(Calendar.MINUTE) - 1;
                int sec = 60 - ca.get(Calendar.SECOND);
                return hour * 3600 + min * 60 + sec;
            }
        }
        int hour = 24 - ca.get(Calendar.HOUR_OF_DAY) - 1;
        int min = 60 - ca.get(Calendar.MINUTE) - 1;
        int sec = 60 - ca.get(Calendar.SECOND);
        return hour * 3600 + min * 60 + sec + (13 - numberEventDay) * DateTime.DAY_SECOND + 10 * DateTime.HOUR_SECOND;
    }

    public static boolean forceClosed() {
        return forceClosed(Calendar.getInstance());
    }

    public static boolean forceClosed(Calendar ca) {
        if (CfgServer.isTestServer()) return false;

        int numberDayPassed = (int) DateTime.numberDayPassed(config.startDate, ca.getTime());
        int numberEventDay = numberDayPassed % 14;
        return numberEventDay == 0 && ca.get(Calendar.HOUR_OF_DAY) < 10;
    }

    public static int getPointRank(int rank) {
        for (RankPoint rankPoint : config.rankPoint) {
            if (rankPoint.inRank(rank)) return rankPoint.point;
        }
        return 10;
    }

    public static boolean isStateClosed() {
        return getState() == STATE_CLOSED;
    }

    public static boolean isStateSwap() {
        return getState() == STATE_SWAP;
    }

    public static boolean isStateFinal() {
        return getState() == STATE_FINAL;
    }

    public static void loadConfig(String strJson) {
        config = new Gson().fromJson(strJson, DataConfig.class);
        config.init();
    }

    public class DataConfig {
        public int maxAttack, finalDay, feeTicket, maxBuyTicket, numberServerInGroup;
        public List<Integer> eventDays;
        public String strStartDate;
        public Date startDate;
        public RankPoint[] rankPoint;
        public List<List<Integer>> cluster;
        public RewardEntity[] bonusSeason, bonusFinal;

        public void init() {
            try {
                startDate = DateTime.get_yyyyMMdd().parse(strStartDate);
            } catch (Exception ex) {
                ex.printStackTrace();
            }
            mCluster = new HashMap<>();
            for (int i = 0; i < cluster.size(); i++) {
                for (Integer value : cluster.get(i)) {
                    mCluster.put(value, i + 1);
                }
            }
        }

        public List<Long> getBonusFinal(int rank) {
            for (RewardEntity rewardEntity : bonusFinal) {
                if (rewardEntity.inRank(rank)) return rewardEntity.bonus;
            }
            return null;
        }

        public List<Long> getBonusSeason(int rank) {
            for (RewardEntity rewardEntity : bonusSeason) {
                if (rewardEntity.inRank(rank)) return rewardEntity.bonus;
            }
            return null;
        }
    }

    public class RankPoint {
        public int[] rank;
        public int point;

        private boolean inRank(int rank) {
            return this.rank[0] <= rank && rank <= this.rank[1];
        }
    }

}
