package monster.dao.mapping.main;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import lombok.Data;
import lombok.Getter;
import monster.config.CfgPot;

import javax.persistence.*;
import java.util.*;

@Entity
@Table(name = "dson_main.res_pot_map")
@Data
public class ResPotMapEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    int mapId;
    String name;
    String data;

    @Transient
    Map<Integer, PotAbstractObject> mObject;

    @Transient
    PotMap mapData;

    public PotMap getMapData() {
        if (mapData == null) {
            mapData = new Gson().fromJson(data, PotMap.class);
        }

        return mapData;
    }

    @Getter
    public class PotMap {
        int mapId;
        CoordinateObject spawnPosition;
        List<CoordinateObject> wall;
        JsonArray objects;
    }

    public Map<Integer, PotAbstractObject> getMObject() {
        if (mObject == null) {
            mObject = new HashMap<>();
            mObject = CfgPot.getSuperObjectFromJsonMappedById(getMapData().objects);
        }

        return new HashMap<>(mObject);
    }
}
