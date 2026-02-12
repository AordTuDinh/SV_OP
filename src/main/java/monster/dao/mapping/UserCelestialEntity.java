package monster.dao.mapping;

import com.google.gson.Gson;
import grep.database.DBJPA;
import grep.helper.DateTime;
import lombok.Data;
import monster.config.CfgCelestial;
import monster.config.penum.MonsterType;
import monster.dao.mapping.main.ResMonsterEntity;
import monster.object.CelestialConstructionObject;
import monster.object.CelestialIslandObject;
import monster.object.CelestialMineFieldObject;
import monster.service.battle.dependence.Point;
import monster.service.resource.ResMonster;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

@Entity
@Table(name = "user_celestial")
@Data
public class UserCelestialEntity implements Serializable {
    @Id
    public int userId;
    public int towerLevel;
    public int celestialNumbDaffodils, numbDaffodilsCollect, timesBuyDaffodil;
    public String celestialIsland, celestialConstruction, celestialMineField;
    public long celestialRefresh, timeDaffodilReceived, timeRefreshBuyDaffodil, timeDaffodilRefresh;


    public boolean checkRefresh() {
        boolean hasRefresh = false;
        Calendar calendarOld = Calendar.getInstance();
        calendarOld.setTimeInMillis(celestialRefresh);
        //
        int indexTimeCurr = Calendar.getInstance().get(Calendar.HOUR_OF_DAY) / CfgCelestial.config.timeRefreshIsland;
        int indexTimeOld = calendarOld.get(Calendar.HOUR_OF_DAY) / CfgCelestial.config.timeRefreshIsland;

        if ((indexTimeOld != indexTimeCurr) || (indexTimeCurr == indexTimeOld && calendarOld.get(Calendar.DAY_OF_YEAR) != Calendar.getInstance().get(Calendar.DAY_OF_YEAR))) {
            refreshCelestial();
            hasRefresh = true;
        }

        return hasRefresh;
    }

    public boolean checkRefreshBuyDaffodil() {
        boolean hasRefresh = false;
        Calendar calendarOld = Calendar.getInstance();
        calendarOld.setTimeInMillis(timeRefreshBuyDaffodil);

        if ((Calendar.getInstance().get(Calendar.HOUR_OF_DAY) >= CfgCelestial.config.timeRefreshIsland) && (calendarOld.get(Calendar.DAY_OF_YEAR) != Calendar.getInstance().get(Calendar.DAY_OF_YEAR))) {
            hasRefresh = true;
        }

        return hasRefresh;
    }

    void initNewContruction() {
        List<CelestialConstructionObject> lstCelestialConstructionObjects = new ArrayList<>();
        //
        CelestialConstructionObject agiObject = new CelestialConstructionObject();
        agiObject.idBuilding = 0;
        agiObject.levelBuilding = 0;
        agiObject.typeBuilding = CfgCelestial.TYPE_BUILDING_AGI;
        agiObject.levelTech = Arrays.asList(CfgCelestial.TYPE_TECH_HARVEST, 1);
        lstCelestialConstructionObjects.add(agiObject);
        //
        CelestialConstructionObject miliObject = new CelestialConstructionObject();
        miliObject.idBuilding = 1;
        miliObject.levelBuilding = 0;
        miliObject.typeBuilding = CfgCelestial.TYPE_BUILDING_MILI;
        miliObject.levelTech = Arrays.asList(CfgCelestial.TYPE_TECH_ATK, 1, CfgCelestial.TYPE_TECH_HP, 1);
        lstCelestialConstructionObjects.add(miliObject);
        //
        CelestialConstructionObject daffodilObject = new CelestialConstructionObject();
        daffodilObject.idBuilding = 2;
        daffodilObject.levelBuilding = 0;
        daffodilObject.typeBuilding = CfgCelestial.TYPE_BUILDING_DAFFODIL;
        daffodilObject.levelTech = null;
        lstCelestialConstructionObjects.add(daffodilObject);
        //
        Gson gson = new Gson();
        this.setCelestialConstruction(gson.toJson(lstCelestialConstructionObjects));
    }

