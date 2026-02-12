package monster.config;

import com.google.gson.Gson;
import grep.helper.LogicUtil;
import lombok.Getter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class CfgMermaidIsland {
    public static DataConfig config;
    public static final int CANDY_RAIN = 1;
    public static final int MOUSE_MASHING = 2;
    public static final int ZORO_CHALLENGE = 3;

    public static void loadConfig(String strJson) {
        config = new Gson().fromJson(strJson, DataConfig.class);
        config.init();
    }

    public class DataConfig {
        @Getter
        private int numberTurnDailyCandy;
        @Getter
        private int numberTurnDailyMouse;
        @Getter
        private int numberTurnDailyChallenge;
        private Reward candyRain;
        private Reward mouseMashing;
        private List<Integer> challengeRateWin;
        private List<List<Long>> challengeBonusWin;
        private List<Integer> challengeRateLoose;
        private List<List<Long>> challengeBonusLoose;

        public void init() {
        }
    }
    //endregion

    private class Reward {
        private List<Integer> level;
        private List<List<Integer>> rate;
        private List<List<List<Long>>> randomBonus;
    }

    public static List<Integer> getCandyLevel() {
        return new ArrayList<>(config.candyRain.level);
    }

    public static List<List<Integer>> getCandyRate() {
        return new ArrayList<>(config.candyRain.rate);
    }

    public static List<List<List<Long>>> getCandyBonus() {
        return new ArrayList<>(config.candyRain.randomBonus);
    }

    public static List<Integer> getMouseLevel() {
        return new ArrayList<>(config.mouseMashing.level);
    }

    public static List<List<Integer>> getMouseRate() {
        return new ArrayList<>(config.mouseMashing.rate);
    }

    public static List<List<List<Long>>> getMouseBonus() {
        return new ArrayList<>(config.mouseMashing.randomBonus);
    }

    public static List<Long> getChallengeBonus(boolean isWin) {
        List<Integer> aRate;
        List<List<Long>> aRandomBonus;
        if (isWin) {
            aRate = config.challengeRateWin;
            aRandomBonus = config.challengeBonusWin;
        } else {
            aRate = config.challengeRateLoose;
            aRandomBonus = config.challengeBonusLoose;
        }


        return LogicUtil.getRandomByRate(aRandomBonus, aRate);
    }

    public static List<Long> getBonus(int type, int point) {
        List<Integer> aLevel = null;
        List<List<Integer>> listARate = null;
        List<List<List<Long>>> listARandomBonus = null;
        switch (type) {
            case CANDY_RAIN:
                aLevel = getCandyLevel();
                listARate = getCandyRate();
                listARandomBonus = getCandyBonus();
                break;
            case MOUSE_MASHING:
                aLevel = getMouseLevel();
                listARate = getMouseRate();
                listARandomBonus = getMouseBonus();
                break;
        }

        return LogicUtil.getRandomBonusByPoint(aLevel, listARate, listARandomBonus, point);
    }
}
