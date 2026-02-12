package tmp;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.result.UpdateResult;
import grep.helper.GZip;
import monster.dao.mongo.mapping.TowerPojo;
import monster.server.AppConfig;
import monster.service.db.Mongo;
import org.bson.BsonDocument;
import org.bson.BsonInt32;
import protocol.Pbmethod;

import java.util.Arrays;
import java.util.Iterator;

import static com.mongodb.client.model.Aggregates.*;
import static com.mongodb.client.model.Filters.eq;

public class MongoTower2Job {

    public static void main(String[] args) throws Exception {
//        DBJPA.init("localtest");
        AppConfig.load("config.json");
//        TowerDAO dao = new TowerDAO();
//        Tower1Pojo tower = dao.getTower1();
//
//        System.out.println(GZip.decompressByte(tower.getLogBin()));
//        System.out.println(GZip.decompress(tower.getLogInput()));
        new MongoTower2Job().updateTopTower2();
    }

    public void updateTopTower2() {
        for (int i = 1; i < 1000; i++) {
            System.out.println("tower level = " + i);
            Iterator<TowerPojo> aTower = getListTopTower(i, false);
            while (aTower != null && aTower.hasNext()) {
                TowerPojo tower = aTower.next();
                if (tower.getNumberRound() == -1 || tower.getNumberRound() == 0) {
                    updateTotalRound(tower);
                }
            }
        }
    }

    public void updateAll() {
        Iterator<TowerPojo> aTower = getListTower();
        System.out.println(aTower);
        int count = 0;
        while (aTower != null && aTower.hasNext()) {
            { // do something here
                count++;
                if (count % 10 == 0) {
                    System.out.println("count = " + count);
                }
                do {
                    TowerPojo tower = aTower.next();
//                    System.out.println(tower.getId().toString());
//                    System.out.println(MessageFormat.format("{0} {1}", String.valueOf(tower.getPower()), String.valueOf(tower.getUserId())));
                    try {
                        int totalRound = 0;
                        byte[] realData = GZip.decompressByte(tower.getLogBin());
                        Pbmethod.PbListBattleResult battles = Pbmethod.PbListBattleResult.parseFrom(realData);
                        for (Pbmethod.PbBattleResult pbBattleResult : battles.getABattleList()) {
                            totalRound += pbBattleResult.getATurn(pbBattleResult.getATurnCount() - 1).getRound();
                        }
//                        System.out.println(totalRound);
                        updateTower2(tower, totalRound);
                    } catch (Exception ex) {
                        ex.printStackTrace();
                    }
                } while (aTower.hasNext());
            }
            aTower = getListTower();
        }
    }

    void updateTotalRound(TowerPojo tower) {
        try {
            int totalRound = 0;
            byte[] realData = GZip.decompressByte(tower.getLogBin());
            Pbmethod.PbListBattleResult battles = Pbmethod.PbListBattleResult.parseFrom(realData);
            for (Pbmethod.PbBattleResult pbBattleResult : battles.getABattleList()) {
                totalRound += pbBattleResult.getATurn(pbBattleResult.getATurnCount() - 1).getRound();
            }
            updateTower2(tower, totalRound);
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    /**
     * db.getCollection('user_tower1_log').aggregate(
     * {$match: {towerLevel: 100}},
     * {$sort: {power: 1}}
     * )
     */
    public Iterator<TowerPojo> getListTopTower(int level, boolean ascending) {
        try {
            MongoDatabase db = Mongo.getInstance().getDb();
            MongoCollection<TowerPojo> collection = db.getCollection("user_tower2_log", TowerPojo.class);
            if (ascending) {
                return collection.aggregate(Arrays.asList(
                        match(Filters.eq("towerLevel", level)),
                        sort(Sorts.ascending("power")),
                        limit(100)
                )).iterator();
            }
            return collection.aggregate(Arrays.asList(
                    match(Filters.eq("towerLevel", level)),
                    sort(Sorts.descending("power")),
                    limit(100)
            )).iterator();
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        return null;
    }


    public Iterator<TowerPojo> getListTower() {
        try {
            MongoDatabase db = Mongo.getInstance().getDb();
            MongoCollection<TowerPojo> collection = db.getCollection("user_tower1_log", TowerPojo.class);
            return collection.find(eq("numberRound", -1)).limit(10).iterator();
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        return null;
    }

    public void updateTower2(TowerPojo tower, int numberRound) {
        try {
            MongoDatabase db = Mongo.getInstance().getDb();
            MongoCollection<TowerPojo> collection = db.getCollection("user_tower2_log", TowerPojo.class);

            BsonDocument document = new BsonDocument();
            document.append("numberRound", new BsonInt32(numberRound));

            BsonDocument document2 = new BsonDocument();
            document2.put("$set", document);

            UpdateResult result = collection.updateOne(eq("_id", tower.getId()), document2);
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

}
