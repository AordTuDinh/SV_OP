package monster.dao.mapping;

import grep.helper.GsonUtil;
import grep.helper.StringHelper;
import lombok.Data;
import lombok.NoArgsConstructor;
import monster.config.CfgDice;
import monster.config.CfgImpelDown;
import monster.config.lang.Lang;
import monster.controller.AHandler;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;
import java.util.List;

@Entity
@Table(name = "user_impel_down")
@Data
@NoArgsConstructor
public class UserImpelDownEntity implements Serializable {
    @Id
    private int userId;
    private short currentFloor;
    private short maxFloor;
    private int totalNumberUnlocked;
    private String rewardStatus;

    public UserImpelDownEntity(int userId) {
        currentFloor = 1;
        maxFloor = 1;
        this.userId = userId;
        this.rewardStatus = CfgImpelDown.getDefaultRewardStatus();
    }

    public int getRewardStatus(CfgImpelDown.RewardObject rewardObject) {
        List<Integer> listRewardStatus = GsonUtil.strToListInt(rewardStatus);
        for (int i = 0; i < listRewardStatus.size() - 1; i += 2) {
            if (rewardObject.getId() != listRewardStatus.get(i)) continue;

            return listRewardStatus.get(i + 1);
        }

        return 0;
    }

    public String getNewRewardStatusWhenUnlock(int newTotalNumberUnlocked) {
        List<Integer> listRewardStatus = GsonUtil.strToListInt(rewardStatus);
        for (int i = 0; i < listRewardStatus.size() - 1; i += 2) {
            int rewardId = listRewardStatus.get(i);
            int rewardStatus = listRewardStatus.get(i + 1);
            CfgImpelDown.RewardObject rewardObject = CfgImpelDown.rewardObjectMapById.get(rewardId);
            if (rewardObject == null) return null;

            if (rewardStatus != 0 ||
                    newTotalNumberUnlocked < rewardObject.getNumberUnlockToReceive()) continue;

            listRewardStatus.set(i + 1, 1);
        }

        return StringHelper.toDBString(listRewardStatus);
    }

    public String getNewRewardStatusWhenReceived(int rewardId) {
        List<Integer> listRewardStatus = GsonUtil.strToListInt(rewardStatus);
        for (int i = 0; i < listRewardStatus.size() - 1; i += 2) {
            if (rewardId != listRewardStatus.get(i)) continue;

            listRewardStatus.set(i + 1, 2);
        }

        return StringHelper.toDBString(listRewardStatus);
    }
}
