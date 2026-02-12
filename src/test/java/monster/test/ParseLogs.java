package monster.test;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import grep.helper.Filer;
import grep.helper.GsonUtil;
import monster.config.lang.Lang;
import monster.service.user.Bonus;
import monster.util.DBHelper;

import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

public class ParseLogs {

    public static void main(String[] args) throws Exception {
        new ParseLogs().logsCasino();
//        List<Integer> userIds = Arrays.asList(323800, 330459, 333247, 333398, 334835, 335607, 335902, 336124, 336770, 337245, 337582, 337741, 337807, 338705, 338732, 338766, 339629, 339634, 326566, 327442, 334262, 334322, 334333, 335558, 335785, 336734, 336849, 337255, 337901, 338003, 338566, 338689, 338776, 335178, 336179, 336358, 337322, 337409, 337673, 338562, 327136, 333848, 334555, 335009, 335039, 335941, 336050, 336388, 336789, 336868, 337515, 338651, 326899, 333117, 334879, 335231, 335576, 335625, 336464, 337259, 324212, 334154, 334892, 335320, 335382, 335532, 335585, 336185, 336383, 336503, 337150, 324561, 325611, 326259, 330483, 334565, 335100, 335561, 335841, 335885, 336382, 338860, 324160, 325240, 328361, 330429, 333852, 335106, 335587, 336175, 326824, 329780, 333772, 334922, 337516, 324159, 325571, 333680, 334007, 334222, 334826, 335083, 335131, 337418, 326021, 326077, 327230, 329934, 330445, 333744, 335255, 335910, 337238, 324178, 333466, 334003, 334367, 335016, 335217, 335258, 335520, 336514, 336582, 324219, 324232, 324479, 324857, 326257, 333163, 333413, 334909, 335041, 335506, 324222, 325561, 325820, 326364, 335458, 335890, 324163, 334284, 334884, 335160, 335166, 335524, 335560, 324590, 324880, 333179, 334908, 335155, 324157, 324162, 326072, 324278, 325873, 327055, 324192, 324472, 325686, 329964, 330078, 324461, 325305, 325741, 328513, 334893, 324711, 324999, 325327, 326241, 325151, 324175, 333220);
//        String title = "Phần quà đền bù THVD - Cụm 4";
//        String content = "Do sự cố kỹ thuật ảnh hướng tới lần thi đấu THVD của cụm 4 lần này. Nhi xin gửi đến tất cả chúa công phần quà đền bù này. Mong chúa công thông cảm & có những phút giây chơi game vui vẻ !";
//        String bonus = "[2,2100,1,10500000,3,1,40,4900]";
//        userIds.forEach(userId -> {
//            System.out.println(DBHelper.sqlMail(userId, title, content, bonus) + ";");
//        });
    }

    public void logsCasino() throws Exception {
        Date startDate = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse("2021-04-30 10:00:00");
        Date endDate = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse("2021-04-30 18:02:00");
        List<String> filenames = Arrays.asList("s1.txt", "s2.txt", "s3.txt", "s4.txt", "s5.txt", "s6.txt", "s7.txt", "s8.txt");
        List<ActivityLog> aLog = new ArrayList<>();
        for (String filename : filenames) {
            List<String> data = Filer.realAllFile("d:/casino/" + filename);
            int count = 0;
            Map<String, Long> setUserId = new HashMap<>();
            for (String value : data) {
                ActivityLog log = new ActivityLog(value);
                if (log.date.after(startDate) && log.date.before(endDate)) {
                    aLog.add(log);
                }
            }
        }
        Map<String, Integer> result = new HashMap<>();
        for (ActivityLog activityLog : aLog) {
            if (!result.containsKey(activityLog.userId)) {
                result.put(activityLog.userId, 0);
            }
            result.put(activityLog.userId, result.get(activityLog.userId) + Math.abs(activityLog.obj.get("addValue").getAsInt()));
        }
        System.out.println(new Gson().toJson(result));
    }

