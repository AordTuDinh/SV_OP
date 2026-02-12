package monster.dao.mongo;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.PushOptions;
import com.mongodb.client.result.UpdateResult;
import grep.database.DBJPA;
import grep.log.slib_Logger;
import monster.config.CfgServer;
import monster.config.lang.Lang;
import monster.dao.mapping.UserEntity;
import monster.dao.mongo.mapping.MessagePojo;
import monster.dao.mongo.mapping.UserAdminChatPojo;
import monster.service.db.Mongo;
import org.slf4j.Logger;

import java.util.Arrays;

import static com.mongodb.client.model.Filters.eq;
import static com.mongodb.client.model.Updates.*;

@SuppressWarnings("unchecked")
public class ChatDAO {

    public boolean hasNewChat(int userId) {
        if (true) return false;
        if (Lang.instance().isEn()) return false;
        MongoDatabase db = Mongo.getInstance().getDb();
        MongoCollection<UserAdminChatPojo> collection = db.getCollection("user_admin_chat", UserAdminChatPojo.class);
        long number = collection.countDocuments(combine(eq("userId", userId), eq("read", false)));
        return number > 0;
    }

    public UserAdminChatPojo getAdminChat(UserEntity user) {
        if (true) return null;
        MongoDatabase db = Mongo.getInstance().getDb();
        MongoCollection<UserAdminChatPojo> collection = db.getCollection("user_admin_chat", UserAdminChatPojo.class);
        UserAdminChatPojo adminChat = collection.find(eq("userId", user.getId())).first();
        if (adminChat == null) {
            adminChat = new UserAdminChatPojo(user.getServer(), user.getId());
            collection.insertOne(adminChat);
        }
        return adminChat;
    }

    public void addAdminChat(UserEntity user, String message) {
        if (true) return;
        MongoDatabase db = Mongo.getInstance().getDb();
        MongoCollection<UserAdminChatPojo> collection = db.getCollection("user_admin_chat", UserAdminChatPojo.class);
        UpdateResult result = collection.updateOne(eq("userId", user.getId()), combine(set("read", false),
                pushEach("messages", Arrays.asList(new MessagePojo(message)), new PushOptions().slice(-10))));
        if (result.getMatchedCount() == 0) {
            collection.insertOne(new UserAdminChatPojo(user.getServer(), user.getId()));
        }
    }

    public void updateRead(UserEntity user) {
        if (true) return;
        MongoDatabase db = Mongo.getInstance().getDb();
        MongoCollection<UserAdminChatPojo> collection = db.getCollection("user_admin_chat", UserAdminChatPojo.class);
        collection.updateOne(eq("userId", user.getId()), set("read", true));
    }

    public static Logger getLogger() {
        return slib_Logger.root();
    }
}
