package monster.dao.mapping;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.reflect.TypeToken;
import grep.database.DBJPA;
import grep.helper.DateTime;
import grep.helper.GsonUtil;
import grep.helper.StringHelper;
import lombok.Data;
import monster.object.MyUser;
import monster.service.user.Bonus;
import net.sf.json.JSONArray;
import protocol.Pbmethod;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

@Entity
@Table(name = "user_mail_backup")
@Data
public class UserMailBackupEntity implements Serializable {
    @Id
    int id;
    int userId, receive, senderId;
    int mailIdx;
    String title, message, bonus;
    String origin;
    Date dateCreated = new Date();
    Date availableTime;

}
