package monster.service.user;

import com.google.gson.JsonObject;
import grep.helper.DateTime;
import grep.helper.Filer;
import grep.log.slib_Logger;
import monster.config.penum.EventType;
import monster.dao.mapping.UserArtifactEntity;
import monster.dao.mapping.UserEntity;
import monster.dao.mapping.UserMaterialEntity;
import monster.dao.mapping.main.ResHeroEntity;
import monster.service.aop.LogExecutionTime;
import monster.service.battle.common.config.HeroType;
import monster.service.monitor.EventMonitor;
import monster.service.resource.ResHero;
import org.slf4j.Logger;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

/**
 * Created by Mashi on 8/18/2014.
 */
public class Actions {

    // Group Action
    public static String GUSER = "user";
    public static String GITEM = "item";
    public static String GUSED_ITEM = "useditem";
    public static String GHERO = "hero";
    public static String GGEM = "gem";
    public static String GKUNGFU = "kungfu";
    public static String GGAME = "game";
    public static String GCLAN = "clan";
    public static String GTOP = "top";
    public static String GMAP = "map";
    public static String GRECEIVE = "receive";
    public static String GWAR = "war";
    public static String GAMULET = "amulet";
    public static String GDEBUG = "debug";

    // Detail action
    public static String DJACKPOT = "jackpot";
    public static String DQUAY = "quay";
    public static String DFOOD = "freefood";
    public static String DMARKET = "market";
    public static String DFORGE = "forge";
    public static String DCREATE = "create";
    public static String DRULE = "rule";
    public static String DREQ = "req";
    public static String DSUPPORT = "spp";
    public static String DAREQ = "areq";
    public static String DMERGE = "merge";
    public static String DROBBER = "robber";
    public static String DKICK = "kick";
    public static String DDESTROY = "destroy";
    public static String DSTATUS = "status";
    public static String DSEARCH = "search";
    public static String DLEAVE = "leave";
    public static String DBUY = "buy";
    public static String DSELL = "sell";
    public static String DUPGRADE = "upgrade";
    public static String DEQUIP = "equip";
    public static String DSORT = "sort";
    public static String DGIFT_BOX = "giftbox";
    public static String DGIFT_CODE = "giftcode";
    public static String DEVENT_CODE = "eventcode";
    public static String DGIFT_ACHIEVE = "achievement";
    public static String DINFO = "info";
    public static String DREF = "ref";
    public static String DCHAT = "chat";
    public static String DPVPLOG = "pvp_log";
    public static String DPVP = "pvp";
    public static String DEFPVP = "defpvp";
    public static String DFEEPVP = "feepvp";
    public static String DSOUL = "soul";
    public static String DUSE = "use";
    public static String DAUTO = "auto";
    public static String DBATTLE = "battle";
    public static String DARENA = "arena";
    public static String DKINGDOM = "kingdom";
    public static String DBOSS = "boss";
    public static String DLOIDAI = "loidai";

    public static String DSILVER_TROPHY = "silver_trophy";
    public static String DAUTO_RESULT = "auto_result";
    public static String DCOMPLETED = "completed";

    public static void debug(UserEntity user, String name, Object... desc) {
//        save(user.getServer(), user.getId(), GDEBUG, name, desc);
    }

    public static void save(UserEntity user, String gAction, String dAction, Object... desc) {
        save(user.getServer(), user.getId(), gAction, dAction, desc);
    }

    public static void save(int server, int userId, String gAction, String dAction, Object... desc) {
        save(server, userId, gAction, dAction, toLogString(desc));
    }

    @LogExecutionTime
    public static void save(int server, int userId, String gAction, String dAction, String desc) {
        String value = server + "u" + userId + " " + gAction + " " + dAction + " " + desc;
        getLogger().info(value);
        //
        String path = String.format("logs/activity/server%s/", server);
        String curDate = DateTime.getDateyyyyMMdd(new Date());
        File file = new File(path + curDate);
        if (!file.exists()) file.mkdirs();
        //
        Filer.append(path + curDate + "/" + userId + ".log", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()) + "\t" + value);
    }

    public static String arrIntToLog(List<Integer> aInt) {
        String tmp = "";
        for (int i = 0; i < aInt.size(); i++) {
            tmp += "_" + aInt.get(i);
        }
        tmp = tmp.length() > 0 ? tmp.substring(1) : tmp;
        return tmp;
    }

    public static String arrLongToLog(List<Long> aLong) {
        String tmp = "";
        for (int i = 0; i < aLong.size(); i++) {
            tmp += "_" + aLong.get(i);
        }
        tmp = tmp.length() > 0 ? tmp.substring(1) : tmp;
        return tmp;
    }

    public static String toLogString(Object... values) {
        JsonObject obj = new JsonObject();
        for (int i = 0; i < values.length / 2; i++) {
            obj.addProperty(values[i * 2].toString(), values[i * 2 + 1].toString());
        }
        return obj.toString();
    }

    //region Common Logs
    public static void logGold(UserEntity user, String detailAction, long addValue) {
        save(user, Actions.GRECEIVE, detailAction, "type", "gold",
                "value", user.getGold(), "addValue", addValue);
    }

    public static void logGem(UserEntity user, String detailAction, long addValue) {
        save(user, Actions.GRECEIVE, detailAction, "type", "gem",
                "value", user.getGem(), "addValue", addValue);
    }

    public static void logMaterial(UserEntity user, String detailAction, UserMaterialEntity userMaterial, long addValue) {
        save(user, Actions.GRECEIVE, detailAction, "type", "material", "key", userMaterial.getKey(),
                "value", userMaterial.getNumber(), "addValue", addValue);
        if (userMaterial.getTypeId() == 2 && addValue >= 50) { // hero shard
            if (detailAction.equals("prophet_summon") || detailAction.equals("basic_summon")
                    || detailAction.equals("heroic_summon") || detailAction.equals("heroic_gem_summon")
                    || detailAction.equals("casino_rotate") || detailAction.equals("casino_super_rotate")
                    || detailAction.equals("summon_energy")) {
                ResHeroEntity resHero = ResHero.getHero(userMaterial.getMaterialId());
                if (resHero != null && resHero.getRank() == 6) { // rank ss
                    EventMonitor.getInstance().addDropItem(user.getId(), EventType.GET_SS_HERO, 1);
                    if (detailAction.equals("prophet_summon") && (resHero.getHeroFaction() == HeroType.FACTION_DARK || resHero.getHeroFaction() == HeroType.FACTION_LIGHT)) {
                        EventMonitor.getInstance().addDropItem(user.getId(), EventType.GET_RARE_SS_HERO, 1);
                    }
                }
            }
        }
    }

    public static void logArtifact(UserEntity user, String detailAction, UserArtifactEntity userArtifact, long addValue) {
        save(user, Actions.GRECEIVE, detailAction, "type", "artifact", "id", userArtifact.getKey(),
                "value", userArtifact.getNumber(), "addValue", addValue);
    }
    //endregion

    public static Logger getLogger() {
        return slib_Logger.act();
    }
}
