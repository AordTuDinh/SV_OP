package monster.config;

import com.google.gson.Gson;
import grep.helper.DateTime;
import grep.helper.NumberUtil;
import monster.config.penum.MonsterType;
import monster.dao.mapping.UserDungeonEntity;
import monster.dao.mapping.main.ResMonsterEntity;
import monster.object.MyUser;
import monster.service.resource.ResMonster;

import java.io.Serializable;
import java.util.Date;
import java.util.List;
import java.util.Random;

/**
 * Created by Mashi on 12/8/2014.
 */
public class CfgDungeon implements Serializable {

    public static DataConfig config;

    public static boolean isCleanId(int userId) {
        return config.cleanId.contains(userId);
    }

    public static boolean isMaxLevel(int level) {
        return config.monster.size() < level;
    }

    public static boolean noSmashId(int userId) {
        return config.noSmashId.contains(userId);
    }

    public static ResMonsterEntity[] getMonster(int level) {
        if (isMaxLevel(level)) return null;

        List<Integer> monster = config.monster.get(level - 1);
        List<Integer> monsterPos = config.monsterPosition.get(level - 1);
        ResMonsterEntity[] aMonster = new ResMonsterEntity[6];
        for (int i = 0; i < monster.size(); i++) {
            int randomMonster = getRandomMonster(monster.get(i));
            ResMonsterEntity resMonster = ResMonster.getMonster(randomMonster);
            aMonster[monsterPos.get(i) - 1] = resMonster.get(MonsterType.ASPEN_DUNGEON);
        }
        return aMonster;
    }

    public static int getRandomMonster(int id) {
        int count = 0;
        Random rand = new Random();
        int newId = id + rand.nextInt(5) - 2; // 0 1 2 3 4
        while (config.minMonsterId > newId || config.maxMonsterId < newId) {
            newId = id + rand.nextInt(5) - 2;
            if (++count == 5) return id;
        }
        return newId;
    }

    public static ShopItem getShopItem() {
        float percent = NumberUtil.randomPercent();
        for (int i = 0; i < config.newShop.size(); i++) {
            if (percent < config.newShop.get(i).rate) return config.newShop.get(i);
        }
        return null;
    }

    /**
     * 48 hours event, 48 hours break
     *
     * @return eventId
     */
    private static boolean isUnlockEvent(int level) {
        return level >= CfgLimitFunction.config.level.dungeon;
    }

    public static long getStartEventTime(MyUser mUser) {
        if (isUnlockEvent(mUser.getUser().getLevel())) {
            return mUser.getUData().getEventTimeAspenDungeon();
        }
        return System.currentTimeMillis() - DateTime.DAY_MILLI_SECOND * 3;
    }

    public static int getEventId(MyUser mUser) {
        if (!isUnlockEvent(mUser.getUser().getLevel())) return 0;
        int dayPass = (int) (DateTime.numberDayPassed(getStartEventTime(mUser)) / 2);
        return dayPass % 2 == 0 ? dayPass : 0;
    }

    public static int countdown(MyUser mUser) {
        if (!isUnlockEvent(mUser.getUser().getLevel())) return (int) DateTime.DAY_SECOND;

        long startEvent = getStartEventTime(mUser);
        int dayPass = (int) DateTime.numberDayPassed(startEvent);
        long timePassSecond = (System.currentTimeMillis() - (startEvent + dayPass * DateTime.DAY_MILLI_SECOND)) / 1000;
        if (dayPass % 2 == 0) {
            return (int) (DateTime.DAY_SECOND + DateTime.DAY_SECOND - timePassSecond);
        }
        return (int) (DateTime.DAY_SECOND - timePassSecond);
    }

    public static void loadConfig(String strJson) {
        config = new Gson().fromJson(strJson, DataConfig.class);
        config.init();
        config.drops.init();
    }

    public class DataConfig {
        public List<Integer> cleanId, noSmashId;
        public String strStartDate;
        public int[] shopPercent;
        public List<List<Integer>> monster, monsterPosition;
        public int minMonsterId, maxMonsterId;
        public DropInfo drops;
        public ShopInfo[] shop;
        public Date startDate;
        public List<ShopItem> newShop;

        public void init() {
            try {
                startDate = DateTime.get_yyyyMMdd().parse(strStartDate);
            } catch (Exception ex) {
                ex.printStackTrace();
            }
            for (int i = 1; i < shopPercent.length; i++) {
                shopPercent[i] += shopPercent[i - 1];
            }
            for (int i = 1; i < newShop.size(); i++) {
                newShop.get(i).rate += newShop.get(i - 1).rate;
            }
        }

        public UserDungeonEntity.ItemInfo getShopItem(UserDungeonEntity userDungeon) {
//            int shopIndex = 0;
//            int rand = new Random().nextInt(100);
//            for (int i = 0; i < shopPercent.length; i++) {
//                if (rand < shopPercent[i]) {
//                    shopIndex = i;
//                    break;
//                }
//            }
//            ShopInfo shopInfo = shop[shopIndex];
//            int itemIndex = new Random().nextInt(shopInfo.items.size());
//            return userDungeon.new ItemInfo(shopIndex + 1, shopInfo.prices.get(itemIndex), shopInfo.items.get(itemIndex));
            ShopItem item = CfgDungeon.getShopItem();
            return userDungeon.new ItemInfo(item.level, item.prices, item.items);
        }

    }

    public class DropInfo {
        public List<String> name;
        public int[] percent;
        public List<List<Integer>> mode;

        public void init() {
            for (int i = 1; i < percent.length; i++) {
                percent[i] += percent[i - 1];
            }
        }

        public int getBonusIndex() {
            int rand = new Random().nextInt(100);
            for (int i = 0; i < percent.length; i++) {
                if (rand < percent[i]) return i;
            }
            return 0;
        }

        public int getBonusValue(int level, int bonusIndex) {
            return mode.get(0).get(bonusIndex);
        }
    }

    public class ShopInfo {
        List<List<Long>> items, prices;
    }

    public class ShopItem {
        List<Long> items, prices;
        int level;
        float rate;
    }
}