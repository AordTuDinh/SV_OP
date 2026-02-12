package monster.dao.mapping;

import grep.database.DBJPA;
import grep.helper.GZip;
import grep.log.Logs;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.util.Arrays;

@Entity
@Table(name = "rank_tower")
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Data
public class RankTowerEntity implements java.io.Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    private int serverId, towerLevel;
    private int userId, userLevel;
    private int avatar, avatarType;
    String name;
    byte[] data;

    public RankTowerEntity(UserEntity user, int towerLevel, byte[] data) {
        this.serverId = user.getServer();
        this.userId = user.getId();
        this.name = user.getName();
        this.userLevel = user.getLevel();
        this.avatar = user.getAvatar();
        this.avatarType = user.getAvatarType();
        this.towerLevel = towerLevel;
        this.data = gzipData(data);
    }

    public RankTowerEntity(UserEntity user, int towerLevel) {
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
                DBJPA.update("rank_tower", Arrays.asList("data", data), Arrays.asList("id", id));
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
