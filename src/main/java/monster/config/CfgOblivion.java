package monster.config;

import com.google.gson.Gson;
import grep.database.DBJPA;
import monster.dao.mapping.main.ResOblivionTowerEntity;
import monster.dao.mapping.main.ResTower2Entity;
import monster.service.db.DBResource;
import net.sf.json.JSONObject;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@SuppressWarnings({"rawtypes", "unchecked"})
public class CfgOblivion {
    public static DataConfig config;
    public static Map<Integer, ResOblivionTowerEntity> mTower = new HashMap<>();
    public static Map<Integer, ResTower2Entity> mTower2 = new HashMap<>();

    public static ResOblivionTowerEntity getOblivion(int id) {
        return mTower.get(id);
    }

    public static ResTower2Entity getTower2(int id) {
        return mTower2.get(id);
    }

    public static void loadConfig(String strJson) {
        config = new Gson().fromJson(strJson, DataConfig.class);

        mTower.clear();
        List<ResOblivionTowerEntity> aTower = DBResource.getInstance().getList(CfgServer.DB_MAIN + "res_oblivion_tower", ResOblivionTowerEntity.class);
        aTower.forEach(tower -> {
            tower.init();
            mTower.put(tower.getId(), tower);
        });

        mTower2.clear();
        List<ResTower2Entity> aTower2 = DBResource.getInstance().getList(CfgServer.DB_MAIN + "res_tower2", ResTower2Entity.class);
        aTower2.forEach(tower -> {
//            tower.init();
            mTower2.put(tower.getId(), tower);
        });
    }

    public class DataConfig {
        public int maxAttack, countdown, price;
    }

}
