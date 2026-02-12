package monster.protocol.pbentity;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class ListPbJEffect {
    private List<PbJEffect> aEffect = new ArrayList<>();

    public void addAEffect(PbJEffect value){
        this.aEffect.add(value);
    }
}
