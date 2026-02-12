package monster.dao.mapping.main;

import com.google.gson.Gson;
import lombok.Data;
import monster.config.CfgServer;
import monster.config.lang.Lang;
import monster.dao.mapping.UserHeroEntity;
import monster.service.battle.common.config.HeroType;
import monster.service.battle.common.config.TriggerType;
import monster.service.battle.common.entity.SkillEntity;
import monster.service.resource.ResHero;

import javax.persistence.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "res_hero")
@Data
public class ResHeroEntity {
    @Id
    int id;
    @Column(name = "class")
    String clazz;
    String name, nameEn, type;
    int star, release;
    Double attackScaleOrigin;
    Double hpScaleOrigin;
    Double armorScaleOrigin;
    Double speedOrigin;

    @Column(name = "`rank`")
    int rank;

    //    Double skillDamageOrigin;
//    Double precisionOrigin;
//    Double blockOrigin;
//    Double critOrigin;
//    Double critDamageOrigin;
//    Double armorBreakOrigin;
//    Double controlImmuneOrigin;
//    Double reduceDamageOrigin;
//    Double holyDamageOrigin;
    Integer active, passive1, passive2, passive3;
    int voidActive, voidPassive1, voidPassive2, voidPassive3;
    int voidEnable;

    // Add code
    @Transient
    SkillEntity activeSkill, passiveSkill1, passiveSkill2, passiveSkill3, changeSkill;
    @Transient
    List<SkillEntity> passiveSkills, buffPoints;
    @Transient
    SkillEntity normalSkill;
    @Transient
    int heroId10Star, hero5Star, hero6Star, hero4Star;
    @Transient
    HeroType heroFaction, heroClass;

    public String getShowName() {
        if (Lang.instance().isEn()) return nameEn;
        return name;
    }

    public boolean isRelease() {
        if (CfgServer.isTestServer()) {
            return true;
        }
        return release != 0;
    }

    public boolean sameHero(int heroId) {
        return hero4Star == heroId || hero5Star == heroId || hero6Star == heroId || heroId10Star == heroId;
    }

    public List<SkillEntity> getSkills(int star, int tier) {
        return getSkills(star, tier, 0, new ArrayList<>());
    }

    public List<SkillEntity> getSkills(int star, int tier, int voidLevel, List<Integer> eSkills) {
        switch (star) {
            case 3:
            case 5:
                return get35StarSkills(tier);
            case 4:
            case 6:
                return get46StarSkills(tier, activeSkill, passiveSkill1, passiveSkill2, passiveSkill3);
        }
        if (star >= 10) {
            List<SkillEntity> aSkill = get46StarSkills(tier, activeSkill, passiveSkill1, passiveSkill2, passiveSkill3);
            if (eSkills != null)
                for (Integer skillId : eSkills) if (skillId > 0) aSkill.add(ResHero.getSkill(skillId));
            switch (voidLevel) {
                case 1:
                    aSkill.set(1, ResHero.getSkill(voidPassive1));
                    break;
                case 2:
                    aSkill.set(1, ResHero.getSkill(voidPassive1));
                    aSkill.set(2, ResHero.getSkill(voidPassive2));
                    break;
                case 3:
                    aSkill.set(1, ResHero.getSkill(voidPassive1));
                    aSkill.set(2, ResHero.getSkill(voidPassive2));
                    aSkill.set(3, ResHero.getSkill(voidPassive3));
                    break;
                case 4:
                    aSkill.set(0, ResHero.getSkill(voidActive));
                    aSkill.set(1, ResHero.getSkill(voidPassive1));
                    aSkill.set(2, ResHero.getSkill(voidPassive2));
                    aSkill.set(3, ResHero.getSkill(voidPassive3));
                    break;
            }
            for (int i = aSkill.size() - 1; i >= 0; i--) {
                if (aSkill.get(i) == null) aSkill.remove(i);
            }
            return aSkill;
        }
        return getOver6StarSkills(star, tier);
    }

    List<SkillEntity> getOver6StarSkills(int star, int tier) {
        if (heroId10Star == 0) {
            return get46StarSkills(tier, activeSkill, passiveSkill1, passiveSkill2, passiveSkill3);
        }
        ResHeroEntity hero10Star = ResHero.getHero(heroId10Star);
        switch (star) {
            case 7:
                return get46StarSkills(tier, activeSkill, hero10Star.getPassiveSkill1(), passiveSkill2, passiveSkill3);
            case 8:
                return get46StarSkills(tier, activeSkill, hero10Star.getPassiveSkill1(), hero10Star.getPassiveSkill2(), passiveSkill3);
            case 9:
                return get46StarSkills(tier, activeSkill, hero10Star.getPassiveSkill1(), hero10Star.getPassiveSkill2(), hero10Star.getPassiveSkill3());
        }
        return null;
    }

