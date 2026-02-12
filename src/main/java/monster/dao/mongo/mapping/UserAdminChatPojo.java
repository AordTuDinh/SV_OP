package monster.dao.mongo.mapping;

import lombok.Data;
import lombok.NoArgsConstructor;
import monster.dao.mapping.ClanEntity;
import monster.dao.mapping.UserEntity;
import monster.object.ChatObject;
import monster.service.monitor.ClanMonitor;
import org.bson.types.ObjectId;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Data
@NoArgsConstructor
public class UserAdminChatPojo {

    private ObjectId id;
    private int userId, serverId;
    private List<MessagePojo> messages = new ArrayList<>();
    private boolean isAdmin = false, isRead = true;
    private Date dateModified = new Date();

    public UserAdminChatPojo(int serverId, int userId) {
        this.userId = userId;
        this.serverId = serverId;
        this.isAdmin = true;
    }

    public void addMessage(String message) {
        messages.add(new MessagePojo(message));
    }

    public long getLastId() {
        if (messages.isEmpty()) return 0;
        return messages.get(messages.size() - 1).getDateCreated().getTime();
    }

    public protocol.Pbmethod.ChatHistory toProto(UserEntity user, long lastId) {
        protocol.Pbmethod.ChatHistory.Builder builder = protocol.Pbmethod.ChatHistory.newBuilder();
        for (MessagePojo msg : messages) {
            if (msg.getDateCreated().getTime() > lastId) {
                protocol.Pbmethod.ChatMsg.Builder tmp = protocol.Pbmethod.ChatMsg.newBuilder();
                tmp.setMsgId(0);
                tmp.setReqTime(msg.getDateCreated().getTime());
                tmp.setType(ChatObject.MSG);
                tmp.setMessage(msg.getMessage());
//                if (isAdmin()) {
                    protocol.Pbmethod.PbUser.Builder pbUser = protocol.Pbmethod.PbUser.newBuilder();
                    pbUser.setName("Admin").setId(0).addAvatar(0).addAvatar(-1).setLevel(1000);
                    tmp.setUser(pbUser);
//                } else {
//                    protocol.Pbmethod.PbUser.Builder pbUser = protocol.Pbmethod.PbUser.newBuilder();
//                    pbUser.setName(user.getName()).setId(userId).addAvatar(user.getAvatarType()).addAvatar(user.getAvatar()).setLevel(user.getLevel());
//                    ClanEntity clan = ClanMonitor.getClan(user.getClan());
//                    if (clan != null)
//                        pbUser.setClanInfo(protocol.Pbmethod.CommonVector.newBuilder().addALong(clan.getId()).addALong(0).addALong(clan.getMember())
//                                .addAString(clan.getName()).build());
//                    tmp.setUser(pbUser);
//                }
                builder.addAChat(tmp);
            }
        }
        return builder.build();
    }

}
