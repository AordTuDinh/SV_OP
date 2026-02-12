package monster.service.resource;

import grep.database.DBJPA;
import monster.config.CfgServer;
import monster.dao.mapping.UserHeroEntity;
import monster.dao.mapping.main.ResTreasureEntity;
import monster.service.db.DBResource;

import java.util.*;

public class ResTreasure {
    static Map<Integer, ResTreasureEntity> mTreasure = new HashMap<>();
    static List<ResTreasureEntity> aTreasure = new ArrayList<>();

    public static int getMaxLevel() {
        return aTreasure.size();
    }

    public static int[] getNewTreasureId(int treasureId) {
        if (treasureId > aTreasure.size()) return null;

        ResTreasureEntity resTreasureEntity = getTreasure(treasureId);
        int totalNumber = 0;
        for (int i = 0; i < 3; i++) totalNumber += resTreasureEntity.getADescEffect().get(i).length;
        int rand = new Random().nextInt(totalNumber);
        if (rand < resTreasureEntity.getADescEffect().get(0).length) {
            return new int[]{0, rand};
        } else if (rand < resTreasureEntity.getADescEffect().get(0).length + resTreasureEntity.getADescEffect().get(1).length) {
            return new int[]{1, rand - resTreasureEntity.getADescEffect().get(0).length};
        }
        return new int[]{2, rand - resTreasureEntity.getADescEffect().get(0).length - resTreasureEntity.getADescEffect().get(1).length};
    }

    public static String getNextLockDescription(UserHeroEntity uHero) {
        if (uHero.getTreasure() + 1 >= aTreasure.size()) return "";
        return getDescription(uHero.getTreasure() + 1, uHero.getTreasureEffect(), uHero.getTreasureIndex());
    }

    public static String getDescription(UserHeroEntity uHero) {
        return getDescription(uHero.getTreasure(), uHero.getTreasureEffect(), uHero.getTreasureIndex());
    }

    public static String getDescription(int treasure, int effect, int effectIndex) {
        ResTreasureEntity resTreasure = mTreasure.get(treasure);
        if (resTreasure == null) return "";
        return resTreasure.getDescription(effect, effectIndex);
    }

    public static ResTreasureEntity getTreasure(int treasureId) {
        return mTreasure.get(treasureId);
    }

    public static int CountGoldWidthID(int treasureId) {
        int count = 0;
        for (int i = 1; i < treasureId; i++) {
            count += aTreasure.get(i - 1).getUpgradeCostGold();
        }
        return count;
    }

    public static int CountDustWidthID(int treasureId) {
        int count = 0;
        for (int i = 1; i < treasureId; i++) {
            count += aTreasure.get(i - 1).getUpgradeCostDust();
        }
        return count;
    }

    public static void init() {
        aTreasure = CfgServer.isRealServer()
                ? DBResource.getInstance().getList(CfgServer.DB_MAIN + "res_treasure", ResTreasureEntity.class)
                : DBResource.getInstance().getList(CfgServer.DB_MAIN + "res_treasure_test", ResTreasureEntity.class);
        mTreasure.clear();
        aTreasure.forEach(artifact -> mTreasure.put(artifact.getId(), artifact));
        aTreasure.forEach(ResTreasureEntity::init);
        for (int i = 1; i < aTreasure.size(); i++) {
            ResTreasureEntity treasureEntity = aTreasure.get(i);
            ResTreasureEntity preTreasureEntity = aTreasure.get(i - 1);
            treasureEntity.setTotalUsedGold(preTreasureEntity.getTotalUsedGold() + preTreasureEntity.getUpgradeCostGold());
            treasureEntity.setTotalUsedMagicDust(preTreasureEntity.getTotalUsedMagicDust() + preTreasureEntity.getUpgradeCostDust());
        }
    }
}
