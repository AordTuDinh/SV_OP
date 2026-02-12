package monster.dao.mapping.main;

import grep.helper.StringHelper;
import monster.controller.AHandler;
import monster.dao.mapping.UserPotMapEntity;
import protocol.Pbmethod;

import java.util.List;

public class PotBlockObject extends PotAbstractObject {
    public PotBlockObject(int id, String type, CoordinateObject size, CoordinateObject location) {
        super(id, type, size, location);
    }

    public PotAbstractObject getInteract(int triggerType, List<CoordinateObject> railWay, CoordinateObject destination, CoordinateObject locationNext) {
        switch (triggerType) {
            case TRIGGER_MOVE_BY_RAIL:
                return getMoveByRail(railWay, destination);
            case TRIGGER_MOVE_BY_SWITCH:
                return getMoveBySwitch(locationNext);
        }

        return this;
    }

    @Override
    public Pbmethod.ListCommonVector.Builder doInteractAndGetBuilder
            (AHandler handler, UserPotMapEntity userPotMap, List<Long> way, CoordinateObject lastPosition, protocol.Pbmethod.ListCommonVector.Builder collapseGroundBuilder) {
        return null;
    }

    @Override
    public PotAbstractObject getMoveByRail(List<CoordinateObject> railWay, CoordinateObject ralStep) {
        int step = ralStep.equals(location) ? -1 : 1;

        for (int i = 0; i < railWay.size(); i++) {
            if (i == 0 && step == -1) return this;
            if (i == railWay.size() - 1 && step == 1) return this;
            if (railWay.get(i).equals(location)) {
                CoordinateObject newLocation = new CoordinateObject(railWay.get(i + step).x, railWay.get(i + step).y);
                return new PotBlockObject(id, type, size, newLocation);
            }
        }

        return this;
    }

    @Override
    public PotAbstractObject getFireByTurret() {
        return this;
    }

    @Override
    public PotAbstractObject getMoveBySwitch(CoordinateObject locationNext) {
        if (locationNext.equals(location)) return this;
        return new PotBlockObject(id, type, size, new CoordinateObject(locationNext.x, locationNext.y));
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
