package monster.backdoor;

import io.undertow.Undertow;
import io.undertow.server.HttpHandler;
import io.undertow.server.RoutingHandler;
import monster.server.AppConfig;

public class HttpBackdoor {

    public static void main(String[] args) {
        test();
    }

    public static void test() {
        Undertow server = Undertow.builder()
                .addHttpListener(8080, "0.0.0.0", ROUTES)
                .build();
        server.start();
    }

    public static void start() {
        System.out.println("Starting backdoor port: " + AppConfig.cfg.backdoor);
        Undertow server = Undertow.builder()
                .addHttpListener(AppConfig.cfg.backdoor, "0.0.0.0", ROUTES)
                .build();
        server.start();
    }

    private static HttpHandler ROUTES = new RoutingHandler()
            .get("/", RoutingHandlers.plainTextHandler("GET - My Homepage"))
            .get("/admin/user*", RoutingHandlers.userHandler())
            .post("/admin/user*", RoutingHandlers.userHandler())
            .get("/admin/cfg*", RoutingHandlers.configHandler())
            .get("/status*", RoutingHandlers.statusHandler())
            .get("/new*", RoutingHandlers.plainTextHandler("GET - new*"))
            .get("/mcache", RoutingHandlers.plainTextHandler("mcache"))
            .get("/rate/*", RoutingHandlers.rateHandler())
            .get("/dev/*", RoutingHandlers.devHandler())
            .get("/genData*",RoutingHandlers.genDataHandler())
            .setFallbackHandler(RoutingHandlers::notFoundHandler);

}
