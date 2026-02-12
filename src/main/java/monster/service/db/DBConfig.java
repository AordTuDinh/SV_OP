package monster.service.db;

import grep.database.DBCommon;
import grep.database.DBJPA;
import monster.config.CfgServer;
import monster.dao.mapping.main.ResItemEntity;
import monster.dao.mapping.main.ResItemUseEntity;
import monster.dao.mapping.main.ResItemUseRandomEntity;

import java.util.Arrays;
import java.util.List;

public class DBConfig {

    public static DBConfig instance = new DBConfig();

    public static DBConfig getInstance() {
        return instance;
    }

    public List<ResItemUseEntity> getListItemUse() {
        return DBJPA.getList(CfgServer.DB_MAIN + "res_item_use", ResItemUseEntity.class);
    }

    public List<ResItemUseRandomEntity> getListRandomItem(int materialId) {
        return DBJPA.getList(CfgServer.DB_MAIN + "res_item_use_random", Arrays.asList("item_id", materialId), "", ResItemUseRandomEntity.class);
    }
}
