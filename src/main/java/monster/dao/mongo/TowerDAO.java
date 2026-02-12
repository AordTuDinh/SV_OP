package monster.dao.mongo;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.result.UpdateResult;
import grep.helper.GZip;
import grep.log.Logs;
import grep.log.slib_Logger;
import monster.dao.mapping.UserEntity;
import monster.dao.mongo.mapping.TowerPojo;
import monster.service.battle.common.entity.HeroInfoEntity;
import monster.service.db.Mongo;
import org.bson.BsonDocument;
import org.bson.BsonInt32;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.mongodb.client.model.Filters.eq;

@SuppressWarnings("unchecked")
public class TowerDAO {

    public void addHeroLog1(int level, List<Integer> heroIds) {
        if (true) return;
        MongoDatabase db = Mongo.getInstance().getDb();
        MongoCollection collection = db.getCollection("user_tower1_hero_log");

        BsonDocument document = new BsonDocument();
        for (Integer value : heroIds) {
            document.append(String.format("hero.%s", value), new BsonInt32(1));
        }
        BsonDocument document2 = new BsonDocument();
        document2.put("$inc", document);

        UpdateResult result = collection.updateOne(eq("level", level), document2);
        if (result.getMatchedCount() == 0) {
            Document d = new Document();
            d.append("level", level);

            collection.insertOne(d);
            collection.updateOne(eq("level", level), document2);
        }
    }

    public void addHeroLog2(int level, List<Integer> heroIds) {
        if (true) return;
        MongoDatabase db = Mongo.getInstance().getDb();
        MongoCollection collection = db.getCollection("user_tower2_hero_log");

        BsonDocument document = new BsonDocument();
        for (Integer value : heroIds) {
            document.append(String.format("hero.%s", value), new BsonInt32(1));
        }
        BsonDocument document2 = new BsonDocument();
        document2.put("$inc", document);

        UpdateResult result = collection.updateOne(eq("level", level), document2);
        if (result.getMatchedCount() == 0) {
            Document d = new Document();
            d.append("level", level);

            collection.insertOne(d);
            collection.updateOne(eq("level", level), document2);
        }
    }

    public void addTower1(UserEntity user, int towerLevel, String input, byte[] binData, long power, int numberRound) {
        if (true) return;
        try {
            MongoDatabase db = Mongo.getInstance().getDb();
            MongoCollection<TowerPojo> collection = db.getCollection("user_tower1_log", TowerPojo.class);
            collection.insertOne(new TowerPojo(user, towerLevel, input, binData, power, numberRound));
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    public void addTower2(UserEntity user, int towerLevel, String input, byte[] binData, long power, int numberRound) {
        if (true) return;
        try {
            MongoDatabase db = Mongo.getInstance().getDb();
            MongoCollection<TowerPojo> collection = db.getCollection("user_tower2_log", TowerPojo.class);
            collection.insertOne(new TowerPojo(user, towerLevel, input, binData, power, numberRound));
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    public TowerPojo getTower1(String objId) {
        if (true) return null;
        MongoDatabase db = Mongo.getInstance().getDb();
        MongoCollection<TowerPojo> collection = db.getCollection("user_tower1_log", TowerPojo.class);
        TowerPojo adminChat = collection.find(eq("_id", new ObjectId(objId))).first();
        return adminChat;
    }

    public TowerPojo getTower2(String objId) {
        if (true) return null;
        MongoDatabase db = Mongo.getInstance().getDb();
        MongoCollection<TowerPojo> collection = db.getCollection("user_tower2_log", TowerPojo.class);
        TowerPojo adminChat = collection.find(eq("_id", new ObjectId(objId))).first();
        return adminChat;
    }

    public static Logger getLogger() {
        return slib_Logger.root();
    }

    public TowerPojo getTower1(int userId, int towerLevel) {
        if (true) return null;
        MongoDatabase db = Mongo.getInstance().getDb();
        MongoCollection<TowerPojo> collection = db.getCollection("user_tower1_log", TowerPojo.class);
        TowerPojo tower1 = collection.find(Filters.and(eq("userId", userId), eq("towerLevel", towerLevel))).first();

        return tower1;
    }

    public String getLogInput(int userId, int towerLevel) throws Exception {
        return GZip.decompress(getTower1(userId, towerLevel).getLogInput());
    }

//    public Map<Integer, HeroInfoEntity> getMHero(int userId, int towerLevel) throws Exception {
//        String strMyHeroes = GZip.decompress(getTower1(userId,towerLevel).getLogInput());
//        Map<Integer, HeroInfoEntity> mHero = new Gson().fromJson(strMyHeroes, new TypeToken<Map<Integer, HeroInfoEntity>>() {
//        }.getType());
//        if (mHero == null) mHero = new HashMap<>();
//
//        return mHero;
//    }
}
