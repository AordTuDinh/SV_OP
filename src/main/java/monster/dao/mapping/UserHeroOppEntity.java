package monster.dao.mapping;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import grep.database.DBJPA;
import grep.helper.GsonUtil;
import grep.helper.StringHelper;
import lombok.Data;
import lombok.NoArgsConstructor;
import monster.config.CfgHero;
import monster.config.CfgServer;
import monster.config.CfgSpecialItem;
import monster.dao.mapping.main.ResHeroEntity;
import monster.object.MyUser;
import monster.service.Services;
import monster.service.battle.common.entity.HeroBattleEntity;
import monster.service.battle.common.entity.HeroBattleInterface;
import monster.service.battle.common.entity.HeroInfoEntity;
import monster.service.battle.common.entity.SkillEntity;
import monster.service.battle.dependence.IMath;
import monster.service.battle.dependence.Point;
import monster.service.resource.ResArtifact;
import monster.service.resource.ResHero;
import protocol.Pbmethod;

import javax.persistence.*;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Entity
@Table(name = "user_hero_opp")
@Data
@NoArgsConstructor
public class UserHeroOppEntity implements Serializable, HeroBattleInterface {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    int id;
    int userId, heroId, level, tier, star, locked, lockedCrystal, lockedTrial, lockedVodau;
    String item, skills, specialItem, heroVoid;
    int treasure, treasureEffect, treasureIndex;
    @Transient
    int skin;
    @Transient
    Point heroPoint = new Point();
    @Transient
    SkillEntity activeSkill;
    @Transient
    float[] addPercent = new float[]{1f, 1f, 1f, 1f};
    @Transient
    List<SkillEntity> passiveSkills = new ArrayList<>();

    public UserHeroOppEntity(int userId, ResHeroEntity resHero) {
        this.userId = userId;
        this.heroId = resHero.getId();
        this.level = 1;
        this.tier = 0;
        this.star = resHero.getStar();
        this.item = "[0,0,0,0,0,0]";
//        DBJPA.rawSQL(String.format("insert into user_hero_star values(%s,%s,%s,1) on DUPLICATE KEY update number=number+1", userId, heroId, star));
    }

    /**
     * fake hero để lấy 1 số chỉ số đặc biệt
     *
     * @param userId
     * @param hero
     */
    public UserHeroOppEntity(int userId, HeroInfoEntity hero) {
        this.userId = userId;
        this.heroId = hero.heroId;
        this.level = hero.level;
        this.tier = hero.tier;
        this.star = hero.star;
        this.item = "[0,0,0,0,0,0]";
    }

    public String getHeroVoid() {
        return StringHelper.isEmpty(heroVoid) ? "[0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0]" : heroVoid;
    }

    public int getIntVoidLevel() {
        JsonArray arr = GsonUtil.parseJsonArray(getHeroVoid());
        // index các void level 3 7 11 15
        for (int i = 0; i < 4; i++) {
            if (arr.get(15 - i * 4).getAsInt() > 0) return 4 - i;
        }
        return 0;
    }

    public boolean isVoidUpgraded() {
        List<Long> aLong = GsonUtil.strToListLong(getHeroVoid());
        for (int i = 0; i < aLong.size(); i++) {
            if (aLong.get(i) > 0) return true;
        }

        return false;
    }

    public void addStar() {
        this.star += 1;
//        DBJPA.rawSQL(String.format("insert into user_hero_star values(%s,%s,%s,1) on DUPLICATE KEY update number=number+1", userId, heroId, star));
    }

    public void calculatePointHero(MyUser mUser) {
//        IMath.calculate(mUser, this, getListSkillIds());
    }

    private UserHeroEntity toUserHero() {
        UserHeroEntity cloneUserHero = new UserHeroEntity();
        cloneUserHero.userId = -this.userId;
        cloneUserHero.heroId = this.heroId;
        cloneUserHero.level = this.level;
        cloneUserHero.tier = this.tier;
        cloneUserHero.star = this.star;
        cloneUserHero.locked = this.locked;
        cloneUserHero.lockedCrystal = this.lockedCrystal;
        cloneUserHero.lockedTrial = this.lockedTrial;
        cloneUserHero.lockedVodau = this.lockedVodau;
        cloneUserHero.item = this.item;
        cloneUserHero.skills = this.skills;
        cloneUserHero.specialItem = this.specialItem;
        cloneUserHero.heroVoid = this.heroVoid;
        cloneUserHero.treasure = this.treasure;
        cloneUserHero.treasureEffect = this.treasureEffect;
        cloneUserHero.treasureIndex = this.treasureIndex;
        cloneUserHero.skin = this.skin;
        cloneUserHero.heroPoint = this.heroPoint;
        cloneUserHero.activeSkill = this.activeSkill;
        cloneUserHero.addPercent = this.addPercent;
        cloneUserHero.passiveSkills = this.passiveSkills;

        return cloneUserHero;
    }

