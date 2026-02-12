package monster.protocol.pbentity;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class PbJListUser {
    private List<PbJUser> listPbJUser = new ArrayList<>();

    public PbJListUser addAPbJUser(PbJUser pbJUser) {
        this.listPbJUser.add(pbJUser);

        return this;
    }

    public PbJListUser addAllAPbJUser(List<PbJUser> listPbJUser) {
        this.listPbJUser.addAll(listPbJUser);

        return this;
    }
}
