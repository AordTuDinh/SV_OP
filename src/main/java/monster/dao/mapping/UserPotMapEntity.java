package monster.dao.mapping;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.reflect.TypeToken;
import grep.database.DBJPA;
import grep.helper.GUtil;
import grep.helper.GsonUtil;
import grep.helper.StringHelper;
import grep.log.Logs;
import lombok.Data;
import lombok.NoArgsConstructor;
import monster.config.CfgLabyrinth;
import monster.config.CfgPot;
import monster.config.penum.TeamType;
import monster.dao.mapping.main.*;
import monster.object.BattleTeam;
import monster.object.LabyrinthHero;
import monster.object.LabyrinthMap;
import monster.object.MyUser;
import monster.service.battle.common.entity.HeroInfoEntity;
import monster.service.monitor.FileData;
import monster.service.resource.ResHero;

import javax.persistence.*;
import java.io.Serializable;
import java.util.*;
import java.util.stream.Collectors;

@Entity
@Table(name = "user_pot")
@Data
@NoArgsConstructor
public class UserPotMapEntity implements Serializable {
    @Id
    private int userId, mapId;
    private String changedObjects;
    private String currentPosition;
    private int isCompleted;
    private String relic;

    @Transient
    private Map<Integer, LabyrinthHero> mHero;
    @Transient
    private Map<Integer, PotAbstractObject> allObject;
    @Transient
    private Map<Integer, PotAbstractObject> allChangedObjectMappedById;
    @Transient
    List<LabyrinthMap> map;
    @Transient
    String strMyHeroes, strMap;


    public UserPotMapEntity(int userId, int mapId) {
        this.userId = userId;
        this.mapId = mapId;
        this.changedObjects = "";
        ResPotMapEntity resMap = CfgPot.mPotMap.get(mapId);
        this.currentPosition = StringHelper.toDBString(resMap.getMapData().getSpawnPosition());

        this.isCompleted = 0;
    }

    public Map<Integer, PotAbstractObject> getAllObjectMappedById() {
        if (allObject == null) {
            ResPotMapEntity resMap = CfgPot.mPotMap.get(mapId);
            allObject = resMap.getMObject();
            allObject.putAll(getAllChangedObjectBeforeMappedById());
        }

        return allObject;
    }

    public CoordinateObject getNewPositionByPortal(PotAbstractObject linkObj) {
        if (linkObj == null) return null;
        //Check vị trí ngay dưới portal
        List<CoordinateObject> aNearLocation = linkObj.getANearLocation();
        for (CoordinateObject nearLocation : aNearLocation) {
            PotAbstractObject nearObj = getObjectByLocation(nearLocation.getX(), nearLocation.getY());
            if (nearObj == null && !isWall(nearLocation)) return nearLocation;
        }

        return null;
    }

    public CoordinateObject getNewPositionByJumpGate(PotAbstractObject linkObj) {
        if (linkObj == null) return null;
        return linkObj.getLocation();
    }

    public Map<Integer, PotAbstractObject> getAllChangedObjectBeforeMappedById() {
        if (allChangedObjectMappedById == null) {
            if (StringHelper.isEmpty(changedObjects)) return new HashMap<>();
            JsonArray changed = GsonUtil.parseJsonArray(changedObjects);
            allChangedObjectMappedById = CfgPot.getSuperObjectFromJsonMappedById(changed);
        }

        return allChangedObjectMappedById;
    }

    public PotJumpGateExitObject getJumpGateExitActive() {
        for (Map.Entry<Integer, PotAbstractObject> entry : getAllObjectMappedById().entrySet()) {
            if (!"jumpGateExit".equals(entry.getValue().getType())) continue;
            PotJumpGateExitObject jumpGateExit = (PotJumpGateExitObject) entry.getValue();
            if (jumpGateExit.isActive) return jumpGateExit;
        }

        return null;
    }

