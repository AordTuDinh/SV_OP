package monster.service.db;

import com.mongodb.MongoClientSettings;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.PushOptions;
import grep.log.Logs;
import lombok.Getter;
import monster.dao.mongo.mapping.MessagePojo;
import monster.dao.mongo.mapping.UserAdminChatPojo;
import monster.server.AppConfig;
import org.bson.codecs.configuration.CodecRegistry;
import org.bson.codecs.pojo.PojoCodecProvider;

import java.util.Arrays;

import static com.mongodb.client.model.Filters.eq;
import static com.mongodb.client.model.Updates.pushEach;
import static org.bson.codecs.configuration.CodecRegistries.fromProviders;
import static org.bson.codecs.configuration.CodecRegistries.fromRegistries;

public class Mongo {

    private static Mongo instance;
    private MongoClient mongoClient;
    @Getter
    private MongoDatabase db;

    public static synchronized Mongo getInstance() {
        if (instance == null) {
            try {
                instance = new Mongo();
            } catch (Exception e) {
                Logs.error(e);
            }
        }
        return instance;
    }

    public Mongo() {
//        mongoClient = MongoClients.create("mongodb://" + AppConfig.cfg.mongodb);
//        CodecRegistry pojoCodecRegistry = fromRegistries(MongoClientSettings.getDefaultCodecRegistry(),
//                fromProviders(PojoCodecProvider.builder().automatic(true).build()));
//        db = mongoClient.getDatabase("dson").withCodecRegistry(pojoCodecRegistry);
    }

    public static void main(String[] args) throws Exception {
        MongoClient mongoClient;

        mongoClient = MongoClients.create("mongodb://localhost");

        // create codec registry for POJOs
        CodecRegistry pojoCodecRegistry = fromRegistries(MongoClientSettings.getDefaultCodecRegistry(),
                fromProviders(PojoCodecProvider.builder().automatic(true).build()));

        // get handle to "mydb" database
        MongoDatabase database = mongoClient.getDatabase("dson").withCodecRegistry(pojoCodecRegistry);
        MongoCollection<UserAdminChatPojo> collection = database.getCollection("user_admin_chat", UserAdminChatPojo.class);


        collection.updateOne(eq("userId", 344888), pushEach("messages", Arrays.asList(new MessagePojo("abc" +
                "")), new PushOptions().slice(-2)));

        UserAdminChatPojo admin = collection.find(eq("userId", 0)).first();
        System.out.println(admin);

//        collection.updateOne(eq("userId", 0), combine(set("dateModified", new Date()), set("read", true)));
//        UpdateResult result = collection.updateOne(eq("userId", 0), combine(push("messages", new MessagePojo("aaaaaaaaaaaa"))));
//        result.getMatchedCount()

//        UserAdminChatPojo chat = new UserAdminChatPojo();
//        chat.addMessage("pony dở hơi");
//        chat.addMessage("pony siêu dở hơi");
//
//        collection.insertOne(chat);

        mongoClient.close();

    }

}
