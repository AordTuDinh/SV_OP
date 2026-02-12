package monster.test;

import com.google.gson.JsonObject;
import grep.helper.GsonUtil;
import lombok.Data;

import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

@Data
public class ActivityLog {

    String rawData;
    String userId;
    Date date;
    JsonObject obj;

    public ActivityLog(String rawData) {
        this.rawData = rawData;
        List<String> tmp = Arrays.asList(rawData.split(" "));
        String strDate = tmp.get(0) + " " + tmp.get(1).substring(0, 8);
        try {
            date = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(strDate);
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        String userId = tmp.get(1).substring(tmp.get(1).indexOf("u") + 1);
        this.userId = userId;
        this.obj = GsonUtil.parseJsonObject(tmp.get(tmp.size() - 1));
    }

}
