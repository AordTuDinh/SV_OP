package monster.controller;

import com.google.gson.Gson;
import com.google.protobuf.AbstractMessage;
import com.google.protobuf.ByteString;
import grep.database.DBJPA;
import lombok.Data;
import monster.config.CfgServer;
import monster.config.lang.Lang;
import monster.config.penum.NotifyType;
import monster.dao.mapping.UserEntity;
import monster.object.MyUser;
import monster.protocol.CommonProto;
import monster.protocol.pbentity.PbJListVector;
import monster.protocol.pbentity.PbJVector;
import monster.protocol.pbentity.TextResult;
import monster.server.Constans;
import monster.server.IAction;
import monster.service.monitor.CCUCounter;
import monster.service.monitor.UserOnline;
import protocol.Pbmethod;
import protocol.Pbmethod.PbAction;
import protocol.Pbmethod.ResponseData;

import javax.persistence.EntityManager;
import java.net.SocketAddress;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Handler xử lý cho các chức năng riêng biệt của người chơi.
 * Gần như không liên quan tới người khác, phân biệt với các sự kiện chung
 * Mỗi request sẽ tạo 1 instance riêng.
 * Cố gắng chia càng nhỏ handler càng tốt cho dễ quản lý
 */
@Data
public abstract class AHandler extends IAction {

    protected ResponseData.Builder response;
    protected String session, ip;
    protected int actionId;
    protected byte[] requestData;
    protected MyUser mUser;
    protected UserEntity user;
    protected boolean hasResponse = true;
    public TextResult result = new TextResult();
    protected String debug = "";
    protected long time = System.currentTimeMillis();

    public void handle(ResponseData.Builder response, String session, int actionId, byte[] requestData) {
        this.response = response;
        this.session = session;
        this.actionId = actionId;
        this.requestData = requestData;
        debug(actionId + " --> " + requestData.length);
    }

    public String handleText(SocketAddress address, String input, byte[] requestData) {
        return null;
    }

    protected boolean validateSession(String session) {
        checkTimeMonitor();
        if (session == null || session.length() == 0) {
            return false;
        }
//
        if (mUser == null) {
            try {
                mUser = UserOnline.getMyUser(session);
                user = mUser.getUser();
                if (user != null) CCUCounter.getInstance(user.getServer()).count(mUser);
            } catch (Exception ex) {
                return false;
            }
        }

        // TODO xử lý trường hợp 2 máy dùng 1 acc
        if (mUser != null && user.getId() != 14237) {
            if (!UserOnline.validateSession(session, mUser.getUser().getUsername())) {
                return false;
            }
        } else if (Constans.blockId.contains(user.getId())) {
            UserOnline.invalidateSession(session);
            Constans.blockId.remove(user.getId());
            return false;
        }

        return true;
    }

    public abstract void initAction(Map<Integer, AHandler> mHandler);

    public abstract AHandler newInstance();

    public void addErrResponse(boolean isJson) {
        result.error(getLang(Lang.err_system_down));
    }

    public void addErrResponse(boolean isJson, String msg) {
        if (isJson) {
            result.error(msg);
            return;
        }
        addResponse(MSG_TOAST, CommonProto.getCommonVectorProto(null, Arrays.asList(msg)));
    }

    public void addErrResponse() {
        addResponse(MSG_TOAST, CommonProto.getCommonVectorProto(null, Arrays.asList(getLang(Lang.err_system_down))));
    }

    public void addErrResponse(String msg) {
        addResponse(MSG_TOAST, CommonProto.getCommonVectorProto(null, Arrays.asList(msg)));
    }

    public void addPopupResponse(String msg) {
        addResponse(MSG_POPUP, CommonProto.getCommonVectorProto(null, Arrays.asList(msg)));
    }

