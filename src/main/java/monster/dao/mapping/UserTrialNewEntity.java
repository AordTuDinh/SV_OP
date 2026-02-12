package monster.dao.mapping;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonPrimitive;
import com.google.gson.reflect.TypeToken;
import grep.database.DBJPA;
import grep.helper.GsonUtil;
import grep.log.Logs;
import lombok.Data;
import lombok.NoArgsConstructor;
import monster.config.CfgServer;
import monster.config.CfgTrialNew;
import monster.object.BattleTeam;
import monster.service.battle.common.entity.HeroInfoEntity;
import monster.service.battle.dependence.IMath;
import monster.service.monitor.FileData;
import monster.service.user.Bonus;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.Transient;
import java.util.*;

@Entity
@Table(name = "user_trial_new")
@Data
@NoArgsConstructor
public class UserTrialNewEntity {
    @Id
    private int userId;
    private int eventId;
    private String stage = "", stageNight = "", myHeroes = "";
    private String marketItem, badge;
    private Date dateModified = new Date();
    int curStage;

    public UserTrialNewEntity(int userId, int oldBadge) {
        this.userId = userId;
        this.badge = CfgTrialNew.getDefaultBadge();
        {
            JsonArray arr = GsonUtil.parseJsonArray(this.badge);
            arr.set(0, new JsonPrimitive(oldBadge));
            this.badge = arr.toString();
        }
        this.marketItem = "[]";
    }

    public UserTrialNewEntity(int userId) {
        this.userId = userId;
        this.badge = CfgTrialNew.getDefaultBadge();
        this.marketItem = "[]";
    }

    public void resetBadge() {
        int oldBadge = getBadgeInfo().get(0);
        this.badge = CfgTrialNew.getDefaultBadge();
        {
            JsonArray arr = GsonUtil.parseJsonArray(this.badge);
            arr.set(0, new JsonPrimitive(oldBadge));
            this.badge = arr.toString();
        }
    }

    public boolean updateStage() {
        if (DBJPA.update("user_trial_new", Arrays.asList("cur_stage", curStage + 1), Arrays.asList("user_id", String.valueOf(userId)))) {
            curStage += 1;
            return true;
        }
        return false;
    }

    public StageInfo getStageObject() {
        if (curStage >= 15) {
            return getAStageNight().get(curStage - 15);
        }
        return getAStage().get(curStage);
    }

    //
    @Transient
    List<StageInfo> aStage, aStageNight;
    @Transient
    Map<Integer, HeroInfoEntity> mHero;

    public List<Integer> getBadgeInfo() {
        return new Gson().fromJson(badge, new TypeToken<ArrayList<Integer>>() {
        }.getType());
    }

    public Map<Integer, HeroInfoEntity> getMHero() {
        if (mHero == null) {
            mHero = new Gson().fromJson(newMyHeroes, new TypeToken<Map<Integer, HeroInfoEntity>>() {
            }.getType());
            if (mHero == null) mHero = new HashMap<>();
        }
        return mHero;
    }

    public List<MarketItem> getListMarketItem() {
        return new Gson().fromJson(marketItem, new TypeToken<ArrayList<MarketItem>>() {
        }.getType());
    }

    public List<StageInfo> getAStage() {
        if (aStage == null) {
            aStage = new Gson().fromJson(newStage, new TypeToken<ArrayList<StageInfo>>() {
            }.getType());
            if (aStage == null) aStage = new ArrayList<>();
        }
        return aStage;
    }

    public List<StageInfo> getAStageNight() {
        if (aStageNight == null) {
            aStageNight = new Gson().fromJson(newStageNight, new TypeToken<ArrayList<StageInfo>>() {
            }.getType());
            if (aStageNight == null) aStageNight = new ArrayList<>();
        }
        return aStageNight;
    }

