package monster.dao.mapping.main;

import grep.helper.StringHelper;
import monster.config.CfgPot;
import monster.controller.AHandler;
import monster.dao.mapping.UserPotMapEntity;
import protocol.Pbmethod;

import java.util.Collections;
import java.util.List;
import java.util.Map;

public class PotHealingRiceObject extends PotAbstractObject {
    public boolean isAvailable;

    public PotHealingRiceObject(int id, String type, CoordinateObject size, CoordinateObject location, boolean isAvailable) {
        super(id, type, size, location);
        this.isAvailable = isAvailable;
    }

    @Override
    public PotAbstractObject getInteract(int triggerType, List<CoordinateObject> railWay, CoordinateObject destination, CoordinateObject locationNext) {
        if (triggerType == TRIGGER_NORMAL && isAvailable)
            return new PotHealingRiceObject(id, type, size, location, false);
        return this;
    }

    @Override
    public boolean update(UserPotMapEntity userPotMap, List<Long> way, Pbmethod.ListCommonVector.Builder collapseGroundBuilder) {
        if (collapseGroundBuilder.getAVector(0).getALong(0) == FAIL) return false;

        Map<Integer, PotAbstractObject> allObjectChangeThisTimeMappedById = userPotMap.getAllObjectChangeThisTimeMappedById(Collections.singletonList(this), TRIGGER_NORMAL);
        Map<Integer, PotAbstractObject> newAllChangedObjectMappedById = userPotMap.getNewAllChangedObjectMappedById(allObjectChangeThisTimeMappedById);

        String allObjectChangeThisTimeAsJson = CfgPot.toJson(allObjectChangeThisTimeMappedById);
        String newAllChangedObjectAsJson = CfgPot.toJson(newAllChangedObjectMappedById);
        int newX = way.get(way.size() - 2).intValue();
        int newY = way.get(way.size() - 1).intValue();
        CoordinateObject newPosition = new CoordinateObject(newX, newY);

        if (!dbUpdateInteract(userPotMap, allObjectChangeThisTimeAsJson, StringHelper.toDBString(newPosition))) {
            return false;
        }

        //Cache
        userPotMap.setCurrentPosition(StringHelper.toDBString(newPosition));
        userPotMap.setChangedObjects(newAllChangedObjectAsJson);
        userPotMap.getAllObjectMappedById().putAll(allObjectChangeThisTimeMappedById);
        userPotMap.setAllChangedObjectMappedById(newAllChangedObjectMappedById);

        return true;
    }

    @Override
    public protocol.Pbmethod.ListCommonVector.Builder doInteractAndGetBuilder(AHandler handler, UserPotMapEntity userPotMap, List<Long> way, CoordinateObject lastPosition, protocol.Pbmethod.ListCommonVector.Builder collapseGroundBuilder) {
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
}
