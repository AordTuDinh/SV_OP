package monster.dao.mapping.main;

import grep.helper.StringHelper;
import monster.config.CfgPot;
import monster.controller.AHandler;
import monster.dao.mapping.UserPotMapEntity;
import protocol.Pbmethod;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class PotJumpGateEntranceObject extends PotAbstractObject {
    public boolean isActive;

    public PotJumpGateEntranceObject(int id, String type, CoordinateObject size, CoordinateObject location, boolean isActive) {
        super(id, type, size, location);
        this.isActive = isActive;
    }

    @Override
    public PotAbstractObject getInteract(int triggerType, List<CoordinateObject> railWay, CoordinateObject destination, CoordinateObject locationNext) {
        if (triggerType == TRIGGER_NORMAL && isActive)
            return new PotJumpGateEntranceObject(id, type, size, location, false);

        return this;
    }

    @Override
    public Pbmethod.ListCommonVector.Builder doInteractAndGetBuilder(AHandler handler, UserPotMapEntity userPotMap, List<Long> way, CoordinateObject lastPosition, protocol.Pbmethod.ListCommonVector.Builder collapseGroundBuilder) {
        if (collapseGroundBuilder.getAVector(0).getALong(0) == FAIL) return collapseGroundBuilder;

        protocol.Pbmethod.ListCommonVector.Builder builder = protocol.Pbmethod.ListCommonVector.newBuilder();
        PotAbstractObject linkObject = userPotMap.getJumpGateExitActive();
        CoordinateObject newPosition = userPotMap.getNewPositionByJumpGate(linkObject);
        if (newPosition == null) {
            builder.addAVector(handler.getCommonVector(FAIL, lastPosition.getX(), lastPosition.getY()));
            return builder;
        }

        Map<Integer,PotAbstractObject> allObjectChangeThisTimeMappedById = userPotMap.getAllObjectChangeThisTimeMappedById(Collections.singletonList(this), TRIGGER_NORMAL);
        Map<Integer, PotAbstractObject> newAllChangedObjectMappedById = userPotMap.getNewAllChangedObjectMappedById(allObjectChangeThisTimeMappedById);

        String allObjectChangeThisTimeAsJson = CfgPot.toJson(allObjectChangeThisTimeMappedById);
        String newAllChangedObjectAsJson = CfgPot.toJson(newAllChangedObjectMappedById);

        //Update db vị trí
        if (!dbUpdateInteract(userPotMap, newAllChangedObjectAsJson, StringHelper.toDBString(newPosition))) {
            builder.addAVector(handler.getCommonVector(FAIL, lastPosition.getX(), lastPosition.getY()));
            return builder;
        }

        //Cache
        userPotMap.setCurrentPosition(StringHelper.toDBString(newPosition));
        userPotMap.setChangedObjects(newAllChangedObjectAsJson);
        userPotMap.getAllObjectMappedById().putAll(allObjectChangeThisTimeMappedById);
        userPotMap.setAllChangedObjectMappedById(newAllChangedObjectMappedById);

        builder.addAVector(handler.getCommonVector(SUCCESS));
        for (int i = 1; i < collapseGroundBuilder.getAVectorCount(); i++) {
            builder.addAVector(collapseGroundBuilder.getAVector(i));
        }
        builder.addAVector(Pbmethod.CommonVector.newBuilder().addAllALong(Arrays.asList((long) JUMPGATE_ENTRANCE, (long) newPosition.getX(), (long) newPosition.getY()))
                .addAString(allObjectChangeThisTimeAsJson));

        return builder;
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
