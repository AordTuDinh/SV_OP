package monster.service.aop;

import lombok.Data;
import monster.dao.mapping.BossServerEntity;
import monster.dao.mapping.UserEntity;

@Data
public class SayHello {

    private int userId = 0;

    @CacheInGame(name = "#user.id")
    public int hello(UserEntity user) throws InterruptedException {
        System.out.println("Hello " + user.getId());
        return user.getId();
    }

}
