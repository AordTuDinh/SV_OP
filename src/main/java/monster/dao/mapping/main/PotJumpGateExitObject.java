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

public class PotJumpGateExitObject extends PotAbstractObject {
    public boolean isActive;

    public PotJumpGateExitObject(int id, String type, CoordinateObject size, CoordinateObject location, boolean isActive) {
        super(id, type, size, location);
        this.isActive = isActive;
    }

    @Override
    public PotAbstractObject getInteract(int triggerType, List<CoordinateObject> railWay, CoordinateObject destination, CoordinateObject locationNext) {
        if (triggerType == TRIGGER_NORMAL) return new PotJumpGateExitObject(id, type, size, location, false);
        if (triggerType == TRIGGER_ACTIVE_JUMPGATE_EXIT) return new PotJumpGateExitObject(id, type, size, location, true);

        return this;
    }

    @Override
    public Pbmethod.ListCommonVector.Builder doInteractAndGetBuilder(AHandler handler, UserPotMapEntity userPotMap, List<Long> way, CoordinateObject lastPosition, protocol.Pbmethod.ListCommonVector.Builder collapseGroundBuilder) {
        if (collapseGroundBuilder.getAVector(0).getALong(0) == FAIL) return collapseGroundBuilder;

        protocol.Pbmethod.ListCommonVector.Builder builder = protocol.Pbmethod.ListCommonVector.newBuilder();
        List<PotAbstractObject> aLinkObj = userPotMap.getAllJumpGateExitExceptId(this.id);

        Map<Integer, PotAbstractObject> allObjectChangeThisTimeMappedById = userPotMap.getAllObjectChangeThisTimeMappedById(aLinkObj, TRIGGER_NORMAL);
        allObjectChangeThisTimeMappedById.putAll(userPotMap.getAllObjectChangeThisTimeMappedById(Collections.singletonList(this), TRIGGER_ACTIVE_JUMPGATE_EXIT));

        Map<Integer, PotAbstractObject> newAllChangedObjectMappedById = userPotMap.getNewAllChangedObjectMappedById(allObjectChangeThisTimeMappedById);

        String newStrChanged = CfgPot.toJson(allObjectChangeThisTimeMappedById);
        String newStrAllChanged = CfgPot.toJson(newAllChangedObjectMappedById);

        int newX = way.get(way.size() - 2).intValue();
        int newY = way.get(way.size() - 1).intValue();
        CoordinateObject newPosition = new CoordinateObject(newX, newY);

        //Update db vị trí
        if (!dbUpdateInteract(userPotMap, newStrAllChanged, StringHelper.toDBString(newPosition))) {
            builder.addAVector(handler.getCommonVector(FAIL, lastPosition.getX(), lastPosition.getY()));
            return builder;
        }

        //Cache
        userPotMap.setCurrentPosition(StringHelper.toDBString(newPosition));
        userPotMap.setChangedObjects(newStrAllChanged);
        userPotMap.getAllObjectMappedById().putAll(allObjectChangeThisTimeMappedById);
        userPotMap.setAllChangedObjectMappedById(newAllChangedObjectMappedById);

        builder.addAVector(handler.getCommonVector(SUCCESS));
        for (int i = 1; i < collapseGroundBuilder.getAVectorCount(); i++) {
            builder.addAVector(collapseGroundBuilder.getAVector(i));
        }
        builder.addAVector(Pbmethod.CommonVector.newBuilder().addAllALong(Arrays.asList((long) JUMPGATE_EXIT, (long) newPosition.getX(), (long) newPosition.getY()))
                .addAString(newStrChanged));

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
