package monster.dao.mapping.main;

import grep.helper.StringHelper;
import monster.config.CfgPot;
import monster.controller.AHandler;
import monster.dao.mapping.UserPotMapEntity;
import protocol.Pbmethod;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class PotSwitchDoorObject extends PotAbstractObject {
    public List<Integer> linkId;

    public PotSwitchDoorObject(int id, String type, CoordinateObject size, List<Integer> linkId, CoordinateObject location) {
        super(id, type, size, location);
        this.linkId = linkId;
    }

    @Override
    public PotAbstractObject getInteract(int triggerType, List<CoordinateObject> railWay, CoordinateObject destination, CoordinateObject locationNext) {
        return null;
    }

    @Override
    public Pbmethod.ListCommonVector.Builder doInteractAndGetBuilder
            (AHandler handler, UserPotMapEntity userPotMap, List<Long> way, CoordinateObject lastPosition, protocol.Pbmethod.ListCommonVector.Builder collapseGroundBuilder) {
        if (collapseGroundBuilder.getAVector(0).getALong(0) == FAIL) return collapseGroundBuilder;
        protocol.Pbmethod.ListCommonVector.Builder builder = protocol.Pbmethod.ListCommonVector.newBuilder();
        List<PotAbstractObject> aLinkObj = new ArrayList<>();
        for (int linkId : linkId) {
            PotAbstractObject linkObj = userPotMap.getAllObjectMappedById().get(linkId);
            if (linkObj != null) aLinkObj.add(linkObj);
        }

        Map<Integer,PotAbstractObject> allObjectChangeThisTimeMappedById = userPotMap.getAllObjectChangeThisTimeMappedById(aLinkObj, TRIGGER_NORMAL);
        Map<Integer, PotAbstractObject> newAllChangedObjectMappedById = userPotMap.getNewAllChangedObjectMappedById(allObjectChangeThisTimeMappedById);

        String allObjectChangeThisTimeAsJson = CfgPot.toJson(allObjectChangeThisTimeMappedById);
        String newAllChangedObjectAsJson = CfgPot.toJson(newAllChangedObjectMappedById);

        int newX = way.get(way.size() - 2).intValue();
        int newY = way.get(way.size() - 1).intValue();
        CoordinateObject newPosition = new CoordinateObject(newX, newY);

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
        builder.addAVector(Pbmethod.CommonVector.newBuilder().addALong(SWITCH).addALong(this.id).addAString(allObjectChangeThisTimeAsJson));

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