    public List<PotAbstractObject> getAllJumpGateExitExceptId(int id) {
        List<PotAbstractObject> aObject = new ArrayList<>();
        for (Map.Entry<Integer, PotAbstractObject> entry : getAllObjectMappedById().entrySet()) {
            if (entry.getKey() == id) continue;
            if ("jumpGateExit".equals(entry.getValue().getType())) aObject.add(entry.getValue());
        }

        return aObject;
    }

    public CoordinateObject getUserPosition() {
        return new Gson().fromJson(currentPosition, CoordinateObject.class);
    }

    public Map<Integer, PotAbstractObject> getAllObjectChangeThisTimeMappedById(List<PotAbstractObject> aLinkObject, int triggerType) {
        return getAllObjectChangeThisTimeMappedById(aLinkObject, triggerType, null, null, null, false);
    }

    public Map<Integer, PotAbstractObject> getAllObjectChangeThisTimeMappedById
            (List<PotAbstractObject> aLinkObject, int triggerType, List<CoordinateObject> railWay, CoordinateObject railStep, List<CoordinateObject> aLocationNext, boolean isWin) {
        Map<Integer, PotAbstractObject> allObjectChangeThisTimeMappedById = new HashMap<>();

        for (int i = 0; i < aLinkObject.size(); i++) {
            PotAbstractObject linkObject = aLinkObject.get(i);
            CoordinateObject locationNext = aLocationNext == null || aLocationNext.isEmpty() ? null : aLocationNext.get(i);

            if ("monster".equals(linkObject.getType())) {
                PotMonsterObject monsterObject = (PotMonsterObject) linkObject;
                allObjectChangeThisTimeMappedById.put(linkObject.getId(), monsterObject.getInteract(triggerType, isWin));
            } else {
                allObjectChangeThisTimeMappedById.put(linkObject.getId(), linkObject.getInteract(triggerType, railWay, railStep, locationNext));
            }
        }

        return allObjectChangeThisTimeMappedById;
    }

    public Map<Integer, PotAbstractObject> getNewAllChangedObjectMappedById(Map<Integer, PotAbstractObject> allObjectChangeThisTimeMapById) {
        Map<Integer, PotAbstractObject> allChangedObjectBeforeMappedById = new HashMap<>(getAllChangedObjectBeforeMappedById());

        allChangedObjectBeforeMappedById.putAll(allObjectChangeThisTimeMapById);
        return allChangedObjectBeforeMappedById;
    }

    public String getAllObjectAsJson() {
        Map<Integer, PotAbstractObject> allObjectMappedById = getAllObjectMappedById();
        return CfgPot.toJson(allObjectMappedById);
    }

