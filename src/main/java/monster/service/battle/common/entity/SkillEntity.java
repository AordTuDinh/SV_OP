package monster.service.battle.common.entity;

import com.google.gson.Gson;

import java.util.List;

public class SkillEntity {
    public int id, animation;
    public int iconId;
    public int kind1, kind2, kind3;
    public int noCrit1, noCrit2;
    public int noMiss1, notMiss2;
    public int obj1, obj2, obj3;
    public int rand1, rand2, rand3;
    public int trigger;
    public String sound;
    public List<SkillEffect> effect, effect2, effect3;
    public List<List<SkillEffect>> effects;

    public class SkillEffect {
        public int round, pointIndex;
        public String type;
        public float num, num1, ratio;

        public long getNumLong() {
            return (long) (num * 1000);
        }

    }

    public SkillEntity cloneInstance() {
        Gson gson = new Gson();
        return gson.fromJson(gson.toJson(this), SkillEntity.class);
    }

    public boolean isChangeCombat() {
        if (effect != null) for (SkillEffect skillEffect : effect) {
            if (skillEffect.type.equals("changeCombat")) return true;
        }
        if (effect2 != null) for (SkillEffect skillEffect : effect2) {
            if (skillEffect.type.equals("changeCombat")) return true;
        }
        return false;
    }
}
