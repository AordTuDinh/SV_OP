package monster.config;

import com.google.gson.Gson;
import grep.log.Logs;
import monster.config.lang.Lang;
import monster.config.penum.ChallengeType;
import monster.config.penum.NotifyType;
import monster.object.MyUser;
import monster.service.resource.ResItem;
import net.sf.json.JSONArray;
import net.sf.json.JSONObject;

import java.util.Arrays;
import java.util.List;

public class CfgChallenge {
    public static DataConfig config;

    public static void checkItemSet(MyUser mUser, int itemId, int number) {
        if (number <= 0) return;
        if (number > 0) {
            switch (ResItem.getItem(itemId).getColorType()) {
                case COLOR_GREEN:
                    CfgChallenge.addChallenge(mUser, ChallengeType.GET_SET_EQUIPMENT_GREEN, number);
                    break;
                case COLOR_RED:
                    CfgChallenge.addChallenge(mUser, ChallengeType.GET_SET_EQUIPMENT_RED, number);
                    break;
                case COLOR_ORANGE:
                    CfgChallenge.addChallenge(mUser, ChallengeType.GET_SET_EQUIPMENT_ORANGE, number);
                    break;
            }
        }
        /*
        CfgItemSet.ItemSetEntity setItem = CfgItemSet.getSetFromItemId(itemId);
        if (setItem != null) {
            int[] itemIds = setItem.set;
            int[] numberItems = new int[itemIds.length];
            int oldNumber = 0;
            for (int i = 0; i < numberItems.length; i++) {
                UserItemEntity uItem = mUser.getResources().getItem(itemIds[i]);
                if (uItem == null) return;
                numberItems[i] = uItem == null ? 0 : uItem.getNumber();
                if (uItem.getItemId() == itemId) oldNumber = numberItems[i] - number;
            }
            for (int i = 0; i < numberItems.length; i++) {
                numberItems[i] -= oldNumber;
            }
            int numberNewSet = Arrays.stream(numberItems).min().getAsInt();
            if (numberNewSet > 0) {
                switch (ResItem.getItem(itemId).getColorType()) {
                    case COLOR_GREEN:
                        CfgChallenge.addChallenge(mUser, ChallengeType.GET_SET_EQUIPMENT_GREEN, numberNewSet);
                        break;
                    case COLOR_RED:
                        CfgChallenge.addChallenge(mUser, ChallengeType.GET_SET_EQUIPMENT_RED, numberNewSet);
                        break;
                    case COLOR_ORANGE:
                        CfgChallenge.addChallenge(mUser, ChallengeType.GET_SET_EQUIPMENT_ORANGE, numberNewSet);
                        break;
                }
            }
        }*/
    }

    public static void addChallenge(MyUser mUser, ChallengeType challengeType) {
        addChallenge(mUser, challengeType, 1);
    }

    public static void addChallenge(MyUser mUser, ChallengeType challengeType, int number) {
        try {
            JSONArray arrChallenge = getChallenge(mUser);
            if (arrChallenge != null) {
                ChallengeObject obj = getChallenge(challengeType.value);
                int challengeIndex = obj.id - 1;
                if (arrChallenge.getInt(challengeIndex * 2) < obj.number.get(obj.number.size() - 1)) {
                    arrChallenge.set(challengeIndex * 2, arrChallenge.getInt(challengeIndex * 2) + number);
                    if (hasNotify(obj, arrChallenge, challengeIndex)) {
                        mUser.getUData().setChallengeNotify(1);
                        mUser.getSetNotify().add(NotifyType.CHALLENGE.value);
                    }
                    if (dbUpdate(mUser, arrChallenge.toString())) {

                    }
                }
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    public static int GetChallenge(MyUser mUser, ChallengeType type) {
        if (type.value > CfgChallenge.config.number) return 0;
        JSONArray arrChallenge = getChallenge(mUser);
        if (arrChallenge != null) {
            ChallengeObject obj = getChallenge(type.value);
            int challengeIndex = obj.id - 1;
            return arrChallenge.getInt(challengeIndex * 2);
        }
        return 0;
    }

    public static void updateIfBetterChallenge(MyUser mUser, ChallengeType challengeType, int value) {
        if (challengeType.value > CfgChallenge.config.number) return;
        try {
            JSONArray arrChallenge = getChallenge(mUser);
            if (arrChallenge != null) {
                ChallengeObject obj = getChallenge(challengeType.value);
                int challengeIndex = obj.id - 1;
                int curValue = arrChallenge.getInt(challengeIndex * 2);
                if (curValue < value && curValue < obj.number.get(obj.number.size() - 1)) {
                    arrChallenge.set(challengeIndex * 2, value);
                    if (hasNotify(obj, arrChallenge, challengeIndex)) mUser.getUData().setChallengeNotify(1);
                    if (dbUpdate(mUser, arrChallenge.toString())) {

                    }
                }
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    public static boolean hasNotify(ChallengeObject obj, JSONArray arrChallenge, int challengeIndex) {
        int curValue = arrChallenge.getInt(challengeIndex * 2);
        int requiredValue = obj.number.get(arrChallenge.getInt(challengeIndex * 2 + 1));
        return requiredValue <= curValue;
    }

    public static JSONArray getChallenge(MyUser mUser) {
        String challenge = mUser.getUData().getChallenge();
        if (challenge == null || challenge.length() < 2) challenge = "[]";
        JSONArray arr = JSONArray.fromObject(challenge);
        while (arr.size() < CfgChallenge.config.number * 2) arr.add(0);
        return arr;
    }

    public static boolean dbUpdate(MyUser mUser, String challenge) {
        if (mUser.getUData().update(Arrays.asList("challenge", challenge, "challenge_notify", mUser.getUData().getChallengeNotify()))) {
            mUser.getUData().setChallenge(challenge);
            return true;
        }
        return false;
    }

    public static ChallengeObject getChallenge(int id) {
        return config.challenges.stream().filter(challengeObject -> challengeObject.id == id).findFirst().orElse(null);
    }

    public static void loadConfig(String strJson) {
        config = new Gson().fromJson(strJson, DataConfig.class);
    }

    public class DataConfig {
        public int number;
        public List<ChallengeObject> challenges;
    }

    public class ChallengeObject {
        public int id;
        private String title, titleEn;
        public List<Integer> number;
        public List<List<Long>> bonus;

        public String getTitle(Lang lang) {
            return lang.get(String.format("config_challenge_%s", id));
        }
    }
}