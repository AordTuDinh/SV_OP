package monster.dao.mapping.main;

import grep.helper.StringHelper;
import monster.controller.AHandler;
import monster.dao.mapping.UserPotMapEntity;
import protocol.Pbmethod;

import java.util.List;

public class PotDoorObject extends PotAbstractObject {
    public boolean isOpen;

    public PotDoorObject(int id, String type, CoordinateObject size, CoordinateObject location, boolean isOpen) {
        super(id, type, size, location);
        this.isOpen = isOpen;
    }

    @Override
    public PotAbstractObject getInteract(int triggerType, List<CoordinateObject> railWay, CoordinateObject destination, CoordinateObject locationNext) {
        if (triggerType == TRIGGER_NORMAL){
            return new PotDoorObject(id, type, size, location, !isOpen);
        }


        return this;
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
