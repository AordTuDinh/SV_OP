package monster.controller;

import grep.database.DBJPA;
import grep.log.Config;
import monster.config.CfgServer;
import monster.dao.UserDAO;
import monster.dao.mapping.ClanEntity;
import monster.dao.mapping.UserEntity;
import monster.object.MyUser;
import monster.protocol.CommonProto;
import monster.server.AppInit;
import monster.server.Main;
import monster.service.db.DBResource;
import org.junit.jupiter.api.BeforeEach;

import java.util.List;

class AbstractTest {

    MyUser mUser;
    protocol.Pbmethod.ResponseData.Builder response = protocol.Pbmethod.ResponseData.newBuilder();
    String session = "session";
    byte[] requestData = new byte[0];
    AHandler handler;

    @BeforeEach
    void setUp() {
        try {
//            DOMConfigurator.configure("log4j.xml");
            AppInit.initLogs();
            DBJPA.init("localtest");
            DBResource.getInstance().init("localresource");

            Config.load("config.xml");
            CfgServer.serverId = Config.getInt("config.server.id");
            CfgServer.runningPort = Config.getInt("config.server.port");
            CfgServer.serverType = Config.getString("config.server.type");

            Main.initConfig();
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    void initUser(int userId) {
        initUser(userId, null);
    }

    void initUser(int userId, AHandler handler) {
        this.handler = handler;
        System.out.println("initUser = " + userId);
        UserEntity user = new UserDAO().getUser(userId);
        mUser = new LoginHandler().initUser(user);
        System.out.println("initUser done username = " + user.getUsername());
        if (handler != null) {
            handler.setMUser(mUser);
            handler.setUser(mUser.getUser());
            handler.setResponse(response);
        }
    }

    ClanEntity getClan(int clanId) {
        return (ClanEntity) DBJPA.getUnique("clan", ClanEntity.class, "id", clanId);
    }

    public protocol.Pbmethod.CommonVector getCommonVector(Long... values) {
        return CommonProto.getCommonVectorProto(values);
    }

    public protocol.Pbmethod.CommonVector getCommonVector(Integer... values) {
        return CommonProto.getCommonIntVectorProto(values);
    }

    public protocol.Pbmethod.CommonVector getCommonVector(List<Long> values) {
        return CommonProto.getCommonVectorProto(values);
    }

    public protocol.Pbmethod.CommonVector getCommonIntVector(List<Integer> values) {
        return CommonProto.getCommonIntVectorProto(values);
    }

}