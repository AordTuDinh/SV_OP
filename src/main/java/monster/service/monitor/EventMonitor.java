package monster.service.monitor;

import com.google.gson.Gson;
import grep.helper.StringHelper;
import grep.log.Logs;
import grep.timer.ITimer;
import grep.timer.TimeCounter;
import grep.timer.TurnInfor;
import monster.cache.redis.JCacheEvent;
import monster.config.CfgServer;
import monster.config.penum.EventType;
import net.k2.GrpcClient;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class EventMonitor implements ITimer {

    public static String REDIS_KEY = "event_master";

    public EventMonitor() {
//        if (CfgServer.isTestServer()) REDIS_KEY = "event_master_test";
//        Logs.warn("Event monitor KEY = " + REDIS_KEY);
    }

    @Override
    public void doExpireTurn(int turnId) {
        if (CfgServer.serverType.equals("event")) {
            try {
                String value = JCacheEvent.getInstance().lpop(REDIS_KEY);
                while (!StringHelper.isEmpty(value)) {
                    sendGrpc(value);
                    value = JCacheEvent.getInstance().lpop(REDIS_KEY);
                }
            } catch (Exception ex) {
                Logs.error(ex);
            }
            addTimer();
        }
    }

    void sendGrpc(String value) {
        EventData data = new Gson().fromJson(value, EventData.class);
        if (GrpcClient.getInstance().sendData(data.funcType, data.aLong)) {
            Logs.event("ok -> " + value);
        } else {
            Logs.event("fail -> " + value);
            JCacheEvent.getInstance().rpush(REDIS_KEY, value);
        }
    }

    void sendGrpcDirect(EventData data) {
        String value = new Gson().toJson(data);
        if (GrpcClient.getInstance().sendData(data.funcType, data.aLong)) {
            Logs.event("ok -> " + value);
        } else {
            Logs.event("fail -> " + value);
            JCacheEvent.getInstance().rpush(REDIS_KEY, value);
        }
    }

    public void addTimer() {
        TimeCounter.getInstance().addQueue(new TurnInfor(this, 1, 1));
    }

    static EventMonitor instance;

    public static EventMonitor getInstance() {
        if (instance == null) instance = new EventMonitor();
        return instance;
    }

    public void addDropItem(int userId, EventType eventType, long number) {
        addDropItem(userId, Arrays.asList((long) eventType.value, number));
    }

    public void addDropItem(int userId, EventType eventType) {
        addDropItem(userId, Arrays.asList((long) eventType.value, 1L));
    }

    public void addDropItem(int userId, List<Long> aItem) {
        try {
            if (!aItem.isEmpty()) {
                List<Long> aLong = new ArrayList<>();
                aLong.add((long) userId);
                aLong.add(System.currentTimeMillis());
                for (int i = 0; i < aItem.size(); i += 2) {
//                    if (aDropItemId.contains(aItem.get(i))) {
                    aLong.add((long) aItem.get(i));
                    aLong.add((long) aItem.get(i + 1));
//                    }
                }
//                sendGrpcDirect(new EventData(GrpcClient.FUNC_DROP_ITEM, aLong));
                String data = new Gson().toJson(new EventData(GrpcClient.FUNC_DROP_ITEM, aLong));
                JCacheEvent.getInstance().rpush(REDIS_KEY, data);
                Logs.event(data);
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    public void addProphetSummon(int userId, List<Integer> aHeroKeys) {
        try {
            if (!aHeroKeys.isEmpty()) {
                List<Long> aLong = new ArrayList<>();
                aLong.add((long) userId);
                aLong.add((long) 1);
                aLong.add(System.currentTimeMillis());
                aHeroKeys.forEach(heroKey -> aLong.add((long) heroKey));
//                sendGrpcDirect(new EventData(GrpcClient.FUNC_HEROIC_SUMMON, aLong));
                String data = new Gson().toJson(new EventData(GrpcClient.FUNC_HEROIC_SUMMON, aLong));
                JCacheEvent.getInstance().rpush(REDIS_KEY, data);
                Logs.event(data);
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    public void addHeroicSummon(int userId, List<Integer> aHeroKeys) {
        if (true) return;
        try {
            if (!aHeroKeys.isEmpty()) {
                List<Long> aLong = new ArrayList<>();
                aLong.add((long) userId);
                aLong.add((long) 1);
                aLong.add(System.currentTimeMillis());
                aHeroKeys.forEach(heroKey -> aLong.add((long) heroKey));
//                sendGrpcDirect(new EventData(GrpcClient.FUNC_HEROIC_SUMMON, aLong));
                JCacheEvent.getInstance().rpush(REDIS_KEY, new Gson().toJson(new EventData(GrpcClient.FUNC_HEROIC_SUMMON, aLong)));
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    public void addGoldSpending(int userId, long value) {
        try {
            if (value < 0) {
                value = Math.abs(value);
                JCacheEvent.getInstance().rpush(REDIS_KEY, new Gson().toJson(new EventData(GrpcClient.FUNC_GOLD_SPENDING,
                        Arrays.asList((long) userId, value, System.currentTimeMillis()))));
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

//    public void addHeroWin(int userId, List<MyTeamHero> aHero, int numberWin) {
//        if (numberWin <= 0) return;
//        try {
//            List<Long> aLong = new ArrayList<>();
//            aLong.add((long) userId);
//            aLong.add((long) numberWin);
//            aLong.add(System.currentTimeMillis());
//            aHero.forEach(hero -> aLong.add((long) hero.getHeroId()));
//
//            JCacheEvent.getInstance().rpush(REDIS_KEY, new Gson().toJson(new EventData(GrpcClient.FUNC_HERO_WIN, aLong)));
//        } catch (Exception ex) {
//            Logs.error(ex);
//        }
//    }

    public void addCup(int userId, int value) {
        try {
            if (value > 0) {
                JCacheEvent.getInstance().rpush(REDIS_KEY, new Gson().toJson(new EventData(GrpcClient.FUNC_CUP,
                        Arrays.asList((long) userId, (long) value, System.currentTimeMillis()))));
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    public static List<Integer> aDropItemId = Arrays.asList(1036, 1034, 1033, 1008, 1009, 1049, 1050, 1045, 1046, 1047, 1048, 1043, 1044000, 1042, 1041, 1040, 1039, 1037,
            1038, 1035, 1006, 1022, 1003, 1007, 25, 2001, 94, 1021, 2006, 2009, 1020, 7779, 7777, 1014, 1015, 1018, 1017, 1016, 1019, 47, 2002, 1013, 1012, 1011, 1010,
            1004, 1005, 1023, 1024, 1025, 1026, 1027, 1028, 1029, 1030, 2010, 2005);

    public class EventData {
        int funcType;
        List<Long> aLong;

        public EventData(int funcType, List<Long> aLong) {
            this.funcType = funcType;
            this.aLong = aLong;
        }
    }

}
