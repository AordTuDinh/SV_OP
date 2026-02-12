package monster.dao.mapping;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import grep.database.DBJPA;
import grep.helper.DateTime;
import lombok.Data;
import monster.config.CfgHero;
import monster.config.CfgShopCry;
import monster.config.penum.SummonType;
import monster.object.MyUser;
import monster.object.UserInt;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.Transient;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

@Entity
@Table(name = "user_data")
@Data
public class UserDataEntity implements Serializable {
    @Id
    private int userId;
    private String dataInt, dailyQuest, challenge, spSummon, heroExpert;
    private int attackPower, dungeonLevel, numberHeroic, countSummonHeroic, first_summon_basic, countHeroE5;
    private int heroSlot, usedItemUpHeroSlot, challengeNotify, friendNotify;
    private long tavernNotify = -1;
    private long lastGlobalChat = -1, lastClanChat = -1, lastServerChat;
    private long lastRecruitChat = -1; // dùng tạm thay cho lastAdminChat
    private Long eventTimeBraveTrial = 0L, eventTimeAspenDungeon = 0L;
    private int starHeroOpened;
    private int levelShopCry, checkLevelShopCry;
    private int potCurrentMap;
    private Date timeVipPrivilege;
    //
    @Transient
    UserInt uInt;

    public UserDataEntity() {
    }

    public UserDataEntity(int userId) {
        this.userId = userId;
        this.dataInt = "[]";
        this.dailyQuest = "[]";
        this.challenge = "[]";
        this.spSummon = "[]";
        this.heroSlot = CfgHero.config.heroBaseSlot;
    }

    public UserInt getUInt() {
        if (uInt == null) uInt = new UserInt(dataInt);
        return uInt;
    }

    public boolean update(Object... values) {
        return update(Arrays.stream(values).collect(Collectors.toList()));
    }

    public boolean update(List<Object> updateData) {
        return DBJPA.update("user_data", updateData, Arrays.asList("user_id", userId));
    }

    public boolean updateDungeonLevel(int level) {
        if (update(Arrays.asList("dungeon_level", level))) {
            dungeonLevel = level;
            return true;
        }
        return false;
    }

    public long getEventTimeAspenDungeon() {
        if (eventTimeAspenDungeon == null || eventTimeAspenDungeon < 1000) {
            eventTimeAspenDungeon = DateTime.getCurrentDate().getTime() - DateTime.DAY_MILLI_SECOND * 4; // for start event now
            update("event_time_aspen_dungeon", eventTimeAspenDungeon);
        }
        return eventTimeAspenDungeon;
    }

    public long getEventTimeBraveTrial() {
        if (eventTimeBraveTrial == null || eventTimeBraveTrial < 1000) {
            eventTimeBraveTrial = DateTime.getCurrentDate().getTime(); // System.currentTimeMillis();
            update("event_time_brave_trial", eventTimeBraveTrial);
        }
        return eventTimeBraveTrial;
    }

    public boolean checkFirstSummonHeroic() {
        boolean value = countSummonHeroic == 0 ? true : false;
        return value;
    }

    public boolean checkFirstSummonBasic() {
        boolean value = first_summon_basic == 0 ? true : false;
        return value;
    }

    public boolean checkSummonedASecondTime() {
        boolean value = countSummonHeroic == 1 ? true : false;
        return value;
    }

    public boolean updateCountSummonHeroic(int value) {
        if (update(Arrays.asList("count_summon_heroic", value))) {
            countSummonHeroic = value;
            return true;
        }
        return false;
    }

    public boolean updateCountHeroStarE5(int value) {
        if (update(Arrays.asList("count_hero_e5", value))) {
            countHeroE5 = value;
            return true;
        }
        return false;
    }

    public boolean updateCheckLevelShopCry(int number, int level) {
        if (update(Arrays.asList("check_level_shop_cry", number, "level_shop_cry", level))) {
            checkLevelShopCry = number;
            levelShopCry = level;
            return true;
        }
        return false;
    }

    public boolean updateFirstSummonBasic() {
        if (update(Arrays.asList("first_summon_basic", 1))) {
            first_summon_basic = 1;
            return true;
        }
        return false;
    }

    public List<Long> getCountSummon(SummonType type) {
        if (getSpSummon() == null || getSpSummon().length() <= 2) {
            spSummon = "[[0,0],[0,0],[0,0],[0,0],[0,0]]";
        }
        List<List<Long>> lstValue = new Gson().fromJson(getSpSummon(), new TypeToken<ArrayList<ArrayList<Long>>>() {
        }.getType());
        return lstValue.get(converSummonType(type));
    }

    public boolean setCountSummon(SummonType type, int Count, int CountSS) {
        List<List<Long>> lstValue = new Gson().fromJson(getSpSummon(), new TypeToken<ArrayList<ArrayList<Long>>>() {
        }.getType());
        List<Long> data = new ArrayList<>();
        data.add(getCountSummon(type).get(0) + Count);
        data.add(getCountSummon(type).get(1) + CountSS);
        lstValue.set(converSummonType(type), data);
        if (update(Arrays.asList("sp_summon", new Gson().toJson(lstValue)))) {
            spSummon = new Gson().toJson(lstValue);
            return true;
        }
        return false;
    }

    public boolean resetCountSummon(SummonType type) {
        List<List<Long>> lstValue = new Gson().fromJson(getSpSummon(), new TypeToken<ArrayList<ArrayList<Long>>>() {
        }.getType());
        List<Long> data = new ArrayList<>();
        data.add((long) 0);
        data.add((long) 0);
        lstValue.set(converSummonType(type), data);
        if (update(Arrays.asList("sp_summon", new Gson().toJson(lstValue)))) {
            spSummon = new Gson().toJson(lstValue);
            return true;
        }
        return false;
    }


    private int converSummonType(SummonType type) {
        if (type == SummonType.PROPHET_ORB_ABYSS) {
            return 0;
        } else if (type == SummonType.PROPHET_ORB_FOREST) {
            return 1;
        } else if (type == SummonType.PROPHET_ORB_FORTRESS) {
            return 2;
        } else if (type == SummonType.PROPHET_ORB_SHADOW) {
            return 3;
        } else if (type == SummonType.PROPHET_ORB_DARK_LIGHT) {
            return 4;
        }
        return -1;
    }

    public int getLevelShopCry() {
        if (levelShopCry > CfgShopCry.config.levelShops.size()) {
            levelShopCry = CfgShopCry.config.levelShops.size();
            update(Arrays.asList("level_shop_cry", levelShopCry));
        }
        return levelShopCry;
    }

    public boolean hasVipPrivilege(){
        return timeVipPrivilege != null && timeVipPrivilege.after(new Date());
    }
}