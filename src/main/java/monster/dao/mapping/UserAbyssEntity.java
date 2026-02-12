package monster.dao.mapping;

import com.google.common.reflect.TypeToken;
import com.google.gson.Gson;
import grep.helper.GsonUtil;
import grep.helper.StringHelper;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import monster.config.CfgAbyss;
import monster.controller.AHandler;
import monster.dao.mapping.main.ResAbyssRewardEntity;
import monster.object.MyUser;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.Transient;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

@Entity
@Table(name = "user_abyss")
@NoArgsConstructor
public class UserAbyssEntity implements Serializable {
    @Getter
    @Id
    int userId;
    String status;
    @Getter
    @Setter
    int currentPosition;
    @Setter
    String chosenReward;
    @Setter
    String dataOpp;
    @Getter
    @Setter
    Date lastTime;

    @Transient
    List<List<Integer>> cacheStatus = null;

    public UserAbyssEntity(MyUser mUser) {
        this.userId = mUser.getUser().getId();
        this.status = CfgAbyss.defaultUserAbyssStatus;
        this.currentPosition = 0;
        this.chosenReward = CfgAbyss.getDefaultChosenReward();
    }

    public List<List<Integer>> getAbyssStatus() {
        if (cacheStatus == null) {
            cacheStatus = GsonUtil.strTo2ListInt(status);
        }

        return cacheStatus;
    }

    public void setStatus(String newStatus) {
        this.status = newStatus;
        this.cacheStatus = GsonUtil.strTo2ListInt(status);
    }

    public boolean isNewEvent() {
        Date lastTime = getLastTime();
        return lastTime == null || (lastTime.before(CfgAbyss.getOpenDate()) && lastTime.before(CfgAbyss.getCloseDate()));
    }

    public String getNewChosenReward(AHandler handler, MyUser myUser, List<Long> aLong) {
        List<Integer> listChosenReward = GsonUtil.strToListInt(chosenReward);
        if (aLong == null || aLong.isEmpty()) return chosenReward;

        for (int i = 0; i < listChosenReward.size() - 1; i += 2) {
            int rewardId = listChosenReward.get(i);
            if (rewardId != aLong.get(0)) continue;

            ResAbyssRewardEntity resAbyssReward = CfgAbyss.resAbyssRewardMapById.get(rewardId);
            UserTower2Entity userTower2Entity = myUser.getCache().getUserTower2(null, myUser);
            if (resAbyssReward == null || userTower2Entity == null) {
                handler.addErrResponse();
                return null;
            }

            int tower2Level = userTower2Entity.getLevel();
            if (!CfgAbyss.canReceiveReward(resAbyssReward, tower2Level)) {
                handler.addErrResponse("Chưa đủ điều kiện");
                return null;
            }

            listChosenReward.set(i + 1, aLong.get(1).intValue());
        }

        return StringHelper.toDBString(listChosenReward);
    }
}
