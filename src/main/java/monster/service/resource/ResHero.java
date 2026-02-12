package monster.service.resource;

import com.google.gson.Gson;
import grep.database.DBJPA;
import grep.log.Logs;
import monster.config.CfgServer;
import monster.dao.mapping.main.*;
import monster.service.battle.common.entity.SkillEntity;
import monster.service.db.DBResource;

import java.util.*;
import java.util.stream.Collectors;

public class ResHero {

    public static final int RANK_SS = 6, RANK_SSS = 7;
    public static Map<Integer, ResEHeroGrowEntity> mEGrow = new HashMap<>();
    public static Map<String, Integer> mHeroName = new HashMap<>();
    public static List<Integer> HERO_SKEREI = Arrays.asList(35, 88, 267);
    static Map<Integer, SkillEntity> mSkill = new HashMap<>();
    static Map<Integer, SkillEntity> mChangeSkill = new HashMap<>();
    static Map<Integer, ResHeroEntity> mHero = new HashMap<>();
    static Map<String, List<ResHeroEntity>> mFactionHero = new HashMap<>();
    static List<ResHeroEntity> aSSHero = new ArrayList<>();
    public static List<ResHeroEntity> aHero = new ArrayList<>();
    static Map<Integer, ResHeroFusionEntity> mHeroFusion = new HashMap<>();// lấy theo con tướng nguyên liệu đầu tiên
    private static List<ResHeroLinkEntity> aHeroLink = new ArrayList<>();

    public static ResHeroLinkEntity getHeroLink(int id10) {
        return aHeroLink.stream().filter(hero -> hero.getId_10star() == id10).findFirst().orElse(null);
    }

    public static ResHeroEntity getRandomCreep() {
        return getRandomHeroSameStar(4);
    }

    public static Integer getHeroFuseMaterial1(int heroId) {
        for (ResHeroFusionEntity value : mHeroFusion.values()) {
            if (value.getHeroId() == heroId) return value.getMaterialHero1();
        }
        return null;
    }

    public static ResHeroFusionEntity getHeroFusion(int heroId) {
        return mHeroFusion.get(heroId);
    }

    public static SkillEntity getSkill(int id) {
        return mSkill.get(id);
    }

    public static SkillEntity getChangeSkill(int id) {
        return mChangeSkill.get(id);
    }

    public static ResHeroEntity getHero(int heroId) {
        return mHero.get(heroId);
    }

    public static ResHeroEntity getRandomFaction(String faction) {
        List<ResHeroEntity> aHero = mFactionHero.get(faction);
        return aHero.get(new Random().nextInt(aHero.size()));
    }

    public static ResHeroEntity getRandomSameFactionStar(int sourceHeroId) {
        ResHeroEntity oldHero = mHero.get(sourceHeroId);
        List<ResHeroEntity> sameFaction = mFactionHero.get(oldHero.getHeroFaction().name);
        List<ResHeroEntity> sameStar = sameFaction.stream().filter(hero -> hero.getStar() == oldHero.getStar()).collect(Collectors.toList());
        Random ran = new Random();
        ResHeroEntity retHero = sameStar.get(ran.nextInt(sameStar.size()));
        while (retHero.getId() == sourceHeroId) retHero = sameStar.get(ran.nextInt(sameStar.size()));
        return retHero;
    }

    /**
     * Star is 4/5/6/10
     *
     * @param star
     * @return
     */
    public static ResHeroEntity getRandomHeroSameStar(int star) {
        List<ResHeroEntity> aResult = aHero.stream().filter(hero -> hero.getStar() == star).collect(Collectors.toList());
        return aResult.get(new Random().nextInt(aResult.size()));
    }

    /**
     * Any star
     *
     * @param star
     * @return
     */
    public static List<ResHeroEntity> aHero5AndBelowStar, aHero6Star, aHero10Star;