    void initIsland() {
        List<CelestialIslandObject> lstIsland = new ArrayList<>();
        Gson gson = new Gson();

        int indexDataCfg = CfgCelestial.getIndexData(this.towerLevel);
        int numberIsland = CfgCelestial.getNumberIsland(this.towerLevel);
        numberIsland++;// them dao boss
        for (int i = 0; i < numberIsland; i++) {
            CelestialIslandObject obj = new CelestialIslandObject();
            obj.idIsland = i;
            if (i == 0) {
                obj.typeIsland = CfgCelestial.TYPE_ISLAND_BOSS;
                obj.idBoss.addAll(CfgCelestial.getBossId(1));

                for (int j = 0; j < obj.idBoss.size(); j++) {
                    if (obj.idBoss.get(j) != 0) {
                        obj.levelBoss.add(CfgCelestial.getEnemyBossLvl(indexDataCfg));
                        //
                        ResMonsterEntity resMonsterEntity = ResMonster.getMonster(obj.idBoss.get(j)).get(MonsterType.ISLAND_BOSS);
                        resMonsterEntity.setLevelShow(CfgCelestial.getEnemyBossLvl(indexDataCfg));
                        obj.currHp.add(resMonsterEntity.getPoint().get(Point.HP));
                        obj.hp.add(resMonsterEntity.getPoint().get(Point.HP));
                        obj.enableAttack = 1;
                        obj.currAssast = CfgCelestial.config.timesAssist;
                        obj.maxAssast = CfgCelestial.config.timesAssist;
                    } else {
                        obj.levelBoss.add(0);
                        obj.currHp.add(0L);
                        obj.hp.add(0L);
                    }
                }
            } else {
                obj.typeIsland = CfgCelestial.TYPE_ISLAND_SMALL;
                obj.idBoss.addAll(CfgCelestial.getEnemyId(1));
                for (int j = 0; j < obj.idBoss.size(); j++) {
                    obj.levelBoss.add(CfgCelestial.getEnemyBossLvl(indexDataCfg));
                    //
                    ResMonsterEntity resMonsterEntity = ResMonster.getMonster(obj.idBoss.get(j)).get(MonsterType.ISLAND_CREEP);
                    resMonsterEntity.setLevelShow(CfgCelestial.getEnemyBossLvl(indexDataCfg));
                    obj.currHp.add(resMonsterEntity.getPoint().get(Point.HP));
                    obj.hp.add(resMonsterEntity.getPoint().get(Point.HP));
                }
                obj.enableAttack = 1;
            }
            lstIsland.add(obj);
        }
        //
        this.setCelestialIsland(gson.toJson(lstIsland));
    }

    void initMine() {
        int numberMine = CfgCelestial.config.upgradeTower.get(CfgCelestial.config.upgradeTower.size() - 1).limitPit;
        List<CelestialMineFieldObject> lstCelestialMineFieldObjects = new ArrayList<>();
        Gson gson = new Gson();
        for (int i = 0; i < numberMine; i++) {
            lstCelestialMineFieldObjects.add(new CelestialMineFieldObject(i, -1));
        }
        this.setCelestialMineField(gson.toJson(lstCelestialMineFieldObjects));
    }

    public UserCelestialEntity() {
    }

    public void refreshCelestial() {
        celestialRefresh = System.currentTimeMillis();
    }


    public UserCelestialEntity(int userId) {
        this.userId = userId;
        this.celestialRefresh = System.currentTimeMillis();
        this.towerLevel = 1;
        this.celestialNumbDaffodils = CfgCelestial.getInfoUpgradeTower(1).limitDaffodils;
        initNewContruction();
        initMine();
        initIsland();
    }

    public boolean updateTowerLevel() {
        return DBJPA.update("user_celestial", Arrays.asList("tower_level", towerLevel), Arrays.asList("user_id", userId));
    }

    public boolean updateMineField() {
        return DBJPA.update("user_celestial", Arrays.asList("celestial_mine_field", celestialMineField), Arrays.asList("user_id", userId));
    }

    public boolean updateContruction() {
        return DBJPA.update("user_celestial", Arrays.asList("celestial_construction", celestialConstruction), Arrays.asList("user_id", userId));
    }

    public boolean update() {
        return DBJPA.update(this);
    }
}
