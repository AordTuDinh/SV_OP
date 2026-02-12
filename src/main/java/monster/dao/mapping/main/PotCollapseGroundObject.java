package monster.dao.mapping.main;

import grep.helper.StringHelper;
import monster.controller.AHandler;
import monster.dao.mapping.UserPotMapEntity;
import protocol.Pbmethod;

import java.util.List;

public class PotCollapseGroundObject extends PotAbstractObject {
    public boolean isActive;

    public PotCollapseGroundObject(int id, String type, CoordinateObject size, CoordinateObject location, boolean isActive) {
        super(id, type, size, location);
        this.isActive = isActive;
    }

    @Override
    public PotAbstractObject getInteract(int triggerType, List<CoordinateObject> railWay, CoordinateObject destination, CoordinateObject locationNext) {
        if (triggerType == TRIGGER_NORMAL && isActive)
            return new PotCollapseGroundObject(id, type, size, location, false);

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
