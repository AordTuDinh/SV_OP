package monster.protocol.pbentity;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class PbJEffect {
    private int team,position,effectId;
    private List<Long> info = new ArrayList<>();

    public void addAllInfo(List<Long> info){
        this.info.addAll(info);
    }
}
