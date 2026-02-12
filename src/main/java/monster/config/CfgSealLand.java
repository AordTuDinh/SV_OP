package monster.config;

import com.google.gson.Gson;
import monster.config.penum.MaterialType;
import monster.config.penum.MonsterType;
import monster.protocol.CommonProto;
import monster.service.battle.common.entity.HeroInfoEntity;
import monster.service.resource.ResMonster;
import monster.service.user.Bonus;
import protocol.Pbmethod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CfgSealLand {

    public static DataConfig config;
    public static int maxBuySmashPerDay = 10;

    private static Map<String, HeroInfoEntity[]> mMonster = new HashMap<>();

    public static HeroInfoEntity[] getMonster(int type, int level) {
        String key = type + "_" + level;
        if (!mMonster.containsKey(key)) {
            List<Integer> monsterIds = config.getMonsterId(type, level);
            HeroInfoEntity[] monsters = new HeroInfoEntity[6];
            for (int i = 0; i < monsterIds.size(); i++) {
                monsters[i] = ResMonster.getMonster(monsterIds.get(i)).get(MonsterType.SEAL_LAND).toHeroInfo();
            }
            mMonster.put(key, monsters);
        }
        return mMonster.get(key);
    }

    public static List<Long> getWinBonus(int type, int level) {
        List<Long> aLong = new ArrayList<>();
        if (type == 5 || type == 6) {
            aLong.addAll(Bonus.viewMaterial(MaterialType.HERO_SHARD_4, config.win4StarFragment.get(level - 1)));
            aLong.addAll(Bonus.viewMaterial(MaterialType.CRYSTAL_DARK_LIGHT, config.winCrystal.get(level - 1)));
        } else {
            aLong.addAll(Bonus.viewMaterial(MaterialType.HERO_SHARD_4, config.win4StarFragment.get(level - 1)));
            aLong.addAll(Bonus.viewMaterial(MaterialType.CRYSTAL_NORMAL, config.winCrystal.get(level - 1)));
        }
        return aLong;
    }

    public static List<Long> getSmashBonus(int type, int level, int number) {
        List<Long> aLong = new ArrayList<>();
        if (type == 5 || type == 6) {
            aLong.addAll(Bonus.viewMaterial(MaterialType.HERO_SHARD_4, config.smash4StarFragment.get(level - 1) * number));
            aLong.addAll(Bonus.viewMaterial(MaterialType.CRYSTAL_DARK_LIGHT, config.smashCrystal.get(level - 1) * number));
        } else {
            aLong.addAll(Bonus.viewMaterial(MaterialType.HERO_SHARD_4, config.smash4StarFragment.get(level - 1) * number));
            aLong.addAll(Bonus.viewMaterial(MaterialType.CRYSTAL_NORMAL, config.smashCrystal.get(level - 1) * number));
        }
        return aLong;
    }

    public static Pbmethod.ListCommonVector protoReward() {
        Pbmethod.ListCommonVector.Builder builder = Pbmethod.ListCommonVector.newBuilder();
        {
            builder.addAVector(CommonProto.getCommonIntVectorProto(config.power));

            Pbmethod.CommonVector.Builder win = Pbmethod.CommonVector.newBuilder();
            for (int i = 0; i < config.winCrystal.size(); i++) {
                win.addAllALong(Bonus.viewMaterial(MaterialType.HERO_SHARD_4, config.win4StarFragment.get(i)));
                win.addAllALong(Bonus.viewMaterial(MaterialType.CRYSTAL_NORMAL, config.winCrystal.get(i)));
                if (i != config.win4StarFragment.size() - 1) win.addALong(-1);
            }
            Pbmethod.CommonVector.Builder smash = Pbmethod.CommonVector.newBuilder();
            for (int i = 0; i < config.winCrystal.size(); i++) {
                smash.addAllALong(Bonus.viewMaterial(MaterialType.HERO_SHARD_4, config.smash4StarFragment.get(i)));
                smash.addAllALong(Bonus.viewMaterial(MaterialType.CRYSTAL_NORMAL, config.smashCrystal.get(i)));
                if (i != config.win4StarFragment.size() - 1) smash.addALong(-1);
            }
            builder.addAVector(win).addAVector(smash);
        }
        {
            builder.addAVector(CommonProto.getCommonIntVectorProto(config.power));

            Pbmethod.CommonVector.Builder win = Pbmethod.CommonVector.newBuilder();
            for (int i = 0; i < config.winCrystal.size(); i++) {
                win.addAllALong(Bonus.viewMaterial(MaterialType.HERO_SHARD_4, config.win4StarFragment.get(i)));
                win.addAllALong(Bonus.viewMaterial(MaterialType.CRYSTAL_DARK_LIGHT, config.winCrystal.get(i)));
                if (i != config.win4StarFragment.size() - 1) win.addALong(-1);
            }
            Pbmethod.CommonVector.Builder smash = Pbmethod.CommonVector.newBuilder();
            for (int i = 0; i < config.winCrystal.size(); i++) {
                smash.addAllALong(Bonus.viewMaterial(MaterialType.HERO_SHARD_4, config.smash4StarFragment.get(i)));
                smash.addAllALong(Bonus.viewMaterial(MaterialType.CRYSTAL_DARK_LIGHT, config.smashCrystal.get(i)));
                if (i != config.win4StarFragment.size() - 1) smash.addALong(-1);
            }
            builder.addAVector(win).addAVector(smash);
        }
        return builder.build();
    }

    public static void loadConfig(String value) {
        config = new Gson().fromJson(value, DataConfig.class);
    }

    public class DataConfig {
        List<Integer> winCrystal, win4StarFragment, smashCrystal, smash4StarFragment, power;
        List<List<Integer>> monsterAbyss, monsterShadow, monsterFortress, monsterForest, monsterDark, monsterLight;
        public int feeBuySmash, feeBuyAtk;

        // Sửa lại lấy monster khắc hệ
        public List<Integer> getMonsterId(int type, int level) {
            switch (type) {
                case 1:
                    return monsterFortress.get(level - 1); // return monsterAbyss.get(level - 1);
                case 2:
                    return monsterForest.get(level - 1); // return monsterShadow.get(level - 1);
                case 3:
                    return monsterShadow.get(level - 1); // return monsterFortress.get(level - 1);
                case 4:
                    return monsterAbyss.get(level - 1); // return monsterForest.get(level - 1);
                case 5:
                    return monsterLight.get(level - 1); // return monsterDark.get(level - 1);
                case 6:
                    return monsterDark.get(level - 1); // return monsterLight.get(level - 1);
            }
            return null;
        }
    }

}
