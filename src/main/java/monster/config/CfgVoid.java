package monster.config;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import monster.config.penum.MaterialType;
import monster.service.Services;
import monster.service.battle.common.config.HeroType;
import monster.service.user.Bonus;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class CfgVoid {
    public static DataConfig config;
    public static int feeReset = 100;
    public static List<Integer> maxVoid = new ArrayList<>();
    public static List<VoidData> voidData;

    public static List<Integer> getBuff(int index, int level) {
        return voidData.get(index).buff.get(level - 1);
    }

    public static Long getEventResources(JsonArray voidLevels) {
        List<Long> aBonus = new ArrayList<>();
        long numberStone = 0;
        for (int i = 0; i < voidLevels.size(); i++) {
            int level = voidLevels.get(i).getAsInt();
            if (i % 4 == 3 && level > 0) {
                aBonus.addAll(config.costItem.get(i / 4));
//                numberStoneSkill += config.costItem.get(i / 4);
            } else {
                VoidData data = voidData.get(i);
                for (int index = 0; index < level; index++) {
                    numberStone += data.cost.get(index);
                }
            }
        }
        return numberStone;
    }

    public static List<Long> getReturnResource(JsonArray voidLevels) {
        List<Long> aBonus = new ArrayList<>();
        long numberHero = 0, numberStone = 0;
        for (int i = 0; i < voidLevels.size(); i++) {
            int level = voidLevels.get(i).getAsInt();
            if (i % 4 == 3 && level > 0) {
                numberHero += config.costHero.get(i / 4);
                aBonus.addAll(config.costItem.get(i / 4));
//                numberStoneSkill += config.costItem.get(i / 4);
            } else {
                VoidData data = voidData.get(i);
                for (int index = 0; index < level; index++) {
                    numberStone += data.cost.get(index);
                }
            }
        }
        if (numberStone > 0) aBonus.addAll(Bonus.viewMaterial(MaterialType.VOID_STONE, numberStone));
        for (int i = 0; i < numberHero; i++) {
            aBonus.addAll(Bonus.view(Bonus.BONUS_HERO, HeroType.getLinhChi10(HeroType.FACTION_SHADOW)));
        }
        return aBonus;
    }

    public static void loadConfig(String strJson) {
        config = new Gson().fromJson(strJson, DataConfig.class);
        maxVoid = Arrays.asList(
                config.void1.cost.size(), config.void2.cost.size(), config.void3.cost.size(), 1,
                config.void5.cost.size(), config.void6.cost.size(), config.void7.cost.size(), 1,
                config.void9.cost.size(), config.void10.cost.size(), config.void11.cost.size(), 1,
                config.void13.cost.size(), config.void14.cost.size(), config.void15.cost.size(), 1
        );
        voidData = Arrays.asList(
                config.void1, config.void2, config.void3, null,
                config.void5, config.void6, config.void7, null,
                config.void9, config.void10, config.void11, null,
                config.void13, config.void14, config.void15, null);
    }

    public class DataConfig {
        public List<Integer> costHero;
        public List<List<Long>> costItem, costItemBonus;
        public VoidData void1, void2, void3;
        public VoidData void5, void6, void7;
        public VoidData void9, void10, void11;
        public VoidData void13, void14, void15;
    }

    public class VoidData {
        public List<Long> cost;
        public List<List<Integer>> buff;
    }
}
