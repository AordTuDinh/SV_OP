package monster.service.db;

import grep.database.DBCommon;
import monster.config.CfgServer;
import monster.dao.mapping.main.ResItemEntity;
import monster.dao.mapping.main.ResItemUseEntity;

import java.util.List;

public class DBResource extends DBCommon {

    public static DBResource instance = new DBResource();

    public static DBResource getInstance() {
        return instance;
    }

    public List<ResItemEntity> getListItem() {
        return getList(CfgServer.DB_MAIN + "res_item", ResItemEntity.class);
    }

//    public List<ResItemUseEntity> getListItemUse() {
//        return getList(CfgServer.DB_MAIN + "res_item_use", ResItemUseEntity.class);
//    }
}