    public void logSEndFail() {
        Map<String, ActivityLogX> m = new HashMap<>();

        List<String> ids = Filer.realAllFile("d:/id.txt");
        List<String> bonus = Filer.realAllFile("d:/id1.txt");

        System.out.println("ids = " + ids.size());
        System.out.println("bonus = " + bonus.size());
        if (true) return;
        Set<String> setUserId = new HashSet<>();
        List<String> files = Arrays.asList("decay44.txt", "decay139.txt");
        for (String file : files) {
            System.out.println("file = " + file);
            List<String> data = Filer.realAllFile("d:/" + file);
            for (String value : data) {
                if (value.length() == 0) continue;
                List<String> tmp = Arrays.asList(value.split(" "));
                String userId = tmp.get(1).substring(tmp.get(1).indexOf("u") + 1);
                if (!m.containsKey(userId)) m.put(userId, new ActivityLogX(new Integer(userId)));

                m.get(userId).addLogs(value, GsonUtil.parseJsonObject(tmp.get(tmp.size() - 1)));
            }
        }
        System.out.println(m.size());

        List<ActivityLogX> users = m.values().stream().filter(activityLog -> !activityLog.decayLogs.isEmpty()).collect(Collectors.toList());
        System.out.println(users.size());
        for (ActivityLogX value : users) {
            System.out.println(String.format("insert into bug_decay values(%s,%s);", value.userId, value.decayLogs.size()));
        }


    }


    public void logReup() {
        Map<String, ActivityLogX> m = new HashMap<>();
        Set<String> setUserId = new HashSet<>();
        List<String> files = Arrays.asList("decay44.txt", "decay139.txt");
        for (String file : files) {
            System.out.println("file = " + file);
            List<String> data = Filer.realAllFile("d:/" + file);
            for (String value : data) {
                if (value.length() == 0) continue;
                List<String> tmp = Arrays.asList(value.split(" "));
                String userId = tmp.get(1).substring(tmp.get(1).indexOf("u") + 1);
                if (!m.containsKey(userId)) m.put(userId, new ActivityLogX(new Integer(userId)));

                m.get(userId).addLogs(value, GsonUtil.parseJsonObject(tmp.get(tmp.size() - 1)));
            }
        }
        System.out.println(m.size());

        List<ActivityLogX> users = m.values().stream().filter(activityLog -> !activityLog.decayLogs.isEmpty()).collect(Collectors.toList());
        System.out.println(users.size());
        for (ActivityLogX value : users) {
            System.out.println(String.format("insert into bug_decay values(%s,%s);", value.userId, value.decayLogs.size()));
        }
    }

    // 2020-08-28 00:00:41	4u406965 receive heroic_summon {"type":"addHero","id":"6896980","heroId":"205"}
    public static void logHeroicSummon() {
        Map<String, List<String>> m = new HashMap<>();
        Set<String> s = new HashSet<>();
        List<String> data = Filer.realAllFile("d:/heroic1.txt");
        for (String value : data) {
            if (value.length() == 0) continue;
            List<String> tmp = Arrays.asList(value.split(" "));
            String userId = tmp.get(1).substring(tmp.get(1).indexOf("u") + 1);
            if (!m.containsKey(userId)) m.put(userId, new ArrayList<>());
            JsonObject obj = GsonUtil.parseJsonObject(tmp.get(tmp.size() - 1));
            if (obj.get("type").toString().contains("addHero")) {
                m.get(userId).add(value);
            }
        }
        StringBuffer buffer = new StringBuffer();
        m.forEach((k, v) -> {
            if (v.size() >= 10) {
                if (isVFalse(v)) {
                    buffer.append("," + k);
                    Filer.append("d:/file1.txt", "");
                    Filer.append("d:/file1.txt", k);
                    for (String s1 : v) {
                        Filer.append("d:/file1.txt", s1);
                    }
                }
            }
        });
        Filer.append("d:/file1.txt", buffer.toString());
//        m.forEach((key, value) -> {
//            System.out.println("key = " + key);
//            for (String s : value) {
//                System.out.println(s);
//            }
//        });
    }

