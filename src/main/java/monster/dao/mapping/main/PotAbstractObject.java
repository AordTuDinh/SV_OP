package monster.dao.mapping.main;

import grep.database.DBJPA;
import grep.helper.GUtil;
import grep.log.Logs;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import monster.controller.AHandler;
import monster.dao.mapping.UserPotMapEntity;

import javax.persistence.EntityManager;
import javax.persistence.Query;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public abstract class PotAbstractObject {
    int id;
    String type;
    CoordinateObject size;
    CoordinateObject location;

    public static final int SUCCESS = 1;
    public static final int FAIL = 0;

    public static final int PORTAL = 1;
    public static final int SWITCH = 2;
    public static final int TURRET = 3;
    public static final int RAIL = 4;
    public static final int COLLAPSE_GROUND = 5;
    public static final int JUMPGATE_EXIT = 6;
    public static final int JUMPGATE_ENTRANCE = 7;
    public static final int CHEST = 8;


    public static final int TRIGGER_NORMAL = 1;
    public static final int TRIGGER_MOVE_BY_RAIL = 2;
    public static final int TRIGGER_MOVE_BY_SWITCH = 3;
    public static final int TRIGGER_FIRE_BY_TURRET = 4;
    public static final int TRIGGER_ACTIVE_JUMPGATE_EXIT = 5;

    public abstract PotAbstractObject getInteract(int triggerType, List<CoordinateObject> railWay, CoordinateObject destination, CoordinateObject locationNext);

    public abstract protocol.Pbmethod.ListCommonVector.Builder doInteractAndGetBuilder
            (AHandler handler, UserPotMapEntity userPotMap, List<Long> way, CoordinateObject lastPosition, protocol.Pbmethod.ListCommonVector.Builder collapseGroundBuilder);

    public abstract PotAbstractObject getMoveByRail(List<CoordinateObject> railWay, CoordinateObject ralStep);

    public abstract PotAbstractObject getFireByTurret();

    public abstract PotAbstractObject getMoveBySwitch(CoordinateObject locationNext);

    public abstract String toJson();

    public abstract boolean update(UserPotMapEntity userPotMap, List<Long> way, protocol.Pbmethod.ListCommonVector.Builder collapseGroundBuilder);

    public List<CoordinateObject> getALocation() {
        List<CoordinateObject> aLocation = new ArrayList<>();

        for (int i = 0; i < size.getX(); i++) {
            for (int j = 0; j < size.getY(); j++) {
                aLocation.add(new CoordinateObject(location.x + i, location.y + j));
                if ("rail".equals(type)){
                    PotRailObject railObject = (PotRailObject) this;
                    aLocation.add(new CoordinateObject(railObject.station.x + i, railObject.station.y + j));
                }
            }
        }


        return aLocation;
    }

    public List<CoordinateObject> getANearLocation() {
        List<CoordinateObject> aNearLocation = new ArrayList<>();
        List<CoordinateObject> aLocation = getALocation();

        for (int i = 0; i < size.getX() + 1; i++) {
            for (int j = 0; j < size.getY() + 1; j++) {
                //BỎ qua các vị trí góc
                if ((i == 0 || i == size.getX()) && (j == 0 || j == size.getY())) continue;

                aNearLocation.add(new CoordinateObject(location.x - 1 + i, location.y - 1 + j));
            }
        }

        for (Iterator<CoordinateObject> iterator = aNearLocation.iterator(); iterator.hasNext(); ) {
            CoordinateObject nearLocation = iterator.next();

            for (CoordinateObject location : aLocation) {
                if (nearLocation.equals(location)) {
                    iterator.remove();
                    break;
                }
            }
        }

        return aNearLocation;
    }

    public boolean isMe(CoordinateObject someLocation){
        List<CoordinateObject> aLocation = getALocation();

        for (CoordinateObject myLocation : aLocation){
            if (myLocation.equals(someLocation)) return true;
        }

        return false;
    }

    public static boolean dbUpdateInteract(UserPotMapEntity userPotMap, String newStrChanged, String newPosition) {
        int userId = userPotMap.getUserId();
        int mapId = userPotMap.getMapId();
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            Query query = session.createNativeQuery("update user_pot_map set changed_objects=:newStrChanged, current_position =:newPosition where user_id=:userId and map_id=:mapId");
            query.setParameter("newStrChanged", newStrChanged);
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
