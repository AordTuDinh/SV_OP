package monster.config;

import com.google.gson.Gson;
import grep.helper.DateTime;
import monster.config.penum.MaterialType;
import monster.service.user.Bonus;
import net.sf.json.JSONObject;

import java.util.*;
import java.util.stream.Collectors;

public class CfgCelestial {
    public static final int TYPE_ISLAND_BOSS = 0;
    public static final int TYPE_ISLAND_SMALL = 1;
    //
    public static final int TYPE_BUILDING_AGI = 0;
    public static final int TYPE_BUILDING_MILI = 1;
    public static final int TYPE_GOLD_MINE = 2;
    public static final int TYPE_GEM_MINE = 3;
    public static final int TYPE_DUST_MINE = 4;
    public static final int TYPE_BUILDING_DAFFODIL = 5;
    //
    public static final int TYPE_TECH_HARVEST = 0;
    public static final int TYPE_TECH_DAFFODIL = 1;
    public static final int TYPE_TECH_ATK = 2;
    public static final int TYPE_TECH_HP = 3;

    public static DataConfig config;

    public static int getIndexData(int currTowerLvl) {
        int index = 0;
        if (currTowerLvl >= config.towerLevel[config.towerLevel.length - 1]) {
            return config.towerLevel.length - 1;
        }
        for (int i = 1; i < config.towerLevel.length; i++) {
            if (currTowerLvl < config.towerLevel[i]) {
                index = i - 1;
                break;
            }
        }
        return index;
    }

    public static List<Integer> getBossId(int towerLevel) {
        List<Integer> teamBoss = new ArrayList<>();
        int bossId = 0;
        if (towerLevel <= config.bossId.size()) {
            List<Integer> lstIdBoss = config.bossId.get(towerLevel - 1);
            bossId = lstIdBoss.get(new Random().nextInt(lstIdBoss.size()));
            teamBoss.addAll(Arrays.asList(0, bossId, 0, 0, 0, 0));
        }
        return teamBoss;
    }

    public static int getEnemyBossLvl(int index) {
        int lvl = 0;
        if (index < config.enemyBossLevel.length) {
            lvl = config.enemyBossLevel[index];
        } else {
            lvl = config.enemyBossLevel[config.enemyBossLevel.length - 1];
        }
        return lvl;
    }

    public static List<Integer> getEnemyId(int towerLevel) {
        List<Integer> lstIdEnemy = new ArrayList<>();
        if (towerLevel <= config.enemyId.size()) {
            List<List<Integer>> lstChoose = config.enemyId.get(towerLevel - 1);
            lstIdEnemy.addAll(lstChoose.get(new Random().nextInt(lstChoose.size())));
        }
        return lstIdEnemy;
    }

    public static List<Long> getBonusKillEnemy(int currTowerLvl, int numbWin) {
        int index = getIndexData(currTowerLvl);
        List<Long> bonus = new ArrayList<>();
        if (index >= 0) {
            int numberStone = 0;
            int numberGold = 0;
            int numberSoul = 0;

            for (int i = 0; i < numbWin; i++) {
                numberStone += config.bonusKillEnemy.stoneOfVoid[index];
                numberGold += config.bonusKillEnemy.goldBonus[index];
                numberSoul += config.bonusKillEnemy.monsterSouls[index];
            }

            //stone of void
            bonus.addAll(Bonus.viewMaterial(MaterialType.STONE_VOID, numberStone));
            //gold
            bonus.addAll(Bonus.view(Bonus.BONUS_GOLD, numberGold));
            //monter souls
            bonus.addAll(Bonus.viewMaterial(MaterialType.MONSTER_SOUL, numberSoul));
        }
        return bonus;
    }

