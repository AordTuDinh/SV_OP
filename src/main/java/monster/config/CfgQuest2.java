package monster.config;

import com.google.gson.Gson;
import grep.database.DBJPA;
import grep.log.Logs;
import monster.config.penum.Quest2Type;
import monster.config.penum.QuestType;
import monster.dao.UserDAO;
import monster.dao.mapping.UserEntity;
import monster.dao.mapping.UserQuestEntity;
import monster.dao.mapping.main.ResHeroEntity;
import monster.dao.mapping.main.ResQuest2Entity;
import monster.object.MyUser;
import monster.service.user.Actions;
import net.sf.json.JSONObject;

import java.util.*;

public class CfgQuest2 {
    public static DataConfig config;

    public static void loadConfig(String strJson) {
        config = new Gson().fromJson(strJson, DataConfig.class);
    }

    public class DataConfig {
        public List<Integer> resQuestNumber;
    }

}