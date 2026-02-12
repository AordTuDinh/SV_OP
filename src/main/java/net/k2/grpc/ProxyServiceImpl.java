//package net.k2.grpc;
//
//
//import grep.log.Logs;
//import grep.net.http.HttpRequestHandler;
//import io.grpc.stub.StreamObserver;
//import monster.config.CfgArenaSwap;
//import monster.config.lang.Lang;
//import monster.controller.AHandler;
////import monster.controller.ProxyArenaSwapHandler;
//import monster.controller.ProxyHandler;
//import monster.dao.mapping.UserArenaSwapEntity;
//import monster.protocol.CommonProto;
//import monster.server.IAction;
//
//import java.util.*;
//
//public class ProxyServiceImpl extends ProxyRequestServiceGrpc.ProxyRequestServiceImplBase {
//    @Override
//    public void proxyRequest(PbProxyRequest request, StreamObserver<PbProxyResponse> responseObserver) {
//        System.out.println(request);
//        try {
//            if (request != null) {
//                PbProxyResponse response = getResponse(request);
//                responseObserver.onNext(response);
//                responseObserver.onCompleted();
//            }
//        } catch (Exception ex) {
//            Logs.error(ex);
//        }
//    }
//
//    public static PbProxyResponse getResponse(PbProxyRequest request) {
//        PbProxyResponse.Builder responseBuilder = PbProxyResponse.newBuilder();
//        int userId = request.getUserId();
//        int serverId = request.getServerId();
//        long power = request.getPower();
//        List<PbProxyAction> listPbProxyAction = request.getAActionList();
//
//        for (PbProxyAction pbProxyAction : listPbProxyAction){
//            int typeAction = pbProxyAction.getTypeAction();
//            int actionId = pbProxyAction.getActionId();
//            byte[] requestData = pbProxyAction.getData().toByteArray();
//
//            switch (typeAction) {
//                case IAction.PROXY_ARENA_SWAP:
//                    ProxyHandler handler = ProxyArenaSwapHandler.getInstance(userId, serverId, power);
//                    responseBuilder.addAAction(handler.handle(actionId,requestData));
//            }
//        }
//
//        return responseBuilder.build();
//    }
//}
