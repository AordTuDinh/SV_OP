package grep.net.http;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import grep.log.Logs;
import monster.controller.AHandler;
import monster.protocol.CommonProto;
import monster.server.IAction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import protocol.Pbmethod;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public class SlowLogRequest2 {

    public static void main(String[] args) {
        AtomicBoolean b = null;
        System.out.println(b);
        b = new AtomicBoolean(false);
        System.out.println(b);
        b = new AtomicBoolean(true);
        System.out.println(b);
    }

    //region singleton
    private static final SlowLogRequest2 instance = new SlowLogRequest2();

    public static SlowLogRequest2 getInstance() {
        return instance;
    }

    //endregion

    //region Caching
    private static LoadingCache<String, AtomicBoolean> cacheSlow = CacheBuilder.newBuilder().maximumSize(10000).expireAfterAccess(10, TimeUnit.MINUTES)
            .build(new CacheLoader<String, AtomicBoolean>() {
                @Override
                public AtomicBoolean load(String session) throws Exception {
                    return new AtomicBoolean(false);
                }
            });

    private static AtomicBoolean getSlowLog(String session) {
        if (session == null) return new AtomicBoolean(false);
        try {
            return cacheSlow.get(session);
        } catch (Exception ex) {
            Logs.error(ex);
        }
        return null;
    }
    //endregion

    public void handleBinary(String ip, String session, Pbmethod.RequestData rq, Pbmethod.ResponseData.Builder responseData) {
        AtomicBoolean syncBoolean = getSlowLog(session);
        /**
         * đánh dấu các service gọi thoải mái và không cần tuần tự
         * các service này không được set lại trạng thái của sync state
         */
        boolean couldResponse = false;
        String strActionId = "", debug = "";
        int actionId;
        long timeStep = System.currentTimeMillis();
        try {
            if (rq != null) {
                List<Pbmethod.PbAction> actions = new ArrayList<>();

                // xử lý các service không bị chặn
                for (int i = 0; i < rq.getActionsList().size(); i++) {
                    if (IAction.allowMultiAction.contains(rq.getActionsList().get(i).getActionId())) {
                        processAction(ip, session, rq.getActionsList().get(i), responseData);
                        strActionId += "," + rq.getActionsList().get(i).getActionId();
                    } else actions.add(rq.getActionsList().get(i));
                }

                if (!actions.isEmpty()) {
                    couldResponse = syncBoolean.compareAndSet(false, true);

                    if (couldResponse) { // expect chưa có req nào xài
                        for (int i = 0; i < actions.size(); i++) {
                            actionId = actions.get(i).getActionId();
                            strActionId += "," + actionId;
                            if (HttpRequestHandler.mHandler.containsKey(actionId)) {
                                AHandler handler = HttpRequestHandler.mHandler.get(actionId).newInstance();
                                handler.setIp(ip);
                                handler.handle(responseData, session, actionId, actions.get(i).getData().toByteArray());
                                handler.checkTimeMonitor("e");
                                handler.checkNotify();
                                debug = handler.getDebug();
                            } else Logs.error("no action = " + actionId);
                        }
                    } else {
                        actionId = actions.get(actions.size() - 1).getActionId();
                        if (actionId == IAction.HERO_LEVEL_UP || actionId == IAction.HERO_UPDATE_INFO || actionId == IAction.HERO_LEVEL_UP_NEW) {
                            responseData.addAAction(CommonProto.getPbAction(0, null));
                        }
                        strActionId = "," + actionId;
                    }
                } else couldResponse = true;
            }
        } catch (Exception ex) {
            Logs.error(ex);
            logger().info(String.format("%s %s %s %s, ex=%s, debug=%s -> %s", ip, session, couldResponse, strActionId.length() > 0 ? strActionId.substring(1) : "",
                    ex, debug, System.currentTimeMillis() - timeStep));
        }
        long timeResponse = System.currentTimeMillis() - timeStep;
        if (timeResponse > 1000 || !couldResponse) {
            logger().info(String.format("%s %s %s %s, debug=%s -> %s", ip, session, couldResponse, strActionId.length() > 0 ? strActionId.substring(1) : "", debug, timeResponse));
        }
        if (syncBoolean != null && couldResponse) syncBoolean.set(false);
    }

    public static String processAction(String ip, String session, Pbmethod.PbAction action, Pbmethod.ResponseData.Builder responseData) {
        int actionId = action.getActionId();
        if (HttpRequestHandler.mHandler.containsKey(actionId)) {
            AHandler handler = HttpRequestHandler.mHandler.get(actionId).newInstance();
            handler.setIp(ip);
            handler.handle(responseData, session, actionId, action.getData().toByteArray());
            handler.checkTimeMonitor("e");
            handler.checkNotify();
            return handler.getDebug();
        }
        Logs.error("no action = " + actionId);
        return "";
    }

    public static Logger logger() {
        return LoggerFactory.getLogger("SLOW");
    }
}
