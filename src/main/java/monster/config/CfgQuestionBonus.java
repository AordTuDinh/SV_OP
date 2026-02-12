package monster.config;

import com.google.gson.Gson;
import grep.database.DBJPA;
import grep.helper.GUtil;
import monster.dao.mapping.main.ResQuestionEntity;
import monster.service.db.DBResource;
import monster.service.user.Bonus;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class CfgQuestionBonus {
    public static DataConfig config;
    public static List<ResQuestionEntity> listQuestion = new ArrayList<>();

    public static List<Long> getBonusAnswer(boolean isTrue) {
        //Declare
        List<Long> aBonus = new ArrayList<>();

        if (config.bonusTrueMaterial.length < 4) {
            if (isTrue) aBonus.addAll(Bonus.viewGem(config.bonusTrueGem[1]));
            else aBonus.addAll(Bonus.viewGem(config.bonusFalseGem[1]));

        } else { //event
            if (isTrue) {
                for (int i = 0; i < config.bonusTrueMaterial.length; i++) aBonus.add((long)config.bonusTrueMaterial[i]);
            }else aBonus.addAll(Bonus.viewGem(config.bonusTrueGem[1]));
        }

        return aBonus;
    }

    public static List<String> getQuestion(int questionIndex) {
        return listQuestion.get(questionIndex).getContent();
    }

    public static int getNumberOfQuestions() {
        return config.numberOfQuestions;
    }

    public static void loadConfig(String strJson) {
        config = new Gson().fromJson(strJson, DataConfig.class);
        config.init();
        listQuestion = DBResource.getInstance().getList(CfgServer.DB_MAIN + "res_question", ResQuestionEntity.class);
        if (listQuestion == null || listQuestion.isEmpty()) throw new NullPointerException();
    }

    public static boolean isOn(){
        return config.isOn == 1;
    }

    public class DataConfig {
        public int[] bonusTrueGem, bonusFalseGem, bonusTrueMaterial, bonusFalseMaterial;
        public int numberOfQuestions,isOn;

        public void init() {
        }
    }
}
