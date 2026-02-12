package monster.protocol.pbentity;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class PbJListDamage {
    private List<PbJDamage> aPbJListDamage = new ArrayList<>();

    public PbJListDamage addAPbJDamage(PbJDamage pbJDamage){
        this.aPbJListDamage.add(pbJDamage);

        return this;
    }

    public PbJListDamage addAllAPbJDamage(List<PbJDamage> listPbJDamage){
        this.aPbJListDamage.addAll(listPbJDamage);

        return this;
    }
}
