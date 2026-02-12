package net.k2;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import monster.service.db.Address;

@Data
@AllArgsConstructor
@NoArgsConstructor
public abstract class ProxyClientOuterClass {
    public static final String ADDRESS = "103.9.206.145:7005";
    protected ManagedChannel channel;



//    private static ManagedChannel channel = ManagedChannelBuilder.forTarget("103.9.206.145:7005").usePlaintext().build();
//    private static RedirectingServiceGrpc.RedirectingServiceBlockingStub stub = RedirectingServiceGrpc.newBlockingStub(channel);

//    public static void main( String[] args ) throws Exception
//    {
//        final ManagedChannel channel = ManagedChannelBuilder.forTarget("103.9.206.145:7005").usePlaintext().build();
//        RedirectingServiceGrpc.RedirectingServiceBlockingStub stub = RedirectingServiceGrpc.newBlockingStub(channel);
//        DataRequest request = DataRequest.newBuilder().setName("Phuong").build();
//        DataResponse response = stub.greeting(request);
//
//        System.out.println(response);
//
//        channel.shutdownNow();
//    }

//    public static
}
