package monster.dao.mapping.main;

import lombok.Data;
import monster.dao.mapping.UserQuestionEntity;

import javax.persistence.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Entity
@Table(name = "res_question")
@Data
public class ResQuestionEntity {
    @Id
    int id;
    String questionContent, answer1, answer2, answer3, answer4;

    public List<String> getContent() {
        return Arrays.asList(questionContent, answer1, answer2, answer3, answer4);
    }
}
