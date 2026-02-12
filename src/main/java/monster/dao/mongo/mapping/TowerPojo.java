package monster.dao.mongo.mapping;

import grep.helper.GZip;
import lombok.Data;
import lombok.NoArgsConstructor;
import monster.dao.mapping.UserEntity;
import monster.object.ChatObject;
import org.bson.types.ObjectId;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Data
@NoArgsConstructor
public class TowerPojo {

    private ObjectId id;
    private int userId, serverId;
    private int userLevel, towerLevel, numberRound;
    private long power;
    private byte[] logBin, logInput;
    private Date dateCreated = new Date();

    public TowerPojo(UserEntity user, int towerLevel, String input, byte[] binFile, long power, int numberRound) throws Exception {
        this.userId = user.getId();
        this.serverId = user.getServer();
        this.userLevel = user.getLevel();
        this.towerLevel = towerLevel;
        this.power = power;
        this.numberRound = numberRound;
        this.logInput = GZip.compress(input);
        this.logBin = GZip.compress(binFile);
    }

}
