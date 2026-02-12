package monster.config;

import com.google.gson.Gson;
import grep.helper.DateTime;
import monster.config.lang.Lang;
import monster.config.penum.MaterialType;
import monster.controller.AHandler;
import monster.dao.mapping.UserHeroEntity;
import monster.dao.mapping.main.ResHeroEntity;
import monster.dao.mapping.main.ResTreasureEntity;
import monster.object.MyUser;
import monster.service.battle.common.config.HeroType;
import monster.service.resource.ResHero;
import monster.service.resource.ResTreasure;
import monster.service.user.Bonus;
import monster.task.LiveTask;

import java.util.*;

public class CfgHero {
    private static List<Integer> linhchis = Arrays.asList(310, 311, 312, 313, 314, 315, 322, 323, 324, 325, 326, 327, 348, 349, 350, 351, 352, 353, 354, 355, 356, 357, 358, 359);
    public static List<Integer> HEROIC_10_VIP7 = Arrays.asList(86, 74, 147, 140, 67, 122);
    public static List<Integer> HEROIC_20_VIP7 = Arrays.asList(107, 86, 74, 147, 140, 67, 122, 73);
    public static List<Integer> HEROIC_10_VIP6 = Arrays.asList(89, 108, 128, 75, 112, 122);
    public static List<Integer> HEROIC_20_VIP6 = Arrays.asList(91, 89, 108, 128, 75, 112, 122);
    public static DataConfig config;
    public static int feeReplaceHero = 5;
    public static Map<Integer, Integer> mMaxStar = new HashMap<>();
    public static Map<Integer, Integer> mRealMaxStar = new HashMap<>();
    public static Map<Integer, Date> dateOpenServer = new HashMap<>();
    public static final String SERVER_INDO = "indo";

    public static int getMaxHeroStar(int serverId) {
        if (mMaxStar.containsKey(serverId)) return mMaxStar.get(serverId);
        return config.maxStar;
    }

    public static int getRealMaxHeroStar(int serverId) {
        if (mRealMaxStar.containsKey(serverId)) {
            return mRealMaxStar.get(serverId);
        }
        return config.maxStar;
    }

    public static String getNextDayOpenStar(AHandler handler, int serverId, int star) {
        for (int i = 0; i < config.openStar.star.size() - 1; i++) {
            if (star == config.openStar.star.get(i)) {
                return String.format(handler.getLang(Lang.server_hero_max_star), DateTime.getDayDiff(new Date(), DateTime.getDateOffset(dateOpenServer.get(serverId),
                        config.openStar.dayOpened.get(i + 1))), Math.max(config.openStar.star.get(i + 1), star + 1), config.countForAwaken, Math.max(config.openStar.star.get(i), star));
//                return String.format("Còn %s ngày mở khóa %s sao hoặc có ít nhất %s thuyền viên đạt %s sao", DateTime.getDayDiff(new Date(), DateTime.getDateOffset(dateOpenServer.get(serverId),
//                        config.openStar.dayOpened.get(i + 1))), Math.max(config.openStar.star.get(i + 1), star + 1), config.countForAwaken, Math.max(config.openStar.star.get(i), star));
            }
        }

        return handler.getLang(Lang.hero_max_star);
    }

    public static int getNextStarOpened(int curStar) {
        for (int i = 0; i < config.openStar.star.size() - 1; i++) {
            if (curStar == config.openStar.star.get(i)) {
                return config.openStar.star.get(i + 1);
            }
        }

        return config.openStar.star.get(0);
    }

    public static int getMaxHeroSlot(MyUser mUser) {
        return mUser.getUData().getHeroSlot() + CfgUser.getVipHeroSlot(mUser.getUser().getVip());
    }

    public static int getFeeBuySlot(MyUser mUser) {
        int curSlot = mUser.getUData().getHeroSlot();
        return ((curSlot - config.heroBaseSlot - mUser.getUData().getUsedItemUpHeroSlot()) / 5 + 1) * config.heroFeeSlotStep;
    }

    public static int getMaxLevel(UserHeroEntity uHero) {
        int maxLevelByStar = config.maxLevelByStar.get(uHero.getStar());
        int maxLevelByTier = config.tierLevels.get(uHero.getTier());
        if (uHero.getTier() < 6)
            return Math.min(maxLevelByStar, maxLevelByTier);
        return Math.max(maxLevelByStar, maxLevelByTier);
    }

    public static int getMaxTier(int star) {
        return star >= 6 ? 6 : star;
    }

