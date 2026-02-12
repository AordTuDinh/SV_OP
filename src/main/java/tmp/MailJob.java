package tmp;

import grep.database.DBJPA;
import grep.helper.DateTime;
import grep.helper.GUtil;
import grep.log.Logs;
import monster.config.lang.Lang;
import monster.dao.mysql.ChatDAO;

import javax.persistence.EntityManager;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class MailJob {

    public static void main(String[] args) throws Exception {
        DBJPA.init("localtest");
        int mainId = 371554;
        String udid = "";
        List listBlockChat = new ChatDAO().getListBLockChat(mainId, udid);
        if (listBlockChat != null && !listBlockChat.isEmpty()) {
            try {
                Object obj = listBlockChat.get(0);
                Object[] data = (Object[]) obj;
                System.out.println(data[0]);
                System.out.println(data[1]);
            } catch (Exception ex) {
                ex.printStackTrace();
                Logs.error(ex);
            }
        }

//        List<Integer> aId = getList();
//        while (!aId.isEmpty()) {
//            System.out.println(aId);
//            for (Integer id : aId) {
//                Filer.append("d:/coleader.sql", DBHelper.sqlMail(id, "Phần quà thuyền viên", "Chúc thuyền trưởng xây dựng hạm đội lớn mạnh", "[3,1,16,20,3,1,18,20,3,1,4,20,3,1,2,5000,3,1,65,20,3,1,71,20,3,1,6,10000]") + ";");
//            }
//            updateSent(aId);
//            aId = getList();
//        }
    }

    public static List<Integer> getList() {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            return session.createNativeQuery("select id from dson.user_tmp where send=0 and clan_position=0 limit 50").getResultList();
        } catch (Exception ex) {
            ex.printStackTrace();
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }
        return null;
    }

    private static void sendMail() {
        int count = 0;
        List<Integer> userIds = getUserIds(0);
        while (userIds.size() > 0) {
            if (updateSent(userIds)) {
                String title = Lang.getTitle("title_mail_job");
//                String title = "Phần quà Thuyền Viên ";
                String message = Lang.getTitle("content_mail_job");
//                String message = "ĐIỂM DANH HẠM ĐỘI - TIẾP SỨC ĐẤU TRƯỜNG  LẦN 2 ";
                String bonus = "[3,1,16,20,3,1,18,20,3,1,4,20,3,1,2,5000,3,1,6,10000,3,1,65,20,3,1,71,20]";

                String sql = "insert into user_mail(user_id, title, message, bonus, mail_idx) values";
                for (Integer userId : userIds) {
                    sql += String.format("(%s,'%s','%s','%s','%s'),", userId, title, message, bonus, DateTime.getDateyyyyMMdd());
                }
                sql = sql.substring(0, sql.length() - 1) + ";";
                DBJPA.rawSQL(sql);
                count += 50;
                System.out.println("count = " + count);
                userIds.clear();
            }
            userIds = getUserIds(0);
        }
    }

    public static List<Integer> getUserIds(int clanPosition) {
        List<Object> list = DBJPA.getList("select user_id from dson.mail_clan where clan_position=" + clanPosition + " and send_mail=0 limit 50");
        List<Integer> values = new ArrayList<>();
        for (Object objects : list) {
            values.add((Integer) objects);
        }
        return values;
    }

    public static boolean updateSent(List<Integer> userIds) {
        String strUserIds = userIds.stream().map(value -> String.valueOf(value)).collect(Collectors.joining(","));
        return DBJPA.rawSQL("update dson.user_tmp set send=1 where id in (" + strUserIds + ")");
    }
}
