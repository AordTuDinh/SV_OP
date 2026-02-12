package monster.config;

import com.google.gson.Gson;
import grep.helper.DateTime;
import monster.config.penum.MonsterType;
import monster.service.battle.common.entity.HeroInfoEntity;
import monster.service.resource.ResMonster;

import java.util.*;

public class CfgClanFire {
    public static DataConfig config;
    public static long billion = 1000000000;

    public static long[] getBonusRate(long totalDamage) {
        List<Long> aDamage = Arrays.asList(10l * billion, 30l * billion, 60l * billion, 100l * billion, 150l * billion);
        List<Long> aBonus = Arrays.asList(3l, 7l, 11l, 15l, 20l);
        long rate = 10;
        for (int i = aDamage.size() - 1; i >= 0; i--) {
            if (totalDamage >= aDamage.get(i)) {
                if (i == aDamage.size() - 1) {
                    return new long[]{10 + aBonus.get(i), aDamage.get(i)};
                }
                return new long[]{10 + aBonus.get(i), aDamage.get(i + 1)};
            }
        }
        return new long[]{rate, aDamage.get(0)};
    }

    public static String getStartEvent(Date clanStartDate) {
        Calendar ca = Calendar.getInstance();
        ca.setTime(clanStartDate);

        int dayPassed = (int) DateTime.numberDayPassed(clanStartDate);
        ca.add(Calendar.DATE, 5 * (dayPassed / 5));
        return DateTime.getDateyyyyMMdd(ca.getTime());
    }

    public static HeroInfoEntity[] getAMonster() {
        int monsterId = config.monster.get(new Random().nextInt(config.monster.size()));

        HeroInfoEntity[] team = new HeroInfoEntity[6];
        team[1] = ResMonster.getMonster(monsterId).get(MonsterType.GUILD_BOSS).toHeroInfo();
        team[3] = ResMonster.getMonster(monsterId).get(MonsterType.GUILD_BOSS).toHeroInfo();
        team[5] = ResMonster.getMonster(monsterId).get(MonsterType.GUILD_BOSS).toHeroInfo();

        return team;
    }

    public static void loadConfig(String value) {
        config = new Gson().fromJson(value, DataConfig.class);
    }

    public class DataConfig {
        public List<Integer> monster;
        public int maxAtk, feeAtk;
        public int atkGold, atkCoin, atkExp;
        public List<Integer> guildCoin;
    }
}
