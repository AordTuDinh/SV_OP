package monster.dao.mapping;


import com.google.gson.Gson;
import grep.database.DBJPA;
import grep.helper.DateTime;
import lombok.Data;
import monster.config.CfgFriend;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

@Entity
@Table(name = "user_friend_relationship")
@Data
public class UserFriendRelationshipEntity implements Serializable {
    @Id
    int userId1, userId2;
    int relationship;
    long timeCreated;
    String heartInfo;

//    public boolean checkEnableSendFriendship(int userId) {
//        if ((System.currentTimeMillis() - this.timeCreated) >= DateTime.DAY_MILLI_SECOND) {
//            if ((System.currentTimeMillis() - getTimeGiveHeart(userId)) >= DateTime.DAY_MILLI_SECOND)
//                return true;
//        }
//        return false;
//    }

    public long getTimeGiveHeart(int userId) {
        int indexUser = userId == userId1 ? 0 : 1;
        Gson gson = new Gson();
        long[] info = gson.fromJson(heartInfo, long[].class);
        return info[indexUser];
    }

    public void setTimeGiveHeart(int userId, long time) {
        int indexUser = userId == userId1 ? 0 : 1;
        Gson gson = new Gson();
        long[] info = gson.fromJson(heartInfo, long[].class);
        info[indexUser] = time;
        heartInfo = gson.toJson(info);
    }

    public int getHeartReceive(int userId) {
        int indexUser = userId == userId1 ? 0 : 1;
        Gson gson = new Gson();
        long[] info = gson.fromJson(heartInfo, long[].class);
        if (indexUser == 0)
            return (int) info[indexUser + 3];
        else
            return (int) info[indexUser + 1];
    }

    public void setHeartSend(int userId, int number) {
        int indexUser = userId == userId1 ? 0 : 1;
        Gson gson = new Gson();
        long[] info = gson.fromJson(heartInfo, long[].class);
        info[indexUser + 2] = number;
        heartInfo = gson.toJson(info);
    }

    public int getHeartSend(int userId) {
        int indexUser = userId == userId1 ? 0 : 1;
        Gson gson = new Gson();
        long[] info = gson.fromJson(heartInfo, long[].class);
        return (int) info[indexUser + 2];
    }

    //
    public int getStatusReceiveHeart(int userId) {
        int status = 0;
        int numberHeart = 0;
        long timeGive = 0;
        int indexUser = userId == userId1 ? 0 : 1;
        Gson gson = new Gson();
        long[] info = gson.fromJson(heartInfo, long[].class);
        //
        if (indexUser == 0) {
            numberHeart = (int) info[indexUser + 3];
            timeGive = info[indexUser + 1];
        } else {
            numberHeart = (int) info[indexUser + 1];
            timeGive = info[indexUser - 1];
        }
        //
        long currDay = Calendar.getInstance().get(Calendar.YEAR) + Calendar.getInstance().get(Calendar.MONTH) + Calendar.getInstance().get(Calendar.DAY_OF_YEAR);
//        if (numberHeart <= 0 || timeGive < currDay || timeGive > currDay) {
//            status = CfgFriend.STT_NO_RECEIVE;
//        } else
        if (numberHeart > 0 && timeGive == currDay) {
            status = CfgFriend.STT_HAVE_RECEIVE;
        } else if (numberHeart == 0 && timeGive == currDay) {
            status = CfgFriend.STT_RECEIVED;
        }
        return status;
    }

    public int getStatusGiveHeart(int userId) {
        int status = 0;
        long timeGive = 0;
        //
        timeGive = getTimeGiveHeart(userId);
        long currDay = Calendar.getInstance().get(Calendar.YEAR) + Calendar.getInstance().get(Calendar.MONTH) + Calendar.getInstance().get(Calendar.DAY_OF_YEAR);
        //
//        if ((System.currentTimeMillis() - this.timeCreated) < DateTime.DAY_MILLI_SECOND) {
//            status = CfgFriend.STT_DISABLE_GIVE;
//        } else
        if (timeGive < currDay || timeGive > currDay) {
            status = CfgFriend.STT_ENABLE_GIVE;
        } else {
            status = CfgFriend.STT_GAVE;
        }
        return status;
    }

    public UserFriendRelationshipEntity() {
    }

    public UserFriendRelationshipEntity(int userId1, int userId2, int relationship) {
        this.userId1 = userId1;
        this.userId2 = userId2;
        this.relationship = relationship;
        this.heartInfo = "[0,0,0,0]";
    }

    public boolean deleteFriend() {
        return DBJPA.delete("user_friend_relationship", "user_id1", userId1, "user_id2", userId2);
    }

    public boolean update() {
        return DBJPA.update(this);
    }
}