    public static boolean isVFalse(List<String> values) {
        for (int i = 0; i < values.size() - 4; i++) {
            if (getHeroId(values.get(i)) == getHeroId(values.get(i + 1))
                    && getHeroId(values.get(i + 1)) == getHeroId(values.get(i + 2))
                    && getHeroId(values.get(i + 2)) == getHeroId(values.get(i + 3))) {
                return true;
            }
        }
        return false;
    }

    public static int getHeroId(String value) {
        List<String> tmp = Arrays.asList(value.split(" "));
        JsonObject obj = GsonUtil.parseJsonObject(tmp.get(tmp.size() - 1));
        return obj.get("heroId").getAsInt();
    }

    public static void logsBrokenSpace() {
        Map<String, List<String>> m = new HashMap<>();
        Set<String> s = new HashSet<>();
        List<String> data = Filer.realAllFile("/home/mashi/workspace/space.txt");
        for (String value : data) {
            List<String> tmp = Arrays.asList(value.split(" "));
            String userId = tmp.get(1).substring(tmp.get(1).indexOf("u") + 1);
            String key = userId;
            if (!m.containsKey(userId)) m.put(userId, new ArrayList<>());
            m.get(userId).add(tmp.get(3));
            s.add(userId);
            JsonObject obj = GsonUtil.parseJsonObject(tmp.get(tmp.size() - 1));
            long damage = obj.get("damage").getAsLong();
//            if (damage > 10000000000L) {
//                System.out.println(tmp);
//                break;
//            }
//            System.out.println(obj.toString());
        }
        System.out.println(new Gson().toJson(s));
//        m.forEach((key, value) -> {
//            System.out.println("key = " + key);
//            for (String s : value) {
//                System.out.println(s);
//            }
//        });
    }

    public static void logsSeallandb() {
        Map<String, Integer> m = new HashMap<>();
        List<String> data = Filer.realAllFile("/home/mashi/camp.txt");
        for (String value : data) {
            List<String> tmp = Arrays.asList(value.split(" "));
            String userId = tmp.get(1).substring(tmp.get(1).indexOf("u") + 1);

            String k = userId;
            if (!m.containsKey(k)) m.put(k, 0);
            m.put(k, m.get(k) + 0);

        }
        m.forEach((keys, value) -> {
            System.out.println(keys);
        });
    }

    public static void logsSealland() {
        Map<String, List<String>> m = new HashMap<>();
        List<String> data = Filer.realAllFile("/home/mashi/workspace/seal.log");
        for (String value : data) {
            List<String> tmp = Arrays.asList(value.split(" "));
            String userId = tmp.get(1).substring(tmp.get(1).indexOf("u") + 1);
            String key = userId;
            if (!m.containsKey(userId)) m.put(userId, new ArrayList<>());
            m.get(userId).add(tmp.get(3));
//            JsonObject obj = GsonUtil.parseJsonObject(tmp.get(tmp.size() - 1));
//            System.out.println(obj.toString());
//            System.out.println(key + " -> " + userId);
        }
        m.forEach((key, value) -> {
            System.out.println("key = " + key);
            for (String s : value) {
                System.out.println(s);
            }
        });
    }

