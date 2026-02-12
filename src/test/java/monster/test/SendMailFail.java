package monster.test;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import grep.database.DBJPA;
import grep.helper.Filer;
import grep.helper.GsonUtil;
import monster.dao.mapping.FortuneEntity;
import monster.dao.mapping.UserMailEntity;
import monster.dao.mapping.UserMaterialEntity;
import monster.service.user.Bonus;
import monster.util.DBHelper;

import java.nio.file.Files;
import java.util.*;
import java.util.stream.Collectors;

public class SendMailFail {

    public static void main(String[] args) {
        new SendMailFail().test();
    }

    public void test() {
        List<String> values = Filer.realAllFile("d:/rollback.txt");
        List<String> userIds = values.stream().distinct().collect(Collectors.toList());
        System.out.println(userIds.size());
        System.out.println(userIds);

        String a = "3873417,3869687,3865334,3851136,3813159,3767301,3729538,3726036,3700475,3690827,3674309,3659067,3640205,3639572,3634482,3632080,3610593,3602972,3586371,3557550,3543892,3530544,3517855,3468124,3464114,3445991,3428396,3396647,3367583,3350470,3350108,3348057,3308306,3305708,3299059,3256428,3208641,3208328,3189463,3186624,3170208,3165724,3153634,3125270,3115862,3113323,3084071,3078931,3072756,3063734,3046439,3028204,2964894,2949728,2927832,2859367,2855353,2849390,2793499,2792431,2745560,2725073,2588190,2564246,2537732,2529971,2520780,2462607,2444047,2336899,2122607,2114841,2080009,2064995,2061251,2055899,2038805,2037034,1993510,1971989,1954069,1868453,1865895,1859015,1810515,1808996,1798494,1772341,1767615,1741570,1729712,1718348,1707966,1694945,1687371,1657689,1652866,1590154,1586654,1580120,1561646,1555871,1464590,1462971,1419167,1339830,1332218,1317395,1312307,1302554,1255505,1243143,1211266,1207622,1167617,1161020,1077234,948956,811080,807723,614257,554372,478060,465167,449500,449082,405130,388304,382719,379245,377330,368770,360926,356465,347295";
        String[] s = a.split(",");
        String sql = "#user\n" +
                "update dson.user u1 join :database.user u2 on u1.id=u2.id \n" +
                "set u1.level=u2.level,u1.gold=u2.gold,u1.gem=u2.gem,\n" +
                "    u1.vip=u2.vip,u1.vip_exp=u2.vip_exp,u1.exp=u2.exp\n" +
                "where u1.id=:userId;\n" +
                "\n" +
                "#user_hero\n" +
                "delete from dson.user_hero where user_id = :userId;\n" +
                "insert into dson.user_hero (select * from :database.user_hero where user_id = :userId);\n" +
                "update dson.user_hero set item='[0,0,0,0,0,0]' where user_id=:userId;\n" +
                "\n" +
                "#user_material\n" +
                "delete from dson.user_material where user_id = :userId;\n" +
                "insert into dson.user_material (select * from :database.user_material where user_id = :userId);\n" +
                "\n" +
                "#user_item\n" +
                "delete from dson.user_item where user_id = :userId;\n" +
                "insert into dson.user_item (select * from :database.user_item where user_id = :userId);\n" +
                "\n" +
                "#user_artifact\n" +
                "delete from dson.user_artifact where user_id = :userId;\n" +
                "insert into dson.user_artifact (select * from :database.user_artifact where user_id = :userId);\n" +
                "\n" +
                "#user_data\n" +
                "delete from dson.user_data where user_id = :userId;\n" +
                "insert into dson.user_data (select * from :database.user_data where user_id = :userId);\n" +
                "\n" +
                "#user_pet\n" +
                "delete from dson.user_pet where user_id = :userId;\n" +
                "insert into dson.user_pet (select * from :database.user_pet where user_id = :userId);";

        for (String s1 : s) {
            String tmp = sql.replace(":userId", s1).replace(":database", "dsonbackup");
            System.out.println(tmp);
        }


    }