    public void addStage(UserEntity user, UserTeamEntity uTeam) {
        StageInfo stageInfo = new StageInfo();
        stageInfo.userId = user.getId();
        stageInfo.username = user.getUsername();
        stageInfo.name = user.getName();
        stageInfo.clanName = user.getClanName();
        stageInfo.avatarType = user.getAvatarType();
        stageInfo.avatar = user.getAvatar();
        stageInfo.level = user.getLevel();
        stageInfo.vip = CfgServer.getVipLevel(user.getGem());
        stageInfo.rankPvp = 0;
        stageInfo.serverId = user.getServer();
        stageInfo.atkPower = user.getPower();
        stageInfo.team = new Gson().fromJson(uTeam.data, BattleTeam.class);
//        stageInfo.award = CfgTrial.config.getStageAward(user.getLevel(), aStage.size());
        aStage.add(stageInfo);
    }

    public void addAndEditPowerStage(UserEntity user, UserTeamEntity uTeam, int perCentPower) {
        StageInfo stageInfo = new StageInfo();
        stageInfo.userId = user.getId();
        stageInfo.username = user.getUsername();
        stageInfo.name = user.getName();
        stageInfo.clanName = user.getClanName();
        stageInfo.avatarType = user.getAvatarType();
        stageInfo.avatar = user.getAvatar();
        stageInfo.level = user.getLevel();
        stageInfo.vip = CfgServer.getVipLevel(user.getGem());
        stageInfo.rankPvp = 0;
        stageInfo.serverId = user.getServer();
        stageInfo.atkPower = user.getPower();
        stageInfo.team = new Gson().fromJson(uTeam.data, BattleTeam.class);

        if (perCentPower > 0) stageInfo.team.increasePowerPercent(perCentPower);
        else if (perCentPower < 0) stageInfo.team.reducePowerPercent(Math.abs(perCentPower));

        stageInfo.calculatePower();
        stageInfo.atkPower = stageInfo.getPower();
        if (getAStage().size() < 6) {
            stageInfo.team.removePet();
        }

        if (getAStage().size() < 15) getAStage().add(stageInfo);
        else getAStageNight().add(stageInfo);
    }

    public StageInfo newStageInstance(UserEntity user, UserTeamEntity uTeam) {
        StageInfo stageInfo = new StageInfo();
        stageInfo.userId = user.getId();
        stageInfo.username = user.getUsername();
        stageInfo.name = user.getName();
        stageInfo.clanName = user.getClanName();
        stageInfo.avatarType = user.getAvatarType();
        stageInfo.avatar = user.getAvatar();
        stageInfo.level = user.getLevel();
        stageInfo.vip = CfgServer.getVipLevel(user.getGem());
        stageInfo.rankPvp = 0;
        stageInfo.serverId = user.getServer();
        stageInfo.atkPower = user.getPower();
        stageInfo.team = new Gson().fromJson(uTeam.data, BattleTeam.class);
        stageInfo.award = CfgTrialNew.config.getStageAward(curStage);
        stageInfo.extraReward = CfgTrialNew.config.getStageExtraAward(curStage);
        return stageInfo;
    }

    public protocol.Pbmethod.PbBraveTrial protoUpdate() {
        protocol.Pbmethod.PbBraveTrial.Builder pbTrail = protocol.Pbmethod.PbBraveTrial.newBuilder();
        pbTrail.setStage(curStage);
        if (curStage < 30) {
            StageInfo stageInfo = getAStage().get(curStage);
            protocol.Pbmethod.PbStage.Builder stage = protocol.Pbmethod.PbStage.newBuilder();
            stage.addAvatar(stageInfo.avatarType).addAvatar(stageInfo.avatar);
            stage.setUsername(stageInfo.username);
            stage.setName(stageInfo.name);
            stage.setVip(stageInfo.vip);
            stage.setLevel(stageInfo.level);
            stage.setRankPvp(stageInfo.rankPvp);
            stage.addAllAwards(stageInfo.award);
            stage.addAllExtraAwards(stageInfo.extraReward);
            stage.setAtkPower(stageInfo.atkPower);
            for (HeroInfoEntity hero : stageInfo.team.getAHero()) {
                protocol.Pbmethod.PbHero.Builder pbHero = protocol.Pbmethod.PbHero.newBuilder();
                pbHero.setHeroId(hero.heroId);
                pbHero.addInfo((int) hero.point.getPercentHp());
                stage.addAHero(pbHero);
            }
            pbTrail.addAStage(stage);
        }
        return pbTrail.build();
    }

