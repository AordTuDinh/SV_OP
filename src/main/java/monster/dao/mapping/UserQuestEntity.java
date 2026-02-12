package monster.dao.mapping;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import grep.database.DBJPA;
import grep.helper.DateTime;
import lombok.Data;
import lombok.NoArgsConstructor;
import monster.config.CfgDailyQuest;
import monster.config.penum.NotifyType;
import monster.config.penum.QuestType;
import monster.object.MyUser;
import monster.service.user.Actions;
import net.sf.json.JSONArray;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.Transient;
import java.io.Serializable;
import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

@Entity
@Table(name = "user_quest")
@Data
@NoArgsConstructor
public class UserQuestEntity implements Serializable {
    @Id
    private int userId;
    private int notify = 0;
    private int quest2 = 1, quest2number = 0;
    private String data, award;

    @Transient
    boolean notifyCompleted = false;

    public UserQuestEntity(int userId) {
        this.userId = userId;
        this.data = "[]";
        this.award = "[]";
    }

    public int getQuest2() {
        return quest2 == 0 ? 1 : quest2;
    }

    public List<List<Long>> getListAward() {
        return new Gson().fromJson(award, new TypeToken<ArrayList<ArrayList<Long>>>() {
        }.getType());
    }

    public boolean addQuest(MyUser mUser, QuestType quest) {
        return addQuest(mUser, quest, 1);
    }

    public boolean addQuest(MyUser mUser, QuestType quest, int number) {
        int questId = quest.value;
        JSONArray questData = JSONArray.fromObject(data);
        if (questData != null) {
            Actions.debug(mUser.getUser(), "quest", "questData", questData.toString(), "id", questId, "number", number);
            if (questId > 0 && questId < questData.size()) {
                if (questData.getInt(questId) < CfgDailyQuest.config.quests.get(questId - 1).number) {
                    if (questData.getInt(questId) + number >= CfgDailyQuest.config.quests.get(questId - 1).number) {
                        questData.set(questId, CfgDailyQuest.config.quests.get(questId - 1).number);
                        notify = 1;
                        mUser.getSetNotify().add(NotifyType.QUEST.value);
                    } else questData.set(questId, questData.getInt(questId) + number);
                    return update(questData.toString());
                }
            }
        } else {
            Actions.debug(mUser.getUser(), "quest", "questData", "null");
        }
        return false;

    }

    public boolean checkData(MyUser mUser) {
        if (data == null || data.length() <= 2) data = "[]";
        JSONArray arrData = JSONArray.fromObject(data);
        while (arrData.size() < CfgDailyQuest.config.quests.size() + 2) arrData.add(0);
        String curDate = DateTime.getDateyyyyMMdd(new Date());
        Actions.debug(mUser.getUser(), "quest", "questMiddle", "curDate", curDate, "oldDate", arrData.getString(0));
        if (!curDate.equals(arrData.getString(0))) {
            notify = 0;
            arrData.set(0, curDate);
            for (int i = 1; i < arrData.size(); i++) arrData.set(i, 0);

            List<List<Long>> aAward = new ArrayList<>();
            CfgDailyQuest.config.quests.forEach(quest -> aAward.add(quest.getBonus()));

            return updateAll(arrData.toString(), new Gson().toJson(aAward));
        }
        return true;
    }

    public boolean updateNotify(int notify) {
        if (DBJPA.update("user_quest", Arrays.asList("notify", notify), Arrays.asList("user_id", userId))) {
            this.notify = notify;
            return true;
        }
        return false;
    }

    public boolean update(String data) {
        if (DBJPA.update("user_quest", Arrays.asList("data", data, "notify", notify), Arrays.asList("user_id", userId))) {
            this.data = data;
            return true;
        }
        return false;
    }

    public boolean updateAll(String data, String award) {
        if (DBJPA.update("user_quest", Arrays.asList("data", data, "award", award, "notify", notify), Arrays.asList("user_id", userId))) {
            this.data = data;
            this.award = award;
            return true;
        }
        return false;
    }

    public boolean updateQuest2(int quest2) {
        if (DBJPA.update("user_quest", Arrays.asList("quest2", quest2), Arrays.asList("user_id", userId))) {
            this.setQuest2(quest2);

            return true;
        }
        return false;
    }

    public boolean resetQuest2Number() {
        if (DBJPA.update("user_quest", Arrays.asList("quest2number", 0), Arrays.asList("user_id", userId))) {
            this.quest2number = 0;
            return true;
        }
        return false;
    }

    public boolean setQuest2Number(int data) {
        if (DBJPA.update("user_quest", Arrays.asList("quest2number", data), Arrays.asList("user_id", userId))) {
            this.quest2number = data;
            return true;
        }
        return false;
    }
}