    List<SkillEntity> get46StarSkills(int tier, SkillEntity active, SkillEntity passive1, SkillEntity passive2, SkillEntity passive3) {
        List<SkillEntity> skills = new ArrayList<>();
        skills.add(active);
        if (tier >= 2 && passive1 != null) skills.add(passive1);
        if (tier >= 4 && passive2 != null) skills.add(passive2);
        if (tier >= 6 && passive3 != null) skills.add(passive3);
        return skills;
    }

    List<SkillEntity> get35StarSkills(int tier) {
        List<SkillEntity> skills = new ArrayList<>();
        skills.add(activeSkill);
        if (tier >= 2 && passiveSkill1 != null) skills.add(passiveSkill1);
        if (tier >= 3 && passiveSkill2 != null) skills.add(passiveSkill2);
        if (tier >= 5 && passiveSkill3 != null) skills.add(passiveSkill3);
        return skills;
    }

    public boolean checkFuseHero(Map<Integer, UserHeroEntity> mHero, UserHeroEntity mainHero, List<Integer> aInt) {
        // need 2 copy
        if (mHero.get(aInt.get(0)).getHeroId() != mainHero.getHeroId()) return false;
        if (mainHero.getStar() == 4) { // 4->5
            HeroType mainFaction = ResHero.getHero(mainHero.getHeroId()).getHeroFaction();
            if (aInt.size() + 1 != 12) return false;

            for (int i = 1; i <= 6; i++) {
                ResHeroEntity sourceHero = ResHero.getHero(mHero.get(aInt.get(i)).getHeroId());
                if (sourceHero.getStar() != 4 || mainFaction != sourceHero.getHeroFaction()) return false;
            }
            for (int i = 7; i <= 10; i++) {
                ResHeroEntity sourceHero = ResHero.getHero(mHero.get(aInt.get(i)).getHeroId());
                if (sourceHero.getStar() != 3 || mainFaction != sourceHero.getHeroFaction()) return false;
            }
        } else if (mainHero.getStar() == 5) {//5->6
            HeroType mainFaction = ResHero.getHero(mainHero.getHeroId()).getHeroFaction();
            if (aInt.size() + 1 != 6) return false;

            for (int i = 1; i <= 4; i++) {
                ResHeroEntity sourceHero = ResHero.getHero(mHero.get(aInt.get(i)).getHeroId());
                if (sourceHero.getStar() != 5 || mainFaction != sourceHero.getHeroFaction()) return false;
            }
        }

        return true;
    }

    public void init() {
        if (active == null) active = 0;
        if (passive1 == null) passive1 = 0;
        if (passive2 == null) passive2 = 0;
        if (passive3 == null) passive3 = 0;

        clazz = clazz.toLowerCase().trim();
        type = type.toLowerCase().trim();
        for (HeroType heroType : HeroType.values()) {
            if (heroType.name.equals(clazz)) heroClass = heroType;
            if (heroType.name.equals(type)) heroFaction = heroType;
        }
        if (active == 0) return;
        activeSkill = ResHero.getSkill(active);
        passiveSkills = new ArrayList<>();
        buffPoints = new ArrayList<>();
        if (passive1 > 0) {
            passiveSkill1 = ResHero.getSkill(passive1);
            passiveSkills.add(passiveSkill1);
        }
        if (passive2 > 0) {
            passiveSkill2 = ResHero.getSkill(passive2);
            passiveSkills.add(passiveSkill2);
        }
        if (passive3 > 0) {
            passiveSkill3 = ResHero.getSkill(passive3);
            passiveSkills.add(passiveSkill3);
        }
        for (int i = passiveSkills.size() - 1; i >= 0; i--) {
            SkillEntity skill = passiveSkills.get(i);
            if (skill != null && skill.trigger == TriggerType.IMMEDIATELY.value && !skill.isChangeCombat()) {
                buffPoints.add(skill);
                passiveSkills.remove(i);
            }
        }

        normalSkill = new Gson().fromJson("{\"effect\":[{\"num\":1,\"ratio\":1,\"round\":0,\"type\":\"hurt\"}],\"fxMain1\":[1980,1981],\"iconId\":219,\"kind\":0,\"noMiss1\":0,\"obj1\":11,\"sound\":\"yangyanjubao\",\"trigger\":1}", SkillEntity.class);
    }
}