    public protocol.Pbmethod.PbBraveTrial protoStatus() {
        protocol.Pbmethod.PbBraveTrial.Builder pbTrial = protocol.Pbmethod.PbBraveTrial.newBuilder();
        pbTrial.setStage(curStage);
        pbTrial.addAllBadgeInfo(getBadgeInfo());
        Map<Integer, HeroInfoEntity> mHero = getMHero();
        mHero.forEach((id, heroInfo) -> {
            protocol.Pbmethod.PbHero.Builder pbHero = protocol.Pbmethod.PbHero.newBuilder();
            pbHero.setLevel(heroInfo.level);
            pbHero.setStar(heroInfo.star);
            pbHero.setId(heroInfo.id);
            pbHero.setHeroId(heroInfo.heroId);
            pbHero.addAllPoint(heroInfo.point.getListValue());
            if (heroInfo.point.getStartHpPercent() > 0 && heroInfo.point.getStartHpPercent() < 1) {
                pbHero.addInfo(1);
            } else {
                pbHero.addInfo((int) heroInfo.point.getStartHpPercent());
            }
            pbTrial.addAHero(pbHero);
        });
        int startIndex = curStage < 15 ? 0 : 15;
        for (int i = startIndex; i <= curStage; i++) {
            if (i == 30) continue;
            StageInfo stageInfo = i >= 15 ? getAStageNight().get(i - 15) : getAStage().get(i);
            protocol.Pbmethod.PbStage.Builder stage = protocol.Pbmethod.PbStage.newBuilder();

            List<Integer> avatars = stage.getAvatarList();
            if (avatars.size() < 4) {
                stage.addAvatar(stageInfo.avatarType).addAvatar(stageInfo.avatar).addAvatar(2).addAvatar(-1);
            } else {
                stage.addAvatar(avatars.get(0)).addAvatar(avatars.get(1)).addAvatar(avatars.get(2)).addAvatar(avatars.get(3));
            }
            stage.setUsername(stageInfo.username);
            stage.setName(stageInfo.name);
            stage.setVip(stageInfo.vip);
            stage.setLevel(stageInfo.level);
            stage.setRankPvp(stageInfo.rankPvp);
            stage.addAllAwards(stageInfo.award);
            stage.addAllExtraAwards(stageInfo.extraReward);
            stage.setAtkPower(stageInfo.atkPower);
            stage.setClanName(stageInfo.clanName);
            stage.setPetId(stageInfo.getPetId());
//            stage.setPetTier(stageInfo.getPetTier());
            for (HeroInfoEntity hero : stageInfo.team.getAHero()) {
                protocol.Pbmethod.PbHero.Builder pbHero = protocol.Pbmethod.PbHero.newBuilder();
                if (hero == null) {
                    pbHero.setHeroId(0);
                    pbHero.addInfo(0);
                } else {
                    pbHero.setStar(hero.star);
                    pbHero.setLevel(hero.level);
                    pbHero.setHeroId(hero.heroId);
                    if (hero.point.getStartHpPercent() > 0 && hero.point.getStartHpPercent() < 1) {
                        pbHero.addInfo(1);
                    } else {
                        pbHero.addInfo((int) hero.point.getStartHpPercent());
                    }
                }
                stage.addAHero(pbHero);
            }
            pbTrial.addAStage(stage);
        }
        int endIndex = curStage < 15 ? 15 : 30;
        for (int i = curStage + 1; i < endIndex; i++) {
            protocol.Pbmethod.PbStage.Builder stage = protocol.Pbmethod.PbStage.newBuilder();
            stage.addAvatar(0).addAvatar(0);
            if ((i + 1) % 3 == 0) {
                stage.addAllExtraAwards(CfgTrialNew.config.getStageExtraAward(i));
            }
            pbTrial.addAStage(stage);
        }

        List<MarketItem> aMarket = getListMarketItem();
        for (MarketItem item : aMarket) {
            pbTrial.addAMarket(item.toProto());
        }
//        Logs.warn(pbTrial.build().toString());
        return pbTrial.build();
    }