    //    public int getType(int x, int y) {
//        if (getCurData() == null) return -1;
//        JsonObject obj = getCurData().get(x).getAsJsonArray().get(y).getAsJsonObject();
//        if (obj.has("type")) {
////            System.out.println("getAsInt()" + obj.get("type").getAsInt());
//            return obj.get("type").getAsInt();
//        }
//        return -1;
//    }
//
//    public String getBehavior(int x, int y) {
//        if (getCurData() == null) return "";
//        JsonObject obj = getCurData().get(x).getAsJsonArray().get(y).getAsJsonObject();
//        if (obj.has("behavior")) return obj.get("behavior").getAsString();
//        return "";
//    }
//
    public boolean isWayOK(List<Long> wayData, int objectId, CoordinateObject railDestination) {
        PotAbstractObject interactObject = getAllObjectMappedById().get(objectId);

        for (int i = 0; i <= wayData.size() - 2; i += 2) {
            int x = wayData.get(i).intValue();
            int y = wayData.get(i + 1).intValue();

            //Check trên đường đi ko được có object
            PotAbstractObject mapObject = getObjectByLocation(x, y);
            if (isWall(x, y)) {
                return false;
            }
            if (mapObject != null) {
                if ("door".equals(mapObject.getType())) {
                    PotDoorObject doorObj = (PotDoorObject) mapObject;
                    if (!doorObj.isOpen) {
                        return false;
                    }
                }
                if ("collapseGround".equals(mapObject.getType())) {
                    PotCollapseGroundObject collapseGroundObject = (PotCollapseGroundObject) mapObject;
                    if (!collapseGroundObject.isActive) {
                        return false;
                    }
                }
            }
            //Check bước tiếp theo

            int nextX, nextY;
            if (i != wayData.size() - 2) {
                nextX = wayData.get(i + 2).intValue();
                nextY = wayData.get(i + 3).intValue();
            } else {
                if (interactObject == null) return true;

                nextX = "rail".equals(interactObject.getType()) && railDestination != null ? railDestination.x : interactObject.getLocation().x;
                nextY = "rail".equals(interactObject.getType()) && railDestination != null ? railDestination.y : interactObject.getLocation().y;
            }

//            System.out.println("interactObject.getLocation().x() : " + interactObject.getLocation().x);
//            System.out.println("interactObject.getLocation().y() : " + interactObject.getLocation().y);
//            System.out.println("wayData.get(i + 2).intValue() : " + wayData.get(i + 2).intValue());
//            System.out.println("wayData.get(i + 3).intValue() : " + wayData.get(i + 2).intValue());

            //Đi nhảy cóc
            int stepX = Math.abs(Math.abs(nextX) - Math.abs(x));
            int stepY = Math.abs(Math.abs(nextY) - Math.abs(y));

            if (stepX > 1 || stepY > 1) {
                return false;
            }

            //Đi chéo
            if (stepX == 1 && stepY == 1) {
                return false;
            }
        }
        return true;
    }

    public PotAbstractObject getObjectByLocation(int x, int y) {
        Map<Integer, PotAbstractObject> mMapObject = getAllObjectMappedById();
        for (PotAbstractObject obj : mMapObject.values()) {
            if (obj == null) continue;
            for (CoordinateObject location : obj.getALocation()) {
                if (x == location.getX() && y == location.getY()) return obj;
            }
        }

        return null;
    }

    public List<PotAbstractObject> getCollapseGround(List<Long> way) {
        List<PotAbstractObject> aCollapseGround = new ArrayList<>();
        for (int i = 0; i < way.size() - 2; i += 2) {
            int x = way.get(i).intValue();
            int y = way.get(i + 1).intValue();
            PotAbstractObject obj = getObjectByLocation(x, y);
            if (obj == null) continue;
            if ("collapseGround".equals(obj.getType())) aCollapseGround.add(obj);
        }

        return aCollapseGround;
    }

    public PotAbstractObject getObjectByLocation(CoordinateObject location) {
        return getObjectByLocation(location.getX(), location.getY());
    }

    public boolean isWall(CoordinateObject location) {
        return isWall(location.x, location.y);
    }

    public boolean isWall(int x, int y) {
        ResPotMapEntity resMap = CfgPot.mPotMap.get(mapId);
        for (CoordinateObject coordinate : resMap.getMapData().getWall()) {
            if (coordinate.x == x && coordinate.y == y) return true;
        }

        return false;
    }

    public List<PotAbstractObject> getAllSupportStationObjectAndMonsterObject() {
        return getAllObjectMappedById().values().stream().filter(obj -> "supportStation".equals(obj.getType()) || "monster".equals(obj.getType())).collect(Collectors.toList());
    }

    public List<PotAbstractObject> getAllMonsterObject() {
        return getAllObjectMappedById().values().stream().filter(obj -> "monster".equals(obj.getType())).collect(Collectors.toList());
    }

