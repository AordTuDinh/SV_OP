package monster.service.monitor;

import grep.log.Logs;
import grep.timer.ITimer;
import grep.timer.TimeCounter;
import grep.timer.TurnInfor;
import monster.config.CfgServer;
import monster.service.Services;

public class GameTask implements ITimer {

    @Override
    public void doExpireTurn(int turnId) {
        try {
            counter++;
            if (counter % 10 == 0) {
                task5Minute();
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
        addTimer();
    }

    private void task5Minute() {
        try {
            CfgServer.reloadSystemMail();
            Services.chatService.reloadSystemChat();
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    int counter = 0;

    public void addTimer() {
        TimeCounter.getInstance().addQueue(new TurnInfor(this, 1, 60));
    }

    static GameTask instance;

    public static GameTask getInstance() {
        if (instance == null) instance = new GameTask();
        return instance;
    }

    //region Database
    //endregion

}