    public void fakeEnemy(long power, int maxStar) {
        List<StageInfo> aStage = getAStage();
        int numberWeak = new Random().nextInt(5) + 4;
        for (int i = 0; i < numberWeak; i++) aStage.get(i).team.reducePowerStar(maxStar);

        int size = aStage.size() > 12 ? 12 : aStage.size();
        for (int i = 0; i < size; i++) {
            aStage.get(i).team.reducePowerPercent(60 - (i / 3) * 15);
        }

        // remove pet 1->6
        for (int i = 0; i < 6; i++) aStage.get(i).team.removePet();

        aStage.forEach(StageInfo::calculatePower);
    }

    public MarketItem genNewMarketItem(int curStage) {
        int level = (int) (System.currentTimeMillis() % 2) + 1;
        if (curStage + 1 == 15 || curStage + 1 == 30) level = 3;
        List<List<Integer>> bonus = null, price = null;
        switch (level) {
            case 1:
                bonus = CfgTrialNew.config.level1Bonus;
                price = CfgTrialNew.config.level1Price;
                break;
            case 2:
                bonus = CfgTrialNew.config.level2Bonus;
                price = CfgTrialNew.config.level2Price;
                break;
            case 3:
                bonus = CfgTrialNew.config.level3Bonus;
                price = CfgTrialNew.config.level3Price;
                break;
        }
        int index = new Random().nextInt(bonus.size());
        MarketItem item = new MarketItem();
        item.level = level;
        item.price = new Gson().toJson(price.get(index));

        if (bonus.get(index).size() < 6) {
            item.item = new Gson().toJson(bonus.get(index));
        } else {
            List<Integer> aHeroIds = bonus.get(index);
            item.item = new Gson().toJson(Bonus.viewHero(aHeroIds.get(new Random().nextInt(aHeroIds.size()))));
        }

        return item;
    }

    //region FileData
    @Transient
    private String newStage, newStageNight, newMyHeroes;

    public boolean updateNewStage(String data) {
        if (FileData.writeFile(userId, "trial", "stage", data)) {
            this.newStage = data;
            return true;
        }
        return false;
    }

    public boolean updateNewStageNight(String data) {
        if (FileData.writeFile(userId, "trial", "stage_night", data)) {
            this.newStageNight = data;
            return true;
        }
        return false;
    }

    public boolean updateNewMyHeroes(String data) {
        if (FileData.writeFile(userId, "trial", "my_heroes", data)) {
            this.newMyHeroes = data;
            return true;
        }
        return false;
    }

    public boolean getFileData() {
        newStage = FileData.readFile(userId, "trial", "stage");
        newStageNight = FileData.readFile(userId, "trial", "stage_night");
        newMyHeroes = FileData.readFile(userId, "trial", "my_heroes");
        return newStage != null && newStageNight != null && newMyHeroes != null;
    }
    //endregion

    public class MarketItem {
        public int level;
        public String price, item;

        public protocol.Pbmethod.CommonVector.Builder toProto() {
            protocol.Pbmethod.CommonVector.Builder builder = protocol.Pbmethod.CommonVector.newBuilder();
            builder.addALong(level);
            builder.addAllALong(GsonUtil.strToListLong(price));
            builder.addALong(-1);
            builder.addAllALong(GsonUtil.strToListLong(item));
            return builder;
        }
    }

    public class StageInfo {
        public int userId;
        public String username, clanName;
        public String name;
        public int level, rankPvp, vip, avatar, avatarType;
        public long atkPower;
        public int serverId;
        public BattleTeam team;
        public List<Integer> award, extraReward;

        int getPetId() {
            if (team != null) {
                for (UserPetEntity petEntity : team.getAPet()) {
                    if (petEntity != null) return petEntity.getPetId();
                }
            }
            return 0;
        }

        void calculatePower() {
            atkPower = Arrays.stream(team.getAHero()).filter(Objects::nonNull).mapToLong(hero -> IMath.getPower(hero.point)).sum();
        }

        public long getPower() {
            return atkPower;
        }

        public int getHighestStar() {
            return team.getHighestStar();
        }
    }
}