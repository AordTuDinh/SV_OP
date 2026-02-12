package monster.service.monitor;

import com.google.gson.Gson;
import grep.helper.StringHelper;
import grep.log.Logs;
import grep.timer.ITimer;
import grep.timer.TimeCounter;
import grep.timer.TurnInfor;
import monster.cache.redis.JCache;
import monster.config.penum.EventType;
import net.k2.GrpcClient;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class SuperEventMonitor implements ITimer {

    public static String REDIS_KEY = "event_master";
    private int serviceId = 0;

    public SuperEventMonitor(int serviceId) {
        this.serviceId = serviceId;
        
//        if (!CfgServer.isRealServer()) REDIS_KEY = "event_master_test";
//        Logs.warn("Event monitor KEY = " + REDIS_KEY);
    }

    @Override
    public void doExpireTurn(int turnId) {
        try {
            String value = JCache.getInstance().lpop(REDIS_KEY);
            while (!StringHelper.isEmpty(value)) {
                sendGrpc(value);
                value = JCache.getInstance().lpop(REDIS_KEY);
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
        addTimer();
    }

    void sendGrpc(String value) {
        long curTime = System.currentTimeMillis();
        EventData data = new Gson().fromJson(value, EventData.class);
        if (GrpcClient.getInstance().sendData(data.funcType, data.aLong)) {
            Logs.event(serviceId + "ok -> " + value + " -> " + (System.currentTimeMillis() - curTime));
        } else {
            Logs.event(serviceId + "fail -> " + value + " -> " + (System.currentTimeMillis() - curTime));
            JCache.getInstance().rpush(REDIS_KEY, value);
        }
    }

    void sendGrpcDirect(EventData data) {
        String value = new Gson().toJson(data);
        if (GrpcClient.getInstance().sendData(data.funcType, data.aLong)) {
            Logs.event("ok -> " + value);
        } else {
            Logs.event("fail -> " + value);
            JCache.getInstance().rpush(REDIS_KEY, value);
        }
    }

    public void addTimer() {
        TimeCounter.getInstance().addQueue(new TurnInfor(this, 1, 1));
    }

//    static SuperEventMonitor instance;
//
//    public static SuperEventMonitor getInstance() {
//        if (instance == null) instance = new SuperEventMonitor(0);
//        return instance;
//    }

    public void addDropItem(int userId, EventType eventType, int number) {
        addDropItem(userId, Arrays.asList(eventType.value, number));
    }

    public void addDropItem(int userId, EventType eventType) {
        addDropItem(userId, Arrays.asList(eventType.value, 1));
    }

    public void addDropItem(int userId, List<Integer> aItem) {
        try {
            if (!aItem.isEmpty()) {
                List<Long> aLong = new ArrayList<>();
                aLong.add((long) userId);
                aLong.add(System.currentTimeMillis());
                for (int i = 0; i < aItem.size(); i += 2) {
                    aLong.add((long) aItem.get(i));
                    aLong.add((long) aItem.get(i + 1));
                }
//                sendGrpcDirect(new EventData(GrpcClient.FUNC_DROP_ITEM, aLong));
                JCache.getInstance().rpush(REDIS_KEY, new Gson().toJson(new EventData(GrpcClient.FUNC_DROP_ITEM, aLong)));
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    public void addHeroicSummon(int userId, List<Integer> aHeroKeys) {
        try {
            if (!aHeroKeys.isEmpty()) {
                List<Long> aLong = new ArrayList<>();
                aLong.add((long) userId);
                aLong.add((long) 1);
                aLong.add(System.currentTimeMillis());
                aHeroKeys.forEach(heroKey -> aLong.add((long) heroKey));
//                sendGrpcDirect(new EventData(GrpcClient.FUNC_HEROIC_SUMMON, aLong));
                JCache.getInstance().rpush(REDIS_KEY, new Gson().toJson(new EventData(GrpcClient.FUNC_HEROIC_SUMMON, aLong)));
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    public void addGoldSpending(int userId, long value) {
        try {
            if (value < 0) {
                value = Math.abs(value);
                JCache.getInstance().rpush(REDIS_KEY, new Gson().toJson(new EventData(GrpcClient.FUNC_GOLD_SPENDING,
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
//            JCache.getInstance().rpush(REDIS_KEY, new Gson().toJson(new EventData(GrpcClient.FUNC_HERO_WIN, aLong)));
//        } catch (Exception ex) {
//            Logs.error(ex);
//        }
//    }

    public void addCup(int userId, int value) {
        try {
            if (value > 0) {
                JCache.getInstance().rpush(REDIS_KEY, new Gson().toJson(new EventData(GrpcClient.FUNC_CUP,
                        Arrays.asList((long) userId, (long) value, System.currentTimeMillis()))));
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    public class EventData {
        int funcType;
        List<Long> aLong;

        public EventData(int funcType, List<Long> aLong) {
            this.funcType = funcType;
            this.aLong = aLong;
        }
    }

}
