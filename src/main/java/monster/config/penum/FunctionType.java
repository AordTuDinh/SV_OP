package monster.config.penum;

import grep.database.DBJPA;
import monster.config.CfgServer;
import monster.dao.mapping.main.ConfigFunctionEntity;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public enum FunctionType {
    HERO_EXPERT(1),
    BOSS_SERVER(2),
    DICE(3),
    ARENA_SWAP(4),
    VIP_PRIVILEGE_CARD(5)
    ;

    public int id;

    FunctionType(int id) {
        this.id = id;
    }

    static Map<Integer, ConfigFunctionEntity> mConfigFunction;

    public ConfigFunctionEntity getConfig() {
        if (mConfigFunction == null) {
            mConfigFunction = new HashMap<>();
            synchronized (mConfigFunction) {
                if (mConfigFunction.isEmpty()) {
                    List<ConfigFunctionEntity> aConfig = DBJPA.getList(CfgServer.DB_MAIN + "config_function", ConfigFunctionEntity.class);
                    for (ConfigFunctionEntity config : aConfig) {
                        mConfigFunction.put(config.getId(), config);
                    }
                }
            }
        }
        return mConfigFunction.get(id);
    }

    public boolean isEnable() {
        return getConfig().getIsEnable() == 1;
    }

    public boolean isNotify() {
        return getConfig().getIsNotify() == 1;
    }

}