    public static void logsCampaign() {
        List<String> filenames = Arrays.asList("camp");
        for (String filename : filenames) {
            List<String> data = Filer.realAllFile("d:/camp.txt");
            int count = 0;
            Map<String, Long> setUserId = new HashMap<>();
            for (String value : data) {
                List<String> tmp = Arrays.asList(value.split(" "));
                String userId = tmp.get(1).substring(tmp.get(1).indexOf("u") + 1);
                setUserId.put(userId, 0L);
            }
            List<String> sqls = new ArrayList<>();
            setUserId.forEach((key, value) -> {
                sqls.add(DBHelper.sqlMail(new Integer(key), Lang.getTitle("title_test_system"), Lang.getTitle("content_event_compensation"), "[3,1,56,80]") + ";");
//                sqls.add(DBHelper.sqlMail(new Integer(key), "Thử hệ thống", "Bù lỗi rơi vật phẩm sự kiện. Chúc các bạn chơi game vui vẻ!", "[3,1,56,80]") + ";");
            });
            for (String sql : sqls) {
                System.out.println(sql);
            }
        }
    }

    public static Set<String> aa = new HashSet<>();

    public void logs() {
        Map<String, ActivityLogX> m = new HashMap<>();
        List<String> filenames = Arrays.asList("event9205.txt", "1event9205.txt", "2event9205.txt");
        for (String filename : filenames) {
            List<String> data = Filer.realAllFile(String.format("d:/%s", filename));
            for (String value : data) {
                if (value.length() > 10) {
                    List<String> tmp = Arrays.asList(value.split(" "));
                    String userId = tmp.get(1).substring(tmp.get(1).indexOf("u") + 1);
                    if (!m.containsKey(userId)) m.put(userId, new ActivityLogX(new Integer(userId)));
                    m.get(userId).addLogs(value, GsonUtil.parseJsonObject(tmp.get(tmp.size() - 1)));
                }
            }
        }
        m.forEach((k, v) -> {
            if (v.number71 >= 2 || v.number65 >= 2 || v.number16 >= 2 || v.hero >= 2) {
                System.out.println(String.format("%s;%s;%s;%s;%s", k, v.number16, v.number65, v.number71, v.hero));
            }
        });
    }

    public class ActivityLogX {
        int userId, addNumber, removeNumber;
        List<JsonObject> aLogs = new ArrayList<>();
        List<DecayLogs> decayLogs = new ArrayList<>();
        List<Long> aBonus = new ArrayList<>();
        int number16, number65, number71, hero;


        public ActivityLogX(int id) {
            this.userId = id;
        }

        public void addLogs(String rawData, JsonObject obj) {
            if (rawData.contains("broken_space")) {
                int number = obj.get("addValue").getAsInt();
                if (number > 0) addNumber += number;
                else removeNumber += number;
            } else if (rawData.contains("addHero")) {
                hero++;
            } else if (rawData.contains("1_16")) {
                number16++;
            } else if (rawData.contains("1_65")) {
                number65++;
            } else if (rawData.contains("1_71")) {
                number71++;
            } else if (rawData.contains("decay")) {
                DecayLogs decay = new DecayLogs();
                for (JsonObject log : aLogs) {
                    decay.heroIds.add(log.get("heroId").getAsInt());
                }
                decay.heroId = obj.get("heroId").getAsInt();
                decay.heroKey = obj.get("heroKey").getAsInt();
                decay.star = obj.get("star").getAsInt();
                aLogs.clear();
                if (decay.star == 7) decayLogs.add(decay);
            } else if (rawData.contains("receive") && !rawData.contains("gem")) {
                String type = obj.get("type").getAsString();
                int addValue = obj.get("addValue").getAsInt();
                if (addValue > 0) {
                    if (type.equals("gold")) {
                        aBonus = Bonus.merge(aBonus, Bonus.viewGold(addValue));
                    } else if (type.equals("material")) {
                        String[] k = obj.get("key").getAsString().split("_");
                        aBonus = Bonus.merge(aBonus, Bonus.view(Bonus.BONUS_MATERIAL, new Integer(k[0]), new Integer(k[1]), addValue));
                    }
                }

            }
        }
    }

    public class DecayLogs {
        List<Integer> heroIds = new ArrayList<>();
        int heroId, heroKey, star;
    }

}