    public static List<Long> getBonusKillBoss(int currTowerLvl) {
        int index = getIndexData(currTowerLvl);
        List<Long> bonus = new ArrayList<>();
        if (index >= 0) {
            //stone of void
            bonus.addAll(Bonus.viewMaterial(MaterialType.STONE_VOID, config.bonusKillBoss.stoneOfVoid[index]));
            //gold
            bonus.addAll(Bonus.view(Bonus.BONUS_GOLD, config.bonusKillBoss.goldBonus[index]));
            //monter souls
            bonus.addAll(Bonus.viewMaterial(MaterialType.MONSTER_SOUL, config.bonusKillBoss.monsterSouls[index]));
        }
        return bonus;
    }

    public static List<Long> getBonusAtkBoss(int currTowerLvl, int numbWin) {
        int index = getIndexData(currTowerLvl);
        List<Long> bonus = new ArrayList<>();
        if (index >= 0) {
            int numberStone = 0;
            int numberGold = 0;
            int numberGem = 0;

            for (int i = 0; i < numbWin; i++) {
                int random = new Random().nextInt(3);

                if (random == 0) {
                    //stone of void
                    numberStone += config.bonusAtkBoss.stoneOfVoid[index];
                } else if (random == 1) {
                    //gold
                    numberGold += config.bonusAtkBoss.goldBonus[index];
                } else {
                    //diamond
                    numberGem += config.bonusAtkBoss.diamond[index];
                }
            }

            if (numberStone > 0) {
                //stone of void
                bonus.addAll(Bonus.viewMaterial(MaterialType.STONE_VOID, numberStone));
            }

            if (numberGold > 0) {
                //gold
                bonus.addAll(Bonus.view(Bonus.BONUS_GOLD, numberGold));
            }

            if (numberGem > 0) {
                //diamond
                bonus.addAll(Bonus.view(Bonus.BONUS_GEM, numberGem));
            }
        }
        return bonus;
    }

    public static int getNumberIsland(int currTowerLvl) {
        int number = 1;
        UpgradeTowerObj objTower = getInfoUpgradeTower(currTowerLvl);
        if (objTower != null)
            number = objTower.limitCelestialIsland;
        return number;
    }

    public static UpgradeTowerObj getInfoUpgradeTower(int currTowerLvl) {
        UpgradeTowerObj objTower = null;
        if (currTowerLvl >= 0 && currTowerLvl < config.upgradeTower.size()) {
            objTower = config.upgradeTower.get(currTowerLvl);
        } else if (currTowerLvl >= config.upgradeTower.size()) {
            objTower = config.upgradeTower.get(config.upgradeTower.size() - 1);
        }
        return objTower;
    }

    public static UpgradeMineFieldObj getInfoUpgradeMineField(int currMineFieldLvl) {
        UpgradeMineFieldObj objMineField = null;
        if (currMineFieldLvl >= 0 && currMineFieldLvl < config.upgradeMineField.size()) {
            objMineField = config.upgradeMineField.get(currMineFieldLvl);
        } else if (currMineFieldLvl >= config.upgradeMineField.size()) {
            objMineField = config.upgradeMineField.get(config.upgradeMineField.size() - 1);
        }
        return objMineField;
    }

    public static UpgradeAgiAndMiliObj getInfoUpgradeAgiMili(int currLvl) {
        UpgradeAgiAndMiliObj objAgiMili = null;
        if (currLvl >= 0 && currLvl < config.upgradeAgiAndMili.size()) {
            objAgiMili = config.upgradeAgiAndMili.get(currLvl);
        } else if (currLvl >= config.upgradeAgiAndMili.size()) {
            objAgiMili = config.upgradeAgiAndMili.get(config.upgradeAgiAndMili.size() - 1);
        }
        return objAgiMili;
    }

    public static UpgradeTechnologyObj getInfoUpgradeTechnology(int currLvl) {
        UpgradeTechnologyObj technologyObj = null;
        if (currLvl >= 0 && currLvl < config.upgradeTechnology.size()) {
            technologyObj = config.upgradeTechnology.get(currLvl);
        } else if (currLvl >= config.upgradeTechnology.size()) {
            technologyObj = config.upgradeTechnology.get(config.upgradeTechnology.size() - 1);
        }
        return technologyObj;
    }

