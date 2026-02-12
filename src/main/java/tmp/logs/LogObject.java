package tmp.logs;

import com.google.gson.JsonObject;
import grep.helper.GsonUtil;
import lombok.Data;

import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

@Data
public class LogObject {

    String data;
    Date date;
    int userId, serverId;
    String action, detail;
    JsonObject obj;

    // 2021-05-10 07:14:01	23u615740 receive mail {"type":"material","key":"1_6","value":"15203","addValue":"7000"}
    public LogObject(String data) {
        this.data = data;
        try {
            int index = "yyyy-MM-dd HH:mm:ss".length();
            date = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(data.substring(0, index));
            data = data.substring(index + 1);
        } catch (Exception ex) {
            ex.printStackTrace();
            System.out.println("data = " + data);
        }
        serverId = new Integer(data.substring(0, data.indexOf("u")));
        data = data.substring(data.indexOf("u") + 1);
        userId = new Integer(data.substring(0, data.indexOf(" ")));
        data = data.substring(data.indexOf(" ") + 1);
        action = data.substring(0, data.indexOf(" "));
        data = data.substring(data.indexOf(" ") + 1);
        detail = data.substring(0, data.indexOf(" "));
        data = data.substring(data.indexOf(" ") + 1);
        obj = GsonUtil.parseJsonObject(data);
    }

    public static void main(String[] args) {
        String a = "2021-06-04 00:00:02\t294u7706043 hero_shard summon {\"heroKeys\":\"[180, 184]\",\"heroIds\":\"[2128530459, 2128530464]\"}";

    }

}