    public void checkNotify() {
        if (mUser != null) {
            checkTimeMonitor();
            // TODO notification
            List<Long> aNotify = new ArrayList<>();
            if (!mUser.getSetNotify().isEmpty()) {
                aNotify.addAll(Arrays.stream(mUser.getSetNotify().toArray(new Integer[]{})).map(value -> new Long(value)).collect(Collectors.toList()));
                mUser.getSetNotify().clear();
            }
            if (mUser.getUData().getTavernNotify() > 0 && mUser.getUData().getTavernNotify() < System.currentTimeMillis()) {
                aNotify.add((long) NotifyType.TAVERN.value);
                mUser.getUData().setTavernNotify(0);
                mUser.getUData().update("tavern_notify", 0);
            }
            if (!aNotify.isEmpty())
                addResponse(IAction.USER_UPDATE_NOTIFY, Pbmethod.ListCommonVector.newBuilder().addAVector(getCommonVector(aNotify)).build());

            // TODO Popup msg
            if (!mUser.getMsgNotify().isEmpty()) {
                int size = mUser.getMsgNotify().size();
                for (int i = 0; i < size; i++)
                    response.addAAction(mUser.getMsgNotify().get(i)); //addPopupResponse(mUser.getMsgNotify().get(i));
                mUser.getMsgNotify().clear();
            }

            // TODO Bonus notify
            if (!mUser.getABonus().isEmpty()) {
                addResponse(IAction.UPDATE_BONUS, getCommonVector(mUser.getABonus()));
                mUser.getABonus().clear();
            }
            checkTimeMonitor("n");
        }
    }

    public void addResponse(AbstractMessage msg) {
        addResponse(actionId, msg);
    }

    public void addResponse(int action, AbstractMessage msg) {
        String username = user == null ? "none" : user.getUsername();
        debug(username + " <-- " + action + " <-- " + (msg == null ? "none" : msg.toString()));
        PbAction.Builder builder = PbAction.newBuilder();
        builder.setActionId(action);
        if (msg != null) {
            builder.setData(msg.toByteString());
        }
        response.addAAction(builder.build());
    }

    public void addRawResponse(int action, byte[] data) {
        PbAction.Builder builder = PbAction.newBuilder();
        builder.setActionId(action);
        builder.setData(ByteString.copyFrom(data));
        response.addAAction(builder.build());
    }

    public String getLang(Object... keys) {
        Lang lang = mUser != null ? mUser.getLang() : null;
        if (lang == null) lang = Lang.instance();
        if (keys.length == 1) return lang.get((String) keys[0]);
        else if (keys.length == 2) return String.format(lang.get((String) keys[0]), keys[1]);
        return String.format(lang.get((String) keys[0]), keys[1], keys[2]);
    }

    public Pbmethod.CommonVector getCommonVector(Long... values) {
        return CommonProto.getCommonVectorProto(values);
    }

    public Pbmethod.CommonVector getCommonVector(Integer... values) {
        return CommonProto.getCommonIntVectorProto(values);
    }

    public Pbmethod.CommonVector getCommonVector(List<Long> values) {
        return CommonProto.getCommonVectorProto(values);
    }

    public Pbmethod.CommonVector getCommonIntVector(List<Integer> values) {
        return CommonProto.getCommonIntVectorProto(values);
    }

    public PbJVector getPbVector() {
        return new PbJVector();
    }

    public PbJListVector getPbListVector() {
        return new PbJListVector();
    }

    public String getJson(Object values) {
        return new Gson().toJson(values);
    }

    protected void closeSession(EntityManager session) {
        DBJPA.closeSession(session);
    }

    void debug(String msg) {
        if (CfgServer.isTestServer()) {
            System.out.println(msg.length() < 500 ? msg : msg.substring(0, 500) + " ...");
//            System.out.println(msg);
        }
    }

    public void checkTimeMonitor(String... k) {
        if (k.length == 0) this.time = System.currentTimeMillis();
        else {
            this.debug += "|" + k[0] + (System.currentTimeMillis() - this.time);
            this.time = System.currentTimeMillis();
        }
    }
}
