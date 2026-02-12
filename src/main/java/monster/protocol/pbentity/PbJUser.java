package monster.protocol.pbentity;

import lombok.AllArgsConstructor;
import lombok.Data;
import monster.dao.mapping.UserEntity;

@Data
@AllArgsConstructor
public class PbJUser {
    private int id,avatar,avatarType,level;
    private String userName;
    private long power;

    public PbJUser(UserEntity user){
        this.id = user.getId();
        this.avatar = user.getAvatar();
        this.avatarType = user.getAvatarType();
        this.level = user.getLevel();
        this.userName = user.getName();
        this.power = user.getPower();
    }
}