    public static UpgradeDaffodilObj getInfoUpgradeDaffodil(int currLvl) {
        UpgradeDaffodilObj daffodilObj = null;
        if (currLvl >= 0 && currLvl < config.upgradeDaffodil.size()) {
            daffodilObj = config.upgradeDaffodil.get(currLvl);
        } else if (currLvl >= config.upgradeDaffodil.size()) {
            daffodilObj = config.upgradeDaffodil.get(config.upgradeDaffodil.size() - 1);
        }
        return daffodilObj;
    }

    public static long getCountDownRefresh() {
        long timeCountDown = 0;

        long currTimeMSecond = DateTime.getMSHour(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) + DateTime.getMSMin(Calendar.getInstance().get(Calendar.MINUTE)) + DateTime.getMSSecond(Calendar.getInstance().get(Calendar.SECOND));
        int index = Calendar.getInstance().get(Calendar.HOUR_OF_DAY) / config.timeRefreshIsland;
        timeCountDown = DateTime.getMSHour(config.timeRefreshIsland * (index + 1)) - currTimeMSecond;

        return timeCountDown / 1000;
    }

    public static void loadConfig(String value) {
        config = new Gson().fromJson(value, DataConfig.class);
    }

    public class DataConfig {
        public int[] towerLevel;
        public int timeRefreshIsland, limitBuyDaffodil, feeBuyDaffodil;
        public float timeSpawnDaffodil;
        public int limitDaffodilSpawn;
        public int[] enemyBossLevel;
        public List<List<Integer>> bossId;
        public List<List<List<Integer>>> enemyId;
        public BonusObj bonusKillEnemy, bonusKillBoss;
        public BonusAtkBossObj bonusAtkBoss;
        public int timesAssist;
        public List<UpgradeTowerObj> upgradeTower;
        public List<UpgradeAgiAndMiliObj> upgradeAgiAndMili;
        public List<UpgradeTechnologyObj> upgradeTechnology;
        public List<UpgradeDaffodilObj> upgradeDaffodil;
        public List<UpgradeMineFieldObj> upgradeMineField;
    }

    public class BonusObj {
        public int[] stoneOfVoid;
        public int[] goldBonus;
        public int[] monsterSouls;
    }

    public class BonusAtkBossObj {
        public int[] stoneOfVoid;
        public int[] goldBonus;
        public int[] diamond;
    }

    public class UpgradeTowerObj {
        public int reqGold;
        public int reqStoneOfVoid;
        public int limitCelestialIsland;
        public int limitDaffodils;
        public int limitPit;
    }

    public class UpgradeAgiAndMiliObj {
        public int reqGold;
        public int reqStoneOfVoid;
        public int levelTowerToUpgradeAgi;
        public int levelTowerToUpgradeMili;
    }

    public class UpgradeTechnologyObj {
        public int reqGold;
        public int reqStoneOfVoid;
        public int reqTechBuildingLvl;
        public int outputIncrease;
        public int attackOrHpIncrease;
    }

    public class UpgradeDaffodilObj {
        public int reqGold;
        public int reqStoneOfVoid;
        public int outputDaffodil;
        public int reqTowerLvl;
    }

    public class UpgradeMineFieldObj {
        public int reqGold;
        public int reqStoneOfVoid;
        public int outputGold;
        public int goldCapacity;
        public int outputGem;
        public int gemCapacity;
        public int outputDust;
        public int dustCapacity;

        public int getCapacityByType(int typeMine) {
            if (typeMine == TYPE_GOLD_MINE) {
                return goldCapacity;
            } else if (typeMine == TYPE_GEM_MINE) {
                return gemCapacity;
            } else
                return dustCapacity;
        }
    }
}
