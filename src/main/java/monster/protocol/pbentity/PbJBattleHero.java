package monster.protocol.pbentity;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class PbJBattleHero {
    private int heroId, pos;
    private List<Float> point = new ArrayList<>();
    private int level, skin;
    private long totalDamage, totalHeal, totalDef;
    private int star, tier;

    public void addAllPoint(List<Float> point){
        this.point.addAll(point);
    }
}
