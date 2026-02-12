package monster.config;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import grep.database.DBJPA;
import monster.config.penum.MaterialType;
import monster.dao.mapping.UserPetEntity;
import monster.dao.mapping.main.ResPetEntity;
import monster.service.user.Bonus;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@SuppressWarnings({"rawtypes", "unchecked"})
public class CfgPet {
    public static DataConfig config;
    public static int maxLevel = 120, maxRune = 60, maxPassive = 30;
    public static List<ResPetEntity> resPet = new ArrayList<>();

    public static List<Long> getResetRes(UserPetEntity uPet) {
        // level
        int monsterSoul = 0;
        for (int i = 0; i < uPet.getLevel() - 1; i++)
            monsterSoul += config.petLevel.get("stone").getAsJsonArray().get(i).getAsInt();

        for (int i = 0; i < uPet.getTier() - 1; i++)
            monsterSoul += config.evolve.get("soul").getAsJsonArray().get(i).getAsInt();

        int chaosStone = 0;
        for (int i = 0; i < uPet.getPassive1() - 1; i++)
            chaosStone += config.passive1Upgrade.get("chaos").getAsJsonArray().get(i).getAsInt();
        for (int i = 0; i < uPet.getPassive2() - 1; i++)
            chaosStone += config.passive2Upgrade.get("chaos").getAsJsonArray().get(i).getAsInt();
        for (int i = 0; i < uPet.getPassive3() - 1; i++)
            chaosStone += config.passive3Upgrade.get("chaos").getAsJsonArray().get(i).getAsInt();
        for (int i = 0; i < uPet.getPassive4() - 1; i++)
            chaosStone += config.passive4Upgrade.get("chaos").getAsJsonArray().get(i).getAsInt();

        for (Integer rune : Arrays.asList(uPet.getRune1(), uPet.getRune2(), uPet.getRune3())) {
            for (int i = 0; i < rune - 1; i++)
                chaosStone += config.runeUpgrade.get("chaos").getAsJsonArray().get(i).getAsInt();
        }

        List<Long> aLong = new ArrayList<>();
        aLong.addAll(Bonus.viewMaterial(MaterialType.MONSTER_SOUL, monsterSoul));
        aLong.addAll(Bonus.viewMaterial(MaterialType.CHAOS_STONE, chaosStone));
        return aLong;
    }

    public static boolean isMaxLevel(int level, int tier) {
        return level >= config.evolve.get("level").getAsJsonArray().get(tier - 1).getAsInt();
    }

    public static List<Long> getResLevel(int level) {
        if (level >= config.petLevel.get("gold").getAsJsonArray().size()) return null;
        level--;
        List<Long> aLong = new ArrayList<>();
        aLong.addAll(Bonus.viewGold(-config.petLevel.get("gold").getAsJsonArray().get(level).getAsInt()));
        aLong.addAll(Bonus.viewMaterial(MaterialType.MONSTER_SOUL, -config.petLevel.get("stone").getAsJsonArray().get(level).getAsInt()));
        return aLong;
    }

    public static List<Long> getResEvolve(int level, int tier) {
        if ((level == 30 && tier == 1) || (level == 60 && tier == 2) || (level == 90 && tier == 3)) {
            List<Long> aLong = new ArrayList<>();
            aLong.addAll(Bonus.viewGold(-config.evolve.get("gold").getAsJsonArray().get(tier - 1).getAsInt()));
            aLong.addAll(Bonus.viewMaterial(MaterialType.MONSTER_SOUL, -config.evolve.get("soul").getAsJsonArray().get(tier - 1).getAsInt()));
            return aLong;
        }
        return null;
    }

    public static List<Long> getResPassive1(int level) {
        return getResPassive(config.passive1Upgrade, level);
    }

    public static List<Long> getResPassive2(int level) {
        return getResPassive(config.passive2Upgrade, level);
    }

    public static List<Long> getResPassive3(int level) {
        return getResPassive(config.passive3Upgrade, level);
    }

    public static List<Long> getResPassive4(int level) {
        return getResPassive(config.passive4Upgrade, level);
    }

    private static List<Long> getResPassive(JsonObject obj, int level) {
        if (level >= obj.get("gold").getAsJsonArray().size() || level < 1) return null;
        List<Long> aLong = new ArrayList<>();
        aLong.addAll(Bonus.viewGold(-obj.get("gold").getAsJsonArray().get(level - 1).getAsInt()));
        aLong.addAll(Bonus.viewMaterial(MaterialType.CHAOS_STONE, -obj.get("chaos").getAsJsonArray().get(level - 1).getAsInt()));
        return aLong;
    }

    public static List<Long> getResRune(int level) {
        if (level > config.runeUpgrade.get("gold").getAsJsonArray().size() || level < 1) return null;
        List<Long> aLong = new ArrayList<>();
        aLong.addAll(Bonus.viewGold(-config.runeUpgrade.get("gold").getAsJsonArray().get(level - 1).getAsInt()));
        aLong.addAll(Bonus.viewMaterial(MaterialType.CHAOS_STONE, -config.runeUpgrade.get("chaos").getAsJsonArray().get(level - 1).getAsInt()));
        return aLong;
    }

    public static void loadConfig(String strJson) {
        config = new Gson().fromJson(strJson, DataConfig.class);
        config.init();
        if (CfgServer.isTestServer()) maxLevel = 180;
    }

    public class DataConfig {
        public JsonObject evolve, petLevel;
        public JsonObject passive1Upgrade, passive2Upgrade, passive3Upgrade, passive4Upgrade;
        public JsonObject runeUpgrade;

        public void init(){
            resPet = DBJPA.getList(CfgServer.DB_MAIN + "res_pet", ResPetEntity.class);
            if (resPet == null || resPet.isEmpty()) throw new NullPointerException();
        }
    }

}
