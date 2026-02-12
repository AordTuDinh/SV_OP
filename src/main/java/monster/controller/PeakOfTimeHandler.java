package monster.controller;

import com.google.gson.Gson;
import grep.helper.GsonUtil;
import grep.helper.StringHelper;
import grep.log.Logs;
import monster.config.CfgLabyrinth;
import monster.config.CfgPot;
import monster.config.CfgServer;
import monster.config.lang.Lang;
import monster.dao.mapping.UserHeroEntity;
import monster.dao.mapping.UserPetEntity;
import monster.dao.mapping.UserPotMapEntity;
import monster.dao.mapping.main.*;
import monster.object.BattleTeam;
import monster.object.LabyrinthHero;
import monster.object.LabyrinthMap;
import monster.protocol.CommonProto;
import monster.service.battle.common.AMode;
import monster.service.battle.common.entity.HeroBattleEntity;
import monster.service.battle.common.entity.HeroInfoEntity;
import monster.service.battle.dependence.BattleBuilder;
import monster.service.battle.dependence.BattleConfig;
import monster.service.battle.dependence.BattleResultEntity;
import monster.service.battle.dependence.Point;
import monster.service.user.Actions;
import protocol.Pbmethod;

import java.util.*;
import java.util.stream.Collectors;

public class PeakOfTimeHandler extends AHandler {
    private final String KEY_DATA = "pot";
    private final String KEY_DATA_RELIC = "relicCachePot";
    Map<Integer, UserPotMapEntity> aUPotMap;

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(POT_INTERACT, POT_STATUS_MAP, POT_STATUS_HERO, POT_ATTACK_MONSTER, POT_STATUS, POT_REVIVE,
                POT_CHOOSE_RELIC, POT_CHOOSE_SUPPORT, POT_HEAL_HP, POT_UPDATE_MAP);
        actions.forEach(action -> mHandler.put(action, this));
    }

    @Override
    public AHandler newInstance() {
        return new PeakOfTimeHandler();
    }

    @Override
    public void handle(protocol.Pbmethod.ResponseData.Builder response, String session, int actionId, byte[] requestData) {
        super.handle(response, session, actionId, requestData);

        if (!validateSession(session)) {
            addResponse(LOGIN_REQUIRE, null);
            return;
        }
        checkTimeMonitor("s");

        if (CfgServer.isRealServer()) {
            addErrResponse("Tính năng sắp ra mắt");
            return;
        }

        aUPotMap = mUser.getCache().getAUPot(this, mUser);
        try {
            switch (actionId) {
                case POT_STATUS:
                    status();
                    break;
                case POT_INTERACT:
                    interact();
                    break;
                case POT_STATUS_MAP:
                    statusMap();
                    break;
                case POT_STATUS_HERO:
                    statusHero();
                    break;
                case POT_ATTACK_MONSTER:
                    attack();
                    break;
                case POT_CHOOSE_RELIC:
                    chooseRelic();
                    break;
                case POT_CHOOSE_SUPPORT:
                    chooseSupport();
                    break;
                case POT_HEAL_HP:
                    healHP();
                    break;
                case POT_REVIVE:
                    revive();
                    break;
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    //region Handle service
    void status() {
        //Declare
        //Check null

        //Client
        Pbmethod.ListCommonVector.Builder builder = Pbmethod.ListCommonVector.newBuilder();
        builder.addAVector(getCommonVector(mUser.getUData().getPotCurrentMap()));
        builder.addAVector(getCommonIntVector(CfgPot.aMapId));
        addResponse(builder.build());
    }

    void statusMap() {
        //Declare
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int mapId = aLong.get(0).intValue();
        boolean isReset = aLong.get(1).intValue() == 1; // Map mới hay cũ

        //Check mapId gửi lên
        if (mapId <= 0 || (!isReset && mapId != mUser.getUData().getPotCurrentMap())) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }

        if (aUPotMap == null) {
            addErrResponse();
            return;
        }

        UserPotMapEntity uMap = aUPotMap.get(mapId);
        if (uMap == null) {
            addErrResponse();
            return;
        }

        if (isReset) {
            uMap.resetNewMap(mUser);
        }

        //Client
        protocol.Pbmethod.CommonVector.Builder builder = protocol.Pbmethod.CommonVector.newBuilder();
        builder.addAllALong(Arrays.asList((long) mapId, (long) uMap.getUserPosition().getX(), (long) uMap.getUserPosition().getY()));
        builder.addAString(uMap.getAllObjectAsJson());
        addResponse(builder.build());
    }

    void statusHero() {
        //Declare
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int mapId = aLong.get(0).intValue();

        //Check mapId gửi lên
        if (mapId <= 0 || mapId != mUser.getUData().getPotCurrentMap()) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }

        UserPotMapEntity uMap = aUPotMap.get(mapId);

        protocol.Pbmethod.PbLabyrinth pbLabyrinth = uMap.toProto(mUser);

        if (pbLabyrinth == null) {
            addErrResponse();
            return;
        }
        addResponse(pbLabyrinth);
    }

    void interact() {
        //Declare
        Pbmethod.ListCommonVector aCmm = CommonProto.parseListCommonVector(requestData);
        List<Long> way = aCmm.getAVector(0).getALongList();
        List<Long> interactData = aCmm.getAVector(1).getALongList();
        int objectId = interactData.get(0).intValue();
        CoordinateObject railDestination = interactData.size() > 1 ? new CoordinateObject(interactData.get(1).intValue(), interactData.get(2).intValue()) : null;

        //Check null
        if (aUPotMap == null) {
            addErrResponse();
            return;
        }

        UserPotMapEntity uMap = aUPotMap.get(mUser.getUData().getPotCurrentMap());

        //Check null
        if (uMap == null) {
            addErrResponse();
            return;
        }

        CoordinateObject lastPosition = uMap.getUserPosition();

        //validate đường đi
        if (!uMap.isWayOK(way, objectId, railDestination)) {
            addResponse(getCommonVector(0, lastPosition.getX(), lastPosition.getY()));
            return;
        }

        PotAbstractObject obj = uMap.getAllObjectMappedById().get(objectId);
        Pbmethod.ListCommonVector.Builder builder;
        builder = updateObjectsAndGetBuilder(obj, uMap, way, railDestination);

        //Client
        addResponse(builder.build());
    }

    void attack() {
        Pbmethod.ListCommonVector aCmm = CommonProto.parseListCommonVector(requestData);
        List<Long> way = aCmm.getAVector(0).getALongList();
        List<Long> aLong = aCmm.getAVector(1).getALongList();
        int objectId = aLong.get(0).intValue();
        List<Long> heroIds = aLong.subList(1, aLong.size());
        int mapId = mUser.getUData().getPotCurrentMap();

        if (aUPotMap == null) {
            addErrResponse();
            return;
        }

        UserPotMapEntity uMap = aUPotMap.get(mapId);
        if (uMap == null) {
            addErrResponse();
            return;
        }

        CoordinateObject lastPosition = uMap.getUserPosition();

        //validate đường đi
        if (!uMap.isWayOK(way, objectId, null)) {
            addResponse(getCommonVector(0, lastPosition.getX(), lastPosition.getY()));
            return;
        }

        //check valid input id: có heroId và không bị trùng
        for (int i = 0; i < heroIds.size(); i++) {
            if (heroIds.get(i) == 0) continue;

            for (int j = i + 1; j < heroIds.size(); j++) {
                if (heroIds.get(j) != 0 && heroIds.get(i).equals(heroIds.get(j))) {
                    addErrResponse(getLang(Lang.err_params));
                    return;
                }
            }
        }

        LabyrinthMap map = uMap.getMap(objectId);
        if (map == null) {
            addErrResponse();
            return;
        }

        BattleTeam team = getBattleTeam(uMap, heroIds);
        if (team == null) {
            addErrResponse();
            return;
        }

        // build lại battle thêm các skill từ relic
        BattleBuilder builder = new BattleBuilder(team, map.team);
        builder.getRelicController().addListRelic(uMap.getListRelic());

        BattleResultEntity battleResult = builder.battle();
        boolean isWin = battleResult.getMode().isAllOpponentDie();
//        if (CfgServer.isTestServer()) isWin = true;
        List<Integer> aRelicId = new ArrayList<>();
        if (isWin) {
            aRelicId = CfgLabyrinth.getRandomRelic(map.type);
        }

        PotAbstractObject object = uMap.getAllObjectMappedById().get(objectId);
        PotMonsterObject monsterObject = (PotMonsterObject) object;
        if (monsterObject.isDead) {
            addErrResponse(getLang(Lang.boss_was_killed));
            return;
        }

        if (!doUpdateObjects(object, uMap, way, isWin)) {
            addErrResponse();
            return;
        }

        if (!updateBattle(uMap, map, battleResult)) {
            addErrResponse();
            return;
        }

        battleResult.builder.setInfo(getCommonIntVector(aRelicId));
        String title = Lang.getTitle("title_pot");
        Pbmethod.PbListBattleResult.Builder battleBuilder = battleResult.toProto(mUser.getUser(), "title_pot");
        addResponse(battleBuilder.build());
        mUser.getCache().set(KEY_DATA_RELIC, aRelicId);

        Actions.save(mUser.getUser(), KEY_DATA, "attack", "battle_id", battleBuilder.getBattleId(), "relic", aRelicId);
    }

    void chooseRelic() {
        int relicIndex = (int) CommonProto.parseCommonVector(requestData).getALong(0);
        List<Integer> cacheRelicsIds = (List<Integer>) mUser.getCache().get(KEY_DATA_RELIC);
        if (cacheRelicsIds == null || cacheRelicsIds.size() <= relicIndex) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }

        int mapId = mUser.getUData().getPotCurrentMap();

        if (aUPotMap == null) {
            addErrResponse();
            return;
        }

        UserPotMapEntity uMap = aUPotMap.get(mapId);
        if (uMap == null) {
            addErrResponse();
            return;
        }

        int chooseRelicId = cacheRelicsIds.get(relicIndex);
        List<Integer> relicIds = uMap.getListRelic();
        relicIds.add(chooseRelicId);

        if (!uMap.dbUpdate("relic", relicIds.toString())) {
            addErrResponse();
            relicIds.remove(relicIds.size() - 1);
            return;
        }

        uMap.setRelic(relicIds.toString());
        addResponse(getCommonVector(cacheRelicsIds.get(relicIndex)));
        mUser.getCache().del(KEY_DATA_RELIC);
        Actions.save(mUser.getUser(), KEY_DATA, "choose_relic", "relic_id", chooseRelicId);
    }

    void chooseSupport() {
        Pbmethod.ListCommonVector aCmm = CommonProto.parseListCommonVector(requestData);
        List<Long> way = aCmm.getAVector(0).getALongList();
        List<Long> aLong = aCmm.getAVector(1).getALongList();
        int objectId = aLong.get(0).intValue();
        int heroIndex = aLong.get(1).intValue();
        int mapId = mUser.getUData().getPotCurrentMap();

        if (aUPotMap == null) {
            addErrResponse();
            return;
        }

        UserPotMapEntity uMap = aUPotMap.get(mapId);
        if (uMap == null) {
            addErrResponse();
            return;
        }

        PotAbstractObject object = uMap.getAllObjectMappedById().get(objectId);
        PotSupportStationObject supportStationObject = (PotSupportStationObject) object;
        if (!supportStationObject.isAvailable) {
            addErrResponse("Đã sử dụng");
            return;
        }

        if (!doUpdateObjects(object, uMap, way, false)) {
            addErrResponse();
            return;
        }

        LabyrinthMap map = uMap.getMap(objectId);

        if (map.row != -1) {
            addErrResponse(getLang(Lang.labyrinth_way_invalid));
            return;
        }

        if (heroIndex < 0 || heroIndex > map.aHero.size()) {
            addErrResponse(getLang(Lang.labyrinth_position_invalid));
            return;
        }

        HeroInfoEntity sppHero = map.aHero.get(heroIndex);
        if (!addSppHero(uMap, sppHero)) {
            addErrResponse();
            return;
        }

        LabyrinthHero newHero = uMap.getMyHero(sppHero.id);
        addResponse(newHero.toProto(mUser).build());
        addResponse(POT_UPDATE_MAP, Pbmethod.CommonVector.newBuilder().addAString(uMap.getAllObjectAsJson()).build());

        Actions.save(mUser.getUser(), KEY_DATA, "choose_support", "map", mapId, "spp_hero", sppHero.id, "new_hero", newHero.id);
    }

    void healHP() {
        Pbmethod.ListCommonVector aCmm = CommonProto.parseListCommonVector(requestData);
        List<Long> way = aCmm.getAVector(0).getALongList();
        List<Long> aLong = aCmm.getAVector(1).getALongList();
        int objectId = aLong.get(0).intValue();
        int mapId = mUser.getUData().getPotCurrentMap();

        if (aUPotMap == null) {
            addErrResponse();
            return;
        }

        UserPotMapEntity uMap = aUPotMap.get(mapId);
        if (uMap == null) {
            addErrResponse();
            return;
        }

        PotAbstractObject object = uMap.getAllObjectMappedById().get(objectId);
        PotHealingRiceObject healObject = (PotHealingRiceObject) object;
        if (!healObject.isAvailable) {
            addErrResponse("Đã sử dụng");
            return;
        }

        if (!doUpdateObjects(object, uMap, way, false)) {
            addErrResponse();
            return;
        }

        LabyrinthMap map = uMap.getMap(objectId);
        int percentBuffFountain = uMap.getBuffFountain();
        Pbmethod.CommonVector.Builder builder = Pbmethod.CommonVector.newBuilder();
        Map<Integer, LabyrinthHero> mHero = uMap.getMHero();
        mHero.forEach((idHero, hero) -> {
            if (hero.percentHp > 0) {
                hero.percentHp += 5000 + 5000 * percentBuffFountain / 100;
                if (hero.percentHp > 10000) hero.percentHp = 10000;
                builder.addALong(hero.id).addALong(hero.getShowPercentHp());
            }
        });
        uMap.fileUpdateMyHeroes(new Gson().toJson(mHero));
        addResponse(builder.build());
        addResponse(POT_UPDATE_MAP, Pbmethod.CommonVector.newBuilder().addAString(uMap.getAllObjectAsJson()).build());
        Actions.save(mUser.getUser(), KEY_DATA, "healing", "map", mapId);
    }

    void revive() {
        Pbmethod.ListCommonVector aCmm = CommonProto.parseListCommonVector(requestData);
        List<Long> way = aCmm.getAVector(0).getALongList();
        List<Long> aLong = aCmm.getAVector(1).getALongList();
        int objectId = aLong.get(0).intValue();
        int mapId = mUser.getUData().getPotCurrentMap();

        if (aUPotMap == null) {
            addErrResponse();
            return;
        }

        UserPotMapEntity uMap = aUPotMap.get(mapId);
        if (uMap == null) {
            addErrResponse();
            return;
        }

        PotAbstractObject object = uMap.getAllObjectMappedById().get(objectId);
        PotReviveJarObject reviveJarObject = (PotReviveJarObject) object;
        if (!reviveJarObject.isAvailable) {
            addErrResponse("Đã sử dụng");
            return;
        }

        if (!doUpdateObjects(object, uMap, way, false)) {
            addErrResponse();
            return;
        }

        Map<Integer, LabyrinthHero> mHero = uMap.getMHero();
        List<LabyrinthHero> aHero = mHero.values().stream().collect(Collectors.toList());
        Collections.shuffle(aHero);
        LabyrinthHero hero = aHero.stream().filter(labyrinthHero -> labyrinthHero.percentHp == 0).findFirst().orElse(null);
        if (hero == null) {
            hero = aHero.stream().min(Comparator.comparing(LabyrinthHero::getPercentHp)).orElse(null);
        }
        if (hero != null) {
            hero.percentHp = 10000;
        }
        if (!uMap.fileUpdateMyHeroes(new Gson().toJson(mHero))) {
            addErrResponse();
            return;
        }

        if (hero == null) {
            addResponse(Pbmethod.CommonVector.newBuilder().build());
        } else {
            addResponse(Pbmethod.CommonVector.newBuilder().addALong(hero.id).addALong(hero.getShowPercentHp()).build());
        }
        addResponse(POT_UPDATE_MAP, Pbmethod.CommonVector.newBuilder().addAString(uMap.getAllObjectAsJson()).build());
    }
    //endregion

    //region Logic
    Pbmethod.ListCommonVector.Builder updateObjectsAndGetBuilder(PotAbstractObject obj, UserPotMapEntity userPotMap, List<Long> way, CoordinateObject railDestination) {
        Pbmethod.ListCommonVector.Builder builder = Pbmethod.ListCommonVector.newBuilder();
        CoordinateObject lastPosition = userPotMap.getUserPosition();

        protocol.Pbmethod.ListCommonVector.Builder collapseGroundBuilder = updateAndGetBuilderCollapseGround(userPotMap, way, lastPosition);

        if (obj == null) return collapseGroundBuilder;

        switch (obj.getType()) {
            case "portal":
            case "switchDoor":
            case "switchBlock":
            case "turret":
            case "jumpGateEntrance":
            case "jumpGateExit":
            case "chest":
                builder.addAllAVector(obj.doInteractAndGetBuilder(this, userPotMap, way, lastPosition, collapseGroundBuilder).getAVectorList());
                break;
            case "rail":
                PotRailObject objectRail = (PotRailObject) obj;
                builder.addAllAVector(objectRail.doInteractAndGetBuilder(this, userPotMap, way, lastPosition, railDestination, collapseGroundBuilder).getAVectorList());
                break;
        }

        return builder;
    }

    boolean doUpdateObjects(PotAbstractObject obj, UserPotMapEntity userPotMap, List<Long> way, boolean isWin) {
        CoordinateObject lastPosition = userPotMap.getUserPosition();

        protocol.Pbmethod.ListCommonVector.Builder collapseGroundBuilder = updateAndGetBuilderCollapseGround(userPotMap, way, lastPosition);

        switch (obj.getType()) {
            case "monster":
                PotMonsterObject monsterObject = (PotMonsterObject) obj;
                return monsterObject.updateWhenAttack(userPotMap, way, collapseGroundBuilder, isWin);
            case "reviveJar":
            case "supportStation":
            case "healingRice":
                return obj.update(userPotMap, way, collapseGroundBuilder);
        }

        return false;
    }

    private String getStrMyHero() {
        Map<Integer, HeroInfoEntity> mHero = new HashMap<>();
        for (UserHeroEntity hero : mUser.getResources().heroes) {
            if (hero.getLevel() >= 40) {
                mHero.put(hero.getId(), hero.toHeroInfo());
            }
        }
        return new Gson().toJson(mHero);
    }

    public protocol.Pbmethod.ListCommonVector.Builder updateAndGetBuilderCollapseGround(UserPotMapEntity userPotMap, List<Long> way, CoordinateObject lastPosition) {
        //Xử lý trước phần đất sụt
        protocol.Pbmethod.ListCommonVector.Builder collapseGroundBuilder = protocol.Pbmethod.ListCommonVector.newBuilder();

        List<PotAbstractObject> aCollapseGround = userPotMap.getCollapseGround(way);
        if (aCollapseGround.isEmpty()) {
            collapseGroundBuilder.addAVector(getCommonVector(PotAbstractObject.SUCCESS));
            return collapseGroundBuilder;
        }

        Map<Integer, PotAbstractObject> allObjectChangeThisTimeMappedById = userPotMap.getAllObjectChangeThisTimeMappedById(aCollapseGround, PotAbstractObject.TRIGGER_NORMAL);
        Map<Integer, PotAbstractObject> newAllChangedObjectMappedById = userPotMap.getNewAllChangedObjectMappedById(allObjectChangeThisTimeMappedById);
        String objectChangeThisTimeAsJson = CfgPot.toJson(allObjectChangeThisTimeMappedById);
        String allChangedObjectAsJson = CfgPot.toJson(newAllChangedObjectMappedById);

        int newX = way.get(way.size() - 2).intValue();
        int newY = way.get(way.size() - 1).intValue();
        CoordinateObject newPosition = new CoordinateObject(newX, newY);

        if (!PotAbstractObject.dbUpdateInteract(userPotMap, allChangedObjectAsJson, StringHelper.toDBString(newPosition))) {
            collapseGroundBuilder.addAVector(getCommonVector(PotAbstractObject.FAIL, lastPosition.getX(), lastPosition.getY()));
            return collapseGroundBuilder;
        }

        //Cache
        userPotMap.setCurrentPosition(StringHelper.toDBString(newPosition));
        userPotMap.setChangedObjects(allChangedObjectAsJson);
        userPotMap.getAllObjectMappedById().putAll(allObjectChangeThisTimeMappedById);
        userPotMap.setAllChangedObjectMappedById(newAllChangedObjectMappedById);

        collapseGroundBuilder.addAVector(getCommonVector(PotAbstractObject.SUCCESS));
        for (PotAbstractObject collapseGround : aCollapseGround) {
            collapseGroundBuilder.addAVector(Pbmethod.CommonVector.newBuilder().addAString(objectChangeThisTimeAsJson)
                    .addAllALong(Arrays.asList((long) PotAbstractObject.COLLAPSE_GROUND, (long) collapseGround.getId())));
        }
        return collapseGroundBuilder;
    }

    private BattleTeam getBattleTeam(UserPotMapEntity uMap, List<Long> heroIds) {
        if (heroIds.size() == BattleConfig.TEAM_INPUT) {
            HeroInfoEntity[] teamHero = new HeroInfoEntity[BattleConfig.TEAM_HERO_SIZE];
            UserPetEntity[] teamPet = new UserPetEntity[1];
            teamPet[0] = mUser.getResources().getPet(heroIds.get(BattleConfig.TEAM_INPUT - 1).intValue());
            for (int i = 0; i < BattleConfig.TEAM_INPUT - 1; i++) {
                int heroId = heroIds.get(i).intValue();
                LabyrinthHero labyrinthHero = uMap.getMyHero(heroId);
                if (labyrinthHero != null && labyrinthHero.percentHp > 0) {
                    if (labyrinthHero.id > 0) {
                        UserHeroEntity uHero = mUser.getResources().getHero(labyrinthHero.id);
                        if (uHero != null) {
                            teamHero[i] = uHero.toHeroInfo();
                            teamHero[i].point.setStartHpPercent((float) labyrinthHero.percentHp / 100);
                            teamHero[i].point.set(Point.REVIVED, labyrinthHero.revive);
                        }
                    } else {
                        teamHero[i] = labyrinthHero.hero.cloneHero();
                        teamHero[i].point.setStartHpPercent((float) labyrinthHero.percentHp / 100);
                        teamHero[i].point.set(Point.REVIVED, labyrinthHero.revive);
                    }
                }
            }
            return BattleTeam.builder().aHero(teamHero).aPet(teamPet).build();
        }
        return BattleTeam.builder().aHero(null).aPet(null).build();
    }

    private boolean updateBattle(UserPotMapEntity uMap, LabyrinthMap map, BattleResultEntity battleResult) {
        int percentHealAfterBattle = uMap.getBuffHpAfterBattle(); // buff theo % máu mất
        AMode mode = battleResult.getMode();
        { // team1
            List<HeroBattleEntity> battleTeam = mode.getAtkTeam();
            for (int i = 0; i < battleTeam.size(); i++) {
                HeroBattleEntity hero = battleTeam.get(i);
                if (hero.isHero()) {
                    float percentFloat = hero.point.percentHpFloat();
                    if (percentFloat == 0 && hero.point.getHP() > 0) percentFloat = 0.01f;

                    LabyrinthHero cacheHero = uMap.getMyHero(hero.id);
                    cacheHero.percentHp = (long) (percentFloat * 100);
                    if (cacheHero.percentHp > 0) {
                        cacheHero.percentHp += (10000 - cacheHero.percentHp) * percentHealAfterBattle / 100;
                    }
                    if (cacheHero.percentHp > 10000) cacheHero.percentHp = 10000; // buff theo % máu mất
                    cacheHero.revive = hero.point.getRevived();
                }
            }
        }
        { // team2
            List<HeroBattleEntity> battleTeam = mode.getDefTeam();
            for (int i = 0; i < battleTeam.size(); i++) {
                HeroBattleEntity hero = battleTeam.get(i);
                if (hero.isHero()) {
                    float percentFloat = hero.point.percentHpFloat();
                    if (percentFloat == 0 && hero.point.getHP() > 0) percentFloat = 0.01f;

                    HeroInfoEntity cacheHero = map.team.getAHero()[i];
                    cacheHero.point.setStartHpPercent(percentFloat);
                    cacheHero.point.set(Point.REVIVED, hero.point.getRevived());
                }
            }
        }
        String strMyHeroes = GsonUtil.toJson(uMap.getMHero());
        String strMaps = GsonUtil.toJson(uMap.getMap());
        uMap.fileUpdateMyHeroes(strMyHeroes);
        uMap.fileUpdateMaps(strMaps);
        return true;
    }

    private boolean addSppHero(UserPotMapEntity uMap, HeroInfoEntity sppHero) {
        Map<Integer, LabyrinthHero> mHero = uMap.getMHero();
        int idHero = -mHero.size();
        sppHero.id = idHero;
        mHero.put(idHero, LabyrinthHero.builder().id(idHero).anger(0).percentHp(10000).hero(sppHero).build());
        String strMyHeroes = GsonUtil.toJson(mHero);
        if (!uMap.fileUpdateMyHeroes(strMyHeroes)) {
            mHero.remove(idHero);
            return false;
        }

        return true;
    }
    //endregion

    //region Database access

    //endregion
}
