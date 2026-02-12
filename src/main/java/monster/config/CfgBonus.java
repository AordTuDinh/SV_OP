package monster.config;

import com.google.gson.JsonObject;
import grep.database.DBJPA;
import grep.helper.DateTime;
import grep.helper.GsonUtil;
import grep.log.Logs;
import monster.dao.mapping.main.ConfigEntity;

import java.util.Calendar;
import java.util.Date;

public class CfgBonus {

    private static Date startDate, endDate;

    public static boolean isX2() {
        if (startDate == null || endDate == null) {
            loadData();
        }
        Date curDate = Calendar.getInstance().getTime();
        return curDate.after(startDate) && curDate.before(endDate);
    }

    public static synchronized void loadData() {
        if (startDate == null || endDate == null) {
            String table = CfgServer.DB_MAIN + "config";
            if (CfgServer.isTestServer()) {
                table = CfgServer.DB_MAIN + "config_dev";
            }
            ConfigEntity config = (ConfigEntity) DBJPA.getUnique(table, ConfigEntity.class, "k", "bonus_x2");
            if (config != null) {
                try {
                    JsonObject obj = GsonUtil.parseJsonObject(config.getV());
                    startDate = DateTime.getSDFFullDate().parse(obj.get("from").getAsString());
                    endDate = DateTime.getSDFFullDate().parse(obj.get("to").getAsString());
                } catch (Exception ex) {
                    Logs.error(ex);
                }
            }
        }
    }

    public static void main(String[] args) throws Exception {
        String strdate = "2020-06-06";
        Date date = DateTime.yyyyMMddCross.parse(strdate);
        date.setTime(date.getTime() + DateTime.DAY_MILLI_SECOND);
        System.out.println(date);
    }
}
