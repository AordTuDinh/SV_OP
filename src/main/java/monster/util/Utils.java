package monster.util;

import grep.log.Logs;
import org.apache.commons.exec.CommandLine;
import org.apache.commons.exec.DefaultExecutor;
import org.apache.commons.exec.ExecuteException;

import java.io.IOException;

public class Utils {
    public static String resetServer() {
        String ret = "";
        CommandLine oCmdLine = CommandLine.parse("sh /home/idle/test/run.sh &");
        DefaultExecutor oDefaultExecutor = new DefaultExecutor();
        oDefaultExecutor.setExitValue(0);
        try {
            return String.valueOf(oDefaultExecutor.execute(oCmdLine));
        } catch (ExecuteException e) {
            ret = "Execution failed.";
            Logs.error(e);
        } catch (IOException e) {
            ret = "permission denied.";
            Logs.error(e);
        }
        return ret;
    }

}

