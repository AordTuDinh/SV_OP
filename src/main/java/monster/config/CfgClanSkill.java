package monster.config;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import monster.config.lang.Lang;
import monster.config.penum.MaterialType;
import monster.object.PointDescArtifactEntity;
import monster.service.battle.common.config.HeroType;
import monster.service.battle.dependence.Point;
import monster.service.user.Bonus;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CfgClanSkill {
    public static DataConfig config;
    public static BuffInfo[] buffOrder;
    public static Map<Integer, HeroType> mIndexToClass = new HashMap<Integer, HeroType>() {{
        put(0, HeroType.CLASS_WARRIOR);
        put(1, HeroType.CLASS_MAGE);
        put(2, HeroType.CLASS_RANGER);
        put(3, HeroType.CLASS_ASSASSIN);
        put(4, HeroType.CLASS_PRIEST);
    }};
    public static Map<HeroType, Integer> mClassToIndex = new HashMap<HeroType, Integer>() {{
        put(HeroType.CLASS_WARRIOR, 0);
        put(HeroType.CLASS_MAGE, 1);
        put(HeroType.CLASS_RANGER, 2);
        put(HeroType.CLASS_ASSASSIN, 3);
        put(HeroType.CLASS_PRIEST, 4);
    }};

    public static PointDescArtifactEntity getBuffPoint(int classIndex, JsonArray arrLevel) {
        List<Integer> aPointDesc = new ArrayList<>();
        BuffInfo buffInfo = buffOrder[classIndex];
        for (int i = 0; i < arrLevel.size(); i++) {
            int level = arrLevel.get(i).getAsInt();
            if (level > 0) {
                PointInfo point = buffInfo.buffs[i];
                for (int index = 0; index < point.buffIndex.length; index++) {
                    aPointDesc.add(point.buffIndex[index]);
                    aPointDesc.add(point.buffIndex[index] == Point.SPEED ? (int) point.buffPercent.get(index)[level - 1] : (int) (point.buffPercent.get(index)[level - 1] * 10));
                }
            }
        }
        return new PointDescArtifactEntity(aPointDesc.toArray(new Integer[aPointDesc.size()]));
//        return PointDescEntity.builder().point(aPointDesc.toArray(new Integer[aPointDesc.size()])).build();
    }

    public static List<Long> calculateReturnResource(JsonArray levels) {
        long gold = 0, coin = 0;
        for (int i = 0; i < levels.size(); i++) {
            int level = levels.get(i).getAsInt();
            gold += config.feeUpgrade[i].getUsedGold(level);
            coin += config.feeUpgrade[i].getUsedCoin(level);
        }
        List<Long> aLong = new ArrayList<>();
        aLong.addAll(Bonus.viewGold((int) gold));
        aLong.addAll(Bonus.viewMaterial(MaterialType.GUILD_COIN, (int) coin));
        return aLong;
    }

    public static void loadConfig(String value) {
        config = new Gson().fromJson(value, DataConfig.class);
        buffOrder = new BuffInfo[]{config.warrior, config.mage, config.ranger, config.assassin, config.priest};
    }

    public class DataConfig {
        public FeeUpgrade[] feeUpgrade;
        public BuffInfo warrior, mage, ranger, assassin, priest;
    }

    public class FeeUpgrade {
        public int[] gold, coin;

        public int getGoldRequired(int level) {
            if (level >= gold.length - 1) return -1;
            return gold[level];
        }

        public int getCoinRequired(int level) {
            if (level >= coin.length - 1) return -1;
            return coin[level];
        }

        public long getUsedGold(int level) {
            long total = 0;
            for (int i = 0; i < level; i++) {
                total += gold[i];
            }
            return total;
        }

        public long getUsedCoin(int level) {
            long total = 0;
            for (int i = 0; i < level; i++) {
                total += coin[i];
            }
            return total;
        }
    }

    public class BuffInfo {
        public String name;
        public PointInfo[] buffs;
    }

    public class PointInfo {
        private String name, nameEn;
        public String[] desc, descEn;
        public int[] buffIndex;
        public List<float[]> buffPercent;

        public String getName(Lang lang) {
            return lang.get(name.trim());
        }

        public String getTitle(Lang lang, String className) {
//            return lang == null || lang.isVi() ? className + " " + name : className + " " + nameEn;
            return lang.get(className) + " " + lang.get(name);
        }

        public String getDescription(Lang lang, String className, int level) {
            String[] desc = this.desc;
//            if (lang != null && lang.isEn()) {
//                desc = this.descEn;
//            }

            String result = "";
            for (int i = 0; i < buffIndex.length; i++) {
                String curBuff = level == 0 ? "0" : buffPercent.get(i)[level - 1] + "%";
                String nextBuff = level == buffPercent.get(i).length ? "" : buffPercent.get(i)[level] + "%";
                if (buffIndex[i] == Point.SPEED) {
                    curBuff = level == 0 ? "0" : String.valueOf((int) buffPercent.get(i)[level - 1]);
                    nextBuff = level == buffPercent.get(i).length ? "" : String.valueOf((int) buffPercent.get(i)[level]);
                }
                if (nextBuff.equals("")) result += String.format("%s %s %s\n", "", lang.get(desc[i].trim()), curBuff, nextBuff);
                else result += String.format("%s %s %s -> %s\n", "", lang.get(desc[i].trim()), curBuff, nextBuff);
            }
            return result;
        }
    }
}
