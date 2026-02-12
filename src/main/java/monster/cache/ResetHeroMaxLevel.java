package monster.cache;

import com.google.gson.JsonObject;
import grep.database.DBJPA;
import grep.helper.GsonUtil;
import grep.log.Config;
import monster.config.CfgClanSkill;
import monster.config.CfgServer;
import monster.config.CfgWarClan;
import monster.dao.mapping.main.ConfigEntity;
import monster.dao.mapping.main.ResSkillEntity;
import monster.server.Main;

import java.util.Arrays;
import java.util.List;

/**
 * Created by TienQuang on 11/7/2014.
 */
public class ResetHeroMaxLevel {

    public static void initConfig() throws Exception {
        Main.initConfig();
        CfgServer.loadConfig(((ConfigEntity) DBJPA.getUnique(CfgServer.DB_MAIN + "config", ConfigEntity.class, "k", "config_server")).getV());
        CfgClanSkill.loadConfig(((ConfigEntity) DBJPA.getUnique(CfgServer.DB_MAIN + "config", ConfigEntity.class, "k", "config_clanSkill")).getV());
        CfgWarClan.loadConfig(((ConfigEntity) DBJPA.getUnique(CfgServer.DB_MAIN + "config", ConfigEntity.class, "k", "config_warClan")).getV());
    }

    public static void main(String args[]) throws Exception {
        // config for event
        Config.load("config.xml");
        DBJPA.init("greptest");
        CfgServer.serverId = Config.getInt("config.server.id");
        initConfig();

        List<ResSkillEntity> skills = DBJPA.getList(CfgServer.DB_MAIN + "res_skill", ResSkillEntity.class);
        for (ResSkillEntity skill : skills) {
            try {
                JsonObject obj = GsonUtil.parseJsonObject(skill.getData());
                int iconId = obj.get("iconId").getAsInt();
                if (iconId > 0) {
                    DBJPA.update("dson_main.res_skill", Arrays.asList("icon", iconId), Arrays.asList("id", skill.getId()));
                }
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
        System.exit(0);
    }

}
