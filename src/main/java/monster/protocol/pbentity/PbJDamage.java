package monster.protocol.pbentity;

import lombok.AllArgsConstructor;
import lombok.Data;
import monster.dao.mapping.UserEntity;

@Data
@AllArgsConstructor
public class PbJDamage {
    private PbJUser user;
    private long damage;

    public PbJDamage(UserEntity user, long damage){
        this.user = new PbJUser(user);
        this.damage = damage;
    }
}
