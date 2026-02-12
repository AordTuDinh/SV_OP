package monster.dao.mapping.main;

import grep.helper.StringHelper;
import monster.config.CfgPot;
import monster.controller.AHandler;
import monster.dao.mapping.UserPotMapEntity;
import protocol.Pbmethod;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class PotSwitchBlockObject extends PotAbstractObject {
    public List<Integer> linkId;
    public List<CoordinateObject> linkLocation;
    public List<CoordinateObject> linkLocationNext;

    public PotSwitchBlockObject(int id, String type, CoordinateObject size, List<Integer> linkId, CoordinateObject location,
                                List<CoordinateObject> linkLocation, List<CoordinateObject> linkLocationNext) {
        super(id, type, size, location);
        this.linkId = linkId;
        this.linkLocation = linkLocation;
        this.linkLocationNext = linkLocationNext;
    }

    @Override
    public PotAbstractObject getInteract(int triggerType, List<CoordinateObject> railWay, CoordinateObject destination, CoordinateObject locationNext) {
        return this;
    }

    @Override
    public Pbmethod.ListCommonVector.Builder doInteractAndGetBuilder(AHandler handler, UserPotMapEntity userPotMap, List<Long> way, CoordinateObject lastPosition
            , protocol.Pbmethod.ListCommonVector.Builder collapseGroundBuilder) {
        if (collapseGroundBuilder.getAVector(0).getALong(0) == FAIL) return collapseGroundBuilder;
        protocol.Pbmethod.ListCommonVector.Builder builder = protocol.Pbmethod.ListCommonVector.newBuilder();
        List<PotAbstractObject> aLinkObj = new ArrayList<>();

        for (int linkId : linkId) {
            PotAbstractObject linkObj = userPotMap.getAllObjectMappedById().get(linkId);
            if (linkObj != null) aLinkObj.add(linkObj);
        }

        List<CoordinateObject> aLocationNext = getALocationNext(aLinkObj);

        Map<Integer,PotAbstractObject> allObjectChangeThisTimeMappedById = userPotMap.getAllObjectChangeThisTimeMappedById(aLinkObj, TRIGGER_MOVE_BY_SWITCH, null, null, aLocationNext,false);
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
        return this;
    }

    @Override
    public PotAbstractObject getFireByTurret() {
        return this;
    }

    @Override
    public PotAbstractObject getMoveBySwitch(CoordinateObject locationNext) {
        return this;
    }

    @Override
    public String toJson() {
        return StringHelper.toDBString(this);
    }

    @Override
    public boolean update(UserPotMapEntity userPotMap, List<Long> way, Pbmethod.ListCommonVector.Builder collapseGroundBuilder) {
        return false;
    }

    private List<CoordinateObject> getALocationNext(List<PotAbstractObject> aLinkObj) {
        List<CoordinateObject> aLocationNext = new ArrayList<>();
        for (int i = 0; i < linkId.size(); i++) {
            PotAbstractObject linkObj = aLinkObj.get(i);
            aLocationNext.add(linkObj.getLocation().equals(linkLocation.get(i)) ?
                    new CoordinateObject(linkLocationNext.get(i)) : new CoordinateObject(linkLocation.get(i)));
        }

        return aLocationNext;
    }
}
