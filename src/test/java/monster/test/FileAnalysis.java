package monster.test;

import com.google.common.base.Charsets;
import grep.helper.Filer;
import monster.config.lang.Lang;
import monster.service.monitor.FileBattleData;
import monster.util.DBHelper;
import net.sf.json.JSONObject;
import protocol.Pbmethod;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class FileAnalysis {


    public static void main(String[] args) throws Exception {
        List<String> lines = Filer.realAllFile("/home/mashi/MashiDocs/MergeSeverIdle3q.sql");
        String sql = lines.stream().collect(Collectors.joining("\n"));
        System.out.println(sql);
        List<Integer> ids = Arrays.asList(4, 4, 5, 4, 6, 6, 7, 6, 8, 6,
                9, 9,
                10, 9,
                11, 11,
                12, 11,
                13, 13,
                14, 13,
                15, 15,
                16, 15,
                17, 15,
                18, 18,
                19, 18);

        for (int i = 0; i < ids.size(); i += 2) {
            System.out.println("#" + ids.get(i) + "->" + ids.get(i + 1));
            String newSql = sql;
            newSql = newSql.replace("{from}", String.valueOf(ids.get(i)));
            newSql = newSql.replace("{to}", String.valueOf(ids.get(i+1)));
            System.out.println(newSql);
            System.out.println(" ");
        }
    }

    void battleBinFile() throws Exception {
        byte[] abc = FileBattleData.readBinFile("d:/19488949");
        Pbmethod.PbListBattleResult builder = Pbmethod.PbListBattleResult.parseFrom(abc);
        System.out.println(builder.getABattleList().size());
        Pbmethod.PbBattleResult result = builder.getABattleList().get(0);
        System.out.println("--------team1");
        for (Pbmethod.PbBattleHero hero : result.getTeam1List()) {
            System.out.println(String.format("heroId=%s, pos=%s", hero.getHeroId(), hero.getPos()));
        }
        System.out.println("--------team2");
        for (Pbmethod.PbBattleHero hero : result.getTeam2List()) {
            System.out.println(String.format("heroId=%s, pos=%s", hero.getHeroId(), hero.getPos()));
        }
        List<Pbmethod.PbHeroTurn> aTurn = result.getATurnList();
        for (Pbmethod.PbHeroTurn turn : aTurn) {
            System.out.println(String.format("----round=%s, team=%s, pos=%s", turn.getRound(), turn.getTeam(), turn.getPosition()));
            for (Pbmethod.PbHeroAttack attack : turn.getAAttackList()) {
                System.out.println(String.format("team=%s, pos=%s", attack.getRound(), attack.getTeam(), attack.getPosition()));
                for (Pbmethod.ListPbEffect effects : attack.getAListEffectList()) {
                    for (Pbmethod.PbEffect effect : effects.getAEffectList()) {
                        System.out.println(effect.toString().replaceAll("\n", " "));
                    }
                }
            }
        }
    }

    void test1() throws Exception {
        List<String> test = Files.readAllLines(Paths.get("d:/material.txt"), Charsets.UTF_8);
        for (String s : test) {
            String[] tmp = s.split(" ");
            if (new Integer(tmp[4]) < 2000) {
                Filer.append("d:/bu.txt", DBHelper.sqlMail(new Integer(tmp[2]), Lang.getTitle("title_arena_trial_compensation"), Lang.getTitle("content_arena_trial_compensation"), String.format("[3, 1, 19, %s]", 2000 - new Integer(tmp[4]))) + ";");
            }
        }

        List<String> test1 = Files.readAllLines(Paths.get("d:/abc.txt"), Charsets.UTF_8);
        for (String s : test1) {
            Filer.append("d:/bu.txt", DBHelper.sqlMail(new Integer(s), Lang.getTitle("title_arena_trial_compensation"), "", "[3, 1, 19, 2000]") + ";");
        }
    }

    void test() throws Exception {
        Map<Integer, Integer> mCount = new HashMap<>();
        List<String> lines = Files.readAllLines(Paths.get("d:/trial1.txt"), Charsets.UTF_8);
        lines.stream().filter(line -> line.contains("trial")).forEach(line -> {
            UserInfo user = new UserInfo(line);
            if (!mCount.containsKey(user.userId)) mCount.put(user.userId, 0);
            mCount.put(user.userId, mCount.get(user.userId) + JSONObject.fromObject(user.data).getInt("addPoint"));
        });
        mCount.forEach((key, value) -> {
            System.out.println(key + " " + value);
        });
    }

    class UserInfo {
        int userId;
        String data;

        public UserInfo(String line) {
            String[] tmp = line.split(" ");
            this.userId = new Integer(tmp[1].substring(tmp[1].indexOf("u") + 1));
            this.data = tmp[4];
        }
    }

}
