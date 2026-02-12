package monster.backdoor;

import grep.database.DBJPA;
import grep.helper.GUtil;
import grep.helper.StringHelper;
import grep.log.Logs;
import grep.log.slib_Logger;
import io.undertow.server.HttpHandler;
import io.undertow.server.HttpServerExchange;
import io.undertow.util.Headers;
import monster.config.*;
import monster.dao.mapping.UserArenaSwapEntity;
import monster.dao.mapping.UserEntity;
import monster.dao.mapping.main.*;
import monster.object.BattleTeam;
import monster.server.Main;
import monster.service.battle.common.config.HeroType;
import monster.service.battle.common.entity.HeroInfoEntity;
import monster.service.battle.dependence.BattleConfig;
import monster.service.db.DBResource;
import monster.service.monitor.UserOnline;
import monster.service.resource.ResHero;
import org.slf4j.Logger;

import javax.persistence.EntityManager;
import java.math.BigInteger;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

public class HttpGenDataHandler implements HttpHandler {
    public Map<Integer, ResInteriorImageEntity> mResImage = new HashMap<>();
    Map<Integer, ResAbyssQuestTypeEntity> mQuestType = new HashMap<>();
    final String NAME_KEY = "res_abyss_quest_name_";

    @Override
    public void handleRequest(HttpServerExchange serverExchange) throws Exception {
        serverExchange.getRequestReceiver().receiveFullBytes((exchange, inputByte) -> {
            long curTime = System.currentTimeMillis();
            HttpRequestData requestData = new HttpRequestData(exchange, inputByte);
            String output = "";
            try {
                output = process(requestData);

                exchange.getResponseHeaders().put(Headers.CONTENT_TYPE, "application/json");
                exchange.getResponseSender().send(output);

            } catch (Exception ex) {
                Logs.error(ex);
                output = ex.toString();
            }

            getLogger().info(String.format("%s %s -> %s -> input=<%s>, output=<%s>", System.currentTimeMillis() - curTime, requestData.getIp(), requestData.getUri(), requestData.getInputStr(), output));
        }, (exchange, ex) -> {
            Logs.error(ex);
        });
    }

