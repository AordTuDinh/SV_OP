package monster.protocol.pbentity;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class PbJListVector {
    private List<PbJVector> aListPbVector = new ArrayList<>();

    public PbJListVector addAPbVector(PbJVector values){
        this.aListPbVector.add(values);

        return this;
    }

    public PbJListVector addAllAPbVector(List<PbJVector> values){
        this.aListPbVector.addAll(values);

        return this;
    }
}
