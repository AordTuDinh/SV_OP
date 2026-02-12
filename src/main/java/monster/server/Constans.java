package monster.server;

import com.google.gson.Gson;
import monster.service.battle.common.entity.SkillEntity;

import java.util.HashSet;
import java.util.Set;

public class Constans {

    public static final String DEFAULT_TEAM = "[0,0,0,0,0,0]";
    public static SkillEntity normalSkill = new Gson().fromJson("{\"effect\":[{\"num\":1,\"ratio\":1,\"round\":0,\"type\":\"danhthuong\"}],\"fxMain1\":[1980,1981],\"iconId\":219,\"kind\":0,\"noMiss1\":0,\"obj1\":11,\"sound\":\"yangyanjubao\",\"trigger\":1}", SkillEntity.class);
    public static String energySealSkill = "{\"effect\":[{\"num\":%s,\"ratio\":1,\"round\":0,\"type\":\"energySeal2\"}],\"obj1\":24,\"trigger\":1}";
    public static String[] VIP_OVERSTEP_BONUS = {
            null,                               // VIP 0
            "[3,2,68,50]",                      // VIP 1
            "[6,14,1,6,56,1]",                  // VIP 2
            "[6,35,1,6,77,1]",                  // ...
            "[6,17,1,6,59,1]", // 4
            "[6,38,1,6,80,1]", // 5
            "[3,1,36,30]", // 6
            "[3,2,107,50]", // 7
            "[6,83,1,6,41,1,6,20,1,6,62,1]", // 8
            "[3,1,36,80]", // 9
            "[3,2,40014,50,3,1,36,50]", // 10
            "[3,3,6,50]", // 11
            "[3,1,53,1,3,3,6,50]", // 12
            "[7,68,1,1]", // 13
            "[7,70,1,1]", // 14
            "[7,81,1,1]", // 15
            "[7,82,1,1]", // 16
            "[7,124,1,1]", // 17
            "[7,125,1,1]", // 18
    };
    public static String strGold = "Beli", strGem = "Kim cương";
    public static int numberMaxRank = 100;

    public static Set<Integer> blockId = new HashSet<>();

    public static String debug = "";

    public static void debug(long msg) {
        debug(String.valueOf(msg));
    }

    public static void debug(String msg) {
        debug += msg + "\n";
//        System.out.println(msg);
    }
}