    //region Proto
    public protocol.Pbmethod.PbLabyrinth toProto(MyUser mUser) {
        if (!getFileData()) return null;
        protocol.Pbmethod.PbLabyrinth.Builder builder = protocol.Pbmethod.PbLabyrinth.newBuilder();
//        builder.setMapMode(mapMode == CfgLabyrinth.mapModeEasy ? 0 : 1);
//        if (floor == 2) builder.setFishingStatus(0);
//        else if (floor == 1) builder.setFishingStatus(2);
//        else builder.setFishingStatus(1);

//        builder.setCountdown(CfgLabyrinth.getCountdown()).setFloor(floor + 1).setMaxFloor(CfgLabyrinth.maxFloor);
        getListRelic().forEach(relicId -> builder.addRelicId(relicId));
        for (LabyrinthHero hero : getMHero().values()) {
            protocol.Pbmethod.PbHero.Builder heroBuilder = hero.toProto(mUser);
            if (heroBuilder != null) builder.addAHero(heroBuilder);
        }
//        fileUpdateMyHeroes(new Gson().toJson(getMHero()));
        List<LabyrinthMap> aLabyrinthMap = getMap();

        for (LabyrinthMap labyrinthMap : aLabyrinthMap) {
            builder.addMaps(labyrinthMap.toProto());
        }

        return builder.build();
    }
    //endregion

    public List<Integer> getListRelic() {
        if (StringHelper.isEmpty(relic) || relic.length() <= 2) relic = "[]";
        return GsonUtil.strToListInt(relic);
    }

    public List<LabyrinthMap> getMap() {
        if (map == null) {
            if (StringHelper.isEmpty(strMap) || strMap.length() <= 2) strMap = "[]";
            map = new Gson().fromJson(strMap, new TypeToken<List<LabyrinthMap>>() {
            }.getType());
        }
        return map;
    }

    public LabyrinthMap getMap(int objectId) {
        List<LabyrinthMap> aMap = getMap();
        for (LabyrinthMap map : aMap) {
            if (map.type == objectId) return map;
        }

        return null;
    }

    public LabyrinthHero getMyHero(int heroId) {
        return getMHero().get(heroId);
    }

    public int getBuffHpAfterBattle() {
        int totalBuff = 0;
        List<Integer> relicIds = getListRelic();
        for (int i = 0; i < relicIds.size(); i++) {
            ResRelicEntity resRelic = CfgPot.getRelic(relicIds.get(i));
            if (resRelic != null) totalBuff += resRelic.getBuffAfterBattle();
        }
        return totalBuff;
    }

    public boolean fileUpdateMyHeroes(String data) {
        if (FileData.writeFile(userId, "pot", "my_heroes", data)) {
            this.strMyHeroes = data;
            return true;
        }
        return false;
    }

    public boolean fileUpdateMaps(String data) {
        if (FileData.writeFile(userId, "pot", "map" + this.mapId, data)) {
            this.strMap = data;
            return true;
        }
        return false;
    }

    public boolean getFileData() {
        strMap = FileData.readFile(userId, "pot", "map" + this.mapId);
        strMyHeroes = FileData.readFile(userId, "pot", "my_heroes");
        return strMyHeroes != null && strMap != null;
    }

    public boolean stageMap(String data) {
        return FileData.writeFile(userId, "pot", "my_heroes", data);
    }

    public Map<Integer, LabyrinthHero> getMHero() {
        if (mHero == null) {
            if (StringHelper.isEmpty(strMyHeroes) || strMyHeroes.length() <= 2) strMyHeroes = "[]";
            mHero = new Gson().fromJson(strMyHeroes, new TypeToken<Map<Integer, LabyrinthHero>>() {
            }.getType());
        }
        return mHero;
    }

