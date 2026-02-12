package monster.dao.mapping.main;

import grep.helper.StringHelper;
import monster.config.CfgPot;
import monster.controller.AHandler;
import monster.dao.mapping.UserPotMapEntity;
import protocol.Pbmethod;

import java.util.Collections;
import java.util.List;
import java.util.Map;

public class PotMonsterObject extends PotAbstractObject {
    public boolean isDead;
    public int rank;

    public PotMonsterObject(int id, String type, CoordinateObject size, CoordinateObject location, boolean isDead, int rank) {
        super(id, type, size, location);
        this.isDead = isDead;
        this.rank = rank;
    }

    @Override
    public PotAbstractObject getInteract(int triggerType, List<CoordinateObject> railWay, CoordinateObject destination, CoordinateObject locationNext) {
//        if (triggerType == TRIGGER_FIRE_BY_TURRET && !isDead) {
//            return new PotMonsterObject(id, type, size, location, true, rank);
//        }

        return this;
    }

    public PotAbstractObject getInteract(int triggerType, boolean isWin) {
        if ((triggerType == TRIGGER_FIRE_BY_TURRET || (triggerType == TRIGGER_NORMAL && isWin)) && !isDead) {
            return new PotMonsterObject(id, type, size, location, true, rank);
        }

        return this;
    }

    public boolean updateWhenAttack(UserPotMapEntity userPotMap, List<Long> way, protocol.Pbmethod.ListCommonVector.Builder collapseGroundBuilder, boolean isWin) {
        if (collapseGroundBuilder.getAVector(0).getALong(0) == FAIL) return false;
//        protocol.Pbmethod.ListCommonVector.Builder builder = protocol.Pbmethod.ListCommonVector.newBuilder();

        Map<Integer, PotAbstractObject> allObjectChangeThisTimeMappedById = userPotMap.getAllObjectChangeThisTimeMappedById(Collections.singletonList(this), TRIGGER_NORMAL, null, null, null, isWin);
        Map<Integer, PotAbstractObject> newAllChangedObjectMappedById = userPotMap.getNewAllChangedObjectMappedById(allObjectChangeThisTimeMappedById);

        String allObjectChangeThisTimeAsJson = CfgPot.toJson(allObjectChangeThisTimeMappedById);
        String newAllChangedObjectAsJson = CfgPot.toJson(newAllChangedObjectMappedById);
        int newX = way.get(way.size() - 2).intValue();
        int newY = way.get(way.size() - 1).intValue();
        CoordinateObject newPosition = new CoordinateObject(newX, newY);

        if (!dbUpdateInteract(userPotMap, allObjectChangeThisTimeAsJson, StringHelper.toDBString(newPosition))) {
//            builder.addAVector(handler.getCommonVector(FAIL, lastPosition.getX(), lastPosition.getY()));
            return false;
        }

        //Cache
        userPotMap.setCurrentPosition(StringHelper.toDBString(newPosition));
        userPotMap.setChangedObjects(newAllChangedObjectAsJson);
        userPotMap.getAllObjectMappedById().putAll(allObjectChangeThisTimeMappedById);
        userPotMap.setAllChangedObjectMappedById(newAllChangedObjectMappedById);

//        builder.addAVector(handler.getCommonVector(SUCCESS));
//        for (int i = 1; i < collapseGroundBuilder.getAVectorCount(); i++) {
//            builder.addAVector(collapseGroundBuilder.getAVector(i));
//        }
//        builder.addAVector(Pbmethod.CommonVector.newBuilder().addALong(CHEST).addAllALong(bonus).addAString(newStrChanged));
        return true;
    }

    @Override
    public Pbmethod.ListCommonVector.Builder doInteractAndGetBuilder(AHandler handler, UserPotMapEntity userPotMap, List<Long> way, CoordinateObject lastPosition, protocol.Pbmethod.ListCommonVector.Builder collapseGroundBuilder) {
        return null;
    }

    @Override
    public PotAbstractObject getMoveByRail(List<CoordinateObject> railWay, CoordinateObject ralStep) {
        return null;
    }

    @Override
    public PotAbstractObject getFireByTurret() {
        return null;
    }

    @Override
    public PotAbstractObject getMoveBySwitch(CoordinateObject locationNext) {
        return null;
    }

    @Override
    public String toJson() {
        return StringHelper.toDBString(this);
    }

    @Override
    public boolean update(UserPotMapEntity userPotMap, List<Long> way, Pbmethod.ListCommonVector.Builder collapseGroundBuilder) {
        return false;
    }
}
