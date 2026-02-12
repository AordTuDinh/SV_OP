package monster.config;

import com.google.gson.Gson;

@SuppressWarnings({"rawtypes", "unchecked"})
public class CfgBattle {
    public static DataConfig config;

    public static long getOverCapStealAtk(long baseAtk, long curBuff) {
        long overCap = (long) (curBuff - baseAtk * config.skill.capStealAtk);
        return overCap > 0 ? overCap : 0;
    }

    public static long getOverCapCopyEnemyAtk(long baseAtk, long curBuff) {
        long overCap = (long) (curBuff - baseAtk * config.skill.capCopyEnemyAtk);
        return overCap > 0 ? overCap : 0;
    }

    public static long getOverCapCopyEnemyAtk2(long baseAtk, long curBuff) {
        long overCap = (long) (curBuff - baseAtk * config.skill.capCopyEnemyAtk2);
        return overCap > 0 ? overCap : 0;
    }

    public static void loadConfig(String strJson) {
        config = new Gson().fromJson(strJson, DataConfig.class);
    }

    public class DataConfig {
        public SkillConfig skill;
    }

    public class SkillConfig {
        public float counterMark;
        public float hoangloan, phacam;
        public float suynhuoc, remove1BadEffect;
        public float capStealAtk, capCopyEnemyAtk, capCopyEnemyAtk2;
        public int[] camlo, perControlLoanKhong;
        public int perLoanKhong, roundControlLoanKhong;
    }
}
