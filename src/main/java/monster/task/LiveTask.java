package monster.task;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import grep.database.DBJPA;
import grep.helper.DateTime;
import grep.helper.GUtil;
import grep.helper.GsonUtil;
import grep.log.Logs;
import monster.config.*;
import monster.dao.mapping.main.ConfigEntity;
import monster.dao.mapping.main.ConfigEventDropEntity;

import javax.xml.crypto.Data;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;

public class LiveTask {

    public String doTask(List<String> args) {
        if (args.isEmpty()) return "no taskId";
        String taskId = args.get(0);
        args.remove(0);
        switch (taskId) {
            case "thvd":
                return thvd();
            case "heroStar":
                return reloadHeroStar();
            case "dropEvent":
                return CfgDropItem.reloadConfig();
            case "test":
                return CfgArenaSwap.getAvailableCluster();
            case "test1":
                return CfgBonus.isX2() + "";
        }

        return "Nothing to do";
    }

    public String reloadHeroStar() {
        String value = DBJPA.getUniqueColumn(CfgServer.DB_MAIN + "config_api", Arrays.asList("k", "grepgame:server_list"), "v");
        if (value != null) {
            try {
                SimpleDateFormat sfd = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

                Calendar ca = Calendar.getInstance();
                ca.add(Calendar.MINUTE, 1);
                JsonArray arr = GsonUtil.parseJsonArray(value);
                Map<Integer, Integer> map = new HashMap<>();
                Map<Integer, Integer> realMap = new HashMap<>();
                for (int i = 0; i < arr.size(); i++) {
                    JsonObject obj = arr.get(i).getAsJsonObject();
                    int serverId = obj.get("id").getAsInt();
//                    int maxStar = obj.get("star").getAsInt();
                    map.put(serverId, 15);
                    if (!obj.has("open")) {
                        realMap.put(serverId, 15);
                    } else {
                        Date date = sfd.parse(obj.get("open").getAsString());
                        if (ca.getTime().after(date) && !realMap.containsKey(serverId)) {
                            realMap.put(serverId, getRealMaxStar(date, new Date()));
                            CfgHero.dateOpenServer.put(serverId, DateTime.getStartOfDay(date));
                        }
//                        map.put(serverId, maxStar);
                    }
                }
                { // set value
                    map.forEach((k, v) -> CfgHero.mMaxStar.put(k, v));
                    realMap.forEach((k, v) -> CfgHero.mRealMaxStar.put(k, v));
                    Object[] obj = CfgHero.mMaxStar.keySet().toArray();
                    for (Object o : obj) {
                        if (!map.containsKey(o)) CfgHero.mMaxStar.remove(o);
                    }
                    Object[] obj1 = CfgHero.mRealMaxStar.keySet().toArray();
                    for (Object o : obj1) {
                        if (!realMap.containsKey(o)) CfgHero.mRealMaxStar.remove(o);
                    }
                }
                return new Gson().toJson(CfgHero.mMaxStar);
            } catch (Exception ex) {
                ex.printStackTrace();
                String errMsg = GUtil.exToString(ex);
                Logs.error(errMsg);
                return errMsg;
            }
        }
        return "none";
    }

    private String thvd() {
        ConfigEntity config = (ConfigEntity) DBJPA.getUnique("dson_main.config_api", ConfigEntity.class, "k", "server_list");

        JsonArray arr = GsonUtil.parseJsonArray(config.getV());
        List<Integer> aServer = new ArrayList<>();
        for (int i = 0; i < arr.size(); i++) {
            aServer.add(arr.get(i).getAsJsonObject().get("id").getAsInt());
        }

        Collections.sort(aServer);
        List<List<Integer>> aCluster = new ArrayList<>();
        aCluster.add(Arrays.asList(1, 2, 3));
        aCluster.add(new ArrayList<>());
        for (int i = 0; i < aServer.size(); i++) {
            List<Integer> cluster = aCluster.get(aCluster.size() - 1);
            if (cluster.size() >= 8) {
                aCluster.add(new ArrayList<>());
                cluster = aCluster.get(aCluster.size() - 1);
            }
            cluster.add(aServer.get(i));
        }
        for (int i = aCluster.size() - 1; i >= 1; i--) {
            if (aCluster.get(i).size() < 4) aCluster.remove(i);
        }

        ConfigEntity swapConfig = (ConfigEntity) DBJPA.getUnique("dson_main.config", ConfigEntity.class, "k", "config_arenaSwap");
        JsonObject arrSwap = GsonUtil.parseJsonObject(swapConfig.getV());
        arrSwap.add("cluster", GsonUtil.parseJsonArray(aCluster.toString()));

        DBJPA.update("dson_main.config", Arrays.asList("v", arrSwap.toString()), Arrays.asList("k", "config_arenaSwap"));

        Map<Integer, Integer> mCluster = new HashMap<>();
        for (int i = 0; i < aCluster.size(); i++) {
            for (Integer value : aCluster.get(i)) {
                mCluster.put(value, i + 1);
            }
        }
        CfgArenaSwap.mCluster = mCluster;
        Logs.warn(aCluster.toString());
        return aCluster.toString();
    }

    private int getRealMaxStar(Date openDate, Date curDate) {
        for (int i = CfgHero.config.openStar.dayOpened.size() - 1; i >= 0; i--) {
            if (DateTime.getDayDiff(openDate, curDate) >= CfgHero.config.openStar.dayOpened.get(i))
                return CfgHero.config.openStar.star.get(i);
        }
        return CfgHero.config.openStar.star.get(0);
    }
}
