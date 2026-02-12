package tmp;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import grep.database.DBJPA;
import grep.helper.Filer;
import grep.helper.GsonUtil;
import grep.log.Config;
import monster.config.CfgHero;
import monster.config.CfgServer;
import monster.config.penum.MaterialType;
import monster.dao.UserDAO;
import monster.dao.mapping.UserEntity;
import monster.dao.mapping.main.ResHeroEntity;
import monster.server.Main;
import monster.service.battle.common.config.HeroType;
import monster.service.resource.ResHero;
import monster.service.user.Bonus;
import monster.util.DBHelper;
import tmp.logs.LogObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

public class FileMaxInt {
    static String path = "D:/logsFile/";

    public static void main(String[] args) throws Exception {
        DBJPA.init("localtest");

        Config.load("config.xml");
        CfgServer.serverId = Config.getInt("config.server.id");
        CfgServer.runningPort = Config.getInt("config.server.port");
        CfgServer.serverType = Config.getString("config.server.type");

        Main.initConfig();

//        new FileMaxInt().processDecayBaby();
        new FileMaxInt().decay();
    }

    public static JsonObject getJsonObj(int star) {
        String map = "   {\n" +
                "        \"6\": {\"sameHero\": 2,\"star5\": 3,\"star6\": 0,\"star9\": 0,\"star10\": 0},\n" +
                "        \"7\": {\"sameHero\": 2,\"star5\": 6,\"star6\": 0,\"star9\": 0,\"star10\": 0},\n" +
                "        \"8\": {\"sameHero\": 2,\"star5\": 8,\"star6\": 1,\"star9\": 0,\"star10\": 0},\n" +
                "        \"9\": {\"sameHero\": 3,\"star5\": 9,\"star6\": 2,\"star9\": 0,\"star10\": 0},\n" +
                "        \"10\": {\"sameHero\": 5,\"star5\": 8,\"star6\": 3,\"star9\": 1,\"star10\": 0},\n" +
                "        \"11\": {\"sameHero\": 7,\"star5\": 7,\"star6\": 6,\"star9\": 1,\"star10\": 1},\n" +
                "        \"12\": {\"sameHero\": 9,\"star5\": 6,\"star6\": 9,\"star9\": 1,\"star10\": 2},\n" +
                "        \"13\": {\"sameHero\": 12,\"star5\": 5,\"star6\": 14,\"star9\": 1,\"star10\": 4},\n" +
                "        \"14\": {\"sameHero\": 15,\"star5\": 4,\"star6\": 19,\"star9\": 1,\"star10\": 6},\n" +
                "        \"15\": {\"sameHero\": 20,\"star5\": 3,\"star6\": 27,\"star9\": 1,\"star10\": 9}\n" +
                "    }";
        JsonObject obj = GsonUtil.parseJsonObject(map);
        return obj.get(String.valueOf(star)).getAsJsonObject();
    }

    private void decay() {
        List<String> values = Filer.realAllFile("d:/logsFile/decay.txt");
        for (String value : values) {
            System.out.println("value = " + value);
            String[] s = value.split(" ");
            int userId = new Integer(s[0]);
            List<Long> aLong = new ArrayList<>();
            for (int index = 1; index < s.length; index++) {
                int heroKey = new Integer(s[index].substring(0, s[index].indexOf("_")));
                int star = new Integer(s[index].substring(s[index].indexOf("_") + 1));
                {
                    ResHeroEntity resHeroEntity = ResHero.getHero(heroKey);
                    int idHero5Star = resHeroEntity.getHero5Star();
                    for (int i = 0; i < CfgHero.config.mDecay.get(star).sameHero; i++) {
                        aLong.addAll(Bonus.view(Bonus.BONUS_HERO, idHero5Star));
                    }
                    for (int i = 0; i < CfgHero.config.mDecay.get(star).star5; i++) {
                        aLong.addAll(Bonus.view(Bonus.BONUS_HERO, HeroType.getLinhChi5(ResHero.getHero(heroKey).getHeroFaction())));
                    }
                    for (int i = 0; i < CfgHero.config.mDecay.get(star).star6; i++) {
                        aLong.addAll(Bonus.view(Bonus.BONUS_HERO, HeroType.getLinhChi6(ResHero.getHero(heroKey).getHeroFaction())));
                    }
                    for (int i = 0; i < CfgHero.config.mDecay.get(star).star9; i++) {
                        aLong.addAll(Bonus.view(Bonus.BONUS_HERO, HeroType.getLinhChi9(ResHero.getHero(heroKey).getHeroFaction())));
                    }
                    for (int i = 0; i < CfgHero.config.mDecay.get(star).star10; i++) {
                        aLong.addAll(Bonus.view(Bonus.BONUS_HERO, HeroType.getLinhChi10(ResHero.getHero(heroKey).getHeroFaction())));
                    }
                }
            }
            Filer.append("d:/logsFile/decaySQL.txt", DBHelper.sqlMail(userId, "Quà đền bù", "Quà đền bù lỗi phân rã tướng.", aLong.toString().replace(" ", "")));
        }
    }

