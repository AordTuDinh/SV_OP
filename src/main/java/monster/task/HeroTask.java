package monster.task;

import com.google.gson.Gson;
import grep.database.DBJPA;
import monster.dao.mapping.main.ResHeroEntity;
import monster.dao.mapping.main.ResSkillEntity;
import monster.server.Main;
import monster.service.battle.common.config.SkillEffectType;
import monster.service.battle.common.config.TriggerType;
import monster.service.battle.common.entity.SkillEntity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class HeroTask {

    void setUp() {
        try {
            DBJPA.init("greptest");
            Main.initConfig();
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    public static void main(String[] args) {
        new HeroTask().run();
    }

    private void run() {
        setUp();
        List<ResHeroEntity> aHero = DBJPA.getList("dson_main.res_hero", ResHeroEntity.class);
        List<ResSkillEntity> aSkill = DBJPA.getList("dson_main.res_skill", ResSkillEntity.class);
        List<ResHeroEntity> aHero6 = aHero.stream().filter(hero -> hero.getStar() == 6).collect(Collectors.toList());
//        System.out.println(aHero6.size());
        for (ResHeroEntity resHero : aHero6) {
//            System.out.println("------------------hero" + resHero.getId());
            List<Integer> skillIds = Arrays.asList(resHero.getPassive1(), resHero.getPassive2(), resHero.getPassive3());
            List<ResSkillEntity> heroSkills = aSkill.stream().filter(skill -> skillIds.contains(skill.getId())).collect(Collectors.toList());
            float atkPassive = 1;
            float HpPassive = 1;
            for (ResSkillEntity resSkill : heroSkills) {
                SkillEntity skill = new Gson().fromJson(resSkill.getData(), SkillEntity.class);

                if (skill.effect != null && skill.trigger == TriggerType.IMMEDIATELY.value)
                    for (SkillEntity.SkillEffect effect : skill.effect) {
                        if (effect.type.equals(SkillEffectType.ATTACK_PER_LEVEL.value)) {
                            atkPassive = effect.num;
                        }
                        if (effect.type.equals(SkillEffectType.HP_PER_LEVEL.value)) {
                            HpPassive = effect.num;
                        }
                    }

                if (skill.effect2 != null && skill.trigger == TriggerType.IMMEDIATELY.value)
                    for (SkillEntity.SkillEffect effect : skill.effect2) {
                        if (effect.type.equals(SkillEffectType.ATTACK_PER_LEVEL.value)) {
                            atkPassive = effect.num;
                        }
                        if (effect.type.equals(SkillEffectType.HP_PER_LEVEL.value)) {
                            HpPassive = effect.num;
                        }
                    }
            }
            break;
        }
    }
}