    public boolean resetNewMap(MyUser mUser) {
        Map<Integer, LabyrinthHero> mHero = new HashMap<>();
        for (UserHeroEntity hero : mUser.getResources().heroes) {
            if (hero.getLevel() >= 40) {
                mHero.put(hero.getId(), LabyrinthHero.builder().id(hero.getId())
                        .percentHp(LabyrinthHero.MAX_PERCENT_HP).anger(100).build());
            }
        }
        if (mHero.isEmpty()) {
            UserHeroEntity hero = mUser.getResources().heroes.get(0);
            mHero.put(hero.getId(), LabyrinthHero.builder().id(hero.getId())
                    .percentHp(LabyrinthHero.MAX_PERCENT_HP).anger(100).build());
        }
        String strMyHeroes = new Gson().toJson(mHero);
        String strMaps = genMap(mUser, mHero); // gen lại map từ floor 0
        if (!fileUpdateMaps(strMaps) || !fileUpdateMyHeroes(strMyHeroes)) return false;
        ResPotMapEntity resMap = CfgPot.mPotMap.get(mapId);
        String newPosition = StringHelper.toDBString(resMap.getMapData().getSpawnPosition());
        String newChanged = getResetChanged();

        if (!dbUpdateResetMap(mapId, newChanged, newPosition)) return false;
        this.changedObjects = newChanged;
        this.allChangedObjectMappedById = null;
        this.allObject = null;
        this.map = null;
        this.mHero = null;
        this.currentPosition = newPosition;
        mUser.getUData().setPotCurrentMap(mapId);
        return true;
    }

    /**
     * Gen lần đầu khi mới tạo map
     *
     * @param mUser
     * @param mHero
     * @return
     */
    public String genMap(MyUser mUser, Map<Integer, LabyrinthHero> mHero) {
        List<LabyrinthMap> aMap = new ArrayList<>();
        List<PotAbstractObject> allSupportAndMonsterObj = getAllSupportStationObjectAndMonsterObject();
        for (PotAbstractObject obj : allSupportAndMonsterObj) {
            LabyrinthMap map;
            if ("monster".equals(obj.getType())) {
                PotMonsterObject monsterObject = (PotMonsterObject) obj;
                map = LabyrinthMap.builder().type(obj.getId()).row(monsterObject.rank).build();
            } else {
                map = LabyrinthMap.builder().type(obj.getId()).row(-1).build();
            }
            aMap.add(map);
        }
        List<LabyrinthHero> aHero = new ArrayList<>(mHero.values());
        LabyrinthHero supportCloneHero = getCloneSupportHero(mUser, aHero);
        List<UserTeamEntity> aUserTeam = dbGetUserTeam(mUser.getUser().getPower());
        Collections.sort(aUserTeam, Comparator.comparingLong(UserTeamEntity::getPower));
        for (int i = aUserTeam.size() - 1; i >= 1; i--) {
            if (aUserTeam.get(i).userId == aUserTeam.get(i - 1).getUserId()) aUserTeam.remove(i);
        }
        int index = 0;
        for (LabyrinthMap map : aMap) {
            if (map.row == -1) {
                map.aHero = toWagonHero(mUser, supportCloneHero);
                for (HeroInfoEntity hero : map.aHero) {
                    reCalculateSpecialPoint(mUser, hero);
                }
            } else {
                UserTeamEntity uTeam = aUserTeam.get(index);
                map.team = new Gson().fromJson(uTeam.data, BattleTeam.class);
                for (HeroInfoEntity hero : map.team.getAHero()) {
                    if (hero != null) reCalculateSpecialPoint(mUser, hero);
                }
                map.team.increasePowerPercent(CfgPot.getXPower(map.row));
                index++;
            }
        }
        return new Gson().toJson(aMap);
    }

    private void reCalculateSpecialPoint(MyUser mUser, HeroInfoEntity hero) {
        UserHeroEntity uHero = new UserHeroEntity(mUser.getUser().getId(), hero);
        uHero.calculatePointHero(mUser);
        hero.point.copySpecialValue(uHero.getPoint());
    }

