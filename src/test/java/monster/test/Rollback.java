package monster.test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Rollback {

    @FunctionalInterface
    interface Calculator<T, R> {
        R calculate(T a, T b);
    }


    public static void main(String[] args) throws Exception {
//        new Rollback().test1(31772, 0, 30000, 0, 0, 3);
//
//        new Rollback().test1(48299, 397000000, 0, 0, 0, 8);
//        new Rollback().test1(70703, 175000000, 98000, 0, 0, 12);
//        new Rollback().test1(110182, 400000000, 10000, 0, 0, 7);
        new Rollback().test1(7122, 530000000, 119000, 23000, 10800, 24);
//        new Rollback().test1(31806, 530000000, 149000, 37800, 17700, 33);
//        new Rollback().test1(83526, 397000000, 0, 30500, 14400, 17);
//        new Rollback().test1(84725, 622000000, 149000, 35300, 16600, 34);
//        new Rollback().test1(114197, 622000000, 0, 23000, 10800, 17);
//        new Rollback().test1(319261, 400000000, 0, 13000, 6000, 9);
//        new Rollback().test1(334893, 530000000, 119000, 30500, 14400, 27);
    }

    void test1(long userId, long gold, long tanchuong, long go, long sat, long ht) {

        List<String> sqls = new ArrayList<>();
        sqls.add("select gold from dson.user where id=" + userId + ";");
        sqls.add("select * from dson.user_material where user_id=" + userId + " and material_id in (3,11,12,36) and type_id=1;");
        sqls.add(String.format("update dson.user set gold=gold-%s where id=%s;", gold, userId));
        sqls.add(String.format("update dson.user_material set number=number-%s where user_id=%s and type_id=1 and material_id=3;", tanchuong, userId));
        sqls.add(String.format("update dson.user_material set number=number-%s where user_id=%s and type_id=1 and material_id=11;", go, userId));
        sqls.add(String.format("update dson.user_material set number=number-%s where user_id=%s and type_id=1 and material_id=12;", sat, userId));
        sqls.add(String.format("update dson.user_material set number=number-%s where user_id=%s and type_id=1 and material_id=36;", ht, userId));
        sqls.add(String.format("update dson.user_event_details set reward=(select reward from dson_20200214.user_event_details where user_id=%s and event_id=4972) where user_id=%s and event_id=4972;", userId, userId));
        for (String sql : sqls) {
            System.out.println(sql);
        }
    }

    void test() {
        String sql = "#user\n" +
                "update dson.user u1 join dson_20200214.user u2 on u1.id=u2.id \n" +
                "set u1.level=u2.level,u1.gold=u2.gold,u1.gem=u2.gem,\n" +
                "    u1.vip=u2.vip,u1.vip_exp=u2.vip_exp,u1.exp=u2.exp\n" +
                "where u1.id=:userId;\n" +
                "\n" +
                "#user_hero\n" +
                "delete from dson.user_hero where user_id = :userId;\n" +
                "insert into dson.user_hero (select * from dson_20200214.user_hero where user_id = :userId);\n" +
                "update dson.user_hero set item='[0,0,0,0,0,0]' where user_id=:userId;\n" +
                "\n" +
                "#user_material\n" +
                "delete from dson.user_material where user_id = :userId;\n" +
                "insert into dson.user_material (select * from dson_20200214.user_material where user_id = :userId);\n" +
                "\n" +
                "#user_artifact\n" +
                "delete from dson.user_artifact where user_id = :userId;\n" +
                "insert into dson.user_artifact (select * from dson_20200214.user_artifact where user_id = :userId);\n" +
                "\n" +
                "#user_item\n" +
                "delete from dson.user_item where user_id = :userId;\n" +
                "insert into dson.user_item (select * from dson_20200214.user_item where user_id = :userId);\n" +
                "\n" +
                "#user_data\n" +
                "delete from dson.user_data where user_id = :userId;\n" +
                "insert into dson.user_data (select * from dson_20200214.user_data where user_id = :userId);\n" +
                "\n" +
                "#user_pet\n" +
                "delete from dson.user_pet where user_id = :userId;\n" +
                "insert into dson.user_pet (select * from dson_20200214.user_pet where user_id = :userId);" +
                "#sealland\n" +
                "delete from dson.user_seal_land where user_id = :userId;\n" +
                "insert into dson.user_seal_land (select * from dson_20200214.user_seal_land where user_id = :userId);";

        List<Integer> aIds = Arrays.asList(6992);

        aIds.forEach(id -> System.out.println(sql.replaceAll(":userId", String.valueOf(id))));
    }

}
