package monster.controller;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import grep.database.DBJPA;
import grep.helper.GUtil;
import grep.helper.GsonUtil;
import grep.log.Logs;
import monster.config.*;
import monster.config.lang.Lang;
import monster.config.penum.*;
import monster.dao.mapping.UserCelestialEntity;
import monster.dao.mapping.UserPetEntity;
import monster.dao.mapping.main.ResMonsterEntity;
import monster.object.BattleTeam;
import monster.object.CelestialConstructionObject;
import monster.object.CelestialIslandObject;
import monster.object.CelestialMineFieldObject;
import monster.protocol.CommonProto;
import monster.service.battle.common.entity.HeroBattleEntity;
import monster.service.battle.common.entity.HeroInfoEntity;
import monster.service.battle.dependence.BattleConfig;
import monster.service.battle.dependence.BattleResultEntity;
import monster.service.battle.dependence.BattleUtil;
import monster.service.battle.dependence.Point;
import monster.service.monitor.EventMonitor;
import monster.service.resource.ResMonster;
import monster.service.user.Actions;
import monster.service.user.Bonus;
import monster.service.user.UserTeam;
import net.k2.grpc.CommonVector;
import net.k2.grpc.ListCommonVector;
import protocol.Pbmethod;

import javax.persistence.EntityManager;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class CelestialHandler extends AHandler {
    final String KEY_DATA = "celestial";
    final String KEY_DETAIL = "celestial";

    UserCelestialEntity celestial;
    Gson gson = new Gson();

    @Override
    public AHandler newInstance() {
        return new CelestialHandler();
    }

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(CELESTIAL_STATUS, CELESTIAL_TOWER_UPGRADE, CELESTIAL_MAKE_CONSTRUCTION, CELESTIAL_DISMANTLE_MINE_FIELD, CELESTIAL_BUILDING_UPGRADE, CELESTIAL_GET_MINE_FIELD,
                CELESTIAL_ISLAND_STATUS, CELESTIAL_BOSS_STATUS, CELESTIAL_ATTACK, CELESTIAL_AUTO_ATTACK, CELESTIAL_BUY_DAFFODIL, CELESTIAL_USE_ASSIST, CELESTIAL_SMASH, CELESTIAL_TECH_UPGRADE, CELESTIAL_MINE_UPDATE, GET_DAFFODIL);
        actions.forEach(action -> mHandler.put(action, this));
    }

    @Override
    public void handle(Pbmethod.ResponseData.Builder response, String session, int actionId, byte[] requestData) {
        super.handle(response, session, actionId, requestData);

        if (!validateSession(session)) {
            addResponse(LOGIN_REQUIRE, null);
            return;
        }
        checkTimeMonitor("s");

        if (user.getLevel() < CfgLimitFunction.config.level.island) {
            addErrResponse(String.format(getLang(Lang.user_function_level_required), CfgLimitFunction.config.level.island));
            return;
        }

        UserCelestialEntity celestial = getUserCelestial();
        if (celestial != null) {
            this.celestial = celestial;
            try {
                switch (actionId) {
                    case CELESTIAL_STATUS:
                        status();
                        break;
                    case CELESTIAL_TOWER_UPGRADE:
                        towerUpgrade();
                        break;
                    case CELESTIAL_MAKE_CONSTRUCTION:
                        makeConstruction();
                        break;
                    case CELESTIAL_DISMANTLE_MINE_FIELD:
                        dismantleMineField();
                        break;
                    case CELESTIAL_BUILDING_UPGRADE:
                        buildingUpgrade();
                        break;
                    case CELESTIAL_GET_MINE_FIELD:
                        getMineField();
                        break;
                    case CELESTIAL_TECH_UPGRADE:
                        techUpgrade();
                        break;
                    case CELESTIAL_ISLAND_STATUS:
                        islandStatus();
                        break;
                    case CELESTIAL_BOSS_STATUS:
                        bossStatus();
                        break;
                    case CELESTIAL_ATTACK:
                        celestialAttack();
                        break;
                    case CELESTIAL_AUTO_ATTACK:
                        celestialAutoAttack();
                        break;
                    case CELESTIAL_BUY_DAFFODIL:
                        celestialBuyDaffodil();
                        break;
                    case CELESTIAL_USE_ASSIST:
                        celestialUseAssist();
                        break;
                    case CELESTIAL_SMASH:
                        celestialSmash();
                        break;
                    case CELESTIAL_MINE_UPDATE:
                        mineUpdate();
                        break;
                    case GET_DAFFODIL:
                        getDaffodils();
                        break;
                }
            } catch (Exception ex) {
                Logs.error(ex);
            }
        }
    }

    //region Handle service
    private void status() {
        ListCommonVector.Builder builder = ListCommonVector.newBuilder();
        {// tower

            long timeSpawnDaffodil = (long) (CfgCelestial.config.timeSpawnDaffodil * 3600);

            builder.addAVector(CommonVector.newBuilder().addALong(celestial.getTowerLevel()).addALong(getCurrDaffodil())
                    .addALong(CfgCelestial.getInfoUpgradeTower(celestial.getTowerLevel()).limitDaffodils)
                    .addALong(CfgCelestial.getInfoUpgradeTower(celestial.getTowerLevel()).limitPit).addALong(celestial.timesBuyDaffodil).addALong(CfgCelestial.config.limitBuyDaffodil)
                    .addALong(CfgCelestial.config.feeBuyDaffodil).addALong(getTimeCountdown()).addALong(timeSpawnDaffodil));
        }
        {// AGI && MiLi && Daffodil
            List<CelestialConstructionObject> lstContructions = getListContructions();
            CommonVector.Builder comm = CommonVector.newBuilder();

            if (lstContructions.size() >= 3) {
                for (int i = 0; i < lstContructions.size(); i++) {
                    comm.clearALong();
                    comm.addALong(lstContructions.get(i).idBuilding).addALong(lstContructions.get(i).typeBuilding).addALong(lstContructions.get(i).levelBuilding);
                    if (lstContructions.get(i).levelTech != null)
                        lstContructions.get(i).levelTech.forEach(value -> comm.addALong(value));
                    //
                    if (lstContructions.get(i).typeBuilding == CfgCelestial.TYPE_BUILDING_DAFFODIL)
                        comm.addALong(getDaffodilReceived()).addALong(CfgCelestial.config.limitDaffodilSpawn);

                    builder.addAVector(comm);
                }
            } else {
                CelestialConstructionObject daffodilObject = new CelestialConstructionObject();
                daffodilObject.idBuilding = 2;
                daffodilObject.levelBuilding = 0;
                daffodilObject.typeBuilding = CfgCelestial.TYPE_BUILDING_DAFFODIL;
                daffodilObject.levelTech = null;
                lstContructions.add(daffodilObject);
                //
                celestial.setCelestialConstruction(gson.toJson(lstContructions));
                boolean updateConstruction = celestial.updateContruction();

                if (updateConstruction) {
                    for (int i = 0; i < lstContructions.size(); i++) {
                        comm.clearALong();
                        comm.addALong(lstContructions.get(i).idBuilding).addALong(lstContructions.get(i).typeBuilding).addALong(lstContructions.get(i).levelBuilding);
                        if (lstContructions.get(i).levelTech != null)
                            lstContructions.get(i).levelTech.forEach(value -> comm.addALong(value));
                        //
                        if (lstContructions.get(i).typeBuilding == CfgCelestial.TYPE_BUILDING_DAFFODIL) {
                            comm.addALong(getDaffodilReceived()).addALong(CfgCelestial.config.limitDaffodilSpawn);
                        }

                        builder.addAVector(comm);
                    }
                } else addErrResponse();
            }
        }
        {// Mine Field
            List<CelestialMineFieldObject> lstMineField = getListMineFields();
            CommonVector.Builder comm = CommonVector.newBuilder();
            int numberPit = CfgCelestial.getInfoUpgradeTower(celestial.getTowerLevel()).limitPit;
            for (int i = 0; i < numberPit; i++) {
                lstMineField.get(i).checkHarvest();
                lstMineField.get(i).timeReceived = System.currentTimeMillis();
                comm.addALong(lstMineField.get(i).idMineField).addALong(lstMineField.get(i).typeBuilding).addALong(lstMineField.get(i).levelMineField).addALong(lstMineField.get(i).numbCollected)
                        .addALong(lstMineField.get(i).capacity);
            }
            builder.addAVector(comm);

            celestial.setCelestialMineField(gson.toJson(lstMineField));
            celestial.updateMineField();

        }

        addResponse(CELESTIAL_STATUS, builder.build());
    }

    private void towerUpgrade() {
        if (celestial.getTowerLevel() == CfgCelestial.config.upgradeTower.size()) {
            addErrResponse(getLang(Lang.tower_max_level));
            return;
        }

        int reqStoneOfVoid = CfgCelestial.getInfoUpgradeTower(celestial.getTowerLevel()).reqStoneOfVoid;
        int reqGold = CfgCelestial.getInfoUpgradeTower(celestial.getTowerLevel()).reqGold;

        if (mUser.getResources().getMaterial(MaterialType.STONE_VOID).getNumber() < reqStoneOfVoid) {
            addErrResponse(getLang(Lang.not_enough_stone_of_void));
            return;
        }

        if (mUser.getUser().getGold() < reqGold) {
            addErrResponse(getLang(Lang.err_not_enough_gold));
            return;
        }

        JsonArray bonus = GsonUtil.parseFromListLong(Bonus.view(Bonus.BONUS_GOLD, -reqGold));
        bonus.addAll(GsonUtil.parseFromListLong(Bonus.viewMaterial(MaterialType.STONE_VOID, -reqStoneOfVoid)));
        List<Long> result = Bonus.receiveListItem(mUser, bonus, "tower_upgrade");
        //
        celestial.setTowerLevel(celestial.getTowerLevel() + 1);
        List<CelestialIslandObject> listIsland = getListIsland();
        int indexDataCfg = CfgCelestial.getIndexData(celestial.getTowerLevel());
        int numbIslandNew = CfgCelestial.getNumberIsland(celestial.getTowerLevel()) - (listIsland.size() - 1);
        //
        for (int i = 0; i < listIsland.size(); i++) {
            if (listIsland.get(i).enableAttack == 1) {
                CelestialIslandObject island = new CelestialIslandObject();
                island.idIsland = i;
                if (listIsland.get(i).typeIsland == CfgCelestial.TYPE_ISLAND_BOSS) {
                    island.typeIsland = CfgCelestial.TYPE_ISLAND_BOSS;
                    island.idBoss.addAll(CfgCelestial.getBossId(celestial.towerLevel));
                    //
                    for (int j = 0; j < island.idBoss.size(); j++) {
                        if (island.idBoss.get(j) != 0) {
                            island.levelBoss.add(CfgCelestial.getEnemyBossLvl(indexDataCfg));
                            //
                            ResMonsterEntity resMonsterEntity = ResMonster.getMonster(island.idBoss.get(j)).get(MonsterType.ISLAND_BOSS, celestial.towerLevel); // them tower level
                            resMonsterEntity.setLevelShow(CfgCelestial.getEnemyBossLvl(indexDataCfg));
                            island.currHp.add(resMonsterEntity.getPoint().get(Point.HP));
                            island.hp.add(resMonsterEntity.getPoint().get(Point.HP));
                        } else {
                            island.levelBoss.add(0);
                            island.currHp.add(0L);
                            island.hp.add(0L);
                        }
                    }
                    island.currAssast = CfgCelestial.config.timesAssist;
                    island.maxAssast = CfgCelestial.config.timesAssist;
                } else {
                    island.typeIsland = CfgCelestial.TYPE_ISLAND_SMALL;
                    island.idBoss.addAll(CfgCelestial.getEnemyId(celestial.towerLevel));
                    for (int j = 0; j < island.idBoss.size(); j++) {
                        island.levelBoss.add(CfgCelestial.getEnemyBossLvl(indexDataCfg));
                        //
                        ResMonsterEntity resMonsterEntity = ResMonster.getMonster(island.idBoss.get(j)).get(MonsterType.ISLAND_CREEP, celestial.towerLevel);
                        resMonsterEntity.setLevelShow(CfgCelestial.getEnemyBossLvl(indexDataCfg));
                        island.currHp.add(resMonsterEntity.getPoint().get(Point.HP));
                        island.hp.add(resMonsterEntity.getPoint().get(Point.HP));
                    }
                }
                island.enableAttack = 1;
                //
                listIsland.set(i, island);
            }
        }
        //
        if (numbIslandNew > 0) {
            for (int i = 0; i < numbIslandNew; i++) {
                CelestialIslandObject island = new CelestialIslandObject();
                island.idIsland = listIsland.size() + i;
                island.typeIsland = CfgCelestial.TYPE_ISLAND_SMALL;
                island.idBoss.addAll(CfgCelestial.getEnemyId(celestial.towerLevel));
                for (int j = 0; j < island.idBoss.size(); j++) {
                    island.levelBoss.add(CfgCelestial.getEnemyBossLvl(indexDataCfg));
                    //
                    ResMonsterEntity resMonsterEntity = ResMonster.getMonster(island.idBoss.get(j)).get(MonsterType.ISLAND_CREEP);
                    resMonsterEntity.setLevelShow(CfgCelestial.getEnemyBossLvl(indexDataCfg));
                    island.currHp.add(resMonsterEntity.getPoint().get(Point.HP));
                    island.hp.add(resMonsterEntity.getPoint().get(Point.HP));
                }
                island.enableAttack = 1;
                //
                listIsland.add(island);
            }
        }
        //

        celestial.setCelestialIsland(gson.toJson(listIsland));
        boolean updateInfo = celestial.update();
        //
        if (updateInfo) {
            CommonVector.Builder builder = CommonVector.newBuilder();
            builder.addALong(celestial.getTowerLevel());
            builder.addAllALong(result);
            addResponse(CELESTIAL_TOWER_UPGRADE, builder.build());
            status();
            Actions.save(user, Actions.GGAME, KEY_DETAIL, "curr_tower_level", celestial.getTowerLevel());
        } else addErrResponse();
    }

    private void makeConstruction() {
        Pbmethod.CommonVector comm = CommonProto.parseCommonVector(requestData);
        int idConstruct = (int) comm.getALong(0);
        int typeBuilding = (int) comm.getALong(1);

        if (!validateTypeBuilding(typeBuilding)) {
            addErrResponse();
            return;
        }

        if (typeBuilding == CfgCelestial.TYPE_GEM_MINE || typeBuilding == CfgCelestial.TYPE_GOLD_MINE || typeBuilding == CfgCelestial.TYPE_DUST_MINE) {
            CfgCelestial.UpgradeMineFieldObj upgradeMineFieldObj = CfgCelestial.getInfoUpgradeMineField(0);
            if (mUser.getUser().getGold() < upgradeMineFieldObj.reqGold) {
                addErrResponse(getLang(Lang.err_not_enough_gold));
                return;
            }
            if (mUser.getResources().getMaterial(MaterialType.STONE_VOID).getNumber() < upgradeMineFieldObj.reqStoneOfVoid) {
                addErrResponse(getLang(Lang.not_enough_stone_of_void));
                return;
            }

            List<CelestialMineFieldObject> lstCelestialMineFieldObjects = getListMineFields();
            for (CelestialMineFieldObject mineFieldObject : lstCelestialMineFieldObjects) {
                if (mineFieldObject.idMineField == idConstruct) {
                    mineFieldObject.typeBuilding = typeBuilding;
                    mineFieldObject.timeReceived = System.currentTimeMillis();
                    switch (typeBuilding) {
                        case CfgCelestial.TYPE_GOLD_MINE:
                            mineFieldObject.capacity = upgradeMineFieldObj.goldCapacity;
                            break;
                        case CfgCelestial.TYPE_GEM_MINE:
                            mineFieldObject.capacity = upgradeMineFieldObj.gemCapacity;
                            break;
                        case CfgCelestial.TYPE_DUST_MINE:
                            mineFieldObject.capacity = upgradeMineFieldObj.dustCapacity;
                            break;
                    }
                }
            }

            JsonArray bonus = GsonUtil.parseFromListLong(Bonus.view(Bonus.BONUS_GOLD, -upgradeMineFieldObj.reqGold));
            bonus.addAll(GsonUtil.parseFromListLong(Bonus.viewMaterial(MaterialType.STONE_VOID, -upgradeMineFieldObj.reqStoneOfVoid)));
            List<Long> result = Bonus.receiveListItem(mUser, bonus, "build_mine_field");

            celestial.setCelestialMineField(gson.toJson(lstCelestialMineFieldObjects));
            if (celestial.updateMineField()) {
                CommonVector.Builder builder = CommonVector.newBuilder();
                builder.addAllALong(result);
                debug("build_mine=====>" + builder.toString());
                addResponse(CELESTIAL_MAKE_CONSTRUCTION, builder.build());
                EventMonitor.getInstance().addDropItem(user.getId(), EventType.CELESTIAL_BUILD_ISLAND);
                status();
            } else addErrResponse();
        } else {
            CfgCelestial.UpgradeAgiAndMiliObj upgradeAgiAndMiliObj = CfgCelestial.getInfoUpgradeAgiMili(0);
            int reqStone = 0;
            int reqGold = 0;
            //
            if (typeBuilding == CfgCelestial.TYPE_BUILDING_AGI) {
                if (celestial.getTowerLevel() < upgradeAgiAndMiliObj.levelTowerToUpgradeAgi) {
                    addErrResponse(getLang(Lang.require_tower_level + upgradeAgiAndMiliObj.levelTowerToUpgradeAgi));
                    return;
                }

                reqGold = upgradeAgiAndMiliObj.reqGold;
                reqStone = upgradeAgiAndMiliObj.reqStoneOfVoid;

            } else if (typeBuilding == CfgCelestial.TYPE_BUILDING_MILI) {
                if (celestial.getTowerLevel() < upgradeAgiAndMiliObj.levelTowerToUpgradeMili) {
                    addErrResponse(getLang(Lang.require_tower_level + upgradeAgiAndMiliObj.levelTowerToUpgradeMili));
                    return;
                }

                reqGold = upgradeAgiAndMiliObj.reqGold;
                reqStone = upgradeAgiAndMiliObj.reqStoneOfVoid;

            } else if (typeBuilding == CfgCelestial.TYPE_BUILDING_DAFFODIL) {
                CfgCelestial.UpgradeDaffodilObj daffodilObj = CfgCelestial.getInfoUpgradeDaffodil(0);
                reqGold = daffodilObj.reqGold;
                reqStone = daffodilObj.reqStoneOfVoid;
                celestial.setTimeDaffodilReceived(System.currentTimeMillis());
            }
            //
            if (mUser.getUser().getGold() < reqGold) {
                addErrResponse(getLang(Lang.err_not_enough_gold));
                return;
            }
            if (mUser.getResources().getMaterial(MaterialType.STONE_VOID).getNumber() < reqStone) {
                addErrResponse(getLang(Lang.not_enough_stone_of_void));
                return;
            }

            List<CelestialConstructionObject> lstConstruct = getListContructions();

            for (CelestialConstructionObject constructionObject : lstConstruct) {
                if (constructionObject.idBuilding == idConstruct) {
                    constructionObject.levelBuilding = 1;
                    break;
                }
            }

            celestial.setCelestialConstruction(gson.toJson(lstConstruct));
            if (celestial.updateContruction()) {
                JsonArray bonus = GsonUtil.parseFromListLong(Bonus.view(Bonus.BONUS_GOLD, -reqGold));
                bonus.addAll(GsonUtil.parseFromListLong(Bonus.viewMaterial(MaterialType.STONE_VOID, -reqStone)));
                List<Long> result = Bonus.receiveListItem(mUser, bonus, "build_tech_building");

                CommonVector.Builder builder = CommonVector.newBuilder();
                builder.addAllALong(result);
                addResponse(CELESTIAL_MAKE_CONSTRUCTION, builder.build());
                EventMonitor.getInstance().addDropItem(user.getId(), EventType.CELESTIAL_BUILD_ISLAND);
                status();
            } else addErrResponse();
        }
    }

    private void dismantleMineField() {
        Pbmethod.CommonVector comm = CommonProto.parseCommonVector(requestData);
        int idMine = (int) comm.getALong(0);
        int typeBuilding = -1;
        List<CelestialMineFieldObject> lstCelestialMineFieldObjects = getListMineFields();
        boolean check = false;

        for (int i = 0; i < lstCelestialMineFieldObjects.size(); i++) {
            if (lstCelestialMineFieldObjects.get(i).idMineField == idMine) {
                check = true;
                int numberCollect = 0;
                lstCelestialMineFieldObjects.get(i).checkHarvest();
                numberCollect = lstCelestialMineFieldObjects.get(i).numbCollected;
                typeBuilding = lstCelestialMineFieldObjects.get(i).typeBuilding;
                lstCelestialMineFieldObjects.set(i, new CelestialMineFieldObject(lstCelestialMineFieldObjects.get(i).idMineField, -1));
                celestial.setCelestialMineField(gson.toJson(lstCelestialMineFieldObjects));
                if (celestial.updateMineField()) {
                    JsonArray bonus = new JsonArray();
                    if (typeBuilding == CfgCelestial.TYPE_GOLD_MINE)
                        bonus.addAll(GsonUtil.parseFromListLong(Bonus.view(Bonus.BONUS_GOLD, numberCollect)));
                    else if (typeBuilding == CfgCelestial.TYPE_GEM_MINE)
                        bonus.addAll(GsonUtil.parseFromListLong(Bonus.view(Bonus.BONUS_GEM, numberCollect)));
                    else if (typeBuilding == CfgCelestial.TYPE_DUST_MINE)
                        bonus.addAll(GsonUtil.parseFromListLong(Bonus.viewMaterial(MaterialType.MAGIC_DUST, numberCollect)));

                    List<Long> result = Bonus.receiveListItem(mUser, bonus, "dismantle_mine_field");
                    CommonVector.Builder builder = CommonVector.newBuilder();
                    builder.addALong(idMine).addAllALong(result);
                    addResponse(CELESTIAL_DISMANTLE_MINE_FIELD, builder.build());
                    mUser.getCache().set(KEY_DATA, celestial);
                    return;
                } else {
                    addErrResponse();
                    return;
                }
            }
        }
        if (!check) {
            addErrResponse(getLang(Lang.not_exist_mine_field));
            return;
        }


    }

    private void mineUpdate() {
        CommonVector.Builder builder = CommonVector.newBuilder();
        //
        List<CelestialMineFieldObject> lstMineField = getListMineFields();
        int numberPit = CfgCelestial.getInfoUpgradeTower(celestial.getTowerLevel()).limitPit;
        for (int i = 0; i < numberPit; i++) {
            lstMineField.get(i).checkHarvest();
            builder.addALong(lstMineField.get(i).idMineField).addALong(lstMineField.get(i).numbCollected).addALong(lstMineField.get(i).capacity);
        }
        //
        addResponse(CELESTIAL_MINE_UPDATE, builder.build());
    }

    private void getDaffodils() {
        CommonVector.Builder builder = CommonVector.newBuilder();
        long numberCollected = getDaffodilReceived();
        if (numberCollected <= 0) {
            addErrResponse(getLang(Lang.no_output_yet));
            return;
        }

        celestial.setCelestialNumbDaffodils(celestial.getCelestialNumbDaffodils() + (int) numberCollected);
        celestial.setNumbDaffodilsCollect(0);
        boolean isUpdate = celestial.update();
        if (isUpdate) {
            builder.addALong(numberCollected);
            addResponse(GET_DAFFODIL, builder.build());
        } else {
            addErrResponse();
        }
    }

    private void buildingUpgrade() {
        Pbmethod.CommonVector comm = CommonProto.parseCommonVector(requestData);
        int id = (int) comm.getALong(0);
        int typeBuilding = (int) comm.getALong(1);
        JsonArray bonus = new JsonArray();

        if (!validateTypeBuilding(typeBuilding)) {
            addErrResponse();
            return;
        }

        if (typeBuilding == CfgCelestial.TYPE_GEM_MINE || typeBuilding == CfgCelestial.TYPE_GOLD_MINE || typeBuilding == CfgCelestial.TYPE_DUST_MINE) {
            List<CelestialMineFieldObject> lstCelestialMineFieldObjects = getListMineFields();

            CelestialMineFieldObject celestialMineFieldObject = getMineFieldByIdAndType(id, typeBuilding);
            if (celestialMineFieldObject == null) {
                addErrResponse();
                return;
            }

            if (celestialMineFieldObject.levelMineField == CfgCelestial.config.upgradeMineField.size()) {
                addErrResponse(getLang(Lang.max_level));
                return;
            }

            CfgCelestial.UpgradeMineFieldObj upgradeMineFieldObj = CfgCelestial.getInfoUpgradeMineField(celestialMineFieldObject.levelMineField);
            if (mUser.getUser().getGold() < upgradeMineFieldObj.reqGold) {
                addErrResponse(getLang(Lang.err_not_enough_gold));
                return;
            }
            if (mUser.getResources().getMaterial(MaterialType.STONE_VOID).getNumber() < upgradeMineFieldObj.reqStoneOfVoid) {
                addErrResponse(getLang(Lang.not_enough_stone_of_void));
                return;
            }

            bonus.addAll(GsonUtil.parseFromListLong(Bonus.view(Bonus.BONUS_GOLD, -upgradeMineFieldObj.reqGold)));
            bonus.addAll(GsonUtil.parseFromListLong(Bonus.viewMaterial(MaterialType.STONE_VOID, -upgradeMineFieldObj.reqStoneOfVoid)));

            List<Long> result = Bonus.receiveListItem(mUser, bonus, "upgrade_mine_field");
            //
            for (int i = 0; i < lstCelestialMineFieldObjects.size(); i++) {
                if (lstCelestialMineFieldObjects.get(i).idMineField == id && lstCelestialMineFieldObjects.get(i).typeBuilding == typeBuilding) {
                    lstCelestialMineFieldObjects.get(i).levelMineField += 1;
                    if (typeBuilding == CfgCelestial.TYPE_GOLD_MINE)
                        lstCelestialMineFieldObjects.get(i).capacity = upgradeMineFieldObj.goldCapacity;
                    else if (typeBuilding == CfgCelestial.TYPE_GEM_MINE)
                        lstCelestialMineFieldObjects.get(i).capacity = upgradeMineFieldObj.gemCapacity;
                    else if (typeBuilding == CfgCelestial.TYPE_DUST_MINE)
                        lstCelestialMineFieldObjects.get(i).capacity = upgradeMineFieldObj.dustCapacity;
                    //
                    lstCelestialMineFieldObjects.get(i).checkHarvest();
                    lstCelestialMineFieldObjects.get(i).timeReceived = System.currentTimeMillis();
                    break;
                }
            }
            celestial.setCelestialMineField(gson.toJson(lstCelestialMineFieldObjects));
            //
            if (celestial.updateMineField()) {

                CommonVector.Builder builder = CommonVector.newBuilder();
                builder.addALong(id).addALong(typeBuilding).addALong(getMineFieldByIdAndType(id, typeBuilding).levelMineField);
                builder.addAllALong(result);
                addResponse(CELESTIAL_BUILDING_UPGRADE, builder.build());
                mUser.getCache().set(KEY_DATA, celestial);
                return;
            } else {
                addErrResponse();
                return;
            }
        } else {
            CelestialConstructionObject contructionObject = getContructiondById(id);
            List<CelestialConstructionObject> lstCelestialConstructionObjects = getListContructions();

            if (typeBuilding == CfgCelestial.TYPE_BUILDING_AGI || typeBuilding == CfgCelestial.TYPE_BUILDING_MILI) {
                CfgCelestial.UpgradeAgiAndMiliObj upgradeAgiAndMiliObj = CfgCelestial.getInfoUpgradeAgiMili(contructionObject.levelBuilding);

                if (contructionObject.levelBuilding == CfgCelestial.config.upgradeAgiAndMili.size()) {
                    addErrResponse(getLang(Lang.max_level));
                    return;
                }

                if (mUser.getUser().getGold() < upgradeAgiAndMiliObj.reqGold) {
                    addErrResponse(getLang(Lang.err_not_enough_gold));
                    return;
                }
                if (mUser.getResources().getMaterial(MaterialType.STONE_VOID).getNumber() < upgradeAgiAndMiliObj.reqStoneOfVoid) {
                    addErrResponse(getLang(Lang.not_enough_stone_of_void));
                    return;
                }

                //
                if (typeBuilding == CfgCelestial.TYPE_BUILDING_AGI) {
                    if (celestial.getTowerLevel() < upgradeAgiAndMiliObj.levelTowerToUpgradeAgi) {
                        addErrResponse(getLang(Lang.require_tower_level) + upgradeAgiAndMiliObj.levelTowerToUpgradeAgi);
                        return;
                    }
                } else if (typeBuilding == CfgCelestial.TYPE_BUILDING_MILI) {
                    if (celestial.getTowerLevel() < upgradeAgiAndMiliObj.levelTowerToUpgradeMili) {
                        addErrResponse(getLang(Lang.require_tower_level) + upgradeAgiAndMiliObj.levelTowerToUpgradeMili);
                        return;
                    }
                }

                bonus.addAll(GsonUtil.parseFromListLong(Bonus.view(Bonus.BONUS_GOLD, -upgradeAgiAndMiliObj.reqGold)));
                bonus.addAll(GsonUtil.parseFromListLong(Bonus.viewMaterial(MaterialType.STONE_VOID, -upgradeAgiAndMiliObj.reqStoneOfVoid)));

            } else if (typeBuilding == CfgCelestial.TYPE_BUILDING_DAFFODIL) {
                CelestialConstructionObject daffodilBuilding = getContructiondByType(CfgCelestial.TYPE_BUILDING_DAFFODIL);
                CfgCelestial.UpgradeDaffodilObj daffodilObj = CfgCelestial.getInfoUpgradeDaffodil(contructionObject.levelBuilding);

                if (contructionObject.levelBuilding == CfgCelestial.config.upgradeDaffodil.size()) {
                    addErrResponse(getLang(Lang.max_level));
                    return;
                }

                if (celestial.getTowerLevel() < daffodilObj.reqTowerLvl) {
                    addErrResponse(getLang(Lang.require_tower_level) + " " + daffodilObj.reqTowerLvl);
                    return;
                }
                if (mUser.getUser().getGold() < daffodilObj.reqGold) {
                    addErrResponse(getLang(Lang.err_not_enough_gold));
                    return;
                }
                if (mUser.getResources().getMaterial(MaterialType.STONE_VOID).getNumber() < daffodilObj.reqStoneOfVoid) {
                    addErrResponse(getLang(Lang.not_enough_stone_of_void));
                    return;
                }

//                    celestial.setCelestialContruction(setLvlTech(typeBuilding, typeTech, levelTech + 1));
                //
                bonus.addAll(GsonUtil.parseFromListLong(Bonus.view(Bonus.BONUS_GOLD, -daffodilObj.reqGold)));
                bonus.addAll(GsonUtil.parseFromListLong(Bonus.viewMaterial(MaterialType.STONE_VOID, -daffodilObj.reqStoneOfVoid)));

            }

            List<Long> result = Bonus.receiveListItem(mUser, bonus, "upgrade_daffodil_build");
            //
            getDaffodilReceived();
            lstCelestialConstructionObjects.forEach(celestialConstructionObject -> {
                if (celestialConstructionObject.idBuilding == id) {
                    celestialConstructionObject.levelBuilding += 1;
                }
            });
            celestial.setCelestialConstruction(gson.toJson(lstCelestialConstructionObjects));
            //
            if (celestial.updateContruction()) {

                CommonVector.Builder builder = CommonVector.newBuilder();
                builder.addALong(id).addALong(typeBuilding).addALong(getContructiondById(id).levelBuilding);
                builder.addAllALong(result);
                addResponse(CELESTIAL_BUILDING_UPGRADE, builder.build());
                mUser.getCache().set(KEY_DATA, celestial);
                return;
            } else {
                addErrResponse();
                return;
            }
        }
    }

    private void techUpgrade() {
        Pbmethod.CommonVector comm = CommonProto.parseCommonVector(requestData);
        int typeBuilding = (int) comm.getALong(0);
        int typeTech = (int) comm.getALong(1);
        int levelTech = getLvlTech(typeBuilding, typeTech);
        JsonArray bonus = new JsonArray();
        CfgCelestial.UpgradeTechnologyObj technologyObj = CfgCelestial.getInfoUpgradeTechnology(levelTech);

        if (typeBuilding == CfgCelestial.TYPE_BUILDING_AGI) {
            CelestialConstructionObject agiBuilding = getContructiondByType(typeBuilding);
            if (agiBuilding == null) {
                addErrResponse();
                return;
            } else if (technologyObj == null) {
                addErrResponse();
                return;
            }

            if (typeTech == CfgCelestial.TYPE_TECH_HARVEST) {
                if (levelTech == CfgCelestial.config.upgradeTechnology.size()) {
                    addErrResponse(getLang(Lang.max_level));
                    return;
                }

                if (agiBuilding.levelBuilding < technologyObj.reqTechBuildingLvl) {
                    addErrResponse(getLang(Lang.require_tech_level) + " " + technologyObj.reqTechBuildingLvl);
                    return;
                }
                if (mUser.getUser().getGold() < technologyObj.reqGold) {
                    addErrResponse(getLang(Lang.err_not_enough_gold));
                    return;
                }
                if (mUser.getResources().getMaterial(MaterialType.STONE_VOID).getNumber() < technologyObj.reqStoneOfVoid) {
                    addErrResponse(getLang(Lang.not_enough_stone_of_void));
                    return;
                }

                celestial.setCelestialConstruction(setLvlTech(typeBuilding, typeTech, levelTech + 1));
                // increase output mine field
                List<CelestialMineFieldObject> lstCelestialMineFieldObjects = getListMineFields();
                for (int i = 0; i < lstCelestialMineFieldObjects.size(); i++) {
                    if (lstCelestialMineFieldObjects.get(i).typeBuilding == CfgCelestial.TYPE_GOLD_MINE || lstCelestialMineFieldObjects.get(i).typeBuilding == CfgCelestial.TYPE_DUST_MINE) {
                        lstCelestialMineFieldObjects.get(i).checkHarvest();
                        lstCelestialMineFieldObjects.get(i).timeReceived = System.currentTimeMillis();
                        lstCelestialMineFieldObjects.get(i).outputIncrease = technologyObj.outputIncrease;
                    }
                }
                celestial.setCelestialMineField(gson.toJson(lstCelestialMineFieldObjects));
                //
                bonus.addAll(GsonUtil.parseFromListLong(Bonus.view(Bonus.BONUS_GOLD, -technologyObj.reqGold)));
                bonus.addAll(GsonUtil.parseFromListLong(Bonus.viewMaterial(MaterialType.STONE_VOID, -technologyObj.reqStoneOfVoid)));
            }
        } else if (typeBuilding == CfgCelestial.TYPE_BUILDING_MILI) {
            CelestialConstructionObject miliBuilding = getContructiondByType(CfgCelestial.TYPE_BUILDING_MILI);

            if (levelTech == CfgCelestial.config.upgradeTechnology.size()) {
                addErrResponse(getLang(Lang.max_level));
                return;
            }

            if (miliBuilding.levelBuilding < technologyObj.reqTechBuildingLvl) {
                addErrResponse(getLang(Lang.require_tech_level) + " " + technologyObj.reqTechBuildingLvl);
                return;
            }
            if (mUser.getUser().getGold() < technologyObj.reqGold) {
                addErrResponse(getLang(Lang.err_not_enough_gold));
                return;
            }
            if (mUser.getResources().getMaterial(MaterialType.STONE_VOID).getNumber() < technologyObj.reqStoneOfVoid) {
                addErrResponse(getLang(Lang.not_enough_stone_of_void));
                return;
            }
            //
            celestial.setCelestialConstruction(setLvlTech(typeBuilding, typeTech, levelTech + 1));
            //
            bonus.addAll(GsonUtil.parseFromListLong(Bonus.view(Bonus.BONUS_GOLD, -technologyObj.reqGold)));
            bonus.addAll(GsonUtil.parseFromListLong(Bonus.viewMaterial(MaterialType.STONE_VOID, -technologyObj.reqStoneOfVoid)));
        }

        List<Long> result = Bonus.receiveListItem(mUser, bonus, "upgrade_tech_" + typeTech);
        // return result
        if (celestial.update()) {
            CommonVector.Builder builder = CommonVector.newBuilder();
            builder.addALong(typeBuilding).addALong(typeTech).addALong(getLvlTech(typeBuilding, typeTech)).addAllALong(result);
            addResponse(CELESTIAL_TECH_UPGRADE, builder.build());
            mUser.getCache().set(KEY_DATA, celestial);
        } else {
            addErrResponse();
        }
    }

    private void getMineField() {
        Pbmethod.CommonVector comm = CommonProto.parseCommonVector(requestData);
        int idMine = (int) comm.getALong(0);
        int typeBuilding = (int) comm.getALong(1);
        JsonArray bonus = new JsonArray();

        if (!validateTypeBuilding(typeBuilding)) {
            addErrResponse();
            return;
        }

        /**
         * TODO lấy tỉ lệ thưởng mỏ tài nguyên
         */
        int outputIncrease = 0;
        CelestialConstructionObject agiBuilding = getContructiondByType(CfgCelestial.TYPE_BUILDING_AGI);
        if (agiBuilding != null && agiBuilding.levelBuilding > 0) {
            int lvlTechHarvest = getLvlTech(CfgCelestial.TYPE_BUILDING_AGI, CfgCelestial.TYPE_TECH_HARVEST);
            outputIncrease = CfgCelestial.getInfoUpgradeTechnology(lvlTechHarvest - 1).outputIncrease;
        }

        List<CelestialMineFieldObject> lstCelestialMineFieldObjects = getListMineFields();
        for (int i = 0; i < lstCelestialMineFieldObjects.size(); i++) {
            CelestialMineFieldObject celestialMineFieldObject = lstCelestialMineFieldObjects.get(i);
            if (celestialMineFieldObject.typeBuilding == typeBuilding && celestialMineFieldObject.idMineField == idMine) {
                celestialMineFieldObject.checkHarvest();
                if (celestialMineFieldObject.numbCollected <= 0) {
                    addErrResponse(getLang(Lang.no_output_yet));
                    return;
                }

                if (typeBuilding == CfgCelestial.TYPE_GOLD_MINE) {
                    bonus.addAll(GsonUtil.parseFromListLong(Bonus.view(Bonus.BONUS_GOLD, celestialMineFieldObject.numbCollected)));
                    if (outputIncrease > 0) {
                        bonus.addAll(GsonUtil.parseFromListLong(Bonus.view(Bonus.BONUS_GOLD, (celestialMineFieldObject.numbCollected * outputIncrease / 100))));
                    }
                } else if (typeBuilding == CfgCelestial.TYPE_GEM_MINE) {
                    bonus.addAll(GsonUtil.parseFromListLong(Bonus.view(Bonus.BONUS_GEM, celestialMineFieldObject.numbCollected)));
                } else if (typeBuilding == CfgCelestial.TYPE_DUST_MINE) {
                    bonus.addAll(GsonUtil.parseFromListLong(Bonus.viewMaterial(MaterialType.MAGIC_DUST, celestialMineFieldObject.numbCollected)));
                    if (outputIncrease > 0)
                        bonus.addAll(GsonUtil.parseFromListLong(Bonus.viewMaterial(MaterialType.MAGIC_DUST, (celestialMineFieldObject.numbCollected * outputIncrease / 100))));
                }
                celestialMineFieldObject.numbCollected = 0;
                celestialMineFieldObject.timeReceived = System.currentTimeMillis();
                break;
            }
        }

        celestial.setCelestialMineField(gson.toJson(lstCelestialMineFieldObjects));
        if (celestial.updateMineField()) {
            List<Long> result = Bonus.receiveListItem(mUser, bonus, "get_mine_field");
            CommonVector.Builder builder = CommonVector.newBuilder();
            builder.addAllALong(result);
            addResponse(CELESTIAL_GET_MINE_FIELD, builder.build());
            mUser.getCache().set(KEY_DATA, celestial);
        } else addErrResponse();
    }

    private void islandStatus() {
        ListCommonVector.Builder builder = ListCommonVector.newBuilder();
        List<CelestialIslandObject> lstIsland = getListIsland();
        List<Long> creepInfo = new ArrayList<>();

        builder.addAVector(CommonVector.newBuilder().addALong(getCurrDaffodil()).addALong(getTimeCountdown()));

        //
        for (int i = 0; i < lstIsland.size(); i++) {
            CelestialIslandObject island = lstIsland.get(i);
            //
            if (island.typeIsland != CfgCelestial.TYPE_ISLAND_BOSS) {
                creepInfo.clear();
                int totalHp = 0;
                for (int j = 0; j < island.idBoss.size(); j++) {
                    creepInfo.add((long) island.idBoss.get(j));
                    creepInfo.add((long) island.levelBoss.get(j));
                    creepInfo.add(island.currHp.get(j));
                    creepInfo.add(island.hp.get(j));
                    totalHp += island.currHp.get(j);
                }
                //
                if (totalHp == 0 && island.enableAttack == 1) {
                    island.enableAttack = 0;
                }
                builder.addAVector(CommonVector.newBuilder().addALong(island.idIsland).addALong(island.enableAttack).addALong(CfgCelestial.getCountDownRefresh()).addAllALong(creepInfo).addAllALong(CfgCelestial.getBonusKillEnemy(celestial.towerLevel, 1)));
            }
        }

        addResponse(CELESTIAL_ISLAND_STATUS, builder.build());
    }

    private void bossStatus() {
        CommonVector.Builder builder = CommonVector.newBuilder();
        List<CelestialIslandObject> lstIsland = getListIsland();
        List<Long> bossInfo = new ArrayList<>();

        for (int i = 0; i < lstIsland.size(); i++) {
            CelestialIslandObject island = lstIsland.get(i);
            //
            if (island.typeIsland == CfgCelestial.TYPE_ISLAND_BOSS) {
                for (int j = 0; j < island.idBoss.size(); j++) {
                    if (island.idBoss.get(j) != 0) {
                        bossInfo.add((long) island.idBoss.get(j));
                        bossInfo.add((long) island.levelBoss.get(j));
                        bossInfo.add((long) island.currHp.get(j));
                        bossInfo.add((long) island.hp.get(j));
                    }

                }
                builder.addALong(island.idIsland).addALong(island.enableAttack).addALong(CfgCelestial.getCountDownRefresh()).addAllALong(bossInfo).addALong(island.currAssast).addALong(island.maxAssast);
                break;
            }
        }

        addResponse(CELESTIAL_BOSS_STATUS, builder.build());
    }

    private void celestialAttack() {
        Pbmethod.CommonVector comm = CommonProto.parseCommonVector(requestData);
        int islandId = (int) comm.getALong(0);
        int typeIsland = 1;
        CelestialIslandObject objIsland = getIslandById(islandId);
        typeIsland = objIsland.typeIsland;
        List<CelestialIslandObject> lstIsland = getListIsland();
        List<Long> bonus = new ArrayList<>();

        if (objIsland != null) {
            if (objIsland.enableAttack == 0) {
                addErrResponse(getLang(Lang.island_destroyed));
                return;
            }

            if (getCurrDaffodil() <= 0) {
                addErrResponse(getLang(Lang.err_number_attack));
                return;
            }

            List<Long> heroIds = comm.getALongList().subList(1, comm.getALongCount());

            if (heroIds.size() != BattleConfig.TEAM_INPUT) {
                addErrResponse(getLang(Lang.select_one_hero));
                return;
            }

            BattleTeam myTeam = BattleTeam.getInstance(mUser, heroIds);

            //prepare battle
            for (HeroInfoEntity heroInfo : myTeam.getAHero()) {
                if (heroInfo != null) {
                    int lvlTechAtk = getLvlTech(CfgCelestial.TYPE_BUILDING_MILI, CfgCelestial.TYPE_TECH_ATK);
                    int lvlTechHp = getLvlTech(CfgCelestial.TYPE_BUILDING_MILI, CfgCelestial.TYPE_TECH_HP);
                    if (lvlTechAtk > 0) {
                        long currAtk = heroInfo.point.getAttack();
                        heroInfo.point.set(Point.ATTACK, (currAtk + (currAtk * CfgCelestial.getInfoUpgradeTechnology(lvlTechAtk).attackOrHpIncrease / 100)));
                    }
                    if (lvlTechHp > 0) {
                        long currHp = heroInfo.point.getHP();
                        heroInfo.point.set(Point.HP, (currHp + (currHp * CfgCelestial.getInfoUpgradeTechnology(lvlTechHp).attackOrHpIncrease / 100)));
                    }
                }
            }
            //
            ResMonsterEntity[] teamDef = getAMonster(islandId);
            //
            BattleResultEntity battleResult = BattleUtil.battle(myTeam.getAHero(), myTeam.getAPet(), teamDef, new UserPetEntity[]{});

            String title = Lang.getTitle("title_celestial");

            Pbmethod.PbListBattleResult.Builder battleBuilder = battleResult.toProto(mUser.getUser(), title);

            boolean isWin = checkWinIsland(lstIsland, islandId, battleResult);

            if (isWin) {
                //set currHp Boss Creep
                for (CelestialIslandObject island : lstIsland) {
                    if (island.idIsland == islandId) {
                        for (int j = 0; j < island.currHp.size(); j++) {
                            island.currHp.set(j, 0L);
                            island.enableAttack = 0;
                        }
                    }
                }

                celestial.setCelestialIsland(gson.toJson(lstIsland));
                //
                celestial.setCelestialNumbDaffodils(celestial.getCelestialNumbDaffodils() - 1);
                // quest 2
                CfgDailyQuest.upgradeQuest2Number(mUser, user, Quest2Type.CELESTIAL_ATTACK, 1);
                if (checkRefreshDaffodil(1)) {
                    celestial.setTimeDaffodilRefresh(System.currentTimeMillis());
                }
                //

                if (typeIsland == CfgCelestial.TYPE_ISLAND_SMALL)
                    bonus.addAll(CfgCelestial.getBonusKillEnemy(celestial.towerLevel, 1));
                else
                    bonus.addAll(CfgCelestial.getBonusKillBoss(celestial.towerLevel));

            } else {
                // set currHp Boss Creep
                List<HeroBattleEntity> teamCreep = battleResult.getMode().getDefTeam();
                for (CelestialIslandObject island : lstIsland) {
                    if (island.idIsland == islandId) {
                        for (int j = 0; j < island.currHp.size(); j++) {
                            float percentHp = teamCreep.get(j).point.percentHp();
                            long newHp = (long) (percentHp / 100 * island.hp.get(j));
                            island.currHp.set(j, newHp);
                        }
                    }
                }

                celestial.setCelestialIsland(gson.toJson(lstIsland));
                //
                celestial.setCelestialNumbDaffodils(celestial.getCelestialNumbDaffodils() - 1);
                if (checkRefreshDaffodil(1)) {
                    celestial.setTimeDaffodilRefresh(System.currentTimeMillis());
                }
                //
                if (typeIsland == CfgCelestial.TYPE_ISLAND_BOSS) {
                    bonus.addAll(CfgCelestial.getBonusAtkBoss(celestial.towerLevel, 1));
                }
            }

            if (bonus.size() > 0) {
                List<Long> result = Bonus.receiveListItem(mUser, "celestial_atk", bonus);
                if (result.isEmpty()) {
                    addErrResponse();
                    return;
                }
                battleBuilder.addAllABonus(result);
            }

            if (celestial.update()) {
                addResponse(CELESTIAL_ATTACK, battleBuilder.build());
                if (isWin && typeIsland == CfgCelestial.TYPE_ISLAND_BOSS) {
                    EventMonitor.getInstance().addDropItem(user.getId(), EventType.CELESTIAL_KILL_ISLAND);
                    for (HeroInfoEntity hero : myTeam.getAHero()) {
                        if (hero != null) {
                            CfgHeroExpert.checkUpdate(ExpertQuestType.WIN_CELESTIAL, mUser, hero.heroId, 1);
                        }
                    }
                }
            } else {
                addErrResponse();
                return;
            }
        }
    }

    private void celestialAutoAttack() {
        Pbmethod.CommonVector comm = CommonProto.parseCommonVector(requestData);
        int islandId = (int) comm.getALong(0);
        int numbAtk = (int) comm.getALong(1);
        //
        int typeIsland = 1;
        CelestialIslandObject objIsland = getIslandById(islandId);
        typeIsland = objIsland.typeIsland;
        List<CelestialIslandObject> lstIsland = getListIsland();
        List<Long> bonus = new ArrayList<>();
        int numbLoseBoss = 0;

        List<Long> heroIds = new ArrayList<>();
        for (int i = 2; i < comm.getALongList().size(); i++) {
            heroIds.add(comm.getALong(i));
        }

        if (numbAtk < 1) numbAtk = 1;

        if (objIsland.enableAttack == 0) {
            addErrResponse(getLang(Lang.island_destroyed));
            return;
        }

        if (getCurrDaffodil() < numbAtk) {
            addErrResponse(getLang(Lang.err_number_attack));
            return;
        }

        if (heroIds.size() != BattleConfig.TEAM_INPUT) {
            addErrResponse(getLang(Lang.select_one_hero));
            return;
        }

        BattleTeam myTeam = BattleTeam.getInstance(mUser, heroIds);

        //prepare battle
        for (HeroInfoEntity heroInfo : myTeam.getAHero()) {
            if (heroInfo != null) {
                int lvlTechAtk = getLvlTech(CfgCelestial.TYPE_BUILDING_MILI, CfgCelestial.TYPE_TECH_ATK);
                int lvlTechHp = getLvlTech(CfgCelestial.TYPE_BUILDING_MILI, CfgCelestial.TYPE_TECH_HP);
                if (lvlTechAtk > 1) {
                    long currAtk = heroInfo.point.getAttack();
                    heroInfo.point.set(Point.ATTACK, (currAtk + (currAtk * CfgCelestial.getInfoUpgradeTechnology(lvlTechAtk).attackOrHpIncrease / 100)));
                }
                if (lvlTechHp > 1) {
                    long currHp = heroInfo.point.getHP();
                    heroInfo.point.set(Point.HP, (currHp + (currHp * CfgCelestial.getInfoUpgradeTechnology(lvlTechHp).attackOrHpIncrease / 100)));
                }
            }
        }
        //
        boolean finalWin = false;
        for (int i = 0; i < numbAtk; i++) {
            BattleResultEntity battleResult = BattleUtil.battle(myTeam.getAHero(), myTeam.getAPet(), getAMonster(islandId), new UserPetEntity[]{});

            boolean isWin = checkWinIsland(lstIsland, islandId, battleResult);

            if (isWin) {
                finalWin = true;
                //set currHp Boss Creep
                for (CelestialIslandObject island : lstIsland) {
                    if (island.idIsland == islandId) {
                        for (int j = 0; j < island.currHp.size(); j++) {
                            island.currHp.set(j, 0L);
                            island.enableAttack = 0;
                        }
                        break;
                    }
                }

                celestial.setCelestialIsland(gson.toJson(lstIsland));
                celestial.setCelestialNumbDaffodils(celestial.getCelestialNumbDaffodils() - 1);
                // quest 2
                CfgDailyQuest.upgradeQuest2Number(mUser, user, Quest2Type.CELESTIAL_ATTACK, 1);
                //
                if (typeIsland == CfgCelestial.TYPE_ISLAND_SMALL)
                    bonus.addAll(CfgCelestial.getBonusKillEnemy(celestial.towerLevel, 1));
                else
                    bonus.addAll(CfgCelestial.getBonusKillBoss(celestial.towerLevel));
                break;
            } else {
                //set currHp Boss Creep
                List<HeroBattleEntity> teamCreep = battleResult.getMode().getDefTeam();
                for (CelestialIslandObject island : lstIsland) {
                    if (island.idIsland == islandId) {
                        for (int j = 0; j < island.currHp.size(); j++) {
                            float percentHp = teamCreep.get(j).point.percentHp();
                            long newHp = (long) (percentHp / 100 * island.hp.get(j));
                            island.currHp.set(j, newHp);
                        }
                        break;
                    }
                }

                celestial.setCelestialIsland(gson.toJson(lstIsland));
                celestial.setCelestialNumbDaffodils(celestial.getCelestialNumbDaffodils() - 1);
                //
                if (typeIsland == CfgCelestial.TYPE_ISLAND_BOSS) {
                    numbLoseBoss += 1;
                }
            }
        }

        if (numbLoseBoss > 0) {
            bonus.addAll(CfgCelestial.getBonusAtkBoss(celestial.towerLevel, numbLoseBoss));
        }

        List<Long> result = new ArrayList<>();
        if (bonus.size() > 0) {
            result = Bonus.receiveListItem(mUser, "celestial_auto_atk", bonus);
            if (result.isEmpty()) {
                addErrResponse();
                return;
            }
        }

        if (checkRefreshDaffodil(numbAtk)) {
            celestial.setTimeDaffodilRefresh(System.currentTimeMillis());
        }

        if (celestial.update()) {
            result.add(0, (long) islandId);
            addResponse(CommonProto.getCommonVectorProto(result));
            if (finalWin) {
                EventMonitor.getInstance().addDropItem(user.getId(), EventType.CELESTIAL_KILL_ISLAND);
                if (objIsland.typeIsland == CfgCelestial.TYPE_ISLAND_BOSS) {
                    for (HeroInfoEntity hero : myTeam.getAHero()) {
                        if (hero != null) {
                            CfgHeroExpert.checkUpdate(ExpertQuestType.WIN_CELESTIAL, mUser, hero.heroId, 1);
                        }
                    }
                }
            }
            islandStatus();
        } else {
            addErrResponse();
            return;
        }

    }

    private void celestialSmash() {

        if (getCurrDaffodil() <= 0) {
            addErrResponse(getLang(Lang.err_number_attack));
            return;
        }

        Pbmethod.CommonVector comm = CommonProto.parseCommonVector(requestData);
        List<CelestialIslandObject> lstIsland = getListIsland();
        List<Long> bonus = new ArrayList<>();
        //

        List<Long> heroIds = comm.getALongList();
        if (heroIds.size() != BattleConfig.TEAM_INPUT) {
            addErrResponse(getLang(Lang.select_one_hero));
            return;
        }

        BattleTeam myTeam = BattleTeam.getInstance(mUser, heroIds);

        //prepare battle
        for (HeroInfoEntity heroInfo : myTeam.getAHero()) {
            if (heroInfo != null) {
                int lvlTechAtk = getLvlTech(CfgCelestial.TYPE_BUILDING_MILI, CfgCelestial.TYPE_TECH_ATK);
                int lvlTechHp = getLvlTech(CfgCelestial.TYPE_BUILDING_MILI, CfgCelestial.TYPE_TECH_HP);
                if (lvlTechAtk > 0) {
                    long currAtk = heroInfo.point.getAttack();
                    heroInfo.point.set(Point.ATTACK, (currAtk + (currAtk * CfgCelestial.getInfoUpgradeTechnology(lvlTechAtk).attackOrHpIncrease / 100)));
                }
                if (lvlTechHp > 0) {
                    long currHp = heroInfo.point.getHP();
                    heroInfo.point.set(Point.HP, (currHp + (currHp * CfgCelestial.getInfoUpgradeTechnology(lvlTechHp).attackOrHpIncrease / 100)));
                }
            }
        }
        //
        int numbWin = 0;
        int numbAtk = 0;
        int posCeles = celestial.getCelestialNumbDaffodils();
        for (int i = 0; i < lstIsland.size(); i++) {
            if (celestial.getCelestialNumbDaffodils() <= 0)
                break;

            CelestialIslandObject objIsland = lstIsland.get(i);
            if (objIsland.enableAttack == 1 && objIsland.typeIsland == CfgCelestial.TYPE_ISLAND_SMALL) {
                for (int j = 0; j < celestial.getCelestialNumbDaffodils(); j++) {
                    numbAtk++;
                    celestial.setCelestialNumbDaffodils(celestial.getCelestialNumbDaffodils() - 1);
                    try {
                        BattleResultEntity battleResult = BattleUtil.battle(myTeam.getAHero(), myTeam.getAPet(), getAMonster(objIsland.idIsland), new UserPetEntity[]{});
                        if (battleResult.isWin()) {
                            //set currHp Boss Creep
                            for (int k = 0; k < objIsland.currHp.size(); k++) {
                                objIsland.currHp.set(k, 0L);
                            }
                            objIsland.enableAttack = 0;
                            celestial.setCelestialIsland(gson.toJson(lstIsland));
                            numbWin++;
                            break;
                        } else {
                            //set currHp Boss Creep
                            List<HeroBattleEntity> teamCreep = battleResult.getMode().getDefTeam();
                            for (int k = 0; k < teamCreep.size(); k++) {
                                objIsland.currHp.set(k, (long) (teamCreep.get(k).point.percentHp() / 100 * objIsland.hp.get(k)));
                            }
                            celestial.setCelestialIsland(gson.toJson(lstIsland));
                        }
                    } catch (Exception ex) {
                        Logs.error(ex);
                        numbAtk--;
                        celestial.setCelestialNumbDaffodils(celestial.getCelestialNumbDaffodils() + 1);
                    }
                }

            }
        }
        // quest2
        CfgDailyQuest.upgradeQuest2Number(mUser, user, Quest2Type.CELESTIAL_ATTACK, posCeles - celestial.getCelestialNumbDaffodils());
        if (numbWin > 0) {
            bonus.addAll(CfgCelestial.getBonusKillEnemy(celestial.towerLevel, numbWin));
        }
        //
        List<Long> result = new ArrayList<>();
        if (bonus.size() > 0) {
            result = Bonus.receiveListItem(mUser, "celestial_auto_atk", bonus);
            if (result.isEmpty()) {
                addErrResponse();
                return;
            }
        }

        if (checkRefreshDaffodil(numbAtk)) {
            celestial.setTimeDaffodilRefresh(System.currentTimeMillis());
        }

        if (celestial.update()) {
            addResponse(CELESTIAL_SMASH, CommonProto.getCommonVectorProto(result));
            for (int i = 0; i < numbWin; i++) {
                EventMonitor.getInstance().addDropItem(user.getId(), EventType.CELESTIAL_KILL_ISLAND);
            }
            islandStatus();
        } else {
            addErrResponse();
            return;
        }

    }

    private void celestialBuyDaffodil() {
        CommonVector.Builder builder = CommonVector.newBuilder();

        if (celestial.timesBuyDaffodil <= 0) {
            addErrResponse(getLang(Lang.not_enough_times_buy));
            return;
        }

        int feeBuy = CfgCelestial.config.feeBuyDaffodil + (CfgCelestial.config.limitBuyDaffodil - celestial.timesBuyDaffodil) * CfgCelestial.config.feeBuyDaffodil;
        if (user.getGem() < feeBuy) {
            addErrResponse(getLang(Lang.err_not_enough_gem));
            return;
        }

        celestial.timesBuyDaffodil--;
        celestial.setCelestialNumbDaffodils(celestial.getCelestialNumbDaffodils() + 5);
        builder.addAllALong(Bonus.receiveListItem(mUser, "buy_daffodil", Bonus.view(Bonus.BONUS_GEM, -feeBuy)));

        boolean isUpdate = celestial.update();
        if (isUpdate) {
            addResponse(CELESTIAL_BUY_DAFFODIL, builder.build());
            EventMonitor.getInstance().addDropItem(user.getId(), EventType.CELESTIAL_BUY_DAFFODIL);
            status();
        } else {
            addErrResponse();
        }

    }

    private void celestialUseAssist() {
        Pbmethod.CommonVector comm = CommonProto.parseCommonVector(requestData);
        int idFriend = (int) comm.getALong(0);
        CelestialIslandObject objIsland = null;
        List<CelestialIslandObject> lstIsland = getListIsland();
        List<Long> bonus = new ArrayList<>();

        for (int i = 0; i < lstIsland.size(); i++) {
            if (lstIsland.get(i).typeIsland == CfgCelestial.TYPE_ISLAND_BOSS) {
                objIsland = lstIsland.get(i);
                break;
            }
        }
        //
        if (objIsland != null) {
            if (objIsland.enableAttack == 0) {
                addErrResponse(getLang(Lang.island_destroyed));
                return;
            }

            if (getCurrDaffodil() <= 0 || objIsland.currAssast == 0) {
                addErrResponse(getLang(Lang.err_number_attack));
                return;
            }

            BattleTeam battleTeam = getBattleTeam(idFriend);
            if (battleTeam == null) {
                addErrResponse(getLang(Lang.user_team_not_found));
                return;
            }

            objIsland.currAssast -= 1;
            //
            ResMonsterEntity[] teamDef = getAMonster(objIsland.idIsland);
            //
            BattleResultEntity battleResult = BattleUtil.battle(battleTeam.getAHero(), battleTeam.getAPet(), teamDef, new UserPetEntity[]{});

            String title = Lang.getTitle("title_celestial_help");
            Pbmethod.PbListBattleResult.Builder battleBuilder = battleResult.toProto(mUser.getUser(), title);

            if (battleResult.isWin()) {
                //set currHp Boss Creep
                for (CelestialIslandObject island : lstIsland) {
                    if (island.idIsland == objIsland.idIsland) {
                        for (int j = 0; j < island.currHp.size(); j++) {
                            island.currHp.set(j, 0L);
                            island.enableAttack = 0;
                        }
                    }
                }

                celestial.setCelestialIsland(gson.toJson(lstIsland));
                //
                celestial.setCelestialNumbDaffodils(celestial.getCelestialNumbDaffodils() - 1);
                //
                bonus.addAll(CfgCelestial.getBonusKillBoss(celestial.towerLevel));
            } else {
                //set currHp Boss Creep
                List<HeroBattleEntity> teamCreep = battleResult.getMode().getDefTeam();
                for (CelestialIslandObject island : lstIsland) {
                    if (island.idIsland == objIsland.idIsland) {
                        for (int j = 0; j < island.currHp.size(); j++) {
                            island.currHp.set(j, (long) (teamCreep.get(j).point.percentHp() / 100 * island.hp.get(j)));

                        }
                    }
                }

                celestial.setCelestialIsland(gson.toJson(lstIsland));
                //
                celestial.setCelestialNumbDaffodils(celestial.getCelestialNumbDaffodils() - 1);
                //
                bonus.addAll(CfgCelestial.getBonusAtkBoss(celestial.towerLevel, 1));
            }

            if (bonus.size() > 0) {
                List<Long> result = Bonus.receiveListItem(mUser, "use_assist", bonus);
                if (result.isEmpty()) {
                    addErrResponse();
                    return;
                }
                battleBuilder.addAllABonus(result);
            }

            if (checkRefreshDaffodil(1)) {
                celestial.setTimeDaffodilRefresh(System.currentTimeMillis());
            }

            if (celestial.update()) {
                addResponse(CELESTIAL_USE_ASSIST, battleBuilder.build());
            } else {
                addErrResponse();
                return;
            }
        }

    }
    //endregion

    //region Logic
    private BattleTeam getBattleTeam(int userId) {
        BattleTeam team = UserTeam.getBattleTeam(userId, TeamType.ARENA_CRYSTAL_DEF);
        if (team == null) team = UserTeam.getBattleTeam(userId, TeamType.CAMPAIGN);
        return team;
    }

    boolean checkWinIsland(List<CelestialIslandObject> lstIsland, int islandId, BattleResultEntity battleResult) {
        if (battleResult.isWin()) return true;

        List<HeroBattleEntity> teamCreep = battleResult.getMode().getDefTeam();
        for (CelestialIslandObject island : lstIsland) {
            if (island.idIsland == islandId) {
                long totalIslandHp = 0;
                for (int j = 0; j < island.currHp.size(); j++) {
                    Point point = teamCreep.get(j).point;
                    float percentHp = point.percentHp();
                    long newHp = (long) (percentHp / 100 * island.hp.get(j));
                    totalIslandHp += newHp;
                }
                if (totalIslandHp == 0) { // TODO lỗi gì đó ở đây : không thắng mà máu toàn 000000
                    return true;
                }
            }
        }
        return false;
    }

    UserCelestialEntity getUserCelestial() {
        UserCelestialEntity celestial = (UserCelestialEntity) mUser.getCache().get(KEY_DATA);
        if (celestial == null) {
            celestial = dbGetUserCelestial();
            if (celestial == null) {
                addErrResponse();
                return null;
            }
            mUser.getCache().set(KEY_DATA, celestial);
        }
        if (celestial != null) {
            if (celestial.checkRefresh()) {
                refreshIsland(celestial);
            }

            if (celestial.checkRefreshBuyDaffodil()) {
                celestial.timeRefreshBuyDaffodil = System.currentTimeMillis();
                celestial.timesBuyDaffodil = CfgCelestial.config.limitBuyDaffodil;
                boolean isOk = celestial.update();
                if (!isOk) {
                    addErrResponse();
                    return null;
                }
            }
        }
        return celestial;
    }

    private void refreshIsland(UserCelestialEntity celestial) {
        List<CelestialIslandObject> lstIsland = new ArrayList<>();

        int indexDataCfg = CfgCelestial.getIndexData(celestial.towerLevel);
        int numberIsland = CfgCelestial.getNumberIsland(celestial.towerLevel);
        numberIsland++;// them dao boss
        for (int i = 0; i < numberIsland; i++) {
            CelestialIslandObject obj = new CelestialIslandObject();
            obj.idIsland = i;
            if (i == 0) {
                obj.typeIsland = CfgCelestial.TYPE_ISLAND_BOSS;
                obj.idBoss.addAll(CfgCelestial.getBossId(celestial.towerLevel));

                for (int j = 0; j < obj.idBoss.size(); j++) {
                    if (obj.idBoss.get(j) != 0) {
                        obj.levelBoss.add(CfgCelestial.getEnemyBossLvl(indexDataCfg));
                        //
                        ResMonsterEntity resMonsterEntity = ResMonster.getMonster(obj.idBoss.get(j));
                        if (resMonsterEntity != null) {
                            resMonsterEntity.get(MonsterType.ISLAND_BOSS, celestial.towerLevel);
                            resMonsterEntity.setLevelShow(CfgCelestial.getEnemyBossLvl(indexDataCfg));
                            obj.currHp.add(resMonsterEntity.getPoint().get(Point.HP));
                            obj.hp.add(resMonsterEntity.getPoint().get(Point.HP));
                        } else {
                            addErrResponse();
                            return;
                        }
                    } else {
                        obj.levelBoss.add(0);
                        obj.currHp.add(0L);
                        obj.hp.add(0L);
                    }
                    obj.enableAttack = 1;
                    obj.currAssast = CfgCelestial.config.timesAssist;
                    obj.maxAssast = CfgCelestial.config.timesAssist;
                }
            } else {
                obj.typeIsland = CfgCelestial.TYPE_ISLAND_SMALL;
                obj.idBoss.addAll(CfgCelestial.getEnemyId(celestial.towerLevel));
                for (int j = 0; j < obj.idBoss.size(); j++) {
                    obj.levelBoss.add(CfgCelestial.getEnemyBossLvl(indexDataCfg));
                    //
                    ResMonsterEntity resMonsterEntity = ResMonster.getMonster(obj.idBoss.get(j));
                    if (resMonsterEntity != null) {
                        resMonsterEntity.get(MonsterType.ISLAND_CREEP, celestial.towerLevel);
                        resMonsterEntity.setLevelShow(CfgCelestial.getEnemyBossLvl(indexDataCfg));
                        obj.currHp.add(resMonsterEntity.getPoint().get(Point.HP));
                        obj.hp.add(resMonsterEntity.getPoint().get(Point.HP));
                    } else {
                        addErrResponse();
                        return;
                    }

                }
                obj.enableAttack = 1;
            }
            lstIsland.add(obj);
        }
        //
        celestial.setCelestialIsland(gson.toJson(lstIsland));
        long oldCelestialRefresh = celestial.getCelestialRefresh();
        boolean isOk = celestial.update();
        if (!isOk) {
            celestial.setCelestialIsland("[]");
            celestial.setCelestialRefresh(oldCelestialRefresh);
            addErrResponse();
            return;
        }
        mUser.getCache().set(KEY_DATA, celestial);
    }

    // mine
    List<CelestialMineFieldObject> getListMineFields() {
        List<CelestialMineFieldObject> lstMineFields = new ArrayList<>();
        CelestialMineFieldObject[] arrObj = gson.fromJson(celestial.celestialMineField, CelestialMineFieldObject[].class);
        for (CelestialMineFieldObject mineFieldObject : arrObj) {
            lstMineFields.add(mineFieldObject);
        }
        return lstMineFields;
    }

    CelestialMineFieldObject getMineFieldByIdAndType(int id, int type) {

        CelestialMineFieldObject[] arrObj = gson.fromJson(celestial.celestialMineField, CelestialMineFieldObject[].class);
        for (CelestialMineFieldObject mineFieldObject : arrObj) {
            if (mineFieldObject.idMineField == id && mineFieldObject.typeBuilding == type)
                return mineFieldObject;
        }
        return null;
    }

    CelestialMineFieldObject getMineFieldById(int id) {

        CelestialMineFieldObject[] arrObj = gson.fromJson(celestial.celestialMineField, CelestialMineFieldObject[].class);
        for (CelestialMineFieldObject mineFieldObject : arrObj) {
            if (mineFieldObject.idMineField == id)
                return mineFieldObject;
        }
        return null;
    }

    //end
    // contruction
    List<CelestialConstructionObject> getListContructions() {
        List<CelestialConstructionObject> lstContructions = new ArrayList<>();
        CelestialConstructionObject[] arrObj = gson.fromJson(celestial.celestialConstruction, CelestialConstructionObject[].class);
        for (CelestialConstructionObject contructionObject : arrObj) {
            lstContructions.add(contructionObject);
        }
        return lstContructions;
    }


    CelestialConstructionObject getContructiondById(int id) {

        CelestialConstructionObject[] arrObj = gson.fromJson(celestial.celestialConstruction, CelestialConstructionObject[].class);
        for (CelestialConstructionObject contructionObject : arrObj) {
            if (contructionObject.idBuilding == id)
                return contructionObject;
        }
        return null;
    }

    CelestialConstructionObject getContructiondByType(int type) {
        CelestialConstructionObject[] arrObj = gson.fromJson(celestial.celestialConstruction, CelestialConstructionObject[].class);
        for (CelestialConstructionObject contructionObject : arrObj) {
            if (contructionObject.typeBuilding == type) {
                return contructionObject;
            }
        }
        return null;
    }

    int getLvlTech(int typeBuilding, int typeTech) {
        CelestialConstructionObject[] arrObj = gson.fromJson(celestial.celestialConstruction, CelestialConstructionObject[].class);
        for (CelestialConstructionObject contructionObject : arrObj) {
            if (contructionObject.typeBuilding == typeBuilding) {
                for (int i = 0; i < contructionObject.levelTech.size(); i++) {
                    int tech = contructionObject.levelTech.get(i);
                    int lvl = contructionObject.levelTech.get(i + 1);
                    if (tech == typeTech) {
                        return lvl;
                    }
                    i += 1;
                }
            }
        }
        return 1;
    }

    String setLvlTech(int typeBuilding, int typeTech, int level) {
        CelestialConstructionObject[] arrObj = gson.fromJson(celestial.celestialConstruction, CelestialConstructionObject[].class);
        for (CelestialConstructionObject contructionObject : arrObj) {
            if (contructionObject.typeBuilding == typeBuilding) {
                for (int i = 0; i < contructionObject.levelTech.size(); i++) {
                    int tech = contructionObject.levelTech.get(i);
                    if (tech == typeTech) {
                        contructionObject.levelTech.set(i + 1, level);
                        break;
                    }
                    i += 1;
                }
            }
        }
        return gson.toJson(arrObj);
    }

    //end
    //island
    List<CelestialIslandObject> getListIsland() {
        List<CelestialIslandObject> lstIsland = new ArrayList<>();
        CelestialIslandObject[] arrObj = gson.fromJson(celestial.celestialIsland, CelestialIslandObject[].class);
        for (CelestialIslandObject islandObject : arrObj) {
            lstIsland.add(islandObject);
        }
        return lstIsland;
    }

    CelestialIslandObject getIslandById(int idIsland) {
        CelestialIslandObject[] arrObj = gson.fromJson(celestial.celestialIsland, CelestialIslandObject[].class);
        for (CelestialIslandObject islandObject : arrObj) {
            if (islandObject.idIsland == idIsland)
                return islandObject;
        }
        return null;
    }

    public ResMonsterEntity[] getAMonster(int islandId) {
        ResMonsterEntity[] aMonster = new ResMonsterEntity[6];
        CelestialIslandObject objIsland = getIslandById(islandId);

        if (objIsland.typeIsland == CfgCelestial.TYPE_ISLAND_BOSS) {
            for (int i = 0; i < aMonster.length; i++) {
                if (objIsland.idBoss.get(i) != 0) {
                    aMonster[i] = ResMonster.getMonster(objIsland.idBoss.get(i)).get(MonsterType.ISLAND_BOSS, celestial.towerLevel);
                    aMonster[i].setLevelShow(objIsland.levelBoss.get(i));
//                    aMonster[i].getPoint().set(Point.HP, objIsland.currHp.get(i));
                    float percentHp = (float) objIsland.currHp.get(i) * 100 / objIsland.hp.get(i);
                    if (percentHp == 0) percentHp = 0.5f;
                    aMonster[i].getPoint().setStartHpPercent(percentHp);
                }
            }
        } else {
            for (int i = 0; i < aMonster.length; i++) {
                if (objIsland.idBoss.get(i) != 0) {
                    aMonster[i] = ResMonster.getMonster(objIsland.idBoss.get(i)).get(MonsterType.ISLAND_CREEP, celestial.towerLevel);
                    aMonster[i].setLevelShow(objIsland.levelBoss.get(i));
//                    aMonster[i].getPoint().set(Point.HP, objIsland.currHp.get(i));
                    float percentHp = (float) objIsland.currHp.get(i) * 100 / objIsland.hp.get(i);
                    if (percentHp == 0) percentHp = 0.5f;
                    aMonster[i].getPoint().setStartHpPercent(percentHp);
                }
            }
        }

        return aMonster;
    }

    public boolean validateTypeBuilding(int typeBuilding) {
        if (typeBuilding == CfgCelestial.TYPE_GEM_MINE || typeBuilding == CfgCelestial.TYPE_GOLD_MINE || typeBuilding == CfgCelestial.TYPE_DUST_MINE
                || typeBuilding == CfgCelestial.TYPE_BUILDING_AGI || typeBuilding == CfgCelestial.TYPE_BUILDING_MILI || typeBuilding == CfgCelestial.TYPE_BUILDING_DAFFODIL) {
            return true;
        }
        return false;
    }

    public boolean checkRefreshDaffodil(int numberAtk) {
        int limitDaffodil = CfgCelestial.getInfoUpgradeTower(celestial.getTowerLevel()).limitDaffodils;
        if (celestial.getCelestialNumbDaffodils() + numberAtk >= limitDaffodil)
            return true;
        return false;
    }

    public int getCurrDaffodil() {
        int limitDaffodil = CfgCelestial.getInfoUpgradeTower(celestial.getTowerLevel()).limitDaffodils;
        int currDaffodil = celestial.getCelestialNumbDaffodils();
        if (currDaffodil < limitDaffodil) {
            long timeReceiveOneDaffodil = (long) (CfgCelestial.config.timeSpawnDaffodil * 3600 * 1000);
            long timePass = System.currentTimeMillis() - celestial.getTimeDaffodilRefresh();
            long daffodilReceived = timePass / timeReceiveOneDaffodil;

            if (daffodilReceived > 0) {
                long totalDaffodil = currDaffodil + daffodilReceived;
                if (totalDaffodil < limitDaffodil) {
                    celestial.setCelestialNumbDaffodils((int) totalDaffodil);
                    celestial.setTimeDaffodilRefresh(System.currentTimeMillis() - (timePass % timeReceiveOneDaffodil));
                } else {
                    celestial.setCelestialNumbDaffodils(limitDaffodil);
                    celestial.setTimeDaffodilRefresh(System.currentTimeMillis());
                }

                boolean updateInfo = celestial.update();
                if (updateInfo) {
                    Actions.save(user, Actions.GRECEIVE, KEY_DETAIL, "daffodil", celestial.getCelestialNumbDaffodils(), "add", daffodilReceived);
                    return celestial.getCelestialNumbDaffodils();
                } else
                    return currDaffodil;
            } else
                return celestial.getCelestialNumbDaffodils();
        }
        return celestial.getCelestialNumbDaffodils();
    }

    public long getTimeCountdown() {
        int limitDaffodil = CfgCelestial.getInfoUpgradeTower(celestial.getTowerLevel()).limitDaffodils;
        int currDaffodil = getCurrDaffodil();
        if (currDaffodil < limitDaffodil) {
            long timeReceiveOneDaffodil = (long) (CfgCelestial.config.timeSpawnDaffodil * 3600 * 1000);
            long timePass = System.currentTimeMillis() - celestial.getTimeDaffodilRefresh();
            return (timeReceiveOneDaffodil - (timePass % timeReceiveOneDaffodil)) / 1000;
        }
        return 0;
    }

    public long getDaffodilReceived() {
        // daffodil
        CelestialConstructionObject daffodilBuild = getContructiondByType(CfgCelestial.TYPE_BUILDING_DAFFODIL);
        int levelDaffodil = daffodilBuild.levelBuilding;
        if (levelDaffodil > 0) {
            CfgCelestial.UpgradeDaffodilObj upgradeDaffodilObj = CfgCelestial.getInfoUpgradeDaffodil(levelDaffodil);
            long timeReceiveOneDaffodil = upgradeDaffodilObj.outputDaffodil * 60 * 1000;
            long timePass = System.currentTimeMillis() - celestial.getTimeDaffodilReceived();
            long daffodilReceived = timePass / timeReceiveOneDaffodil;
            long totalDaffodil = celestial.getNumbDaffodilsCollect() + daffodilReceived;
            totalDaffodil = totalDaffodil >= CfgCelestial.config.limitDaffodilSpawn ? CfgCelestial.config.limitDaffodilSpawn : totalDaffodil;

            celestial.setNumbDaffodilsCollect((int) totalDaffodil);
            celestial.setTimeDaffodilReceived(System.currentTimeMillis() - (timePass % timeReceiveOneDaffodil));
            boolean updateInfo = celestial.update();
            if (updateInfo) {
                return totalDaffodil;
            } else addErrResponse();
        }
        return 0;
    }
    //endregion

    //region Database
    UserCelestialEntity dbGetUserCelestial() {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            List<UserCelestialEntity> aCelestial = session.createNativeQuery("select * from user_celestial where user_id=" + user.getId(), UserCelestialEntity.class).getResultList();
            if (aCelestial.isEmpty()) {
                UserCelestialEntity userCelestial = new UserCelestialEntity(user.getId());
                session.getTransaction().begin();
                session.persist(userCelestial);
                session.getTransaction().commit();
                return userCelestial;
            }
            return aCelestial.get(0);
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return null;
    }
    //endregion

}
