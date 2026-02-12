package monster.dao.mapping;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import grep.database.DBJPA;
import lombok.Data;
import lombok.NoArgsConstructor;
import monster.config.CfgServer;
import monster.config.CfgTrial;
import monster.object.BattleTeam;
import monster.service.battle.common.entity.HeroInfoEntity;
import monster.service.battle.dependence.IMath;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.Transient;
import java.util.*;

@Entity
@Table(name = "user_trial")
@Data
@NoArgsConstructor
public class UserTrialEntity {
    @Id
    private int userId;
    private String stage;
    private String myHeroes;
    private Date dateModified = new Date();
    int receivedChest, curStage;

    public UserTrialEntity(int userId) {
        this.userId = userId;
    }

    public boolean updateChest(int newChest) {
        if (DBJPA.update("user_trial", Arrays.asList("received_chest", newChest), Arrays.asList("user_id", String.valueOf(userId)))) {
            receivedChest = newChest;
            return true;
        }
        return false;
    }

    public boolean updateStage() {
        if (DBJPA.update("user_trial", Arrays.asList("cur_stage", curStage + 1), Arrays.asList("user_id", String.valueOf(userId)))) {
            curStage += 1;
            return true;
        }
        return false;
    }

    //
    @Transient
    List<StageInfo> aStage;
    @Transient
    Map<Integer, HeroInfoEntity> mHero;

    public Map<Integer, HeroInfoEntity> getMHero() {
        if (mHero == null) {
            mHero = new Gson().fromJson(myHeroes, new TypeToken<Map<Integer, HeroInfoEntity>>() {
            }.getType());
            if (mHero == null) mHero = new HashMap<>();
        }
        return mHero;
    }

    public List<Integer> getListReceivedChest() {
        List<Integer> aInt = new ArrayList<>();
        for (int i = receivedChest; i < curStage / 3; i++) {
            aInt.add(i);
        }
        return aInt;
    }

    public List<StageInfo> getAStage() {
        if (aStage == null) {
            aStage = new Gson().fromJson(stage, new TypeToken<ArrayList<StageInfo>>() {
            }.getType());
            if (aStage == null) aStage = new ArrayList<>();
        }
        return aStage;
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

    public protocol.Pbmethod.PbBraveTrial protoUpdate() {
        protocol.Pbmethod.PbBraveTrial.Builder pbTrail = protocol.Pbmethod.PbBraveTrial.newBuilder();
        pbTrail.setStage(curStage);
        pbTrail.setChestAward(curStage / 3 > receivedChest ? 1 : 0);
        if (curStage < 15) {
            StageInfo stageInfo = getAStage().get(curStage);
            protocol.Pbmethod.PbStage.Builder stage = protocol.Pbmethod.PbStage.newBuilder();
            stage.addAvatar(stageInfo.avatarType).addAvatar(stageInfo.avatar);
            stage.setUsername(stageInfo.username);
            stage.setName(stageInfo.name);
            stage.setVip(stageInfo.vip);
            stage.setLevel(stageInfo.level);
            stage.setRankPvp(stageInfo.rankPvp);
            stage.addAllAwards(stageInfo.award);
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
        pbTrial.addAllChestBonus(CfgTrial.config.getChestBonus());
        pbTrial.setChestAward(curStage / 3 > receivedChest ? 1 : 0);
        Map<Integer, HeroInfoEntity> mHero = getMHero();
        mHero.forEach((id, heroInfo) -> {
            protocol.Pbmethod.PbHero.Builder pbHero = protocol.Pbmethod.PbHero.newBuilder();
            pbHero.setLevel(heroInfo.level);
            pbHero.setStar(heroInfo.star);
            pbHero.setId(heroInfo.id);
            pbHero.setHeroId(heroInfo.heroId);
            pbHero.addAllPoint(heroInfo.point.getListValue());
            pbHero.addInfo((int) heroInfo.point.getPercentHp());
            pbTrial.addAHero(pbHero);
        });
        for (int i = 0; i < getAStage().size(); i++) {
            StageInfo stageInfo = getAStage().get(i);
            protocol.Pbmethod.PbStage.Builder stage = protocol.Pbmethod.PbStage.newBuilder();
            stage.addAvatar(stageInfo.avatarType).addAvatar(stageInfo.avatar);
            stage.setUsername(stageInfo.username);
            stage.setName(stageInfo.name);
            stage.setVip(stageInfo.vip);
            stage.setLevel(stageInfo.level);
            stage.setRankPvp(stageInfo.rankPvp);
            stage.addAllAwards(stageInfo.award);
            stage.setAtkPower(stageInfo.atkPower);
            stage.setClanName(stageInfo.clanName);
            stage.setPetId(stageInfo.getPetId());
            for (HeroInfoEntity hero : stageInfo.team.getAHero()) {
                protocol.Pbmethod.PbHero.Builder pbHero = protocol.Pbmethod.PbHero.newBuilder();
                if (hero == null) {
                    pbHero.setHeroId(0);
                    pbHero.addInfo(0);
                } else {
                    pbHero.setStar(hero.star);
                    pbHero.setLevel(hero.level);
                    pbHero.setHeroId(hero.heroId);
                    pbHero.addInfo((int) hero.point.getPercentHp());
                }
                stage.addAHero(pbHero);
            }
            pbTrial.addAStage(stage);
        }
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

    public class StageInfo {
        public int userId;
        public String username, clanName;
        public String name;
        public int level, rankPvp, vip, avatar, avatarType;
        public long atkPower;
        public int serverId;
        public BattleTeam team;
        public List<Integer> award;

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