    private String process(HttpRequestData requestData) {
        String args[] = requestData.getArgs();
        try {
            switch (args[1]) {
                case "interior":
                    interior(requestData);
                    break;
                case "abyssQuest":
                    abyssQuest(requestData);
                    break;
                case "abyssFormation":
                    abyssFormation(requestData);
                    break;
                case "resetAbyss":
                    resetAbyss(requestData);
                    break;
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
        return requestData.getResult().toString();
    }

    //region Handler services
    void interior(HttpRequestData requestData) {
        List<ResInteriorImageEntity> aResImage = DBJPA.getList(CfgServer.DB_MAIN + "res_interior_image", ResInteriorImageEntity.class);
        if (aResImage == null) {
            requestData.getResult().error("System error1");
            return;
        }

        mResImage.clear();
        for (ResInteriorImageEntity resImage : aResImage) {
            mResImage.put(resImage.getImageId(), resImage);
        }

        List<ResRulePointEntity> aRulePoint = DBJPA.getList(CfgServer.DB_MAIN + "res_rule_point", ResRulePointEntity.class);
        if (aRulePoint == null) {
            requestData.getResult().error("System error2");
            return;
        }

        List<ResInteriorHeroEntity> aResIHero = DBJPA.getList(CfgServer.DB_MAIN + "res_interior_hero", ResInteriorHeroEntity.class);
        if (aResIHero == null) {
            requestData.getResult().error("System error3");
            return;
        }

        List<String> aImageData = new ArrayList<>();
        List<String> aIHeroData = new ArrayList<>();

        String strErr = "";
        for (ResInteriorHeroEntity resIHero : aResIHero) {
            if (resIHero.isCompleted()) continue;

            if (resIHero.isDataError()) {
                strErr += "\nheroKey: " + resIHero.getHeroKey() + " - số image: " + resIHero.getFullData().size();
                continue;
            }

            List<Integer> aImageId = resIHero.getAImage();

            for (int imageId : aImageId) {
                ResInteriorImageEntity resImage = null;
                for (ResInteriorImageEntity value : aResImage) {
                    if (value.getImageId() == imageId) resImage = value;
                }

                if (resImage == null) {
                    requestData.getResult().error("heroKey: " + resIHero.getHeroKey() + " -> image_id: " + imageId + " không tồn tại");
                    continue;
                }
                List<Integer> heroGen = resImage.getHeroGen();
                if (!heroGen.contains(resIHero.getHeroKey())) heroGen.add(resIHero.getHeroKey());
                resImage.setGenHero(StringHelper.toDBString(heroGen));
            }

            aIHeroData.add((String.format("(%s,%s)", resIHero.getHeroKey(), 1)));
        }

        if (!StringHelper.isEmpty(strErr)) {
            requestData.getResult().error(strErr);
            return;
        }

        for (ResInteriorImageEntity resImage : aResImage) {
            aImageData.add((String.format("(%s,'%s')", resImage.getImageId(), resImage.getGenHero())));
        }

        Map<Integer, ResRulePointEntity> mRulePoint = new HashMap<>();
        for (ResRulePointEntity rulePoint : aRulePoint) {
            mRulePoint.put(rulePoint.getRuleId(), rulePoint);
        }

        List<ResInteriorImageEntity> aNewResImage = new ArrayList<>();
        List<ResInteriorImageEntity> aUpdateResImage = new ArrayList<>();
        for (ResInteriorImageEntity resImage : aResImage) {
            if (!CfgInterior.sCurrentImage.contains(resImage.getImageId())) {
                aNewResImage.add(resImage);
                continue;
            }

            aUpdateResImage.add(resImage);
        }

        if (aUpdateResImage.size() != CfgInterior.sCurrentImage.size()) {
            requestData.getResult().error("System error3");
            return;
        }

        List<ResInteriorItemEntity> aNewResItem = new ArrayList<>();
        List<String> aUpdateData = new ArrayList<>();

        //Update đồ cũ
        for (ResInteriorImageEntity updateResImage : aUpdateResImage) {
            List<Integer> aHero = updateResImage.getHeroGen();
            ResRulePointEntity resRulePoint = mRulePoint.get(updateResImage.getRulePoint());
            int imageId = updateResImage.getImageId();

            //Đồ đỏ
            for (int heroKey : aHero) {
                if (CfgInterior.getSHero(imageId).contains(heroKey)) {
                    ResHeroEntity resHero = ResHero.getHero(heroKey);
                    String newEffect = resRulePoint.getEffect(3, heroKey, resHero.getHeroClass().value, resHero.getHeroFaction().value);
                    List<ResInteriorItemEntity> aResItem = CfgInterior.getResItemByHero(imageId, heroKey);
                    for (ResInteriorItemEntity resItem : aResItem) {
                        aUpdateData.add(String.format("(%s,%s,%s,%s,%s,%s,'%s')", resItem.getId(), imageId, 3, heroKey, resItem.getClazz(), resItem.getFaction(), newEffect));
                    }
                    continue;
                }

                ResHeroEntity resHero = ResHero.getHero(heroKey);
                String strEffect = resRulePoint.getEffect(3, heroKey, resHero.getHeroClass().value, resHero.getHeroFaction().value);
                ResInteriorItemEntity newResItem = ResInteriorItemEntity.builder().imageId(imageId).quality(CfgInterior.maxQuality).
                        hero(heroKey).clazz(resHero.getHeroClass().value).faction(resHero.getHeroFaction().value)
                        .effect(strEffect).build();
                if (newResItem == null) {
                    requestData.getResult().error("System error7");
                    return;
                }
                aNewResItem.add(newResItem);
            }

            //Đồ vàng
            if (CfgInterior.getSQuality(imageId).contains(2)) {
                for (Map.Entry<Integer, HeroType> entry1 : HeroType.mAllClass.entrySet()) {
                    int clazz = entry1.getKey();
                    for (Map.Entry<Integer, HeroType> entry2 : HeroType.mAllFaction.entrySet()) {
                        int faction = entry2.getKey();
                        String newEffect = resRulePoint.getEffect(2, 0, clazz, faction);
                        List<ResInteriorItemEntity> aResItem = CfgInterior.getResItemByClazzFaction(imageId, clazz, faction);
                        for (ResInteriorItemEntity resItem : aResItem) {
                            aUpdateData.add(String.format("(%s,%s,%s,%s,%s,%s,'%s')", resItem.getId(), imageId, 2, 0, resItem.getClazz(), resItem.getFaction(), newEffect));
                        }
                    }
                }
            }

            //Đồ tím
            if (CfgInterior.getSQuality(imageId).contains(1)) {
                for (Map.Entry<Integer, HeroType> entry2 : HeroType.mAllFaction.entrySet()) {
                    int faction = entry2.getKey();
                    String newEffect = resRulePoint.getEffect(1, 0, 0, faction);
                    List<ResInteriorItemEntity> aResItem = CfgInterior.getResItemByFaction(imageId, faction);
                    for (ResInteriorItemEntity resItem : aResItem) {
                        aUpdateData.add(String.format("(%s,%s,%s,%s,%s,%s,'%s')", resItem.getId(), imageId, 1, 0, resItem.getClazz(), resItem.getFaction(), newEffect));
                    }
                }
            }
        }

        //Image mới
        for (ResInteriorImageEntity newResImage : aNewResImage) {
            Set<Integer> sQuality = new HashSet<>(newResImage.getQualityGen());
            List<Integer> aHero = newResImage.getHeroGen();

            ResRulePointEntity resRulePoint = CfgInterior.mResRulePoint.get(newResImage.getRulePoint());

            if (resRulePoint == null) {
                requestData.getResult().error("Id: " + newResImage.getImageId() + " -> Không có rule point này: " + newResImage.getRulePoint());
                return;
            }

            //gen đồ tím
            if (sQuality.contains(1)) {
                for (Map.Entry<Integer, HeroType> entry : HeroType.mAllFaction.entrySet()) {
                    int faction = entry.getKey();
                    String strEffect = resRulePoint.getEffect(1, 0, 0, faction);
                    ResInteriorItemEntity newResItem = ResInteriorItemEntity.builder().imageId(newResImage.getImageId()).quality(1)
                            .faction(faction).effect(strEffect).build();
                    if (newResItem == null) {
                        requestData.getResult().error("System error5");
                        return;
                    }
                    aNewResItem.add(newResItem);
                }
            }

            //gen đồ vàng
            if (sQuality.contains(2)) {
                for (Map.Entry<Integer, HeroType> entry1 : HeroType.mAllClass.entrySet()) {
                    int clazz = entry1.getKey();
                    for (Map.Entry<Integer, HeroType> entry2 : HeroType.mAllFaction.entrySet()) {
                        int faction = entry2.getKey();
                        String strEffect = resRulePoint.getEffect(2, 0, clazz, faction);
                        ResInteriorItemEntity newResItem = ResInteriorItemEntity.builder().imageId(newResImage.getImageId()).quality(2)
                                .clazz(clazz).faction(faction)
                                .effect(strEffect).build();
                        if (newResItem == null) {
                            requestData.getResult().error("System error6");
                            return;
                        }
                        aNewResItem.add(newResItem);
                    }
                }
            }

            //gen đồ đỏ
            for (int heroKey : aHero) {
                ResHeroEntity resHero = ResHero.getHero(heroKey);
                String strEffect = resRulePoint.getEffect(3, heroKey, resHero.getHeroClass().value, resHero.getHeroFaction().value);
                ResInteriorItemEntity newResItem = ResInteriorItemEntity.builder().imageId(newResImage.getImageId()).quality(CfgInterior.maxQuality).
                        hero(heroKey).clazz(resHero.getHeroClass().value).faction(resHero.getHeroFaction().value)
                        .effect(strEffect).build();
                if (newResItem == null) {
                    requestData.getResult().error("System error7");
                    return;
                }
                aNewResItem.add(newResItem);
            }
        }

        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();

            if (!aImageData.isEmpty()) {
                String sql = "INSERT INTO dson_main.res_interior_image (image_id,gen_hero) VALUES %s ON DUPLICATE KEY UPDATE gen_hero = VALUES(gen_hero)";
                sql = String.format(sql, aImageData.stream().collect(Collectors.joining(",")));
                session.createNativeQuery(sql).executeUpdate();
            }

            if (!aIHeroData.isEmpty()) {
                String sql = "INSERT INTO dson_main.res_interior_hero (hero_key,status) VALUES %s ON DUPLICATE KEY UPDATE status = VALUES(status)";
                sql = String.format(sql, aIHeroData.stream().collect(Collectors.joining(",")));
                session.createNativeQuery(sql).executeUpdate();
            }

            if (!aUpdateData.isEmpty()) {
                String sql = "INSERT INTO dson_main.res_interior_item (id,image_id,quality,hero,clazz,faction,effect) VALUES %s ON DUPLICATE KEY UPDATE " +
                        "image_id = VALUES(image_id),quality = VALUES(quality),hero = VALUES(hero),clazz = VALUES(clazz),faction = VALUES(faction),effect = VALUES(effect)";
                sql = String.format(sql, aUpdateData.stream().collect(Collectors.joining(",")));

                session.createNativeQuery(sql).executeUpdate();
            }

            if (!aNewResItem.isEmpty()) {
                String sql = "insert into dson_main.res_interior_item (image_id,quality,effect,hero,clazz,faction) values ";
                for (int i = 0; i < aNewResItem.size(); i++) {
                    ResInteriorItemEntity newResItem = aNewResItem.get(i);
                    if (i == 0) {
                        sql += "(" + newResItem.getImageId() + "," + newResItem.getQuality() + ",'" + newResItem.getEffect() + "'," + newResItem.getHero() + "," + newResItem.getClazz() + "," + newResItem.getFaction() + ") ";
                        continue;
                    }
                    sql += ", (" + newResItem.getImageId() + "," + newResItem.getQuality() + ",'" + newResItem.getEffect() + "'," + newResItem.getHero() + "," + newResItem.getClazz() + "," + newResItem.getFaction() + ") ";
                }

                session.createNativeQuery(sql).executeUpdate();

                sql = "select LAST_INSERT_ID()";
                List<BigInteger> aNewResItemId = session.createNativeQuery(sql).getResultList();
                int newItemId = aNewResItemId.get(0).intValue();

                for (int i = 0; i < aNewResItem.size(); i++) {
                    aNewResItem.get(i).setId(newItemId + i);
                }
            }

            List<ResInteriorCollectionEntity> aNewCollection = new ArrayList<>();
            for (ResInteriorHeroEntity resIHero : aResIHero) {
                if (resIHero.isCompleted()) continue;
                List<Integer> collectionSet = new ArrayList<>();
                List<Integer> aImageId = resIHero.getAImage();
                for (int imageId : aImageId) {
                    for (ResInteriorItemEntity resItem : aNewResItem) {
                        if (resItem.getImageId() == imageId && resIHero.getHeroKey() == resItem.getHero()) {
                            collectionSet.add(resItem.getId());
                            break;
                        }
                    }
                }

                aNewCollection.add(new ResInteriorCollectionEntity(resIHero.getHeroKey(), resIHero.getHeroName(), StringHelper.toDBString(collectionSet), resIHero.getWallpaper(), "", "", ""));
            }

            if (!aNewCollection.isEmpty()) {
                String sql = "insert into dson_main.res_interior_collection (hero_key,hero_name,collection,wallpaper_id,point6,point12,point18) values ";
                for (int i = 0; i < aNewCollection.size(); i++) {
                    ResInteriorCollectionEntity newCollection = aNewCollection.get(i);
                    if (i == 0) {
                        sql += "(" + newCollection.getHeroKey() + ",'" + newCollection.getHeroName() + "','" + newCollection.getACollection() + "'," +
                                newCollection.getWallpaperId() + ",'" + newCollection.getPoint6() + "','" + newCollection.getPoint12() + "','" +
                                newCollection.getPoint18() + "') ";
                        continue;
                    }
                    sql += ", (" + newCollection.getHeroKey() + ",'" + newCollection.getHeroName() + "','" + newCollection.getACollection() + "'," +
                            newCollection.getWallpaperId() + ",'" + newCollection.getPoint6() + "','" + newCollection.getPoint12() + "','" +
                            newCollection.getPoint18() + "') ";
                }

                session.createNativeQuery(sql).executeUpdate();
            }

            session.getTransaction().commit();
            String result = "Gen success ";
            ConfigEntity cfg = (ConfigEntity) DBJPA.getUnique(CfgServer.getCfgTable(), ConfigEntity.class, "k", "config_interior");
            if (cfg != null) {
                Main.setConfig(cfg.getK(), cfg.getV());
                result += "- Reload config_interior success";
            } else {
                result += "- Reload config_interior false";
            }

            requestData.getResult().error(result);
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }
    }

    void abyssQuest(HttpRequestData requestData) {
        List<ResAbyssQuestTypeEntity> aQuestType = DBResource.getInstance().getList(CfgServer.DB_MAIN + "res_abyss_quest_type", ResAbyssQuestTypeEntity.class);
        if (aQuestType == null) {
            requestData.getResult().error("System error1");
            return;
        }

        List<ResAbyssQuestEntity> aOldQuest = DBResource.getInstance().getList(CfgServer.DB_MAIN + "res_abyss_quest", ResAbyssQuestEntity.class);
        if (aOldQuest == null) {
            requestData.getResult().error("System error2");
            return;
        }
        mQuestType.clear();
        for (ResAbyssQuestTypeEntity questType : aQuestType) {
            mQuestType.put(questType.getTypeId(), questType);
        }

        int newNumberKey = 1;
        Map<Integer, List<Integer>> mOldIndexOfTypeData = new HashMap<>();
        for (ResAbyssQuestEntity oldQuest : aOldQuest) {
            String nameKey = oldQuest.getNameKey();
            newNumberKey = Integer.parseInt(nameKey.substring(NAME_KEY.length(), nameKey.length() - 1)) + 1;
            if (!mOldIndexOfTypeData.containsKey(oldQuest.getTypeId())) {
                List<Integer> indexOfTypeData = new ArrayList<>(Collections.singletonList(oldQuest.getTypeDataIndex()));
                mOldIndexOfTypeData.put(oldQuest.getTypeId(), indexOfTypeData);
            } else {
                List<Integer> oldIndexOfTypeData = mOldIndexOfTypeData.get(oldQuest.getTypeId());
                oldIndexOfTypeData.add(oldQuest.getTypeDataIndex());
            }
        }

        List<ResAbyssQuestEntity> aNewResQuest = new ArrayList<>();

        for (ResAbyssQuestTypeEntity questType : aQuestType) {
            if (questType.isSpecial() && getCountQuest(aOldQuest, questType.getTypeId()) == 0) {
                String newNameKey = NAME_KEY + newNumberKey;
                aNewResQuest.add(new ResAbyssQuestEntity(questType.getTypeId(), newNameKey, questType.getTitle()));
                newNumberKey++;
                continue;
            }

            List<Integer> oldIndexOfTypeData = mOldIndexOfTypeData.get(questType.getTypeId());
            List<List<Integer>> typeData = questType.getTypeData();
            for (int i = 0; i < typeData.size(); i++) {
                String newNameKey = NAME_KEY + newNumberKey;
                if (oldIndexOfTypeData != null && oldIndexOfTypeData.contains(i))
                    continue; // ở index này đã gen rồi thì bỏ qua
                String title = getTitleForQuest(questType, i);
                aNewResQuest.add(new ResAbyssQuestEntity(questType.getTypeId(), newNameKey, title, i));
                newNumberKey++;
            }
        }

        dbSaveNewQuestAndReloadConfig(requestData, aNewResQuest);
    }

    void abyssFormation(HttpRequestData requestData) {
        List<ResAbyssUserEntity> allResAbyssUser = DBJPA.getList(CfgServer.DB_MAIN + "res_abyss_user", ResAbyssUserEntity.class);
        if (allResAbyssUser == null) {
            requestData.getResult().error("System error1");
            return;
        }

        String result = "";
        List<ResAbyssHeroTypeEntity> listNewResAbyssHeroType = new ArrayList<>();

        for (ResAbyssUserEntity resAbyssUser : allResAbyssUser) {
            UserEntity user = UserOnline.getDbUser(resAbyssUser.getUserId());
            if (user == null) {
                result += "User " + resAbyssUser.getUserId() + " không tồn tại - ";
                continue;
            }

            UserArenaSwapEntity userArena = getUserArenaSwap(user.getId());

            if (userArena == null || StringHelper.isEmpty(userArena.getDefTeam())) {
                result += "User " + resAbyssUser.getUserId() + " chưa xếp đội hình thủ thách đấu - ";
                continue;
            }

            BattleTeam userTeam = userArena.getDefTeamEntity();
            for (int i = 0; i < BattleConfig.TEAM_HERO_SIZE; i++) {
                HeroInfoEntity heroInfo = userTeam.getAHero()[i];
                int heroId = -1;
                int heroKey = -1;
                if (heroInfo != null) {
                    heroId = heroInfo.id;
                    heroKey = heroInfo.heroId;
                }
                listNewResAbyssHeroType.add(new ResAbyssHeroTypeEntity(heroId, heroKey, user.getId(), 0,
                        new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date())));
            }

            listNewResAbyssHeroType.add(new ResAbyssHeroTypeEntity(userTeam.getAPet()[0] == null ? -1 : userTeam.getAPet()[0].getPetId(), 0, user.getId(), 1,
                    new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date())));
        }