    private void processDecayBaby() throws Exception {
        path = path + "user";
        String[] pathnames;
        File f = new File(path);
        pathnames = f.list();
        for (String pathname : pathnames) {
            File f1 = new File(path + "/" + pathname);
            String[] pathnames1 = f1.list();
            for (String s : pathnames1) {
                List<LogObject> aLog = new ArrayList<>();
                try (BufferedReader br = new BufferedReader(new FileReader(path + "/" + pathname + "/" + s))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        try {
                            LogObject log = new LogObject(line);
                            if (log.getDetail().contains("decay") || log.getDetail().contains("reup")) {
                                aLog.add(log);
                            }
                        } catch (Exception ex) {
                            ex.printStackTrace();
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
                if (!aLog.isEmpty()) {
                    // cần kiểm tra xem log nào có lỗi
                    List<String> heroDecay = new ArrayList<>();
                    int userId = aLog.get(0).getUserId();
                    for (int i = 1; i < aLog.size(); i++) {
                        LogObject log = aLog.get(i);
                        if (log.getDetail().equals("decay")) {
                            LogObject log1 = aLog.get(i - 1);
                            if (log1.getDetail().contains("reup") && !log1.getObj().toString().contains("addHero")) {
                                heroDecay.add(log.getObj().get("heroKey").getAsString() + "_" + log.getObj().get("star").getAsString());
                            }
                        }
                    }
                    if (!heroDecay.isEmpty()) {
                        Filer.append("d:/logsFile/decay.txt", String.format("%s %s", userId, heroDecay.stream().collect(Collectors.joining(" "))));
//                        Filer.append("d:/logsFile/honhaitacSql.txt", DBHelper.sqlMail(userId, "Quà đền bù",
//                                "Quà đền bù lỗi cửa hàng hồn hải tặc.", Bonus.viewMaterial(MaterialType.SOUL_STONE_SHARD, numberAdd).toString().replace(" ", "")));
                    }
                }
            }
        }
    }

    private void processHonHaiTac() throws Exception {
        path = path + "user";
        String[] pathnames;
        File f = new File(path);
        pathnames = f.list();
        for (String pathname : pathnames) {
            File f1 = new File(path + "/" + pathname);
            String[] pathnames1 = f1.list();
            for (String s : pathnames1) {
                List<LogObject> aLog = new ArrayList<>();
                try (BufferedReader br = new BufferedReader(new FileReader(path + "/" + pathname + "/" + s))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        try {
                            LogObject log = new LogObject(line);
                            if (log.getDetail().contains("eventId:203089")) {
                                aLog.add(log);
                            }
                        } catch (Exception ex) {
                            ex.printStackTrace();
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
                if (!aLog.isEmpty()) {
                    // cần kiểm tra xem log nào có lỗi
                    int numberAdd = 0;
                    int userId = aLog.get(0).getUserId();
                    for (int i = 0; i < aLog.size(); i++) {
                        LogObject log = aLog.get(i);
                        if (i == aLog.size() - 1) {
                            if (log.getObj().has("key")) {
                                String k = log.getObj().get("key").getAsString();
                                if (k.equals("1_7")) {
                                    if (log.getObj().get("addValue").getAsInt() < 0) {
                                        numberAdd += Math.abs(log.getObj().get("addValue").getAsInt());
                                    }
                                }
                            }
                        } else {
                            LogObject log1 = aLog.get(i + 1);
                            if (log.getObj().has("key")) {
                                String k = log.getObj().get("key").getAsString();
                                if (k.equals("1_7")) {
                                    if (log.getObj().get("addValue").getAsInt() < 0) {
                                        if (!log1.getDetail().equals(log.getDetail())) {
                                            numberAdd += Math.abs(log.getObj().get("addValue").getAsInt());
                                        } else {
                                            if (log1.getObj().has("addValue") && log1.getObj().get("addValue").getAsInt() < 0) {
                                                numberAdd += Math.abs(log.getObj().get("addValue").getAsInt());
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (numberAdd > 0) {
                        Filer.append("d:/logsFile/honhaitac.txt", String.format("%s %s", userId, numberAdd));
                        Filer.append("d:/logsFile/honhaitacSql.txt", DBHelper.sqlMail(userId, "Quà đền bù",
                                "Quà đền bù lỗi cửa hàng hồn hải tặc.", Bonus.viewMaterial(MaterialType.SOUL_STONE_SHARD, numberAdd).toString().replace(" ", "")));
                    }
                }
            }
        }
    }

    private void processShopHoanDoi() throws Exception {
        path = path + "user";
        String[] pathnames;
        File f = new File(path);
        pathnames = f.list();
        for (String pathname : pathnames) {
            File f1 = new File(path + "/" + pathname);
            String[] pathnames1 = f1.list();
            for (String s : pathnames1) {
                List<LogObject> aLog = new ArrayList<>();
                try (BufferedReader br = new BufferedReader(new FileReader(path + "/" + pathname + "/" + s))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        try {
                            LogObject log = new LogObject(line);
                            if (log.getDetail().contains("eventId:203090")) {
                                aLog.add(log);
                            }
                        } catch (Exception ex) {
                            ex.printStackTrace();
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
                if (!aLog.isEmpty()) {
                    // cần kiểm tra xem log nào có lỗi
                    int numberAdd = 0;
                    int userId = aLog.get(0).getUserId();
                    for (int i = 0; i < aLog.size(); i++) {
                        LogObject log = aLog.get(i);
                        if (i == aLog.size() - 1) {
                            if (log.getObj().has("key")) {
                                String k = log.getObj().get("key").getAsString();
                                if (k.equals("1_9")) {
                                    if (log.getObj().get("addValue").getAsInt() < 0) {
                                        numberAdd += Math.abs(log.getObj().get("addValue").getAsInt());
                                    }
                                }
                            }
                        } else {
                            LogObject log1 = aLog.get(i + 1);
                            if (log.getObj().has("key")) {
                                String k = log.getObj().get("key").getAsString();
                                if (k.equals("1_9")) {
                                    if (log.getObj().get("addValue").getAsInt() < 0) {
                                        if (!log1.getDetail().equals(log.getDetail())) {
                                            numberAdd += Math.abs(log.getObj().get("addValue").getAsInt());
                                        } else {
                                            if (log1.getObj().has("addValue") && log1.getObj().get("addValue").getAsInt() < 0) {
                                                numberAdd += Math.abs(log.getObj().get("addValue").getAsInt());
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (numberAdd > 0) {
                        Filer.append("d:/logsFile/thuochoandoi.txt", String.format("%s %s", userId, numberAdd));
                        Filer.append("d:/logsFile/thuochoandoiSql.txt", DBHelper.sqlMail(userId, "Quà đền bù",
                                "Quà đền bù lỗi cửa hàng thuốc hoán đổi.", Bonus.viewMaterial(MaterialType.PROPHET_BLESSING, numberAdd).toString().replace(" ", "")));
                    }
                }
            }
        }
    }

    private void processHeroFragment() throws Exception {
        path = path + "user";
        String[] pathnames;
        File f = new File(path);
        pathnames = f.list();
        for (String pathname : pathnames) {
            File f1 = new File(path + "/" + pathname);
            String[] pathnames1 = f1.list();
            for (String s : pathnames1) {
                List<LogObject> aLog = new ArrayList<>();
                try (BufferedReader br = new BufferedReader(new FileReader(path + "/" + pathname + "/" + s))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        try {
                            LogObject log = new LogObject(line);
                            if (log.getDetail().contains("select_used_item") || log.getDetail().contains("random_used_item")) {
                                aLog.add(log);
                            }
                        } catch (Exception ex) {
                            ex.printStackTrace();
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
                // 1_51 1_52 1_53 1_54 1_2070 1_2069 1_10027
                if (!aLog.isEmpty()) {
                    // cần kiểm tra xem log nào có lỗi
                    Map<String, Integer> mItem = new HashMap<String, Integer>() {{
                        put("1_51", 0);
                        put("1_52", 0);
                        put("1_53", 0);
                        put("1_54", 0);
                        put("1_2070", 0);
                        put("1_2069", 0);
                        put("1_10027", 0);
                    }};
                    int userId = aLog.get(0).getUserId();
                    for (int i = 0; i < aLog.size(); i++) {
                        LogObject log = aLog.get(i);
                        if (i == aLog.size() - 1) {
                            if (log.getObj().has("key")) {
                                String k = log.getObj().get("key").getAsString();
                                if (mItem.containsKey(k)) {
                                    if (log.getObj().get("addValue").getAsInt() < 0) {
                                        mItem.put(k, mItem.get(k) + Math.abs(log.getObj().get("addValue").getAsInt()));
                                    }
                                }
                            }
                        } else {
                            LogObject log1 = aLog.get(i + 1);
                            if (log.getObj().has("key")) {
                                String k = log.getObj().get("key").getAsString();
                                if (mItem.containsKey(k)) {
                                    if (log.getObj().get("addValue").getAsInt() < 0) {
                                        if (!log1.getDetail().equals(log.getDetail())) {
                                            mItem.put(k, mItem.get(k) + Math.abs(log.getObj().get("addValue").getAsInt()));
                                        }
                                    }
                                }
                            }
                        }
                    }
                    int findAny = mItem.values().stream().filter(v -> v > 0).findFirst().orElse(-1);
                    if (findAny != -1) {
                        Filer.append("d:/logsFile/fragment.txt", String.format("%s %s %s %s %s %s %s %s", userId,
                                mItem.get("1_51"), mItem.get("1_52"), mItem.get("1_53"), mItem.get("1_54"),
                                mItem.get("1_2069"), mItem.get("1_2070"), mItem.get("1_10027")));
                        List<Long> aBonus = new ArrayList<>();
                        mItem.forEach((k, v) -> {
                            if (v > 0) {
                                String materialId = k.substring(k.indexOf("_") + 1);
//                                Filer.append("d:/logsFile/fragmentSql.txt", String.format("update dson.user_material set number=number+%s where user_id=%s and type_id=1 and material_id=%s;", v, userId, materialId));
                                aBonus.addAll(Bonus.view(Bonus.BONUS_MATERIAL, 1, new Integer(materialId), v));
                            }
                        });
                        Filer.append("d:/logsFile/fragmentSql.txt", DBHelper.sqlMail(userId, "Quà đền bù", "Quà đền bù lỗi mất tướng khi mở rương lính chì hoặc Quyển tùy chọn L1-L2.", aBonus.toString().replace(" ", "")));
                    }
                }
            }
        }
    }

    private void processReupHero() throws Exception {
        path = path + "user";
        String[] pathnames;
        File f = new File(path);
        pathnames = f.list();
        for (String pathname : pathnames) {
            File f1 = new File(path + "/" + pathname);
            String[] pathnames1 = f1.list();
            for (String s : pathnames1) {
                List<LogObject> aLog = new ArrayList<>();
                try (BufferedReader br = new BufferedReader(new FileReader(path + "/" + pathname + "/" + s))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        try {
                            LogObject log = new LogObject(line);
                            if (log.getDetail().contains("decay")) {
                                aLog.add(log);
                            } else if (log.getDetail().contains("reupHero") && line.contains("addHero")) {
                                aLog.add(log);
                            }
                        } catch (Exception ex) {
                            ex.printStackTrace();
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
                if (!aLog.isEmpty()) {
                    int userId = aLog.get(0).getUserId();
                    System.out.println("userId = " + userId);
                    for (LogObject logObject : aLog) {
                        System.out.println(logObject.getObj().toString());
                    }
                    break;
//
//                    int gem = 0, heroicScroll = 0, basicScroll = 0;
//                    for (int i = 0; i < aLog.size(); i++) {
//                        if (i == aLog.size() - 1) {
//                            LogObject log = aLog.get(i);
//                            if (log.getObj().has("addValue") && log.getObj().get("addValue").getAsInt() < 0) { // dùng vật phẩm
//                                if (log.getObj().get("type").getAsString().equals("gem"))
//                                    gem += Math.abs(log.getObj().get("addValue").getAsInt());
//                                else if (log.getObj().get("key").getAsString().equals("1_15"))
//                                    heroicScroll += Math.abs(log.getObj().get("addValue").getAsInt());
//                                else if (log.getObj().get("type").getAsString().equals("1_14"))
//                                    basicScroll += Math.abs(log.getObj().get("addValue").getAsInt());
//                            }
//                        } else {
//                            LogObject log1 = aLog.get(i);
//                            LogObject log2 = aLog.get(i + 1);
//                            if (log1.getObj().has("addValue") && log1.getObj().get("addValue").getAsInt() < 0) { // dùng vật phẩm
//                                if (log2.getObj().has("addValue") && log2.getObj().get("addValue").getAsInt() < 0) {
//                                    if (log1.getObj().get("type").getAsString().equals("gem"))
//                                        gem += Math.abs(log1.getObj().get("addValue").getAsInt());
//                                    else if (log1.getObj().get("key").getAsString().equals("1_15"))
//                                        heroicScroll += Math.abs(log1.getObj().get("addValue").getAsInt());
//                                    else if (log1.getObj().get("type").getAsString().equals("1_14"))
//                                        basicScroll += Math.abs(log1.getObj().get("addValue").getAsInt());
//                                }
//                            }
//                        }
//                    }
//                    if (gem > 0 || heroicScroll > 0 || basicScroll > 0) {
//                        if (gem > 0) {
//                            Filer.append("d:/logsFile/summonSql.txt", String.format("update dson.user set gem=gem+%s where id=%s;", gem, userId));
//                        }
//                        if (heroicScroll > 0) {
//                            Filer.append("d:/logsFile/summonSql.txt", String.format("update dson.user set number=number+%s where user_id=%s and type_id=1 and material_id=15;", heroicScroll, userId));
//                        }
//                        if (basicScroll > 0) {
//                            Filer.append("d:/logsFile/summonSql.txt", String.format("update dson.user set number=number+%s where user_id=%s and type_id=1 and material_id=14;", basicScroll, userId));
//                        }
//                        Filer.append("d:/logsFile/summon.txt", userId + " " + gem + " " + heroicScroll + " " + basicScroll);
//                    }
                }
            }
            break;
        }
    }

    private void processHeroicSummon() throws Exception {
        path = path + "user";
        String[] pathnames;
        File f = new File(path);
        pathnames = f.list();
        for (String pathname : pathnames) {
            File f1 = new File(path + "/" + pathname);
            String[] pathnames1 = f1.list();
            System.out.println("pathname = " + pathname + " " + pathnames1.length);
            for (String s : pathnames1) {
                List<LogObject> aLog = new ArrayList<>();
                try (BufferedReader br = new BufferedReader(new FileReader(path + "/" + pathname + "/" + s))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        try {
                            LogObject log = new LogObject(line);
                            if (log.getAction().equals("receive") && log.getDetail().contains("heroic")) {
                                aLog.add(log);
                            }
                        } catch (Exception ex) {
                            ex.printStackTrace();
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
                if (!aLog.isEmpty()) {
                    int userId = aLog.get(0).getUserId();
                    int gem = 0, heroicScroll = 0, basicScroll = 0;
                    for (int i = 0; i < aLog.size(); i++) {
                        if (i == aLog.size() - 1) {
                            LogObject log = aLog.get(i);
                            if (log.getObj().has("addValue") && log.getObj().get("addValue").getAsInt() < 0) { // dùng vật phẩm
                                if (log.getObj().get("type").getAsString().equals("gem"))
                                    gem += Math.abs(log.getObj().get("addValue").getAsInt());
                                else if (log.getObj().get("key").getAsString().equals("1_15"))
                                    heroicScroll += Math.abs(log.getObj().get("addValue").getAsInt());
                                else if (log.getObj().get("type").getAsString().equals("1_14"))
                                    basicScroll += Math.abs(log.getObj().get("addValue").getAsInt());
                            }
                        } else {
                            LogObject log1 = aLog.get(i);
                            LogObject log2 = aLog.get(i + 1);
                            if (log1.getObj().has("addValue") && log1.getObj().get("addValue").getAsInt() < 0) { // dùng vật phẩm
                                if (log2.getObj().has("addValue") && log2.getObj().get("addValue").getAsInt() < 0) {
                                    if (log1.getObj().get("type").getAsString().equals("gem"))
                                        gem += Math.abs(log1.getObj().get("addValue").getAsInt());
                                    else if (log1.getObj().get("key").getAsString().equals("1_15"))
                                        heroicScroll += Math.abs(log1.getObj().get("addValue").getAsInt());
                                    else if (log1.getObj().get("type").getAsString().equals("1_14"))
                                        basicScroll += Math.abs(log1.getObj().get("addValue").getAsInt());
                                }
                            }
                        }
                    }
                    if (gem > 0 || heroicScroll > 0 || basicScroll > 0) {
                        if (gem > 0) {
                            Filer.append("d:/logsFile/summonSql.txt", String.format("update dson.user set gem=gem+%s where id=%s;", gem, userId));
                        }
                        if (heroicScroll > 0) {
                            Filer.append("d:/logsFile/summonSql.txt", String.format("update dson.user_material set number=number+%s where user_id=%s and type_id=1 and material_id=15;", heroicScroll, userId));
                        }
                        if (basicScroll > 0) {
                            Filer.append("d:/logsFile/summonSql.txt", String.format("update dson.user_material set number=number+%s where user_id=%s and type_id=1 and material_id=14;", basicScroll, userId));
                        }
                        Filer.append("d:/logsFile/summon.txt", userId + " " + gem + " " + heroicScroll + " " + basicScroll);
                    }
                }
            }
        }
    }

    private void processSkull() throws Exception {
        path = path + "user";
        String[] pathnames;
        File f = new File(path);
        pathnames = f.list();
        for (String pathname : pathnames) {
            File f1 = new File(path + "/" + pathname);
            String[] pathnames1 = f1.list();
            for (String s : pathnames1) {
                List<LogObject> aLog = new ArrayList<>();
                try (BufferedReader br = new BufferedReader(new FileReader(path + "/" + pathname + "/" + s))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        try {
                            LogObject log = new LogObject(line);
                            if (log.getDetail().contains("eventId:189983")) {
                                aLog.add(log);
                            }
                        } catch (Exception ex) {
                            ex.printStackTrace();
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
                if (!aLog.isEmpty()) {
                    int userId = aLog.get(0).getUserId();
                    int needToAdd = 0;
                    for (int i = 0; i < aLog.size(); i++) {
                        if (i == aLog.size() - 1) {
                            LogObject log = aLog.get(i);
                            if (log.getObj().has("addValue") && log.getObj().get("addValue").getAsInt() < 0) { // dùng đầu lâu
                                needToAdd += Math.abs(log.getObj().get("addValue").getAsInt());
                            }
                        } else {
                            LogObject log1 = aLog.get(i);
                            LogObject log2 = aLog.get(i + 1);
                            if (log1.getObj().has("addValue") && log1.getObj().get("addValue").getAsInt() < 0) { // dùng đầu lâu
                                if (log2.getObj().has("addValue") && log2.getObj().get("addValue").getAsInt() < 0) {
                                    needToAdd += Math.abs(log1.getObj().get("addValue").getAsInt());
                                }
                            }
                        }
                    }
                    if (needToAdd > 0) {
                        Filer.append("d:/logsFile/skullSql.txt", String.format("update dson.user_material set number=number+%s where user_id=%s and type_id=1 and material_id=200061;", needToAdd, userId));
                        Filer.append("d:/logsFile/skull.txt", userId + " " + needToAdd);
                    }
                }
            }
        }
    }

    private void eachUser() throws Exception {
        String[] pathnames;
        File f = new File(path);
        pathnames = f.list();
        for (String pathname : pathnames) {
            if (!pathname.equals("user")) {
                System.out.println("pathname = " + pathname);
                try (BufferedReader br = new BufferedReader(new FileReader(path + pathname))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        try {
                            LogObject log = new LogObject(line);
                            String id = log.getUserId() + "";
                            Filer.append(path + "user/" + id.substring(id.length() - 3) + "/" + id, line);
                        } catch (Exception ex) {
                            ex.printStackTrace();
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
    }

    private void filter() throws Exception {
        String[] pathnames;
        File f = new File(path);
        pathnames = f.list();
        Date date = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse("2021-06-04 15:25:00");
        Date endDate = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse("2021-06-04 17:20:00");
        System.out.println("date = " + date);
        System.out.println("endDate = " + endDate);
        for (String pathname : pathnames) {
            System.out.println("pathname = " + pathname);
            try (BufferedReader br = new BufferedReader(new FileReader(path + pathname))) {
                String line;
                while ((line = br.readLine()) != null) {
                    try {
                        LogObject log = new LogObject(line);
                        if (log.getDate() == null) continue;
                        if (log.getDate().after(date) && log.getDate().before(endDate)) {
                            Filer.append(path + "new_" + pathname, line);
                        }
                    } catch (Exception ex) {
                        ex.printStackTrace();
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private void xxx() throws Exception {
        Map<Integer, UserLog> mUser = new HashMap<>();
        String[] pathnames;
        File f = new File("d:/fixbugs/");
        pathnames = f.list();
        for (String pathname : pathnames) {
            List<String> data = Filer.realAllFile("d:/fixbugs/" + pathname);
            for (String tmp : data) {
                LogObject log = new LogObject(tmp);
                if (!mUser.containsKey(log.getUserId())) mUser.put(log.getUserId(), new UserLog(log.getUserId()));
                mUser.get(log.getUserId()).totalGem += 288;
            }
        }
        List<String> a = new ArrayList<>();
        mUser.forEach((k, v) -> {
            if (v.totalGem >= 20000) {
                long gemMinus = 0;
                UserEntity user = new UserDAO().getUser(k);
                if (user.getGem() < v.totalGem) {
                    gemMinus = user.getGem();
                    System.out.println(String.format("update dson.user set gem=0 where id=%s;", k));
                } else {
                    gemMinus = v.totalGem;
                    System.out.println(String.format("update dson.user set gem=gem-%s where id=%s;", v.totalGem, k));
                }
                a.add(String.format("%s,%s,%s,%s", user.getId(), v.totalGem, user.getGem(), gemMinus));
            }
        });
        System.out.println(a);
    }

    private void processNoOk1() throws Exception {
        Map<Integer, UserLog> mUser = new HashMap<>();
        String[] pathnames;
        File f = new File("d:/fixbugs/");
        pathnames = f.list();
        for (String pathname : pathnames) {
            List<String> data = Filer.realAllFile("d:/fixbugs/" + pathname);
            for (String tmp : data) {
                LogObject log = new LogObject(tmp);
                if (!mUser.containsKey(log.getUserId())) mUser.put(log.getUserId(), new UserLog(log.getUserId()));
                if (tmp.contains("1_300023") && tmp.contains("eventId:202668")) {
                    int value = log.getObj().get("addValue").getAsInt();
                    if (value > 0) {
                        mUser.get(log.getUserId()).totalRuong += value;
                    }
                }
                if (tmp.contains("random_used_item") && tmp.contains("1_300018")) {
                    int value = log.getObj().get("addValue").getAsInt();
                    if (value > 0) {
                        mUser.get(log.getUserId()).totalDatim += value;
                    }
                }
            }
        }
        String aId = mUser.values().stream().filter(v -> v.totalDatim > 0).map(v -> String.valueOf(v.userId)).collect(Collectors.joining(","));
//        System.out.println(aId);
        mUser.forEach((k, v) -> {
            if (v.totalRuong > 0 && v.totalDatim > 0) {
                System.out.println(k + " " + v.totalRuong + " " + v.totalDatim);
//                System.out.println(String.format("update dson.user_material set number=number-%s where user_id=%s and type_id=1 and material_id=300018;", v.totalDatim, k));
//                System.out.println(String.format("update dson.user_material set number=number-%s where user_id=%s and type_id=1 and material_id=300023;", v.totalRuong, k));
            }
        });

    }

    public class UserLog {
        int userId;
        int totalRuong, totalDatim, totalGem;

        public UserLog(int userId) {
            this.userId = userId;
        }
    }

}
