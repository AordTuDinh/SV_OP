package monster.config;

import com.google.gson.Gson;
import grep.database.DBJPA;
import grep.log.Logs;
import monster.config.penum.MaterialType;
import monster.config.penum.SummonType;
import monster.object.MyUser;
import monster.service.battle.common.config.HeroType;
import monster.util.DBHelper;

import java.util.*;
import java.util.concurrent.CompletableFuture;

public class CfgSummonRate {

    public static DataConfig config;
    public static Map<SummonType, SummonData> mSummon = new HashMap();
    public static Map<Integer, SummonData> mNewSummon = new HashMap();

    public static List<Integer> summonFragmentHero(int summonType) {
        SummonData data = mNewSummon.get(summonType);
        if (data != null) {
            float rand = new Random().nextFloat() * 100;
            SummonInfo info = null;
            for (int i = 0; i < data.data.size(); i++) {
                if (rand < data.data.get(i).percent) {
                    info = data.data.get(i);
                    break;
                }
            }
            if (info != null) {
                int heroId = info.data.value[new Random().nextInt(info.data.value.length)];
                int number = info.data.type[0];
                if (info.data.type[1] > info.data.type[0])
                    number += new Random().nextInt(info.data.type[1] - info.data.type[0]);

//                CompletableFuture.runAsync(() -> DBJPA.rawSQL(DBHelper.sqlRandHero(String.valueOf(summonType), heroId)));
                return Arrays.asList(heroId, number);
            }
        }
        return null;
    }

    public static Integer summonHero(int summonType) {
        SummonData data = mNewSummon.get(summonType);
        if (data != null) {
            float rand = new Random().nextFloat() * 100;
            SummonInfo info = null;
            for (int i = 0; i < data.data.size(); i++) {
                if (rand < data.data.get(i).percent) {
                    info = data.data.get(i);
                    break;
                }
            }
            if (info != null) {
                int heroId = info.data.value[new Random().nextInt(info.data.value.length)];
//                CompletableFuture.runAsync(() -> DBJPA.rawSQL(DBHelper.sqlRandHero(String.valueOf(summonType), heroId)));
                return heroId;
            }
        }
        return null;
    }

    public static List<Integer> summonFragmentHeroBackup(SummonType summonType, MyUser mUer) {
        int count = mUer.getUData().getCountSummon(summonType).get(0).intValue();
        if (count > 99) {
            mUer.getUData().resetCountSummon(summonType);
            count = 0;
        }
        int countSS = mUer.getUData().getCountSummon(summonType).get(1).intValue();
        mUer.getUData().setCountSummon(summonType, 1, 0);
        SummonData data = mNewSummon.get(summonType);
        if (data != null) {
            float rand = new Random().nextFloat() * 100;
            while (countSS > 2 && rand < CfgSummon.config.summonPercentSS) rand = new Random().nextFloat() * 100;
            SummonInfo info = null;
            if (count == 99 && countSS < 1) {
                info = data.data.get(6);
            } else {
                for (int i = 0; i < data.data.size(); i++) {
                    if (rand < data.data.get(i).percent) {
                        info = data.data.get(i);
                        if (i == 6) mUer.getUData().setCountSummon(summonType, 0, 1);
                        break;
                    }
                }
            }
            if (info != null) {
                int heroId = info.data.value[new Random().nextInt(info.data.value.length)];
                int number = info.data.type[0];
                if (info.data.type[1] > info.data.type[0])
                    number += new Random().nextInt(info.data.type[1] - info.data.type[0]);
//                CompletableFuture.runAsync(() -> DBJPA.rawSQL(DBHelper.sqlRandHero(String.valueOf(summonType), heroId)));
                return Arrays.asList(heroId, number);
            }
        }
        return null;
    }

    public static Integer summon(SummonType summonType, MyUser mUser) {
        SummonData data = mSummon.get(summonType);
        if (data != null) {
            float rand = new Random().nextFloat() * 100;
            SummonInfo info = null;
            for (int i = 0; i < data.data.size(); i++) {
                if (rand < data.data.get(i).percent) {
                    info = data.data.get(i);
                    break;
                }
            }
            if (info != null) {
                if (summonType == SummonType.HERO_SS_L1 || summonType == SummonType.HERO_SS_L2) {
                    try {
                        // Tính số lượng của mỗi heroId và tím số lượng max
                        int[] count = new int[info.data.value.length];
                        int maxNumber = -1;
                        for (int i = 0; i < count.length; i++) {
                            int heroId = info.data.value[i];
                            int sourceHero1 = (int) mUser.getResources().heroes.stream().filter(hero -> hero.getHeroId() == heroId).count();
                            int sourceHero2 = (int) (mUser.getResources().getMaterial(MaterialType.TYPE_HERO_SHARD, heroId).getNumber() / 50);
                            count[i] = sourceHero1 + sourceHero2;
                            if (maxNumber < count[i]) maxNumber = count[i];
                        }

                        // tìm các id có số lượng nhỏ hơn max
                        List<Integer> heroIds = new ArrayList<>();
                        for (int i = 0; i < count.length; i++) {
                            if (count[i] < maxNumber) heroIds.add(info.data.value[i]);
                        }

                        if (!heroIds.isEmpty()) {
                            return heroIds.get(new Random().nextInt(heroIds.size()));
                        }
                    } catch (Exception ex) {
                        Logs.error(ex);
                    }
                }
                int id = info.data.value[new Random().nextInt(info.data.value.length)];
//                CompletableFuture.runAsync(() -> DBJPA.rawSQL(DBHelper.sqlRandHero(String.valueOf(summonType.value), id)));
                return id;
            }
        }
        return null;
    }

    public static Integer summon(SummonType summonType) {
        return summon(summonType, null);
    }

    public static void loadConfig(String strJson) {
        config = new Gson().fromJson(strJson, DataConfig.class);
        mSummon.clear();
        config.summonRate.forEach(summon -> {
            summon.init();
            mSummon.put(SummonType.get(summon.id), summon);
            mNewSummon.put(summon.id, summon);
        });
    }

    public class DataConfig {
        public List<SummonData> summonRate;
    }

    public class SummonData {
        public int id;
        public String name;
        public List<SummonInfo> data;

        public void init() {
            for (int i = 1; i < data.size(); i++) {
                data.get(i).percent += data.get(i - 1).percent;
            }
        }
    }

    public class SummonInfo {
        public int id;
        public String name;
        public float percent;
        public SummonRate data;
    }

    public class SummonRate {
        public int[] type;
        public int[] value;
    }
}