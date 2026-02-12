//package net.k2;
//
//import io.grpc.Server;
//import io.grpc.ServerBuilder;
//import net.k2.grpc.ProxyArenaSwapServiceImpl;
//
//public class App {
//    public static void main( String[] args ) throws Exception
//    {
//        // Create a new server to listen on port 8080
//        Server server = ServerBuilder.forPort(8080)
//                .addService(new ProxyArenaSwapServiceImpl())
//                .build();
//
//        // Start the server
//        server.start();
//
//        // Server threads are running in the background.
//        System.out.println("Deep Server started");
//        // Don't exit the main thread. Wait until server is terminated.
//        server.awaitTermination();
//    }
//}
