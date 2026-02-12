package monster.config;

import com.google.gson.Gson;
import monster.config.penum.MonsterType;
import monster.service.battle.common.entity.HeroInfoEntity;
import monster.service.resource.ResMonster;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CfgClanRaid {
    public static DataConfig config;
    static Map<Integer, HeroInfoEntity[]> mMonster = new HashMap<>();

    public static HeroInfoEntity[] getAMonster(int level) {
        int index = level - 1;
        if (mMonster.get(level) == null) {
            List<Integer> aMonster = config.monster.get(index);
            List<Integer> aMonsterPos = config.monsterPos.get(index);

            HeroInfoEntity[] team = new HeroInfoEntity[6];
            for (int i = 0; i < aMonster.size(); i++) {
                team[aMonsterPos.get(i) - 1] = ResMonster.getMonster(aMonster.get(i)).get(MonsterType.GUILD_BOSS).toHeroInfo();
            }
            mMonster.put(level, team);
        }
        return mMonster.get(level);
    }

    public static void loadConfig(String value) {
        config = new Gson().fromJson(value, DataConfig.class);
    }

    public class DataConfig {
        public List<List<Integer>> monster, monsterPos;
        public List<Integer> gold, guildCoin, guildExp;
        public List<Integer> killGold, killCoin;
        public List<Integer> final1Gold, final1Coin;
        public List<Integer> final2Gold, final2Coin;
        public List<Integer> final3Gold, final3Coin;
        public List<Integer> final10Gold, final10Coin;
        public List<Integer> final15Gold, final15Coin;
        public List<Integer> final20Gold, final20Coin;
        public List<Integer> final30Gold, final30Coin;
    }
}
