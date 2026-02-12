package monster.dao.mapping;

import grep.database.DBJPA;
import grep.helper.GUtil;
import grep.helper.GsonUtil;
import grep.helper.LogicUtil;
import grep.helper.StringHelper;
import grep.log.Logs;
import lombok.Data;
import lombok.NoArgsConstructor;
import monster.config.CfgInterior;
import monster.config.lang.Lang;
import monster.dao.mapping.main.ResInteriorQuestEntity;

import javax.persistence.Entity;
import javax.persistence.EntityManager;
import javax.persistence.Id;
import javax.persistence.Table;
import java.util.*;

@Entity
@Table(name = "user_interior_quest")
@Data
@NoArgsConstructor
public class UserInteriorQuestEntity {
    @Id
    int userId;
    String data;
    String receive;

    public UserInteriorQuestEntity(int userId) {
        this.userId = userId;
        this.data = CfgInterior.getDefaultQuestData();
        this.receive = CfgInterior.getDefaultQuestReceive();
    }

    private List<List<Long>> getData() {
        return GsonUtil.strTo2ListLong(data);
    }

    private List<List<Long>> getReceive() {
        return GsonUtil.strTo2ListLong(receive);
    }

    public List<Integer> getAllOldQuestId() {
        List<Integer> allOldQuestId = new ArrayList<>();
        List<List<Long>> aData = GsonUtil.strTo2ListLong(data);
        for (List<Long> data : aData) {
            allOldQuestId.add(data.get(0).intValue());
        }
        return allOldQuestId;
    }

    public List<Long> getQuestData(int questId) {
        List<List<Long>> aData = GsonUtil.strTo2ListLong(data);
        for (List<Long> aLong : aData) {
            if (aLong.get(0) == questId) return aLong;
        }
        return null;
    }

    public List<Long> getQuestReceive(int questId) {
        List<List<Long>> aReceive = GsonUtil.strTo2ListLong(receive);
        for (List<Long> aLong : aReceive) {
            if (aLong.get(0) == questId) return aLong;
        }
        return null;
    }

