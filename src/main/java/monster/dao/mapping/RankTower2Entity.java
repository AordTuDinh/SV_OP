package monster.dao.mapping;

import grep.database.DBJPA;
import grep.helper.GZip;
import grep.helper.StringHelper;
import grep.log.Logs;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import monster.config.penum.AvatarType;
import monster.service.monitor.AvatarTimer;

import javax.persistence.*;
import java.util.Arrays;

@Entity
@Table(name = "rank_tower2")
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Data
public class RankTower2Entity implements java.io.Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    private int serverId, towerLevel;
    private int userId, userLevel;
    private int avatar, avatarType;
    String name, avatar2;
    byte[] data;

    public String getAvatar2() {
        if (StringHelper.isEmpty(avatar2) || avatar2.length() < 5) {
            avatar2 = String.format("[%s,%s,%s,%s]", avatarType, avatar, AvatarType.FRAME.value, "-1");
        }
        if (AvatarTimer.isFakeFrame()) {
            avatar2 = String.format("[%s,%s,%s,%s]", avatarType, avatar, AvatarType.FRAME.value, AvatarTimer.getInstance().get(userId, AvatarType.FRAME).getAvatarId());
        }
        return avatar2;
    }

    public RankTower2Entity(UserEntity user, int towerLevel, byte[] data) {
        this.serverId = user.getServer();
        this.userId = user.getId();
        this.name = user.getName();
        this.userLevel = user.getLevel();
        this.avatar = user.getAvatar();
        this.avatarType = user.getAvatarType();
        this.towerLevel = towerLevel;
        this.data = gzipData(data);
    }

    public RankTower2Entity(UserEntity user, int towerLevel) {
        this.serverId = user.getServer();
        this.userId = user.getId();
        this.name = user.getName();
        this.userLevel = user.getLevel();
        this.avatar = user.getAvatar();
        this.avatarType = user.getAvatarType();
        this.towerLevel = towerLevel;
    }

    public void update(UserEntity user, byte[] data) {
        this.serverId = user.getServer();
        this.userId = user.getId();
        this.name = user.getName();
        this.userLevel = user.getLevel();
        this.avatar = user.getAvatar();
        this.avatarType = user.getAvatarType();
        this.data = gzipData(data);
    }

    public byte[] getRealData() {
        try {
            return GZip.decompressByte(data);
        } catch (Exception ex) {
            Logs.error(ex);
        }
        return null;
    }

    public void checkUpdateGzip() {
        if (!GZip.isCompressed(data)) {
            try {
                data = GZip.compress(data);
                DBJPA.update("rank_tower2", Arrays.asList("data", data), Arrays.asList("id", id));
            } catch (Exception ex) {
                Logs.error(ex);
            }
        }
    }

    private byte[] gzipData(byte[] data) {
        try {
            return GZip.compress(data);
        } catch (Exception ex) {
            Logs.error(ex);
        }
        return data;
    }

}