    public String getResetChanged() {
        if (getAllChangedObjectBeforeMappedById() == null || getAllChangedObjectBeforeMappedById().isEmpty()) return "";
        Map<Integer, PotAbstractObject> allMChangedObject = new HashMap<>(getAllChangedObjectBeforeMappedById());
        allMChangedObject.values().removeIf(obj -> !"chest".equals(obj.getType()));

        return CfgPot.toJson(allMChangedObject);
    }

    private LabyrinthHero getCloneSupportHero(MyUser mUser, List<LabyrinthHero> aHero) {
        aHero.sort(Comparator.comparingLong(hero -> hero.getPower(mUser)));
        if (aHero.size() > 1) return aHero.get(aHero.size() - 2);
        return aHero.get(0);
    }

    private List<HeroInfoEntity> toWagonHero(MyUser mUser, LabyrinthHero cloneHero) {
        List<HeroInfoEntity> aHero = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            if (cloneHero.id > 0) {
                UserHeroEntity uHero = mUser.getResources().getHero(cloneHero.id);
                aHero.add(uHero.toHeroInfo());
            } else {
                aHero.add(cloneHero.hero.cloneHero());
            }
        }
        List<Integer> usedIds = new ArrayList<>();
        for (HeroInfoEntity hero : aHero) {
            ResHeroEntity resHero = ResHero.getHero(CfgLabyrinth.getCloneHeroId());
            while (usedIds.contains(resHero.getHero5Star())) {
                resHero = ResHero.getHero(CfgLabyrinth.getCloneHeroId());
            }
            usedIds.add(resHero.getHero5Star());

            if (hero.star <= 5) hero.heroId = resHero.getHero5Star();
            else if (hero.star >= 6 && hero.star <= 8) hero.heroId = resHero.getHero6Star();
            else hero.heroId = resHero.getHeroId10Star();
        }
        return aHero;
    }

    public int getBuffFountain() {
        int totalBuff = 0;
        List<Integer> relicIds = getListRelic();
        for (int i = 0; i < relicIds.size(); i++) {
            ResRelicEntity resRelic = CfgPot.getRelic(relicIds.get(i));
            if (resRelic != null) totalBuff += resRelic.getBuffFountain();
        }
        return totalBuff;
    }
    //region Database Access
    public boolean dbUpdate(Object... values) {
        return dbUpdate(Arrays.stream(values).collect(Collectors.toList()));
    }

    public boolean dbUpdate(List<Object> values) {
        return DBJPA.update("user_labyrinth", values, Arrays.asList("user_id", userId));
    }

    public boolean dbUpdateResetMap(int mapId, String newChanged, String newPosition) {
        EntityManager session = null;
        try {
            //region Update db
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            Query query = session.createNativeQuery("update user_data set pot_current_map=:mapId where user_id=:userId");
            query.setParameter("mapId", mapId);
            query.setParameter("userId", userId);
            query.executeUpdate();

            query = session.createNativeQuery("update user_pot_map set changed_objects=:newChanged, current_position=:newPosition where user_id=:userId");
            query.setParameter("newChanged", newChanged);
            query.setParameter("newPosition", newPosition);
            query.setParameter("userId", userId);
            query.executeUpdate();
            session.getTransaction().commit();
            return true;
            //endregion
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }

        return false;
    }

    public List<UserTeamEntity> dbGetUserTeam(long power) {
        List<UserTeamEntity> aUserTeam = new ArrayList<>();
        aUserTeam.addAll(DBJPA.getList("user_team", new ArrayList<>(), "where server_id>=4 and team_id=" + TeamType.ARENA_CRYSTAL_ATK.value + " and power>" + power + " order by power asc limit 25", UserTeamEntity.class));
        aUserTeam.addAll(DBJPA.getList("user_team", new ArrayList<>(), "where server_id>=4 and team_id=" + TeamType.ARENA_CRYSTAL_ATK.value + " and power<" + power + " order by power desc limit 25", UserTeamEntity.class));
        return aUserTeam;
    }
    //endregion
}