    public void logSendFail() {
        List<String> ids = Filer.realAllFile("d:/id.txt");
        List<String> bonuss = Filer.realAllFile("d:/id1.txt");

        List<String> userIds = ids.stream().distinct().collect(Collectors.toList());
        System.out.println(userIds);

        DBJPA.init("localtest");

        for (String k : userIds) {
            List<FortuneEntity> fs = DBJPA.getList("fortune", Arrays.asList("user_id", k), " and created_at > '2021-02-05 10:00:00' and created_at < '2021-02-05 13:15:15'", FortuneEntity.class);
            List<Long> bonus = new ArrayList<>();
            for (FortuneEntity f : fs) {
                bonus = Bonus.merge(bonus, GsonUtil.strToListLong(f.getReward()));
            }

            List<List<Long>> longsss = Bonus.parse(bonus);
            for (List<Long> longs : longsss) {
                int type = longs.get(0).intValue();
                switch (type) {
                    case Bonus.BONUS_MATERIAL:
                        int materialType = longs.get(1).intValue();
                        int materialId = longs.get(2).intValue();
                        int materialNumber = longs.get(3).intValue();
                        UserMaterialEntity material = (UserMaterialEntity) DBJPA.getUnique("user_material", UserMaterialEntity.class, "user_id", k, "type_id", materialType, "material_id", materialId);
                        if (material != null) {
                            int minus = (int) Math.min(materialNumber, material.getNumber());
                            DBJPA.update("user_material", Arrays.asList("number", material.getNumber() - minus), Arrays.asList("user_id", k, "type_id", materialType, "material_id", materialId));
                            Filer.append("d:/bugs1.txt", String.format("%s %s %s %s", k, longs.toString(), material.getNumber(), minus));
                        }
                        break;
                    default:
                        System.out.println(k + "  ->" + longs);
                }
            }
        }

//        Map<String, List<String>> map = new HashMap<>();
//
//        for (int i = 0; i < ids.size(); i++) {
//            String id = ids.get(i);
//            if (!map.containsKey(id)) map.put(id, new ArrayList<>());
//            map.get(id).add(bonuss.get(i));
//        }
//
//        Map<String, List<Long>> finalMap = new HashMap<>();
//        map.forEach((k, v) -> {
//            List<Long> aBonus = new ArrayList<>();
//            for (String s : v) {
//                aBonus = Bonus.merge(aBonus, GsonUtil.strToListLong(s));
//            }
//            finalMap.put(k, aBonus);
//        });
//
//        System.out.println("ids = " + ids.size());
//        System.out.println("bonus = " + bonuss.size());
//
//        DBJPA.init("localtest");
//        finalMap.forEach((k, v) -> {
//            List<List<Long>> bonus = Bonus.parse(v);
//            for (List<Long> longs : bonus) {
//                int type = longs.get(0).intValue();
//                switch (type) {
//                    case Bonus.BONUS_MATERIAL:
//                        int materialType = longs.get(1).intValue();
//                        int materialId = longs.get(2).intValue();
//                        int materialNumber = longs.get(3).intValue();
//                        UserMaterialEntity material = (UserMaterialEntity) DBJPA.getUnique("user_material", UserMaterialEntity.class, "user_id", k, "type_id", materialType, "material_id", materialId);
//                        if (material != null) {
//                            int minus = (int) Math.min(materialNumber, material.getNumber());
//                            DBJPA.update("user_material", Arrays.asList("number", material.getNumber() - minus), Arrays.asList("user_id", k, "type_id", materialType, "material_id", materialId));
//                            Filer.append("d:/bugs.txt", String.format("%s %s %s %s", k, longs.toString(), material.getNumber(), minus));
//                        }
//                        break;
//                    default:
//                        System.out.println(k + "  ->" + longs);
//                }
//            }
//        });
    }

}
