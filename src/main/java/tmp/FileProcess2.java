package tmp;

import grep.database.DBJPA;
import grep.helper.Filer;
import monster.dao.UserDAO;
import monster.dao.mapping.UserEntity;
import monster.util.DBHelper;
import tmp.logs.LogObject;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class FileProcess2 {

    public static void main(String[] args) throws Exception {
//        DBJPA.init("localtest");
        new FileProcess2().yyy();
    }

    private void yyy() throws Exception {
        Map<Integer, List<String>> mUser = new HashMap<>();
        String[] pathnames;
        File f = new File("d:/fixbugs/");
        pathnames = f.list();
        for (String pathname : pathnames) {
            List<String> data = Filer.realAllFile("d:/fixbugs/" + pathname);
            for (String tmp : data) {
                LogObject log = new LogObject(tmp);
                if (!mUser.containsKey(log.getUserId())) mUser.put(log.getUserId(), new ArrayList<>());
                mUser.get(log.getUserId()).add(tmp);
            }
        }
        mUser.forEach((k, v) -> {
            Filer.append("d:/mail.txt", DBHelper.sqlMail(k, "Truy Nã Râu Đen", "Trả thưởng Socola", "[3,1,200043,10]") + ";");
        });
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
