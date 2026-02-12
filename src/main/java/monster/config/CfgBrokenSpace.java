package monster.config;

import com.google.gson.Gson;
import monster.config.penum.MonsterType;
import monster.dao.mapping.main.ResMonsterEntity;
import monster.service.resource.ResMonster;
import monster.service.user.Bonus;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@SuppressWarnings({"rawtypes", "unchecked"})
public class CfgBrokenSpace {
    public static DataConfig config;
    public static int feeMaterial = 50;

    public static List<Long> getBonusNew(int level, int number) {
        BrokenBoss boss = config.newBoss.get(level);
        Random rand = new Random();

        List<Long> aBonus = new ArrayList<>();
        for (int i = 0; i < number; i++) {
            List<Long> tmp = new ArrayList<>(boss.bonus.get(rand.nextInt(boss.bonus.size())));
            long minValue = (long) (tmp.get(tmp.size() - 1) * 0.007);
            long maxValue = (long) (tmp.get(tmp.size() - 1) * 0.008);
            tmp.set(tmp.size() - 1, minValue + rand.nextInt((int) (maxValue - minValue)));
            aBonus = Bonus.merge(aBonus, tmp);
        }
        return aBonus;
    }

    public static List<Long> getBonus(int type, int level, int number) {
        BrokenBoss boss = getType(type, level);
        Random rand = new Random();

        List<Long> aBonus = new ArrayList<>();
        for (int i = 0; i < number; i++) {
            List<Long> tmp = new ArrayList<>(boss.bonus.get(rand.nextInt(boss.bonus.size())));
            long minValue = (long) (tmp.get(tmp.size() - 1) * 0.007);
            long maxValue = (long) (tmp.get(tmp.size() - 1) * 0.008);
            tmp.set(tmp.size() - 1, minValue + rand.nextInt((int) (maxValue - minValue)));
            aBonus = Bonus.merge(aBonus, tmp);
        }
        return aBonus;
    }

    public static ResMonsterEntity[] getNewBoss(int level) {
        ResMonsterEntity[] aMonster = new ResMonsterEntity[6];
        BrokenBoss boss = config.newBoss.get(level);
        if (boss == null) return null;
        for (int i = 0; i < boss.monster.size(); i++) {
            aMonster[boss.position.get(i) - 1] = ResMonster.getMonster(boss.monster.get(i)).get(MonsterType.BROKEN_SPACE);
        }
        return aMonster;
    }

    public static ResMonsterEntity[] getBoss(int type, int level) {
        ResMonsterEntity[] aMonster = new ResMonsterEntity[6];
        if (level < 0 || level >= config.gold.size()) return null;
        BrokenBoss boss = getType(type, level);
        if (boss == null) return null;
        for (int i = 0; i < boss.monster.size(); i++) {
            aMonster[boss.position.get(i) - 1] = ResMonster.getMonster(boss.monster.get(i)).get(MonsterType.BROKEN_SPACE);
        }
        return aMonster;
    }

    private static BrokenBoss getType(int type, int level) {
        switch (type) {
            case 0:
                return config.gold.get(level);
            case 1:
                return config.magicDust.get(level);
            case 2:
                return config.monster.get(level);
        }
        return null;
    }

    public static void loadConfig(String strJson) {
        config = new Gson().fromJson(strJson, DataConfig.class);
    }

    public class DataConfig {
        public List<BrokenBoss> gold, magicDust, monster, newBoss;
    }

    public class BrokenBoss {
        public List<Integer> monster, position;
        public List<List<Long>> bonus;
        public List<Long> fixBonus;
    }
}