    public void updateBetterQuest(int questId, List<Integer> values) {
        List<List<Long>> newData = getData();
        List<Long> questData = new ArrayList<>();
        ResInteriorQuestEntity resQuest = CfgInterior.mResQuest.get(questId);
        int index = -1;
        for (int i = 0; i < newData.size(); i++) {
            if (newData.get(i).get(0) == resQuest.getQuestId()) {
                questData = newData.get(i);
                index = i;
            }
        }

        if (resQuest.isPlusType()) {
            long value = values.get(0);
            //Nếu là quest mới
            if (questData.isEmpty()) {
                questData.add((long) resQuest.getQuestId());
                questData.add(0L);
                questData.add(resQuest.getANumber().get(0));
                newData.add(questData);
                index = newData.size() - 1;
            }

            List<Long> aNumber = resQuest.getANumber();
            Collections.sort(aNumber);

            //Nếu value mới lớn hơn
            if (value >= questData.get(1)) questData.set(1, value);
            questData.set(2, getNextLevel(aNumber, questData.get(2), value));
        } else {
            //Nếu là quest mới
            if (questData.isEmpty()) {
                questData.add((long) resQuest.getQuestId());
                List<Long> aType = resQuest.getAType();
                for (Long aInt : aType) {
                    questData.add(0L);
                    questData.add(aInt);
                }
                newData.add(questData);
                index = newData.size() - 1;
            }

            for (int i = 1; i < questData.size() - 1; i += 2) {
                int status = questData.get(i + 1).intValue();
                int galleryId = questData.get(i).intValue();
                if (status > 0) continue;
                if (values.contains(galleryId)) questData.set(i + 1, 1L);
            }
        }

        newData.set(index, questData);

        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            session.createNativeQuery("update dson.user_interior_quest set data='" + StringHelper.toDBString(newData) + "' where user_id = " + userId).executeUpdate();
            session.getTransaction().commit();

            this.data = StringHelper.toDBString(newData);
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }
    }

    public void updateNewQuest() {
        List<String> newDataAndReceiveWhenUpdateResQuest = getNewDataAndReceiveWhenUpdateResQuest();
        String newData = newDataAndReceiveWhenUpdateResQuest.get(0);
        String newReceive = newDataAndReceiveWhenUpdateResQuest.get(1);

        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            session.createNativeQuery("update dson.user_interior_quest set data='" + newData +
                    "', receive='" + newReceive + "' where user_id = " + userId).executeUpdate();
            session.getTransaction().commit();

            this.data = newData;
            this.receive = newReceive;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }
    }

    public List<String> getNewDataAndReceiveWhenUpdateResQuest() {
        List<String> result = new ArrayList<>();
        List<List<Long>> newData = getData();
        List<List<Long>> newReceive = getReceive();

        //Update quest cũ khi có mốc mới
        for (int i = 0; i < newData.size(); i++) {
            List<Long> oldDataForOldQuest = newData.get(i);
            List<Long> oldReceiveForOldQuest = newReceive.get(i);
            List<Long> newDataForOldQuest = new ArrayList<>();
            List<Long> newReceiveForOldQuest = new ArrayList<>();
            int questId = oldDataForOldQuest.get(0).intValue();
            ResInteriorQuestEntity resQuest = CfgInterior.mResQuest.get(questId);
            if (resQuest.isPlusType()) continue;

            newDataForOldQuest.add(oldDataForOldQuest.get(0));
            newReceiveForOldQuest.add(oldDataForOldQuest.get(0));

            for (long type : resQuest.getAType()) {
                newDataForOldQuest.add(type);
                newDataForOldQuest.add(0L);
                newReceiveForOldQuest.add(type);
                newReceiveForOldQuest.add(0L);
            }

            for (int j = 1; j < oldDataForOldQuest.size() - 1; j += 2) {
                long oldType = oldDataForOldQuest.get(j);
                long oldData = oldDataForOldQuest.get(j + 1);
                long oldReceive = oldReceiveForOldQuest.get(j + 1);

                for (int k = 1; k < newDataForOldQuest.size() - 1; k += 2) {
                    long newType = newDataForOldQuest.get(k);
                    if (newType != oldType) continue;

                    newDataForOldQuest.set(k + 1, oldData);
                    newReceiveForOldQuest.set(k + 1, oldReceive);
                }
            }

            newData.set(i, newDataForOldQuest);
            newReceive.set(i, newReceiveForOldQuest);
        }

        if (newData.size() == CfgInterior.mResQuest.size()) {
            result.add(StringHelper.toDBString(newData));
            result.add(StringHelper.toDBString(newReceive));

            return result;
        }

        List<Integer> allNewQuestId = LogicUtil.getAllValueNotExist(getAllOldQuestId(), CfgInterior.getAllQuestId());
        for (int newQuestId : allNewQuestId) {
            ResInteriorQuestEntity resQuest = CfgInterior.mResQuest.get(newQuestId);
            List<Long> dataForNewQuest = new ArrayList<>();
            List<Long> receiveForNewQuest = new ArrayList<>();

            dataForNewQuest.add((long) newQuestId);
            receiveForNewQuest.add((long) newQuestId);

            //Quest cộng dồn
            if (resQuest.isPlusType()) {
                dataForNewQuest.add(0L);
                dataForNewQuest.add(resQuest.getANumber().get(0));

                receiveForNewQuest.add(0L);
            } else { //Quest thể loại
                List<Long> aType = resQuest.getAType();
                for (Long type : aType) {
                    dataForNewQuest.add(0L);
                    dataForNewQuest.add(type);

                    receiveForNewQuest.add(0L);
                    receiveForNewQuest.add(type);
                }
            }

            newData.add(dataForNewQuest);
            newReceive.add(receiveForNewQuest);
        }

        result.add(StringHelper.toDBString(newData));
        result.add(StringHelper.toDBString(newReceive));

        return result;
    }

    public Long getNextLevel(List<Long> aNumber, long oldLevel, long value) {
        if (value < oldLevel) return oldLevel;

        if (value >= LogicUtil.getLast(aNumber)) return LogicUtil.getLast(aNumber);

        for (int i = aNumber.size() - 2; i >= 0; i--) {
            if (value >= aNumber.get(i)) {
                return aNumber.get(i + 1);
            }
        }

        return oldLevel;
    }

    public protocol.Pbmethod.ListCommonVector.Builder getAllQuestInfo() {
        protocol.Pbmethod.ListCommonVector.Builder aBuilder = protocol.Pbmethod.ListCommonVector.newBuilder();
        List<List<Long>> aData = getData();

        for (List<Long> data : aData) {
            int questId = data.get(0).intValue();
            List<Long> receive = getQuestReceive(questId);
            ResInteriorQuestEntity resQuest = CfgInterior.mResQuest.get(questId);
            if (!resQuest.isEnabled()) continue;

            //Quest cộng dồn
            if (resQuest.isPlusType()) {
                List<Long> aNumber = resQuest.getANumber();
                List<Long> aWallpaper = resQuest.getAWallpaper();
                List<List<Long>> allBonus = resQuest.getBonus();
                for (int i = 0; i < aNumber.size(); i++) {
                    protocol.Pbmethod.CommonVector.Builder vector = protocol.Pbmethod.CommonVector.newBuilder();
                    vector.addALong(questId); //quest id
                    vector.addALong(-1); //quest type
                    vector.addALong(data.get(1)); //number
                    vector.addALong(aNumber.get(i)); //max number
                    vector.addALong(aWallpaper == null || aWallpaper.isEmpty() ? -1 : aWallpaper.get(i)); //wallpaper id
                    vector.addALong(aNumber.get(i) <= receive.get(1) ? 1 : 0); //isReceive
                    vector.addAllALong(allBonus == null || allBonus.isEmpty() ? new ArrayList<>() : allBonus.get(i)); //bonus
                    vector.addAString(resQuest.getTitle(Lang.instance(), aNumber.get(i).intValue())); //title

                    aBuilder.addAVector(vector.build());
                }


                continue;
            }

            //Quest thể loại
            for (int i = 1; i < data.size() - 1; i += 2) {
                long questType = data.get(i);
                long number = data.get(i + 1);
                long maxNumber = 1;
                protocol.Pbmethod.CommonVector.Builder vector = protocol.Pbmethod.CommonVector.newBuilder();
                vector.addALong(questId); //quest id
                vector.addALong(questType); //quest type
                vector.addALong(number); //number
                vector.addALong(maxNumber); //max number
                List<Long> aType = resQuest.getAType();
                List<Long> aWallpaper = resQuest.getAWallpaper();
                List<List<Long>> allBonus = resQuest.getBonus();
                for (int j = 0; j < aType.size(); j++) {
                    if (questType == aType.get(j)) {
                        vector.addALong(aWallpaper == null || aWallpaper.isEmpty() ? -1 : aWallpaper.get(j)); //wallpaper id
                        vector.addAllALong(allBonus == null || allBonus.isEmpty() ? new ArrayList<>() : allBonus.get(j)); //bonus
                        vector.addALong(receive.get(i + 1)); //isReceive
                    }
                }

                vector.addAString(resQuest.getTitle(Lang.instance(), data.get(i).intValue())); //title

                aBuilder.addAVector(vector.build());
            }
        }

        return aBuilder;
    }

    public String getNewReceive(int questId, boolean isPlus, long value) {
        List<List<Long>> aQuestReceive = GsonUtil.strTo2ListLong(receive);
        List<Long> questReceive = null;
        for (List<Long> aLong : aQuestReceive) {
            if (aLong.get(0) == questId) {
                questReceive = aLong;
                break;
            }
        }

        if (questReceive == null) return receive;

        if (isPlus) {
            questReceive.set(1, value);
        } else {
            for (int i = 1; i < questReceive.size() - 1; i += 2) {
                if (questReceive.get(i) == value) {
                    questReceive.set(i + 1, 1L);
                    break;
                }
            }
        }

        return StringHelper.toDBString(aQuestReceive);

    }

    public int getQuestNotify() {
        List<List<Long>> aData = getData();

        for (List<Long> data : aData) {
            int questId = data.get(0).intValue();
            List<Long> receive = getQuestReceive(questId);
            ResInteriorQuestEntity resQuest = CfgInterior.mResQuest.get(questId);
            if (!resQuest.isEnabled()) continue;

            //Quest cộng dồn
            if (resQuest.isPlusType()) {
                List<Long> aNumber = resQuest.getANumber();
                List<Long> aWallpaper = resQuest.getAWallpaper();
                List<List<Long>> allBonus = resQuest.getBonus();
                for (Long number : aNumber) {
                    if (data.get(1) >= number && number > receive.get(1)) return 1;
                }

                continue;
            }

            //Quest thể loại
            for (int i = 1; i < data.size() - 1; i += 2) {
                if (data.get(i + 1) == 1 && receive.get(i + 1) == 0) return 1;
            }
        }

        return 0;
    }
}
