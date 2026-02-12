package monster.dao.mapping;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.reflect.TypeToken;
import grep.database.DBJPA;
import grep.database.DBJPA2;
import grep.helper.DateTime;
import grep.helper.GsonUtil;
import grep.helper.StringHelper;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import monster.object.MyUser;
import monster.service.monitor.UserOnline;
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
@Table(name = "user_mail")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserMailEntity implements Serializable {
    @Id
    int id;
    int userId, receive, senderId;
    int mailIdx;
    String title, message, bonus;
    String titleKey, messageKey;
    String origin;
    Date dateCreated;
    Date availableTime;

    public UserMailEntity initDefault() {
        this.mailIdx = new Integer(DateTime.getDateyyyyMMdd(new Date()));
        return this;
    }

    public List<Long> receive(MyUser mUser) {
        if (bonus != null && bonus.length() > 2) {
            JsonArray arrBonus = GsonUtil.parseJsonArray(bonus);
            return Bonus.receiveListItem(mUser, arrBonus, "mail_" + id);
        }
        return new ArrayList<>();
    }

    public List<Long> getListBonus() {
        if (bonus != null && bonus.length() > 2) {
            return new Gson().fromJson(bonus, new TypeToken<List<Long>>() {
            }.getType());
        }
        return new ArrayList<>();
    }

    public boolean updateStatus(int status) {
        return DBJPA2.update("user_mail", Arrays.asList("receive", status), Arrays.asList("user_id", userId, "id", id));
    }

    public Pbmethod.PbMail.Builder toProto(MyUser mUser) {
        Pbmethod.PbMail.Builder builder = Pbmethod.PbMail.newBuilder();
        builder.setId(id).setSenderId(senderId);
        if (mUser.isNewVersion() && !StringHelper.isEmpty(titleKey)) {
            builder.setTitle(titleKey).setMessage(messageKey);
        } else {
            String notice = mUser.getLang().get("mail.delete.notify");//mUser.getLang().isVi() ?  "Lưu ý: Thư đã nhận hoặc chưa nhận đều bị xóa sau 7 ngày." : "Notice: Both read and unread mails are going to be deleted after 7 days.";
            builder.setTitle(title).setMessage(message + "\n<size=20>" + notice + "</size>");
        }
        builder.setReceive(receive);
        if (!StringHelper.isEmpty(bonus)) {
            JSONArray arrBonus = JSONArray.fromObject(bonus);
            for (int i = 0; i < arrBonus.size(); i++) builder.addBonus(arrBonus.getInt(i));
        }
        builder.setTime(dateCreated.getTime());
        return builder;
    }

    public String getTitle() {
        return title == null ? "" : title;
    }

    public String getMessage() {
        return message == null ? "" : message;
    }

    public String getTitleKey() {
        return titleKey == null ? "" : titleKey;
    }

    public String getMessageKey() {
        return messageKey == null ? "" : messageKey;
    }

    public Date getDateCreated() {
        return dateCreated == null ? new Date() : dateCreated;
    }
}