    public String getSkills() {
        if (skills == null) skills = "[0,0,0,0,0,0,0,0,0,0]";

        JsonArray arr = GsonUtil.parseJsonArray(skills);
        if (arr.size() < 10) {
            while (arr.size() < 10) arr.add(0);
            skills = arr.toString();
        }

        return skills;
    }

    public List<Integer> getListSkills() {
        List<Integer> aSkillIndex = new ArrayList<>();
        JsonArray arr = GsonUtil.parseJsonArray(getSkills());
        for (int i = 0; i < star - 10; i++) {
            aSkillIndex.add(arr.get(i).getAsInt());
        }

        return aSkillIndex;
    }

    public List<Integer> getListSkillIds() {
        List<Integer> aSkills = new ArrayList<>();
        JsonArray arr = GsonUtil.parseJsonArray(getSkills());
        for (int i = 0; i < star - 10; i++) {
            int skillId = CfgHero.getESkill(i, arr.get(i).getAsInt());
            if (skillId > 0) aSkills.add(skillId);
        }

        return aSkills;
    }

    public void setNewSpecialItem(int typeSpecialItem) {
        this.specialItem = getNewSpecialItem(typeSpecialItem);
    }

    public String getNewSpecialItem(int typeSpecialItem) {
        List<Integer> listSpecialsInt = getSpecialsInt();
        if (typeSpecialItem == 0) {
            for (int i = 0; i <= 1; i++) listSpecialsInt.set(i, 1);
        } else {
            for (int i = 2; i <= 3; i++) listSpecialsInt.set(i, 1);
        }

        return listSpecialsInt.toString();
    }

    public String getNext(int typeSpecialItem, boolean isEnhance) {
        List<Integer> listSpecialsInt = getSpecialsInt();
        if (isEnhance) {
            if (typeSpecialItem == 0) {
                listSpecialsInt.set(0, Math.min(listSpecialsInt.get(0) + 1, CfgSpecialItem.getMaxEnhance()));
            } else {
                listSpecialsInt.set(2, Math.min(listSpecialsInt.get(2) + 1, CfgSpecialItem.getMaxEnhance()));
            }
        } else {
            if (typeSpecialItem == 0) {
                listSpecialsInt.set(1, Math.min(listSpecialsInt.get(1) + 1, CfgSpecialItem.getMaxUpgrade()));
            } else {
                listSpecialsInt.set(3, Math.min(listSpecialsInt.get(3) + 1, CfgSpecialItem.getMaxUpgrade()));
            }
        }

        return listSpecialsInt.toString();
    }

    public void setNext(int typeSpecialItem, boolean isEnhance) {
        setSpecialItem(getNext(typeSpecialItem, isEnhance));
    }

    public List<Integer> getSpecialsInt() {
        if (GsonUtil.strToListInt(specialItem) == null || specialItem == null) {
            specialItem = "[0,0,0,0]";
            return Arrays.asList(0, 0, 0, 0);
        }

        return GsonUtil.strToListInt(specialItem);
    }

    public int[] getLevelEnhance() {
        return new int[]{getSpecialsInt().get(0), getSpecialsInt().get(2)};
    }

    public int[] getTierUpgrade() {
        return new int[]{getSpecialsInt().get(1), getSpecialsInt().get(3)};
    }

