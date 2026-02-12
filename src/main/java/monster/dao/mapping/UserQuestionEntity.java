package monster.dao.mapping;

import grep.helper.GsonUtil;
import grep.log.Logs;
import lombok.Data;
import monster.config.CfgQuestionBonus;
import monster.object.MyUser;

import javax.persistence.*;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.*;

@Entity
@Table(name = "user_question")
@Data
public class UserQuestionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    int id;
    int userId;
    Date lastTime;
    String questions, randomAnswers;
    int currentQuestion;
    @Transient
    List<Long> trueAnswers;

    public UserQuestionEntity() {
    }

    public UserQuestionEntity(int userId) {
        int numberOfQuestion = CfgQuestionBonus.getNumberOfQuestions();
        this.userId = userId;
        this.questions = getRandoms(numberOfQuestion, CfgQuestionBonus.listQuestion.size()).toString();
        this.randomAnswers = getNewRandomAnswers(numberOfQuestion).toString();
        this.currentQuestion = 0;
    }

    public boolean isDayAfter() {
        if (lastTime == null) return true;
        DateFormat df = new SimpleDateFormat("dd/MM/yyyy");
        Date currentDate, lastDate;
        try {
            currentDate = df.parse(df.format(new Date()));
            lastDate = df.parse(df.format(lastTime));
            if (lastDate.before(currentDate)) {
                return true;
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }

        return false;
    }

    public List<Long> getNewRandomAnswers(int numberOfQuestion) {
        List<Long> aLong = new ArrayList<>();
        for (int i = 0; i < numberOfQuestion; i++) {
            aLong.addAll(getRandoms(4, 4));
        }
        for (int i = 0; i < numberOfQuestion * 4; i++) {
            aLong.set(i, aLong.get(i) + 1);
        }
        return aLong;
    }

    public List<Long> getTrueAnswers(int numberOfQuestion) {
        List<Long> aLong = new ArrayList<>();
        List<Long> randomAnswers = GsonUtil.strToListLong(this.randomAnswers);
        for (int i = 0; i < numberOfQuestion; i++) {
            for (int j = 0; j < 4; j++) {
                if (randomAnswers.get(i * 4 + j) == 1) {
                    aLong.add((long) j);
                    break;
                }
            }
        }

        return aLong;
    }

    public void setNewUQuestion() {
        int numberOfQuestion = CfgQuestionBonus.getNumberOfQuestions();
        this.questions = getRandoms(numberOfQuestion, CfgQuestionBonus.listQuestion.size()).toString();
        this.randomAnswers = getNewRandomAnswers(numberOfQuestion).toString();
        this.currentQuestion = 0;
    }

    public static List<Long> getRandoms(int numberOfElements, int size) {
        Long[] arrLong = new Long[numberOfElements];
        Random random = new Random();
        arrLong[0] = (long) random.nextInt(size);
        boolean isExist;
        for (int i = 1; i < numberOfElements; i++) {
            do {
                isExist = false;
                arrLong[i] = (long) random.nextInt(size);
                for (int j = 0; j < i; j++) {
                    if (arrLong[j].intValue() == arrLong[i].intValue()) {
                        isExist = true;
                        break;
                    }
                }
            } while (isExist);

        }

        return Arrays.asList(arrLong);
    }
}
