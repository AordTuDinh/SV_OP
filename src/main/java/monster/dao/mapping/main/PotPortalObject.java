package monster.dao.mapping.main;

import grep.database.DBJPA;
import grep.helper.GUtil;
import grep.helper.StringHelper;
import grep.log.Logs;
import monster.controller.AHandler;
import monster.dao.mapping.UserPotMapEntity;
import protocol.Pbmethod;

import javax.persistence.EntityManager;
import javax.persistence.Query;
import java.util.List;

public class PotPortalObject extends PotAbstractObject {
    public int linkId;

    public PotPortalObject(int id, String type, CoordinateObject size, int linkId, CoordinateObject location) {
        super(id, type, size, location);
        this.linkId = linkId;
    }


    @Override
    public PotAbstractObject getInteract(int triggerType, List<CoordinateObject> railWay, CoordinateObject destination, CoordinateObject locationNext) {
        return this;
    }

    @Override
    public protocol.Pbmethod.ListCommonVector.Builder doInteractAndGetBuilder
            (AHandler handler, UserPotMapEntity userPotMap, List<Long> way, CoordinateObject lastPosition, protocol.Pbmethod.ListCommonVector.Builder collapseGroundBuilder) {
        if (collapseGroundBuilder.getAVector(0).getALong(0) == FAIL) return collapseGroundBuilder;

        protocol.Pbmethod.ListCommonVector.Builder builder = protocol.Pbmethod.ListCommonVector.newBuilder();
        PotAbstractObject linkObject = userPotMap.getAllObjectMappedById().get(this.linkId);
        CoordinateObject newPosition = userPotMap.getNewPositionByPortal(linkObject);
        if (newPosition == null) {
            builder.addAVector(handler.getCommonVector(FAIL, lastPosition.getX(), lastPosition.getY()));
            return builder;
        }

        //Update db vị trí
        if (!dbUpdateInteract(userPotMap, StringHelper.toDBString(newPosition))) {
            builder.addAVector(handler.getCommonVector(FAIL, lastPosition.getX(), lastPosition.getY()));
            return builder;
        }


        //Cache
        userPotMap.setCurrentPosition(StringHelper.toDBString(newPosition));

        builder.addAVector(handler.getCommonVector(SUCCESS));
        for (int i = 1; i < collapseGroundBuilder.getAVectorCount(); i++) {
            builder.addAVector(collapseGroundBuilder.getAVector(i));
        }
        builder.addAVector(handler.getCommonVector(PORTAL, newPosition.getX(), newPosition.getY()));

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

    public boolean dbUpdateInteract(UserPotMapEntity userPotMap, String newPosition) {
        int mapId = userPotMap.getMapId();
        int userId = userPotMap.getUserId();
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            Query query = session.createNativeQuery("update user_pot_map set current_position =:newPosition where user_id=:userId and map_id=:mapId");
            query.setParameter("newPosition", newPosition);
            query.setParameter("userId", userId);
            query.setParameter("mapId", mapId);
            query.executeUpdate();
            session.getTransaction().commit();
            return true;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }

        return false;
    }
}