    public Pbmethod.PbHero.Builder toProto() {
        Pbmethod.PbHero.Builder builder = Pbmethod.PbHero.newBuilder();
        builder.setId(id);
        builder.setHeroId(heroId);
        builder.setLevel(level);
        builder.setTier(tier);
        builder.setStar(star).setSkin(skin);
        builder.setTreasure(treasure);
        builder.addAllLocked(Arrays.asList(locked, lockedCrystal, lockedTrial, lockedVodau)); // locked, arena crystal, arena trial
        builder.addAllPoint(getPoint().getListValue());
        JsonArray arrItem = new JsonParser().parse(item).getAsJsonArray();
        for (int i = 0; i < arrItem.size(); i++) {
            builder.addAItem(arrItem.get(i).getAsInt());
        }
        List<Integer> skills = getListSkills();
        for (int i = 0; i < star - 10; i++) {
            builder.addSkills(skills.get(i));
        }
        JsonArray voidArray = GsonUtil.parseJsonArray(getHeroVoid());
        builder.addInfo(isVoidAvailable() ? 1 : 0);
        for (int i = 0; i < voidArray.size(); i++) {
            int level = voidArray.get(i).getAsInt();
            if (level > 0) builder.addInfo(level);
            else if (i % 4 == 3) { // buff skill
//                builder.addInfo(Services.srvVoid.couldUpgradeVoidSkill(this, i) ? level : -1);
            } else { // buff point
//                builder.addInfo(Services.srvVoid.couldUpgrade(this, i) ? level : -1);
            }
        }
        return builder;
    }

    public Point getPoint() {
        return heroPoint;
    }

    public HeroInfoEntity toHeroInfo() {
        HeroInfoEntity hero = new HeroInfoEntity();
        hero.eSkills = getListSkillIds();
        hero.id = id;
        hero.heroId = heroId;
        hero.level = level;
        hero.levelCalculate = level;
        hero.star = star;
        hero.skin = skin;
        hero.tier = tier;
        hero.voidLevel = getIntVoidLevel();
        hero.addPercent = addPercent.clone();
        hero.point = getPoint().cloneInstance();
        hero.point.set(Point.BASE_HP, hero.point.getHP());
        hero.point.set(Point.BASE_ANGER, 100);

        return hero;
    }

    public HeroBattleEntity toHeroBattle(int team, int position) {
        HeroBattleEntity hero = new HeroBattleEntity();
        hero.star = star;
        hero.heroId = heroId;
        hero.tier = tier;
        hero.skin = skin;
        hero.setHeroInfo(getListSkillIds());
        hero.position = position;
        hero.team = team;
        hero.point = getPoint().cloneInstance();
        hero.level = level;
        hero.levelCalculate = level;
        hero.point.set(Point.BASE_ANGER, 100);
        hero.addPercent = addPercent.clone();

        return hero;
    }

    public UserHeroEntity cloneEmptyHero() {
        /**
         * chat show full hero
         */
//        if (true) return this;
        Gson gson = new Gson();
        UserHeroEntity cloneHero = gson.fromJson(gson.toJson(this), UserHeroEntity.class);
        cloneHero.setItem(null);
        cloneHero.setTreasure(0);
        cloneHero.setTreasureEffect(0);
        cloneHero.setTreasureIndex(0);
        cloneHero.calculatePointHero(null);

        return cloneHero;
    }

    public Pbmethod.PbTeamHeroInfo.Builder protoTeamHeroInfo() {
        Pbmethod.PbTeamHeroInfo.Builder builder = Pbmethod.PbTeamHeroInfo.newBuilder();
        builder.setId(getIntVoidLevel());
        builder.setStar(star).setLevel(level).setHeroId(heroId).setSkin(skin);
        builder.addAllPoint(heroPoint.getListValues());
        return builder;
    }

    public boolean useThisArtifact(int artifactId, int artifactStar) {
        JsonArray arr = GsonUtil.parseJsonArray(item);

        return arr.get(ResArtifact.SLOT_ID).getAsInt() == artifactId && arr.get(ResArtifact.SLOT_STAR).getAsInt() == artifactStar;
    }

    public boolean isLocked() {
        return locked == 1 || lockedCrystal == 1 || lockedTrial == 1 || lockedVodau == 1;
    }

    public boolean update(String... values) {
        return DBJPA.update("user_hero", Arrays.stream(values).collect(Collectors.toList()), Arrays.asList("id", id));
    }

    public int getStar() {
        return star;
    }

    public boolean isVoidAvailable() {
        ResHeroEntity resHero = ResHero.getHero(heroId);
        return level != 0 && star >= 15 && resHero != null && (CfgServer.isTestServer() || resHero.getVoidEnable() == 1);
    }

    public int[] getTreasureInfo(){
        return new int[]{treasure, treasureEffect, treasureIndex};
    }
}
