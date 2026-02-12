package monster.service.battle.dependence;

import java.util.Arrays;
import java.util.List;

public class BattleConfig {

    public static int SKILL_PASSIVE = 2;
    public static int SKILL_ACTIVE = 1;
    public static int SKILL_NORMAL = 0;

    public static int HP_NORMAL = 0;
    public static int HP_KHAC_HE = 1;
    public static int HP_CRIT = 2;
    public static int HP_END_ROUND = 3;

    public static final int TEAM_INPUT = 7;
    public static final int TEAM_HERO_SIZE = 6;

    public static final int MAX_REDUCE_DAMAGE = 700;
    public static final float MAX_REDUCE_ATTACK = 0.7f;

    public static final int BAREA_10STAR = 241;

    public static final String TEAM3_FAKE = "{\"aHero\":[{\"id\":2990195,\"heroId\":162,\"position\":0,\"level\":1,\"star\":4,\"tier\":0,\"levelCalculate\":1,\"eSkills\":[],\"point\":{\"startHp\":-1,\"percentHp\":-1,\"values\":[107,58,377,177,0,0,0,0,0,0,0,0,0,0,107,58,377,177,100,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0]},\"addPercent\":[1.0,1.0,1.0,1.0]},null,null,null,null,null,null,{\"id\":2990235,\"heroId\":161,\"position\":0,\"level\":1,\"star\":4,\"tier\":0,\"levelCalculate\":1,\"eSkills\":[],\"point\":{\"startHp\":-1,\"percentHp\":-1,\"values\":[103,50,442,179,0,0,0,0,0,0,0,0,0,0,103,50,442,179,100,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0]},\"addPercent\":[1.0,1.0,1.0,1.0]},null,null,null,null,null,null,{\"id\":1097472,\"heroId\":161,\"position\":0,\"level\":1,\"star\":4,\"tier\":0,\"levelCalculate\":1,\"eSkills\":[],\"point\":{\"startHp\":-1,\"percentHp\":-1,\"values\":[103,50,442,179,0,0,0,0,0,0,0,0,0,0,103,50,442,179,100,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0]},\"addPercent\":[1.0,1.0,1.0,1.0]},null,null,null],\"aPet\":[null,null,null]}";

    public static List<String> simulateServer = Arrays.asList(
            "http://localhost:6664", "http://localhost:6665", "http://localhost:6666");
}