        dbInsertResAbyssHeroType(requestData, result, listNewResAbyssHeroType);
    }

    void resetAbyss(HttpRequestData requestData) {
        String args[] = requestData.getArgs();
        int userId = Integer.parseInt(args[2]);

        dbResetAbyssForUser(requestData, userId);
    }
    //endregion

    //region Logic
    private String getTitleForQuest(ResAbyssQuestTypeEntity questType, int index) {
        List<List<Integer>> typeData = questType.getTypeData();
        List<Integer> singleData = typeData.get(index);
        List<Integer> aStyle = questType.getStyle();
        List<String> aString = new ArrayList<>();

        for (int i = 0; i < aStyle.size(); i++) {
            switch (aStyle.get(i)) {
                case CfgAbyss.STYLE_NUMBER:
                    aString.add(singleData.get(i).toString());
                    break;
                case CfgAbyss.STYLE_FACTION:
                    aString.add(HeroType.getFaction(singleData.get(i)).nameVi);
                    break;
                case CfgAbyss.STYLE_CLASS:
                    aString.add(HeroType.getClass(singleData.get(i)).nameVi);
                    break;
                case CfgAbyss.STYLE_HERO_KEY:
                    ResHeroEntity resHero = ResHero.getHero(singleData.get(i));
                    aString.add(resHero.getName());
                    break;
                default:
                    aString.add("NA");
                    break;
            }
        }

        return String.format(questType.getTitle(), aString.toArray());
    }

    private int getCountQuest(List<ResAbyssQuestEntity> aOldQuest, int questTypeId) {
        int count = 0;
        for (ResAbyssQuestEntity oldQuest : aOldQuest) {
            if (oldQuest.getTypeId() == questTypeId) count++;
        }

        return count;
    }

    private UserArenaSwapEntity getUserArenaSwap(int userId) {
        List<UserArenaSwapEntity> listUserArenaSwap = dbGetUserArenaSwap(userId);
        if (listUserArenaSwap == null) {
            return null;
        }
        for (UserArenaSwapEntity userArenaSwap : listUserArenaSwap) {
            if (!StringHelper.isEmpty(userArenaSwap.getDefTeam())) return userArenaSwap;
        }

        return null;
    }
    //endregion

    //region Database Access
    private void dbSaveNewQuestAndReloadConfig(HttpRequestData requestData, List<ResAbyssQuestEntity> aNewResQuest) {
        DBResource dbResource = DBResource.getInstance();
        EntityManager session = null;
        try {
            session = dbResource.emFactory.createEntityManager();
            session.getTransaction().begin();

            if (!aNewResQuest.isEmpty()) {
                String sql = "insert into dson_main.res_abyss_quest (type_id,name_key,title,type_data_index) values ";
                String sql2 = "insert into dson_main.config_res_language (k,vi) values ";
                for (int i = 0; i < aNewResQuest.size(); i++) {
                    ResAbyssQuestEntity newResQuest = aNewResQuest.get(i);
                    if (i == 0) {
                        sql += "(" + newResQuest.getTypeId() + ",'" + newResQuest.getNameKey() + "','" + newResQuest.getTitle() + "'," + newResQuest.getTypeDataIndex() + ") ";
                        sql2 += "('" + newResQuest.getNameKey() + "','" + newResQuest.getTitle() + "') ";
                        continue;
                    }
                    sql += ", (" + newResQuest.getTypeId() + ",'" + newResQuest.getNameKey() + "','" + newResQuest.getTitle() + "'," + newResQuest.getTypeDataIndex() + ") ";
                    sql2 += ", ('" + newResQuest.getNameKey() + "','" + newResQuest.getTitle() + "') ";
                }

                session.createNativeQuery(sql).executeUpdate();
                session.createNativeQuery(sql2).executeUpdate();
            }
            session.getTransaction().commit();
            String result = "Gen success ";
            ConfigEntity cfg = (ConfigEntity) DBJPA.getUnique(CfgServer.getCfgTable(), ConfigEntity.class, "k", "config_abyss");
            if (cfg != null) {
                Main.setConfig(cfg.getK(), cfg.getV());
                result += "- Reload config_abyss success";
            } else {
                result += "- Reload config_abyss false";
            }

            requestData.getResult().error(result);
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
            requestData.getResult().error("Fail");
        } finally {
            dbResource.closeSession(session);
        }
    }

    private void dbInsertResAbyssHeroType(HttpRequestData requestData, String result, List<ResAbyssHeroTypeEntity> listNewResAbyssHeroType) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();

            if (!listNewResAbyssHeroType.isEmpty()) {
                String sql = "insert into dson_main.res_abyss_hero_type (hero_id,hero_key,user_id,is_pet,time_get_arena) values ";
                ;
                for (int i = 0; i < listNewResAbyssHeroType.size(); i++) {
                    ResAbyssHeroTypeEntity newResAbyssHeroType = listNewResAbyssHeroType.get(i);
                    if (i == 0) {
                        sql += "(" + newResAbyssHeroType.getHeroId() + "," + newResAbyssHeroType.getHeroKey() + "," + newResAbyssHeroType.getUserId() + "," +
                                newResAbyssHeroType.getIsPet() + ",'" + newResAbyssHeroType.getTimeGetArena() + "') ";
                        continue;
                    }
                    sql += ", (" + newResAbyssHeroType.getHeroId() + "," + newResAbyssHeroType.getHeroKey() + "," + newResAbyssHeroType.getUserId() + "," +
                            newResAbyssHeroType.getIsPet() + ",'" + newResAbyssHeroType.getTimeGetArena() + "') ";
                }

                session.createNativeQuery(sql).executeUpdate();
            }
            session.getTransaction().commit();
            result += "Gen success";
            requestData.getResult().success(result);
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
            requestData.getResult().error("Fail");
        } finally {
            DBJPA.closeSession(session);
        }
    }

    private void dbResetAbyssForUser(HttpRequestData requestData, int userId) {
        DBResource dbResource = DBResource.getInstance();
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            session.createNativeQuery("delete from dson.user_abyss where user_id=:userId").setParameter("userId", userId).executeUpdate();
            session.getTransaction().commit();
            String result = "Success";
            requestData.getResult().error(result);
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
            requestData.getResult().error("Fail");
        } finally {
            dbResource.closeSession(session);
        }
    }

    private List<UserArenaSwapEntity> dbGetUserArenaSwap(int userId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            return session.createNativeQuery("select * from dson.user_arena_swap where user_id =:userId and def_team is not null order by event_id desc", UserArenaSwapEntity.class).setParameter("userId", userId).getResultList();
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }

        return null;
    }
    //endregion

    private Logger getLogger() {
        return slib_Logger.access();
    }
}