    public static List<Long> getSacrificeGermaBonus(List<UserHeroEntity> aHero) {
        List<Long> aLong = new ArrayList<>();
        int goldBonus = 0, magicDust = 0, totalPromotion = 0, totalSoulStone = 0, spiritBonus = 0;
        for (UserHeroEntity hero : aHero) {
            totalSoulStone += config.alterStoneByStar[hero.getStar()];
            goldBonus += config.totalUsedGolds.get(hero.getLevel());
            spiritBonus += config.alterBaseSpirit[hero.getStar()] + config.totalUsedSpirits.get(hero.getLevel()) * config.percentAltar;
            totalPromotion += config.alterBasePromotion[hero.getStar()] + (hero.getTier() == 0 ? 0 : config.totalUsedPromotion.get(hero.getTier()));
            if (hero.getTreasure() > 0) {
                ResTreasureEntity resTreasure = ResTreasure.getTreasure(hero.getTreasure());
                goldBonus += resTreasure.getTotalUsedGold();
                magicDust += resTreasure.getTotalUsedMagicDust();
            }
        }
//        aLong.addAll(Bonus.viewMaterial(MaterialType.SPIRIT, (int) (spiritBonus * config.percentAltar)));
//        aLong.addAll(Bonus.viewMaterial(MaterialType.PROMOTION_STONE, (int) (totalPromotion * config.percentAltar)));

        if (goldBonus > 0) aLong.addAll(Bonus.viewGold((int) (goldBonus * config.percentAltar)));
        if (magicDust > 0)
            aLong.addAll(Bonus.viewMaterial(MaterialType.MAGIC_DUST, (int) (config.percentAltar * magicDust)));
        return aLong;
    }

    public static List<Long> getSacrificeBonus(List<UserHeroEntity> aHero, boolean... isAltar) {
        List<Long> aLong = new ArrayList<>();
        int goldBonus = 0, magicDust = 0, totalPromotion = 0, totalSoulStone = 0, spiritBonus = 0;
        for (UserHeroEntity hero : aHero) {
            totalSoulStone += config.alterStoneByStar[hero.getStar()];
            goldBonus += config.totalUsedGolds.get(hero.getLevel());
            spiritBonus += config.alterBaseSpirit[hero.getStar()] + config.totalUsedSpirits.get(hero.getLevel()) * config.percentAltar;
            totalPromotion += config.alterBasePromotion[hero.getStar()] + (hero.getTier() == 0 ? 0 : config.totalUsedPromotion.get(hero.getTier()));
            if (hero.getTreasure() > 0) {
                ResTreasureEntity resTreasure = ResTreasure.getTreasure(hero.getTreasure());
                goldBonus += resTreasure.getTotalUsedGold();
                magicDust += resTreasure.getTotalUsedMagicDust();
            }
        }
        aLong.addAll(Bonus.viewMaterial(MaterialType.SPIRIT, (int) (spiritBonus * config.percentAltar)));
        aLong.addAll(Bonus.viewMaterial(MaterialType.PROMOTION_STONE, (int) (totalPromotion * config.percentAltar)));

        if (totalSoulStone > 0 && isAltar.length > 0)
            aLong.addAll(Bonus.viewMaterial(MaterialType.SOUL_STONE_SHARD, totalSoulStone));
        if (goldBonus > 0) aLong.addAll(Bonus.viewGold((int) (goldBonus * config.percentAltar)));
        if (magicDust > 0)
            aLong.addAll(Bonus.viewMaterial(MaterialType.MAGIC_DUST, (int) (config.percentAltar * magicDust)));
        return aLong;
    }

    public static List<Long> getAltarBonus(List<UserHeroEntity> aHero) {
        return getSacrificeBonus(aHero, true);
    }

    public static List<Long> ViewReupBonus(UserHeroEntity aHero) {
        List<Long> aLong = new ArrayList<>();
        int upgrade_cost_gold = ResTreasure.CountGoldWidthID(aHero.getTreasure());
        int upgrade_cost_dust = ResTreasure.CountDustWidthID(aHero.getTreasure());
        int gold = 0, spirits = 0, stones = 0;
        for (int i = 0; i < aHero.getLevel(); i++) {
            gold += config.levelGolds.get(i);
            spirits += config.levelSpirits.get(i);
        }
        int index = getIndexUphero(aHero);
        for (int i = 0; i <= index && i <= config.tierStones.size(); i++) {
            gold += config.tierGolds.get(i);
            stones += config.tierStones.get(i);
        }
        gold += upgrade_cost_gold;
        aLong.addAll(Bonus.viewGold(gold));
        aLong.addAll(Bonus.viewMaterial(MaterialType.SPIRIT, spirits));
        if (stones > 0) aLong.addAll(Bonus.viewMaterial(MaterialType.PROMOTION_STONE, stones));
        if (aHero.getTreasure() > 0) aLong.addAll(Bonus.viewMaterial(MaterialType.MAGIC_DUST, upgrade_cost_dust));
        if (aHero.getStar() > 5) {
            ResHeroEntity resHeroEntity = ResHero.getHero(aHero.getHeroId());
            int idHero5Star = resHeroEntity.getHero5Star();
            for (int i = 0; i < config.mDecay.get(aHero.getStar()).sameHero; i++) {
                aLong.addAll(Bonus.view(Bonus.BONUS_HERO, idHero5Star));
            }
            for (int i = 0; i < config.mDecay.get(aHero.getStar()).star5; i++) {
                aLong.addAll(Bonus.view(Bonus.BONUS_HERO, HeroType.getLinhChi5(ResHero.getHero(aHero.getHeroId()).getHeroFaction())));
            }
            for (int i = 0; i < config.mDecay.get(aHero.getStar()).star6; i++) {
                aLong.addAll(Bonus.view(Bonus.BONUS_HERO, HeroType.getLinhChi6(ResHero.getHero(aHero.getHeroId()).getHeroFaction())));
            }
            for (int i = 0; i < config.mDecay.get(aHero.getStar()).star9; i++) {
                aLong.addAll(Bonus.view(Bonus.BONUS_HERO, HeroType.getLinhChi9(ResHero.getHero(aHero.getHeroId()).getHeroFaction())));
            }
            for (int i = 0; i < config.mDecay.get(aHero.getStar()).star10; i++) {
                aLong.addAll(Bonus.view(Bonus.BONUS_HERO, HeroType.getLinhChi10(ResHero.getHero(aHero.getHeroId()).getHeroFaction())));
            }
        } else {
            aLong.addAll(Bonus.view(Bonus.BONUS_HERO, aHero.getHeroId()));
        }
        return aLong;
    }

