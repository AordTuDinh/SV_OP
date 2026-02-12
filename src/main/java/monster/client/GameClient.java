package monster.client;

import com.google.gson.JsonObject;
import com.google.protobuf.ByteString;
import grep.helper.Filer;
import grep.helper.GUtil;
import grep.helper.GsonUtil;
import grep.helper.URLEncoder;
import monster.server.IAction;
import protocol.Pbmethod.*;

public class GameClient {

    /**
     * s1 - http://123.30.106.44:6661
     * s2 - http://123.30.106.44:6662
     * s3 - http://123.30.106.44:7000
     * s4 - http://103.9.206.59:7001
     */


    private String URL_SERVER_LOGIN = "https://api.one.grepgame.com:9030/";
    private String GAME_SERVER = "http://123.30.106.44:6667";
    private String sessionId = "";
    //    private String username = "mashi", password = "123cd";
    private String username = "mashi", password = "123cd";
    private int serverId = 4;

    public static GameClient instance = new GameClient();

    public static GameClient getInstance() {
        return instance;
    }

    public static void main(String[] args) throws Exception {
        getInstance().login();
        new ClientLabyrinth(getInstance()).start();
    }

    private void login() throws Exception {
        sessionId = loginToServer(username, password);
        System.out.println("sessionId = " + sessionId);
        loginToGameServer(username);
    }

    private void loginToGameServer(String username) throws Exception {
        RequestData requestData = initRequest(100, CommonVector.newBuilder()
                .addALong(serverId)
                .addAString(username).addAString("1.0.0").addAString("pc")
                .addAString("test77").addAString("")
                .build().toByteString());

        ResponseData response = sendRequest(requestData);
        for (PbAction action : response.getAActionList()) {
            System.out.println("action = " + action.getActionId());
        }
    }

    private String loginToServer(String username, String password) throws Exception {
        System.out.println(String.format("Login user=%s, pass=%s", username, password));
        String salt = System.currentTimeMillis() + "";
        String md5sum = GUtil.getMD5(GUtil.getMD5(username + password + salt));

        String url = URL_SERVER_LOGIN + "login?username=" + URLEncoder.encode(username) + "&password=" + URLEncoder.encode(password) + "&salt=" + salt + "&checksum=" + md5sum + getClientInfor(true);
        String data = Filer.getHttpContent(url);
        JsonObject obj = GsonUtil.parseJsonObject(data);
        this.username = obj.get("username").getAsString();
        return obj.get("sessionId").getAsString();
    }

    // https://api.one.grepgame.com:9030/loginGosuById?id=92017121015&os=PC&osVersion=PC&device=System+Product+Name+(System+manufacturer)&version=1.0.1&operator=&cp=fk&udid=daa6bf33d639c78be75033f2cb34f128b204f09b
    //UnityEngine.Debug:Log(Object)
    private String getClientInfor(boolean need) throws Exception {
        String info = "";
        if (need)
            info = "&udid=" + URLEncoder.encode("111111111111") + "&os=" + URLEncoder.encode("PC") +
                    "&device=" + URLEncoder.encode("pc") + "&cp=" + URLEncoder.encode("test77") + "&version=" +
                    URLEncoder.encode("1.0.0") + "&operator=" + URLEncoder.encode("viettel");
        return info;
    }

    RequestData initRequest(int actionId) {
        return initRequest(actionId, null);
    }

    RequestData initRequest(int actionId, ByteString value) {
        System.out.println("-> actionId = " + actionId);
        if (value == null) value = ByteString.EMPTY;

        RequestData.Builder builder = RequestData.newBuilder();
        builder.setSession(sessionId);
        builder.addActions(PbAction.newBuilder()
                .setActionId(actionId)
                .setData(value)
                .build());
        return builder.build();
    }

    ResponseData sendRequest(RequestData requestData) {
        byte[] data = null;
        try {
            data = Filer.sendByteOverHttp(GAME_SERVER, requestData.toByteArray());
            return ResponseData.parseFrom(data);
        } catch (Exception ex) {
            if (data == null) System.out.println("null data");
            else {
                System.out.println("data length = " + data.length);
                try {
                    System.out.println(new String(data, "UTF-8"));
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
            ex.printStackTrace();
        }
        return null;
    }
}
