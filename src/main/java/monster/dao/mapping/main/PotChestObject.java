package monster.dao.mapping.main;

import grep.helper.StringHelper;
import monster.config.CfgPot;
import monster.controller.AHandler;
import monster.dao.mapping.UserPotMapEntity;
import monster.service.user.Bonus;
import protocol.Pbmethod;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class PotChestObject extends PotAbstractObject {
    public boolean isOpen;
    public int quality;
    public int bonusId;

    public PotChestObject(int id, String type, CoordinateObject size, CoordinateObject location, boolean isOpen, int quality, int bonusId) {
        super(id, type, size, location);
        this.isOpen = isOpen;
        this.quality = quality;
        this.bonusId = bonusId;
    }

    @Override
    public PotAbstractObject getInteract(int triggerType, List<CoordinateObject> railWay, CoordinateObject destination, CoordinateObject locationNext) {
        if (triggerType == TRIGGER_NORMAL && !isOpen) {
            return new PotChestObject(id, type, size, location, true, quality, bonusId);
        }

        return this;
    }

    @Override
    public Pbmethod.ListCommonVector.Builder doInteractAndGetBuilder(AHandler handler, UserPotMapEntity userPotMap, List<Long> way, CoordinateObject lastPosition, Pbmethod.ListCommonVector.Builder collapseGroundBuilder) {
        if (collapseGroundBuilder.getAVector(0).getALong(0) == FAIL) return collapseGroundBuilder;
        protocol.Pbmethod.ListCommonVector.Builder builder = protocol.Pbmethod.ListCommonVector.newBuilder();

        Map<Integer, PotAbstractObject> allObjectChangeThisTimeMappedById = userPotMap.getAllObjectChangeThisTimeMappedById(Collections.singletonList(this), TRIGGER_NORMAL);
        Map<Integer, PotAbstractObject> newAllChangedObjectMappedById = userPotMap.getNewAllChangedObjectMappedById(allObjectChangeThisTimeMappedById);

        String allObjectChangeThisTimeAsJson = CfgPot.toJson(allObjectChangeThisTimeMappedById);
        String newAllChangedObjectAsJson = CfgPot.toJson(newAllChangedObjectMappedById);
        int newX = way.get(way.size() - 2).intValue();
        int newY = way.get(way.size() - 1).intValue();
        CoordinateObject newPosition = new CoordinateObject(newX, newY);

        List<Long> bonus = new ArrayList<>();
        if (!isOpen) {
            bonus = Bonus.receiveListItem(handler.getMUser(), "pot_open_chest", CfgPot.mBonus.get(bonusId));
            if (bonus.isEmpty()) {
                builder.addAVector(handler.getCommonVector(FAIL, lastPosition.getX(), lastPosition.getY()));
                return builder;
            }
        }

        if (!dbUpdateInteract(userPotMap, allObjectChangeThisTimeAsJson, StringHelper.toDBString(newPosition))) {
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
        builder.addAVector(Pbmethod.CommonVector.newBuilder().addALong(CHEST).addAllALong(bonus).addAString(allObjectChangeThisTimeAsJson));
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
}