    public static int getIndexUphero(UserHeroEntity aHero) {
        int index = -1;
        for (int i : config.tierLevels) {
            if (aHero.getLevel() >= i && index < aHero.getTier() - 1) index++;
        }
        return index;
    }

    public static int getFeeReUpGem(UserHeroEntity aHero) {
        int star = aHero.getStar();
        if (star <= 5) return config.feeReups.get(0);
        else return config.feeReups.get(star - 5);
    }

    public static boolean isLinhChi(int heroId) {
        if (linhchis.contains(heroId)) {
            return true;
        }
        return false;
    }

    public static int GetFeeReUpStone(UserHeroEntity aHero) {
        int star = aHero.getStar();
        if (star <= 5) return config.feeStoneReup.get(0);
        else return config.feeStoneReup.get(star - 5);
    }

    public static int getFeeReplaceHero(UserHeroEntity uHero) {
        int star = uHero.getStar();
        if (star < 10) return config.feeReplace.get(0);
        else return config.feeReplace.get(star - 10);
    }

    public static int getESkill(int eIndex, int skillIndex) {
        List<Integer> skills = config.mESkill.get(eIndex + 1);
        if (skillIndex >= 0 && skillIndex < skills.size()) return skills.get(skillIndex) + 10000;
        return -1;
    }

    public static int getPercentLucThuc(long diffLucThuc) {
        for (int i = config.diffLucThuc.size() - 1; i >= 0; i--) {
            if (diffLucThuc >= config.diffLucThuc.get(i)) return config.percentLucThuc.get(i);
        }

        return 0;
    }

    public static boolean isIndo(){
        return config.openStar.language != null && config.openStar.language.equals(SERVER_INDO);
    }

    public static void loadConfig(String strJson) {
        config = new Gson().fromJson(strJson, DataConfig.class);
        config.init();

        System.out.println(new LiveTask().reloadHeroStar());
    }

    public class DataConfig {
        public List<ServerMaxStar> serverMaxStar;
        public float eGrowAtk, eGrowHp, percentAltar;
        public int heroBaseSlot, heroMaxSlot, heroFeeSlotStep, maxStar;
        public int maxStarTest;
        public List<Integer> levelGolds, levelSpirits, tierGolds, tierStones, tierLevels, feeReups, feeStoneReup, feeReplace;
        public List<Integer> maxLevelByStar;
        public float[] tierPointScale, tierSpeedScale;
        public int[] alterStoneByStar, alterBaseSpirit, alterBasePromotion;
        public Map<Integer, AwakenObject> mAwaken, mDecay;
        public Map<Integer, List<Integer>> mESkill;
        public OpenStar openStar;
        public int countForAwaken;
        //
        public List<Integer> totalUsedGolds, totalUsedSpirits, totalUsedPromotion;
        public List<Integer> totalUsedStoneGold, totalUsedStoneMagicDust;
        public List<Long> diffLucThuc;
        public List<Integer> percentLucThuc;

        public void init() {
            totalUsedGolds = new ArrayList<>();
            totalUsedSpirits = new ArrayList<>();
            totalUsedPromotion = new ArrayList<>();
            totalUsedPromotion.add(0);
            for (int i = 0; i < 2; i++) { // level 0, 1
                totalUsedSpirits.add(0);
                totalUsedGolds.add(0);
            }
            for (int i = 1; i < levelGolds.size(); i++) {
                totalUsedGolds.add(totalUsedGolds.get(i) + levelGolds.get(i));
                totalUsedSpirits.add(totalUsedSpirits.get(i) + levelSpirits.get(i));
            }
            for (int i = 0; i < tierStones.size(); i++) {
                totalUsedPromotion.add(totalUsedPromotion.get(i) + tierStones.get(i));
            }
            Collections.sort(diffLucThuc);
            Collections.sort(percentLucThuc);
        }
    }

    public class AwakenObject {
        public int sameHero, star5, star6, star9, star10;

        public int totalSpace() {
            return sameHero + star5 + star6 + star9 + star10;
        }
    }

    public class OpenStar {
        public List<Integer> dayOpened, star;
        public String language;
    }

    public class ServerMaxStar {
        List<Integer> server;
        int star;
    }

}