package monster.object;

import com.google.gson.Gson;
import grep.database.DBJPA;
import grep.log.Logs;
import lombok.Builder;
import monster.config.CfgArenaSwap;
import monster.config.CfgServer;
import monster.dao.mapping.UserArenaSwapCacheEntity;
import monster.dao.mapping.main.ConfigEntity;

import java.util.*;
import java.util.stream.Collectors;

@Builder
public class SwapPointReceive {

    public void process(int eventId) {
        boolean needReset = false;
//        CfgArenaSwap.RankPoint[] ranks = CfgArenaSwap.config.rankPoint;
//        for (CfgArenaSwap.RankPoint rankPoint : ranks) {
        List<UserArenaSwapCacheEntity> aUser = getListByRank();
        while (!aUser.isEmpty()) {
            needReset = true;
            List<String> aSql = new ArrayList<>();
            Map<Integer, List<Integer>> mPoint = getMapPoint(aUser);
            mPoint.forEach((point, userIds) -> {
                String strUserIds = userIds.stream().map(userId -> String.valueOf(userId)).collect(Collectors.joining(","));
                aSql.add(String.format("update user_arena_swap set point=point+%s where user_id in (" + strUserIds + ") and event_id=%s", point, eventId));
            });
            String strIds = aUser.stream().map(user -> String.valueOf(user.getId())).collect(Collectors.joining(","));
            aSql.add("update user_arena_swap_cache set receive=1 where id in (" + strIds + ")");
            DBJPA.rawSQL(aSql);
            aUser = getListByRank();
        }
//        }
        if (needReset) {
            CfgArenaSwap.clearCache();
            Logs.warn("Arena Swap Clean");
        }
    }

    public void doJob(int eventId) {
//
//        if (!StringHelper.isEmpty(validCluster)) {
//            CfgArenaSwap.RankPoint[] ranks = CfgArenaSwap.config.rankPoint;
//            long curTime = System.currentTimeMillis();
//            for (CfgArenaSwap.RankPoint rankPoint : ranks) {
//                int total = 0;
//                System.out.println("start a rank: " + rankPoint.rank[0] + " " + rankPoint.rank[1]);
//                long aaaa = System.currentTimeMillis();
//                List<UserArenaSwapCacheEntity> aUser = getListByRank(rankPoint.rank[0], rankPoint.rank[1]);
//                System.out.println("--> xx = " + (System.currentTimeMillis() - aaaa));
//                while (!aUser.isEmpty()) {
//                    total += aUser.size();
//                    List<String> aSql = new ArrayList<>();
//                    Map<Integer, List<Integer>> mPoint = getMapPoint(aUser, rankPoint.point);
//                    mPoint.forEach((point, userIds) -> {
//                        String strUserIds = userIds.stream().map(userId -> String.valueOf(userId)).collect(Collectors.joining(","));
////                        aSql.add(String.format("update user_arena_swap set point=point+%s where user_id in (" + strUserIds + ") and event_id=%s", point, eventId));
////                        System.out.println(String.format("update user_arena_swap set point=point+%s where user_id in (" + strUserIds + ") and event_id=%s", point, eventId));
//                    });
//                    long xxx = System.currentTimeMillis();
//                    String strIds = aUser.stream().map(user -> String.valueOf(user.getId())).collect(Collectors.joining(","));
//                    aSql.add("update user_arena_swap_cache set receive=1 where id in (" + strIds + ")");
//                    DBJPA.rawSQL(aSql);
//                    System.out.println("--> 1 = " + (System.currentTimeMillis() - xxx));
//                    aUser = getListByRank(rankPoint.rank[0], rankPoint.rank[1]);
//                    System.out.println("--> 2 = " + (System.currentTimeMillis() - xxx));
//                }
//                System.out.println(rankPoint.point + " --> " + (System.currentTimeMillis() - curTime) + " " + total);
//                curTime = System.currentTimeMillis();
//            }
//        }
    }

    private Map<Integer, List<Integer>> getMapPoint(List<UserArenaSwapCacheEntity> aUser) {
        Map<Integer, Integer> mUser = new HashMap<>();
        for (UserArenaSwapCacheEntity swapUser : aUser) {
            if (!mUser.containsKey(swapUser.getUserId())) mUser.put(swapUser.getUserId(), 0);
            mUser.put(swapUser.getUserId(), CfgArenaSwap.getPointRank(swapUser.getRank()) + mUser.get(swapUser.getUserId()));
        }
        Map<Integer, List<Integer>> mPoint = new HashMap<>();
        mUser.forEach((userId, p) -> {
            if (!mPoint.containsKey(p)) mPoint.put(p, new ArrayList<>());
            mPoint.get(p).add(userId);
        });
        return mPoint;
    }

    private List<UserArenaSwapCacheEntity> getListByRank() {
        return DBJPA.getList("user_arena_swap_cache", Arrays.asList("receive", 0, "physical_server", CfgServer.serverId), " limit 50", UserArenaSwapCacheEntity.class);
    }
}
