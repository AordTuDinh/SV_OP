package monster.config;

import com.google.gson.Gson;
import monster.config.penum.MonsterType;
import monster.dao.mapping.main.ResMonsterEntity;
import monster.service.battle.common.entity.HeroInfoEntity;
import monster.service.battle.dependence.Point;
import monster.service.resource.ResMonster;
import net.sf.json.JSONObject;
import protocol.Pbmethod;

import java.util.List;

public class CfgEventRaid {
    public static DataConfig config;

    public static void loadConfig(String strJson) {
        config = new Gson().fromJson(strJson, DataConfig.class);
    }

    public class DataConfig {
        public List<List<RaidObject>> events;
        public int feeTurn;
    }

    public class RaidObject {
        public int power, level;
        public List<Long> bonus;
        public List<Integer> monster;
        HeroInfoEntity[] aMonsterObject;

        public Pbmethod.CommonVector.Builder toProto() {
            Pbmethod.CommonVector.Builder builder = Pbmethod.CommonVector.newBuilder();
            builder.addALong(power).addALong(level);
            builder.addAllALong(bonus);
            return builder;
        }

        public HeroInfoEntity[] getMonster() {
            if (aMonsterObject == null) {
                aMonsterObject = new HeroInfoEntity[6];
                for (int i = 0; i < monster.size(); i++) {
                    aMonsterObject[i] = ResMonster.getMonster(monster.get(i)).get(MonsterType.EVENT_RAID).toHeroInfo().setLevel(level);
                }
            }
            return aMonsterObject;
        }
    }
}