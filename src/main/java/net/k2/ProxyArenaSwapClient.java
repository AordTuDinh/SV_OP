package net.k2;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import monster.dao.mapping.main.CoordinateObject;

public class ProxyArenaSwapClient extends ProxyClientOuterClass {
    public ProxyArenaSwapClient() {
        super(ManagedChannelBuilder.forTarget("103.9.206.145:7005").usePlaintext().build());
    }



}
