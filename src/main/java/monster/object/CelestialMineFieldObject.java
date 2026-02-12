package monster.object;

import grep.helper.DateTime;
import monster.config.CfgCelestial;

public class CelestialMineFieldObject {
    public int idMineField;
    public int levelMineField;
    public int numbCollected;
    public int outputIncrease;
    public int capacity;
    public int typeBuilding;
    public long timeReceived;

    public CelestialMineFieldObject() {
    }

    public CelestialMineFieldObject(int id, int typeBuilding) {
        this.idMineField = id;
        this.levelMineField = 1;
        this.numbCollected = 0;
        this.outputIncrease = 0;
        this.typeBuilding = typeBuilding;
        this.timeReceived = 0;
        this.capacity = 0;
    }

    public void checkHarvest() {
        CfgCelestial.UpgradeMineFieldObj upgradeMineFieldObj = CfgCelestial.getInfoUpgradeMineField(this.levelMineField);
        long timePass = (System.currentTimeMillis() - this.timeReceived) / 1000;

        switch (this.typeBuilding) {
            case CfgCelestial.TYPE_GOLD_MINE:
                float unitGoldCollected = (timePass * 1F / DateTime.DAY_SECOND * 1F) * upgradeMineFieldObj.outputGold;

                if (unitGoldCollected > capacity) {
                    this.numbCollected = capacity;
                } else {
//                    this.numbCollected = this.numbCollected + (int) (unitGoldCollected + (unitGoldCollected * outputIncrease / 100));
                    this.numbCollected = this.numbCollected + (int) (unitGoldCollected);
                    if (this.numbCollected > capacity) {
                        this.numbCollected = capacity;
                    }
                }
                break;
            case CfgCelestial.TYPE_GEM_MINE:
                float unitGemCollected = (timePass * 1F / DateTime.DAY_SECOND * 1F) * upgradeMineFieldObj.outputGem;
                //
                if (unitGemCollected > capacity) {
                    this.numbCollected = capacity;
                } else {
                    this.numbCollected = this.numbCollected + (int) unitGemCollected;
                    if (numbCollected > capacity) {
                        this.numbCollected = capacity;
                    }
                }
                break;
            case CfgCelestial.TYPE_DUST_MINE:
                float unitDustCollected = (timePass * 1F / DateTime.DAY_SECOND * 1F) * upgradeMineFieldObj.outputDust;

                if (unitDustCollected > capacity) {
                    this.numbCollected = capacity;
                } else {
//                    this.numbCollected = this.numbCollected + (int) (unitDustCollected + (unitDustCollected * outputIncrease / 100));
                    this.numbCollected = this.numbCollected + (int) (unitDustCollected);
                    if (this.numbCollected > capacity) {
                        this.numbCollected = capacity;
                    }
                }
                break;
        }
    }
}