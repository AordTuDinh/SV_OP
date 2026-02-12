package monster.dao.mapping;

import grep.helper.GsonUtil;
import grep.helper.StringHelper;
import lombok.Data;
import lombok.NoArgsConstructor;
import monster.config.CfgImpelDown;
import protocol.Pbmethod;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "user_impel_down_floor")
@Data
@NoArgsConstructor
public class UserImpelDownFloorEntity implements Serializable {
    @Id
    private int userId;
    @Id
    private short floor;
    private String status;
    private String statusNumber;
    private int numberUnlockedOnFloor;

    public UserImpelDownFloorEntity(int userId, short floor) {
        this.userId = userId;
        this.floor = floor;
        this.status = CfgImpelDown.getDefaultStatusFloor();
        this.statusNumber = CfgImpelDown.getDefaultStatusNumberFloor(floor);
    }

    public List<List<Long>> getStatusFloor() {
        return GsonUtil.strTo2ListLong(status);
    }

    public List<Long> getStatusNumberOnFloor() {
        return GsonUtil.strToListLong(statusNumber);
    }

    public Pbmethod.ListCommonVector.Builder getBuilderOfStatusNumber(short floor) {
        Pbmethod.ListCommonVector.Builder builder = Pbmethod.ListCommonVector.newBuilder();
        List<Long> statusNumberInFloor = getStatusNumberOnFloor();
        CfgImpelDown.DataFloor dataFloor = CfgImpelDown.dataFloorMapById.get(floor);
        List<CfgImpelDown.BonusObject> listBonusObject = dataFloor.getBonus();

        for (int i = 0; i < listBonusObject.size(); i++) {
            CfgImpelDown.BonusObject bonusObject = listBonusObject.get(i);
            int bonusId = bonusObject.getId();
            long currentNumberForBonusId = statusNumberInFloor.get(i * 2 + 1);
            builder.addAVector(Pbmethod.CommonVector.newBuilder()
                    .addALong(bonusId)
                    .addALong(currentNumberForBonusId)
                    .addALong(bonusObject.getMaxNumber())
                    .addAllALong(bonusObject.getALong()));
        }

        return builder;
    }

    public String getNewStatus(int slotIndex, int bonusId) {
        List<List<Long>> newStatusFloor = getStatusFloor();
        for (List<Long> statusSlot : newStatusFloor) {
            if (slotIndex != statusSlot.get(0)) continue;

            statusSlot.set(1, (long) bonusId);
            break;
        }

        return StringHelper.toDBString(newStatusFloor);
    }

    public String getNewStatusNumber(int bonusId) {
        List<Long> newStatusNumber = getStatusNumberOnFloor();
        for (int i = 0; i < newStatusNumber.size() - 1; i += 2) {
            if (bonusId != newStatusNumber.get(i)) continue;

            newStatusNumber.set(i + 1, newStatusNumber.get(i + 1) + 1);
            break;
        }

        return StringHelper.toDBString(newStatusNumber);
    }

    public int getBonusIdOfSlot(int slotIndex) {
        List<List<Long>> newStatusFloor = getStatusFloor();
        for (List<Long> statusSlot : newStatusFloor) {
            if (slotIndex != statusSlot.get(0)) continue;

            return statusSlot.get(1).intValue();
        }

        return -1;
    }

    public List<Integer> getListCurrentNumberOfBonus() {
        List<Long> statusNumberOnFloor = getStatusNumberOnFloor();
        List<Integer> listCurrentNumberOfBonus = new ArrayList<>();

        for (int i = 0; i < statusNumberOnFloor.size() - 1; i += 2) {
            listCurrentNumberOfBonus.add(statusNumberOnFloor.get(i + 1).intValue());
        }

        return listCurrentNumberOfBonus;
    }

    public int getNumberOfBonus(int bonusId) {
        List<Long> statusNumberOnFloor = getStatusNumberOnFloor();

        for (int i = 0; i < statusNumberOnFloor.size() - 1; i += 2) {
            if (statusNumberOnFloor.get(i) != bonusId) continue;

            return statusNumberOnFloor.get(i+1).intValue();
        }

        return 0;
    }
}
