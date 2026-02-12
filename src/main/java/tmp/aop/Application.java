package tmp.aop;

import grep.helper.Filer;
import monster.server.IAction;
import protocol.Pbmethod;

import java.util.List;

public class Application {
    public static byte[] data = null;
    public static String url = "http://103.9.206.145:6667";

    // [18245700, 0]
    public static void main(String[] args) throws Exception {
        for (int index = 0; index < 100; index++) {

            new Thread(() -> upgrade()).start();
            new Thread(() -> upgrade()).start();
            new Thread(() -> upgrade1()).start();
            new Thread(() -> upgrade1()).start();

            Thread.sleep(5000);

            if (!reset()) {
                break;
            }
        }
    }

    public static long germa = 92584842;

    public static boolean reset() throws Exception {
        Pbmethod.RequestData.Builder builder = Pbmethod.RequestData.newBuilder();
        builder.setSession("7414addb-19e2-421a-a5c6-a4c7d47f9417");

        Pbmethod.PbAction.Builder action = Pbmethod.PbAction.newBuilder();
        action.setActionId(IAction.VOID_RESET);
        action.setData(Pbmethod.CommonVector.newBuilder().addALong(18245700L).build().toByteString());
        builder.addActions(action);

        byte[] data = Filer.sendByteOverHttp(url, builder.build().toByteArray());
        List<Long> a = Pbmethod.CommonVector.parseFrom(Pbmethod.ResponseData.parseFrom(data).getAAction(0).getData().toByteArray()).getALongList();
        long newGerma = a.get(a.size() - 2);
        if (newGerma != germa) {
            System.out.println("-------------------------- " + germa + "   " + newGerma);
            return false;
        }
        germa = newGerma;
        return true;
    }

    public static void upgrade() {
        for (int i = 0; i < 15; i++) {
            Pbmethod.RequestData.Builder builder = Pbmethod.RequestData.newBuilder();
            builder.setSession("69c3face-62ca-48ec-a16c-71b60bb19f9f");

            Pbmethod.PbAction.Builder action = Pbmethod.PbAction.newBuilder();
            action.setActionId(IAction.VOID_UPGRADE);
            action.setData(Pbmethod.CommonVector.newBuilder().addALong(18245700L).addALong(0).build().toByteString());
            builder.addActions(action);

            Filer.sendByteOverHttp(url, builder.build().toByteArray());
        }
    }

    public static void upgrade1() {
        for (int i = 0; i < 15; i++) {
            Pbmethod.RequestData.Builder builder = Pbmethod.RequestData.newBuilder();
            builder.setSession("69c3face-62ca-48ec-a16c-71b60bb19f9f");

            Pbmethod.PbAction.Builder action = Pbmethod.PbAction.newBuilder();
            action.setActionId(IAction.VOID_UPGRADE);
            action.setData(Pbmethod.CommonVector.newBuilder().addALong(18245700L).addALong(1).build().toByteString());
            builder.addActions(action);

            Filer.sendByteOverHttp(url, builder.build().toByteArray());
        }
    }
}
