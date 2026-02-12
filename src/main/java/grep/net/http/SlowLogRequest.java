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

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class SlowLogRequest {

    //region Caching
    private static LoadingCache<String, SlowLogRequest> cacheSlow = CacheBuilder.newBuilder().maximumSize(10000).expireAfterAccess(1, TimeUnit.MINUTES)
            .build(new CacheLoader<String, SlowLogRequest>() {
                @Override
                public SlowLogRequest load(String session) throws Exception {
                    return new SlowLogRequest(session);
                }
            });

    public static SlowLogRequest getSlowLog(String session) {
        if (session == null) session = "";
        try {
            return cacheSlow.get(session);
        } catch (Exception ex) {
            Logs.error(ex);
        }
        return null;
    }

    private static List<Integer> allowMultiAction = Arrays.asList(IAction.USER_CONFIG, IAction.USER_NOTIFY, IAction.UPDATE_BONUS,
            IAction.CELESTIAL_MINE_UPDATE, IAction.SWAP_RECORD);
    //endregion

    private String session;
    private boolean onProcess = false;

    public SlowLogRequest(String session) {
        this.session = session;
    }

    public void handleBinary(String ip, Pbmethod.RequestData rq, Pbmethod.ResponseData.Builder responseData) {
        String strActionId = "", debug = "";
        int actionId = 0;
        boolean couldResponse = true;
        long timeStep1 = System.currentTimeMillis();
        long timeStep2 = System.currentTimeMillis();
        try {
            if (rq != null) {
                List<Pbmethod.PbAction> actions = rq.getActionsList();
                if (actions.size() == 1 && !allowMultiAction.contains(actions.get(0).getActionId())) {
                    couldResponse = checkDuplicateRequest();
                }
                if (couldResponse) {
                    timeStep2 = System.currentTimeMillis();
                    for (int i = 0; i < actions.size(); i++) {
                        actionId = actions.get(i).getActionId();
                        strActionId += "," + actionId;
                        if (HttpRequestHandler.mHandler.containsKey(actionId)) {
                            AHandler handler = HttpRequestHandler.mHandler.get(actionId).newInstance();
                            handler.setIp(ip);
                            handler.handle(responseData, rq.getSession(), actionId, actions.get(i).getData().toByteArray());
                            handler.checkTimeMonitor("e");
                            handler.checkNotify();
                            debug = handler.getDebug();
                        } else Logs.error("no action = " + actionId);
                    }
                } else {
                    for (int i = 0; i < actions.size(); i++) {
                        actionId = actions.get(i).getActionId();
                    }
                    if (actionId == IAction.HERO_LEVEL_UP || actionId == IAction.HERO_UPDATE_INFO || actionId == IAction.HERO_LEVEL_UP_NEW) {
                        responseData.addAAction(CommonProto.getPbAction(0, null));
                    }
                }
            }
            long timeResponse = System.currentTimeMillis() - timeStep1;
            if (timeResponse > 1000 || !couldResponse)
                logger().info(String.format("%s -> %s -> %s %s hasResponse=" + couldResponse + " -> %s", ip,
                        strActionId.length() > 0 ? strActionId.substring(1) : "", timeStep2 - timeStep1, System.currentTimeMillis() - timeStep2, debug));
        } catch (Exception ex) {
            Logs.error(ex);
            logger().info(String.format("%s -> %s -> %s %s exception=" + ex + " -> %s", ip,
                    strActionId.length() > 0 ? strActionId.substring(1) : "", timeStep2 - timeStep1, System.currentTimeMillis() - timeStep2, debug));
        }
        onProcess = false;
    }

    private synchronized boolean checkDuplicateRequest() {
        if (!onProcess) { // đang rảnh, không xử lý service nào
            onProcess = true;
            return true;
        }
        return false;
    }

    public static Logger logger() {
        return LoggerFactory.getLogger("SLOW");
    }
}
