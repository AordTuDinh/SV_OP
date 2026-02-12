package tmp;

import grep.helper.Filer;
import grep.helper.GsonUtil;
import lombok.Data;
import tmp.logs.LogObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.util.*;

public class FileProcess {

    public static void main(String[] args) throws Exception {
//        DBJPA.init("localtest");
        new FileProcess().process1();
    }

    private void process1() throws Exception {
        String dir = "d:/bugs/";
        String[] filenames;
        File f = new File(dir);
        filenames = f.list();
        Map<Integer, LogsInfo> mLogs = new HashMap<>();
        for (String filename : filenames) {
            if (!filename.contains("filter")) continue;
            try (BufferedReader br = new BufferedReader(new FileReader(dir + filename))) {
                String line;
                while ((line = br.readLine()) != null) {
                    LogObject log = new LogObject(line);
                    if (!mLogs.containsKey(log.getUserId())) {
                        mLogs.put(log.getUserId(), new LogsInfo(log.getUserId()));
                    }
                    String k = log.getObj().get("key").getAsString().split("_")[1];
                    Integer addValue = log.getObj().get("addValue").getAsInt();
                    int userId = log.getUserId();
                    if (!mLogs.get(userId).mItem.containsKey(k)) {
                        mLogs.get(userId).mItem.put(k, 0);
                    }
                    mLogs.get(userId).mItem.put(k, mLogs.get(userId).mItem.get(k) + addValue);
                }
            }
        }
        System.out.println(mLogs.size());
        for (LogsInfo value : mLogs.values()) {
            value.mItem.forEach((k, v) -> {
                Filer.append("d:/sql.txt", String.format("update dson_20210822.user_material set number=number+(%s) where user_id=%s and type_id=1 and material_id=%s;",
                        v, value.userId, k));

            });
        }
    }

    @Data
    public class LogsInfo {
        int userId;
        Map<String, Integer> mItem = new HashMap<>();

        public LogsInfo(int userId) {
            this.userId = userId;
        }
    }

}