    public static int getRandomIdSameStar(int star) {
        if (aHero5AndBelowStar == null || aHero6Star == null || aHero10Star == null) {
            aHero5AndBelowStar = aHero.stream().filter(hero -> hero.getStar() <= 5 && hero.getId() < 1000).collect(Collectors.toList());
            aHero6Star = aHero.stream().filter(hero -> hero.getStar() == 6 && hero.getId() < 1000).collect(Collectors.toList());
            aHero10Star = aHero.stream().filter(hero -> hero.getStar() == 10 && hero.getId() < 1000).collect(Collectors.toList());
        }
        if (star <= 5) {
            List<ResHeroEntity> aHero = aHero5AndBelowStar.stream().filter(hero -> hero.getStar() == star).collect(Collectors.toList());
            return aHero.get(new Random().nextInt(aHero.size())).getId();
        } else if (star >= 6 && star <= 9) {
            return aHero6Star.get(new Random().nextInt(aHero6Star.size())).getId();
        }
        return aHero6Star.get(new Random().nextInt(aHero10Star.size())).getId();
    }

    public static ResHeroEntity getRandomSSHero() {
        return aSSHero.get((int) (System.currentTimeMillis() % aSSHero.size()));
    }

    public static void init() {
        List heroVoid = DBJPA.getList("select hero_id from " + CfgServer.DB_MAIN + "config_hero_void where `void_enable`=1");
        List<Integer> voidIds = new ArrayList<>();
        for (Object obj : heroVoid) {
            voidIds.add((Integer) obj);
        }
        Logs.info("hero void enable = " + voidIds);
        mSkill.clear();
        mChangeSkill.clear();
        List<ResSkillEntity> aResSkill = DBResource.getInstance().getList(CfgServer.getSkillTable(), ResSkillEntity.class);
        aResSkill.forEach(resSkill -> {
            mSkill.put(resSkill.getId(), new Gson().fromJson(resSkill.getData(), SkillEntity.class));
            mSkill.get(resSkill.getId()).id = resSkill.getId();
            mSkill.get(resSkill.getId()).animation = resSkill.getAnimation();

            if (resSkill.getChangeSkill() != null && resSkill.getChangeSkill().length() > 10) {
                mChangeSkill.put(resSkill.getId(), new Gson().fromJson(resSkill.getChangeSkill(), SkillEntity.class));
                mChangeSkill.get(resSkill.getId()).id = resSkill.getId();
            }
        });
        aHero = DBResource.getInstance().getList(CfgServer.DB_MAIN + "res_hero", ResHeroEntity.class);
        mHero.clear();
        aSSHero.clear();
        aHero.forEach(hero -> {
            hero.setVoidEnable(voidIds.contains(hero.getId()) ? 1 : 0);
            mHeroName.put(hero.getName().trim(), 1);
            hero.init();
            mHero.put(hero.getId(), hero);
            if (hero.getHeroFaction() != null && !mFactionHero.containsKey(hero.getHeroFaction().name))
                mFactionHero.put(hero.getHeroFaction().name, new ArrayList<>());

            if (hero.getHeroFaction() != null) mFactionHero.get(hero.getHeroFaction().name).add(hero);
            if (hero.getRank() == 6 && hero.getRelease() == 1) aSSHero.add(hero);
        });
        //
        List<ResHeroFusionEntity> aHeroFusion = DBResource.getInstance().getList(CfgServer.DB_MAIN + "res_hero_fusion", ResHeroFusionEntity.class);
        aHeroFusion.forEach(heroFusion -> mHeroFusion.put(heroFusion.getMaterialHero1(), heroFusion));
        //
        aHeroLink = DBResource.getInstance().getList(CfgServer.DB_MAIN + "res_hero_link", ResHeroLinkEntity.class);
        aHeroLink.forEach(link -> {
            List<Integer> aHeroId = Arrays.asList(link.getId_4star(), link.getId_5star(), link.getId_6star(), link.getId_10star());
            for (Integer heroId : aHeroId) {
                if (mHero.containsKey(heroId)) {
                    mHero.get(heroId).setHero4Star(link.getId_4star());
                    mHero.get(heroId).setHero5Star(link.getId_5star());
                    mHero.get(heroId).setHero6Star(link.getId_6star());
                    mHero.get(heroId).setHeroId10Star(link.getId_10star());
                }
            }
        });
        //
        List<ResEHeroGrowEntity> aEGrow = DBResource.getInstance().getList(CfgServer.DB_MAIN + "res_e_hero_grow", ResEHeroGrowEntity.class);
        aEGrow.forEach(grow -> mEGrow.put(grow.getId(), grow));
    }

}
