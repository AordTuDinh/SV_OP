package monster.config;

import com.google.gson.Gson;
import grep.helper.GUtil;
import grep.helper.StringHelper;
import grep.log.Logs;
import lombok.Getter;
import monster.dao.mapping.UserImpelDownFloorEntity;
import monster.object.MyUser;

import java.beans.Transient;
import java.text.SimpleDateFormat;
import java.util.*;

public class CfgImpelDown {
    public static DataConfig config;
    public static Map<Short, DataFloor> dataFloorMapById = new HashMap<>();
    public static Map<Integer, RewardObject> rewardObjectMapById = new HashMap<>();
    public static Map<Short, Map<Integer, BonusObject>> bonusObjectMapByBonusIdMapByFloorId = new HashMap<>();

    public static void loadConfig(String strJson) {
        config = new Gson().fromJson(strJson, DataConfig.class);
        config.init();
    }

    @Getter
    public class DataConfig {
        private int numberFloor;
        private int range;
        private List<DataFloor> dataFloor;
        private List<RewardObject> listReward;
        private String open;
        private String close;

        public void init() {
            dataFloorMapById.clear();
            bonusObjectMapByBonusIdMapByFloorId.clear();
            for (DataFloor data : dataFloor) {
                dataFloorMapById.put((short) data.floor, data);

                Map<Integer, BonusObject> bonusObjectMapByBonusId = new HashMap<>();
                for (BonusObject bonusObject : data.getBonus()) {
                    bonusObjectMapByBonusId.put(bonusObject.id, bonusObject);
                }
                bonusObjectMapByBonusIdMapByFloorId.put((short) data.floor, bonusObjectMapByBonusId);
            }

            rewardObjectMapById.clear();
            for (RewardObject rewardObject : listReward) {
                rewardObjectMapById.put(rewardObject.getId(), rewardObject);
            }
        }
    }

    public class DataFloor {
        @Getter
        private int floor;
        private List<BonusObject> bonus;
        private List<Long> feeUnlock;
        @Getter
        private int numberUnlockToRandomEscape;
        private List<Long> bonusEnter;

        public List<BonusObject> getBonus() {
            return new ArrayList<>(bonus);
        }

        public List<Long> getFeeUnlock() {
            return new ArrayList<>(feeUnlock);
        }

        public List<Long> getBonusEnter() {
            return new ArrayList<>(bonusEnter);
        }

        public List<Integer> getListBonusIdOnFloor() {
            List<Integer> listBonusIdOnFloor = new ArrayList<>();
            for (BonusObject bonusObject : bonus) listBonusIdOnFloor.add(bonusObject.getId());

            return listBonusIdOnFloor;
        }

        public List<Integer> getListRateOfBonusOnFloor() {
            List<Integer> listRateOfBonusOnFloor = new ArrayList<>();
            for (BonusObject bonusObject : bonus) listRateOfBonusOnFloor.add(bonusObject.getRate());

            return listRateOfBonusOnFloor;
        }

        public List<Integer> getListMaxNumberOfBonusOnFloor() {
            List<Integer> listMaxNumberOfBonusOnFloor = new ArrayList<>();
            for (BonusObject bonusObject : bonus) listMaxNumberOfBonusOnFloor.add(bonusObject.getMaxNumber());

            return listMaxNumberOfBonusOnFloor;
        }
    }

    public class BonusObject {
        @Getter
        private int id;
        private List<Long> aLong;
        @Getter
        private int rate;
        @Getter
        private int maxNumber;

        public List<Long> getALong() {
            return new ArrayList<>(aLong);
        }
    }

    @Getter
    public class RewardObject {
        @Getter
        private int id;
        @Getter
        private int numberUnlockToReceive;
        private List<Long> aLong;

        public List<Long> getALong() {
            return new ArrayList<>(aLong);
        }
    }

    public static List<UserImpelDownFloorEntity> getDefaultImpelDownFloor(MyUser myUser) {
        List<UserImpelDownFloorEntity> aUImpelDown = new ArrayList<>();
        for (int i = 1; i <= config.numberFloor; i++) {
            aUImpelDown.add(new UserImpelDownFloorEntity(myUser.getUser().getId(), (short) i));
        }

        return aUImpelDown;
    }

    public static String getDefaultStatusFloor() {
        List<List<Long>> data = new ArrayList<>();
        for (int i = 0; i < config.range; i++) {
            data.add(Arrays.asList((long) i, -1L));
        }

        return StringHelper.toDBString(data);
    }

    public static String getDefaultStatusNumberFloor(int floorLevel) {
        List<Long> data = new ArrayList<>();
        for (DataFloor dataFloor : config.dataFloor) {
            if (dataFloor.floor != floorLevel) {
                continue;
            }
            for (BonusObject bonusObject : dataFloor.bonus) {
                data.add((long) bonusObject.getId());
                data.add(0L);
            }
        }

        return StringHelper.toDBString(data);
    }

    public static String getDefaultRewardStatus() {
        List<Integer> defaultRewardReceive = new ArrayList<>();
        for (RewardObject rewardObject : config.listReward) {
            defaultRewardReceive.add(rewardObject.id);
            defaultRewardReceive.add(0);
        }

        return StringHelper.toDBString(defaultRewardReceive);
    }

    public Date getOpenDate() {
        try {
            return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(config.open);
        } catch (Exception e) {
            Logs.error(GUtil.exToString(e));
        }

        return null;
    }

    public Date getCloseDate() {
        try {
            return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(config.open);
        } catch (Exception e) {
            Logs.error(GUtil.exToString(e));
        }

        return null;
    }

    public boolean isOpen() {
        return new Date().after(getOpenDate()) && new Date().before(getCloseDate());
    }

    public boolean isClose() {
        return !isOpen();
    }
}
