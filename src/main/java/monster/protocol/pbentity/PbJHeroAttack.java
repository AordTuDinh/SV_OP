package monster.protocol.pbentity;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class PbJHeroAttack {
    private int team,position,skillIndex;
    private List<PbJTarget> aTarget = new ArrayList<>();
    private List<ListPbJEffect> aListEffect = new ArrayList<>();
    private int round;

    public void addATarget(PbJTarget value){
        this.aTarget.add(value);
    }

    public void addAListEffect(ListPbJEffect value){
        this.aListEffect.add(value);
    }
}
