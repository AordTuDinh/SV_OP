package monster.dao.mapping;

import grep.database.DBJPA;
import grep.helper.DateTime;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

import monster.config.CfgMermaidIsland;
import monster.config.CfgServer;
import monster.controller.AHandler;


@Entity
@Table(name = "user_mermaid_island")
@Data
@NoArgsConstructor
public class UserMermaidIslandEntity {
    @Id
    int userId;
    int candyRain;
    int mouseMashing;
    int zoroChallenge;
    Date lastTime;

    public UserMermaidIslandEntity(int userId) {
        this.userId = userId;
        this.candyRain = 0;
        this.mouseMashing = 0;
        this.zoroChallenge = 0;
    }

    public List<Integer> getStatus() {
        return new ArrayList<>(Arrays.asList(candyRain, CfgMermaidIsland.config.getNumberTurnDailyCandy(),
                mouseMashing, CfgMermaidIsland.config.getNumberTurnDailyMouse(),
                zoroChallenge, CfgMermaidIsland.config.getNumberTurnDailyChallenge()));
    }

    public boolean isCompleted(int type) {
        switch (type) {
            case CfgMermaidIsland.CANDY_RAIN:
                return candyRain >= CfgMermaidIsland.config.getNumberTurnDailyCandy();
//                return lastTimeCandy != null && DateTime.getDayDiff(lastTimeCandy, new Date()) >= 1;
            case CfgMermaidIsland.MOUSE_MASHING:
                return mouseMashing >= CfgMermaidIsland.config.getNumberTurnDailyMouse();
//                return lastTimeMouse != null && DateTime.getDayDiff(lastTimeMouse, new Date()) >= 1;
            case CfgMermaidIsland.ZORO_CHALLENGE:
                return zoroChallenge >= CfgMermaidIsland.config.getNumberTurnDailyChallenge();
//                return lastTimeChallenge != null && DateTime.getDayDiff(lastTimeChallenge, new Date()) >= 1;
        }

        return true;
    }

    public boolean isNewDay() {
        return lastTime == null || DateTime.getDayDiff(lastTime, new Date()) >= 1;
    }

    public void updateNewDay(AHandler handler){
        if (isNewDay()) {
            SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            if (!DBJPA.update("user_mermaid_island", Arrays.asList("last_time", df.format(new Date()), "candy_rain", 0, "mouse_mashing", 0, "zoro_challenge", 0),
                    Arrays.asList("user_id", userId))) {
                handler.addErrResponse();
                return;
            }

            setLastTime(new Date());
            setCandyRain(0);
            setMouseMashing(0);
            setZoroChallenge(0);
        }
    }
}
