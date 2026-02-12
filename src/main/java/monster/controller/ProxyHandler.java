//package monster.controller;
//
//import lombok.Data;
//import monster.config.CfgServer;
//import monster.server.IAction;
//import net.k2.grpc.PbProxyAction;
//import net.k2.grpc.PbProxyResponse;
//import protocol.Pbmethod;
//
//import java.util.Arrays;
//import java.util.List;
//
//public abstract class ProxyHandler extends IAction {
//    int userId;
//    int serverId;
//    long power;
//
////    public void handle(PbProxyResponse.Builder response, int actionId, byte[] requestData) {
////        this.response = response;
////        this.actionId = actionId;
////        this.requestData = requestData;
////        debug(actionId + " --> " + requestData.length);
////    }
//
//    public abstract PbProxyAction handle(int actionId, byte[] requestData);
//
//    protected void debug(String msg) {
//        if (CfgServer.isTestServer()) {
//            System.out.println(msg.length() < 500 ? msg : msg.substring(0, 500) + " ...");
//        }
//    }
//}
