package net.k2;

import grep.log.Config;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import monster.config.CfgServer;
import net.k2.grpc.CommonVector;
import net.k2.grpc.DtqGrpc;
import net.k2.grpc.ListCommonVector;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

public class GrpcClient {
    public static final int FUNC_CUP = 1;
    public static final int FUNC_GOLD_SPENDING = 2;
    public static final int FUNC_DROP_ITEM = 3;
    public static final int FUNC_HERO_WIN = 4;
    public static final int FUNC_HEROIC_SUMMON = 5;

    //
    private static final Logger logger = Logger.getLogger(GrpcClient.class.getName());
    private final ManagedChannel channel;
    private final DtqGrpc.DtqBlockingStub blockingStub;

    public GrpcClient(String host, int port) {
        channel = ManagedChannelBuilder.forAddress(host, port)
                .usePlaintext()
                .build();
        blockingStub = DtqGrpc.newBlockingStub(channel);
    }

    public void shutdown() throws InterruptedException {
        channel.shutdown().awaitTermination(5, TimeUnit.SECONDS);
    }

    public boolean sendData(int funcType, List<Long> aLong) {
        try {
            switch (funcType) {
                case FUNC_CUP:
                    blockingStub.sendListCup(protoCommon(aLong));
                    break;
                case FUNC_HERO_WIN:
                case FUNC_HEROIC_SUMMON:
                    blockingStub.sendListHeroWin(protoCommon(aLong));
                    break;
                case FUNC_GOLD_SPENDING:
                    blockingStub.sendListGoldSpending(protoCommon(aLong));
                    break;
                case FUNC_DROP_ITEM:
                    blockingStub.sendListItem(protoListItem(aLong));
                    break;
            }
            return true;
        } catch (RuntimeException e) {
            logger.log(Level.WARNING, "RPC failed", e);
        }
        return false;
    }

    ListCommonVector protoListItem(List<Long> aLong) {
        long userId = aLong.get(0);
        long time = aLong.get(1);
        ListCommonVector.Builder builder = ListCommonVector.newBuilder();
        for (int i = 2; i < aLong.size(); i += 2) {
            builder.addAVector(CommonVector.newBuilder().addALong(userId).addALong(aLong.get(i)).addALong(aLong.get(i + 1)).addALong(time));
        }
        return builder.build();
    }

    ListCommonVector protoCommon(List<Long> aLong) {
        return ListCommonVector.newBuilder().addAVector(CommonVector.newBuilder().addAllALong(aLong)).build();
    }

    /**
     * Say hello to server.
     */
    public void greet(String name) {
        try {
            logger.info("Will try to greet " + name + " ...");
            ListCommonVector.Builder builder = ListCommonVector.newBuilder();

            builder.addAVector(CommonVector.newBuilder().addALong(683524L).addALong(10L).addALong(System.currentTimeMillis()));
            builder.addAVector(CommonVector.newBuilder().addALong(683524L).addALong(20L).addALong(System.currentTimeMillis()));

            CommonVector cmm = blockingStub.sendListCup(builder.build());
            System.out.println(cmm.getALongList());
            System.out.println(cmm.getAStringList());
        } catch (RuntimeException e) {
            logger.log(Level.WARNING, "RPC failed", e);
            return;
        }
    }

    public static void main(String[] args) {
//        GrpcClient client = new GrpcClient("api.datamquoc.com", 65000);
//        client.greet("test");
//        client.greet("test1");
    }

    static GrpcClient instance;
    static int port = 65000; // 65000
    static String host = "localhost"; // 65000

    public static GrpcClient getInstance() {
//        if (CfgServer.serverType.equals("event")) {
//            if (instance == null) instance = new GrpcClient(Config.getString("config.server.eventHost"), CfgServer.runningPort);
//            return instance;
//        }
        if (instance == null) instance = new GrpcClient(host, port);
        return instance;
    }
}