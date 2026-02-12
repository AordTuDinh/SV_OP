package monster.service.monitor;

import com.google.common.base.Charsets;
import grep.helper.Filer;
import grep.helper.GZip;
import grep.helper.StringHelper;
import grep.log.Logs;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class FileBattleData {

    public static final String PATH = "./battlelogs";

    public static void save(String formatDate, long battleId, byte[] logBin, String logInput) {
        writeFile(PATH + "/" + formatDate + "/" + battleId, logBin);
        writeFile(PATH + "/" + formatDate + "/" + battleId + ".input", logInput);
    }

    public static String readFile(String path) {
        try {
            byte[] data = Files.readAllBytes(Paths.get(path));
            if (data == null || data.length < 2) return "";
            if (GZip.isCompressed(data)) {
                return GZip.decompress(data);
            }
            return new String(data, Charsets.UTF_8);
        } catch (Exception ex) {
            Logs.error(ex);
        }
        return null;
    }

    public static byte[] readBinFile(String path) {
        try {
            byte[] data = Files.readAllBytes(Paths.get(path));
            if (data == null || data.length < 2) return null;
            if (GZip.isCompressed(data)) {
                return GZip.decompressByte(data);
            }
            return data;
        } catch (Exception ex) {
            Logs.error(ex);
        }
        return null;
    }

    private static boolean writeFile(String path, String data) {
        try {
            Files.write(Paths.get(path), GZip.compress(data));
            return true;
        } catch (Exception ex) {
            Logs.error(ex);
        }
        return false;
    }

    private static boolean writeFile(String path, byte[] data) {
        try {
            Files.write(Paths.get(path), GZip.compress(data));
            return true;
        } catch (Exception ex) {
            Logs.error(ex);
        }
        return false;
    }

}
