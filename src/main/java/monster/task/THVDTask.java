package monster.task;

import com.google.gson.JsonArray;
import grep.database.DBJPA;
import grep.helper.GsonUtil;
import monster.dao.mapping.main.ConfigEntity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class THVDTask {

    void setUp() {
        try {
            DBJPA.init("greptest");
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    public static void main(String[] args) {
//        new THVDTask().run();
        List<Integer> a = Arrays.asList(1, 2, 3, 4, 5, 6);
        System.out.println(a.subList(2, a.size()));
    }

    private void run() {
        setUp();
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
        System.out.println(aCluster);
    }
}
