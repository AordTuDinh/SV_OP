package monster.controller;


import grep.database.DBJPA;
import grep.helper.DateTime;
import grep.helper.GsonUtil;
import grep.log.Logs;
import monster.cache.memcached.MCache;
import monster.config.CfgQuestionBonus;
import monster.config.lang.Lang;
import monster.dao.mapping.UserQuestionEntity;
import monster.protocol.CommonProto;
import monster.service.user.Bonus;
import protocol.Pbmethod;

import java.util.*;

/**
 * Daily question
 */
public class QuestionHandler extends AHandler {
    public UserQuestionEntity uQuestion;

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(QUESTION_INFO, QUESTION_ANSWER, QUESTION_SELECT_BONUS);
        actions.forEach(action -> mHandler.put(action, this));
    }

    @Override
    public AHandler newInstance() {
        return new QuestionHandler();
    }

    @Override
    public void handle(Pbmethod.ResponseData.Builder response, String session, int actionId, byte[] requestData) {
        super.handle(response, session, actionId, requestData);

        if (!validateSession(session)) {
            addResponse(LOGIN_REQUIRE, null);
            return;
        }
        checkTimeMonitor("s");

        uQuestion = mUser.getCache().getUQuestion(this, mUser);
        if (uQuestion == null) return;

        try {
            switch (actionId) {
                case QUESTION_INFO:
                    info();
                    break;
                case QUESTION_ANSWER:
                    answer();
                    break;
//                case QUESTION_SELECT_BONUS:
//                    selectBonus();
//                    break;
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    //region Handle service
    void info() {
        //Declare
//        Calendar cal = Calendar.getInstance();
//        cal.add(Calendar.DATE, -1);
        String key = String.format("question:%s:%s", DateTime.getDateyyyyMMdd(new Date()), mUser.getUser().getId());
        String aKey = String.format("questionOpened:%s:%s", DateTime.getDateyyyyMMdd(new Date()), mUser.getUser().getId());

        //Check null
        if (uQuestion == null) {
            addErrResponse();
            return;
        }
        //Check ngày mới
        if (/*(uQuestion.getLastTime() == null ||*/uQuestion.isDayAfter() && MCache.getInstance().get(key) == null && MCache.getInstance().get(aKey) == null) { //
            // Lấy bộ câu hỏi mới
            uQuestion.setNewUQuestion();

            //Update db
            if (!dbUpdateQuestion(uQuestion)) {
                addErrResponse();
                return;
            }

            //cache
            MCache.getInstance().set(aKey, 1, MCache.EXPIRE_1D);
        }
        if (uQuestion.getCurrentQuestion() >= CfgQuestionBonus.getNumberOfQuestions()) {
            addErrResponse(getLang(Lang.question_finished));
            return;
        }

        //Trả về client
//        System.out.println("--------->" + CfgQuestionBonus.listQuestion.size());
        addResponse(getAllInfoForClient(uQuestion).build());
    }

    void answer() {
        //Declare
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int questionIndex = aLong.get(0).intValue();
        int answerIndex = aLong.get(1).intValue();
        int numberOfQuestions = CfgQuestionBonus.getNumberOfQuestions();

        //Check null
        if (uQuestion == null) {
            addErrResponse();
            return;
        }

        //Check range index
        if (answerIndex > 3 || questionIndex > numberOfQuestions - 1) {
            addErrResponse();
            return;
        }

        //Trả lời đủ câu hỏi thì set cache ngày hôm nay
        if (questionIndex == numberOfQuestions - 1) {
            uQuestion.setLastTime(new Date());
            String key = String.format("question:%s:%s", DateTime.getDateyyyyMMdd(new Date()), mUser.getUser().getId());
            MCache.getInstance().set(key, 1, MCache.EXPIRE_1D);
        }

        //Update db
        if (!dbUpdateQuestion(questionIndex + 1)) {
            addErrResponse();
            return;
        }

        uQuestion.setCurrentQuestion(questionIndex + 1);

        //Client
        if (isTrueAnswer(uQuestion, questionIndex, answerIndex)) {
            addResponse(Pbmethod.CommonVector.newBuilder()
                    .addALong(1).addALong(uQuestion.getTrueAnswers(numberOfQuestions).get(questionIndex))
                    .addAllALong(Bonus.receiveListItem(mUser, "true_answer", CfgQuestionBonus.getBonusAnswer(true))).build());
        } else {
            addResponse(Pbmethod.CommonVector.newBuilder()
                    .addALong(0).addALong(uQuestion.getTrueAnswers(numberOfQuestions).get(questionIndex))
                    .addAllALong(Bonus.receiveListItem(mUser, "false_answer", CfgQuestionBonus.getBonusAnswer(false))).build());
        }
    }

//    void selectBonus() {
//        int bonusIndex = (int) CommonProto.parseCommonVector(requestData).getALong(0);
//        addResponse(Pbmethod.CommonVector.newBuilder().addAllALong(
//                Bonus.receiveListItem(mUser, "select_bonus", CfgQuestionBonus.getBonusTrueAnswer(bonusIndex))).build());
//    }
    //endregion

    //region Logic
    //Lấy câu hỏi và câu trả lời đã xáo
    private List<String> getAllQuestion(List<Long> questions, List<Long> randomAnswers) {
        List<String> allQuestion = new ArrayList<>();
        for (int i = 0; i < questions.size(); i++) {
            allQuestion.addAll(getMixed(CfgQuestionBonus.getQuestion(questions.get(i).intValue()), randomAnswers, i));
        }

        return allQuestion;
    }

    //Giữ nguyên câu hỏi, xáo câu trả lời
    private List<String> getMixed(List<String> aQuestion, List<Long> randomAnswers, int questionIndex) {
        List<String> mixed = new ArrayList<>(aQuestion);
        for (int i = questionIndex * 4 + 1; i <= questionIndex * 4 + 4; i++) {
            if (i % 4 == 0) {
                mixed.set(4, aQuestion.get(randomAnswers.get(i - 1).intValue()));
            } else {
                mixed.set(i % 4, aQuestion.get(randomAnswers.get(i - 1).intValue()));
            }
        }

        return mixed;
    }

    public Pbmethod.ListCommonVector.Builder getAllInfoForClient(UserQuestionEntity uQuestion) {
        protocol.Pbmethod.ListCommonVector.Builder aBuilder = protocol.Pbmethod.ListCommonVector.newBuilder();

        aBuilder.addAVector(protocol.Pbmethod.CommonVector.newBuilder()
                .addAllAString(getAllQuestion(GsonUtil.strToListLong(uQuestion.getQuestions()), GsonUtil.strToListLong(uQuestion.getRandomAnswers())))
                .addALong(uQuestion.getCurrentQuestion()));

        aBuilder.addAVector(protocol.Pbmethod.CommonVector.newBuilder().addAllALong(CfgQuestionBonus.getBonusAnswer(true)));

        aBuilder.addAVector(protocol.Pbmethod.CommonVector.newBuilder().addAllALong(CfgQuestionBonus.getBonusAnswer(false)));
        return aBuilder;
    }

//    //True nếu quá 60s từ lần trả lời cuối
//    private boolean isTimesUp(UserQuestionEntity uQuestion) {
//        Date lastAnswerTime = uQuestion.getLastTime();
//        long coolDown = 60 - (new Date().getTime() - lastAnswerTime.getTime()) / 1000;
//
//        return coolDown > 0;
//    }

    //Check câu trả lời
    private boolean isTrueAnswer(UserQuestionEntity uQuestion, int questionIndex, int answerIndex) {
        return answerIndex == uQuestion.getTrueAnswers(CfgQuestionBonus.getNumberOfQuestions()).get(questionIndex);
    }
    //endregion

    //region Database
    //Update
    boolean dbUpdateQuestion(int currentQuestion) {
        return DBJPA.update("user_question", Arrays.asList("current_question", currentQuestion), Arrays.asList("user_id", user.getId()));
    }

    boolean dbUpdateQuestion(UserQuestionEntity uQuestion) {
        return DBJPA.update("user_question",
                Arrays.asList("questions", uQuestion.getQuestions(), "random_answers", uQuestion.getRandomAnswers(),
                        "last_time", uQuestion.getLastTime(), "current_question", uQuestion.getCurrentQuestion()),
                Arrays.asList("user_id", user.getId()));
    }

//    //lấy uQuestion theo ID
//    public UserQuestionEntity dbGetUserQuestion() {
//        EntityManager session = null;
//        try {
//            session = DBJPA.getEntityManager();
//            List<UserQuestionEntity> aQuestion = session.createNativeQuery("select * from user_question where user_id=" + user.getId(), UserQuestionEntity.class).getResultList();
//            if (aQuestion.isEmpty()) {
//                UserQuestionEntity uQuestion = new UserQuestionEntity(user.getId());
//                session.getTransaction().begin();
//                session.persist(uQuestion);
//                session.getTransaction().commit();
//                return uQuestion;
//            }
//            return aQuestion.get(0);
//        } catch (Exception ex) {
//            Logs.error(GUtil.exToString(ex));
//        } finally {
//            closeSession(session);
//        }
//        return null;
//    }
    //endregion
}
