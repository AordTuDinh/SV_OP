//package monster.controller;
//
//import monster.server.IAction;
//import org.junit.jupiter.api.Test;
//import protocol.Pbmethod;
//
//import java.util.Arrays;
//
//class BraveTrialNewHandlerTest extends AbstractTest {
//
//    private BraveTrialNewHandler handler;
//
//    @Test
//    void handle() {
//        initUser(7);
//        handler = new BraveTrialNewHandler();
//        handler.setTest(true);
//        handler.setMUser(mUser);
//        handler.setUser(mUser.getUser());
//        status();
//    }
//
//    void buffTeam() {
//        handler.handle(Pbmethod.ResponseData.newBuilder(), "", IAction.BRAVETRIAL2_BUFF_TEAM, new byte[0]);
//    }
//
//    void countdown() {
//        handler.handle(Pbmethod.ResponseData.newBuilder(), "", IAction.BRAVETRIAL2_COUNTDOWN, new byte[0]);
//    }
//
//    void status() {
//        handler.handle(Pbmethod.ResponseData.newBuilder(), "", IAction.BRAVETRIAL2_STATUS, new byte[0]);
//    }
//
//    void attack() {
//        for (int i = 0; i < 3; i++) {
//            handler.handle(Pbmethod.ResponseData.newBuilder(), "", IAction.BRAVETRIAL2_ATTACK,
//                    Pbmethod.CommonVector.newBuilder().addAllALong(Arrays.asList(14297L, 18067L, 35420L, 0L, 0L, 0L, 0L)).build().toByteArray());
//        }
//    }
//
//    void buyBadge() {
//        handler.handle(Pbmethod.ResponseData.newBuilder(), "", IAction.BRAVETRIAL2_BUY_BADGE,
//                Pbmethod.CommonVector.newBuilder().addAllALong(Arrays.asList(100L)).build().toByteArray());
//    }
//
//    void healHero() {
//        handler.handle(Pbmethod.ResponseData.newBuilder(), "", IAction.BRAVETRIAL2_HEAL_HERO,
//                Pbmethod.CommonVector.newBuilder().addAllALong(Arrays.asList(14297l)).build().toByteArray());
//    }
//
//    void reviveHero() {
//        handler.handle(Pbmethod.ResponseData.newBuilder(), "", IAction.BRAVETRIAL2_REVIVE_HERO,
//                Pbmethod.CommonVector.newBuilder().addAllALong(Arrays.asList(14297l)).build().toByteArray());
//    }
//
//    void buyBox() {
//        handler.handle(Pbmethod.ResponseData.newBuilder(), "", IAction.BRAVETRIAL2_BUY_BOX,
//                Pbmethod.CommonVector.newBuilder().addAllALong(Arrays.asList(1L, 0L)).build().toByteArray());
//    }
//
//}