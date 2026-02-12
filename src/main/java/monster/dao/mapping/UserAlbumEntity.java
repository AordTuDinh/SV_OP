package monster.dao.mapping;

import lombok.Data;
import lombok.NoArgsConstructor;
import monster.config.CfgAlbum;
import monster.controller.logic.AlbumServiceKt;
import protocol.Pbmethod;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.Transient;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "user_album")
@Data
@NoArgsConstructor
public class UserAlbumEntity implements Serializable {
    @Id
    public int userId, imageId, albumId;
    public String imageData;
    public boolean finish;

    @Transient
    boolean firstInit = false;

    public UserAlbumEntity(int userId, int albumId, int imageId) {
        this.userId = userId;
        this.albumId = albumId;
        this.imageId = imageId;
        this.imageData = AlbumServiceKt.getDefaultImageData(albumId, imageId);
        this.firstInit = true;
    }

    public List<Long> getListImageData() {
        List<Long> result = new ArrayList<>();
        for (int i = 0; i < imageData.length(); i++) {
            result.add(Long.valueOf("" + imageData.charAt(i)));
        }
        return result;
    }

    public int getNumberOpenFragment() {
        return AlbumServiceKt.numberOpenFragment(this.imageData);
    }

    public int getFeeOpenFragment() {
        return CfgAlbum.getFeeOpenFragment(getNumberOpenFragment());
    }

    public Pbmethod.CommonVector.Builder toProto() {
        int numberFragment = CfgAlbum.getImage(albumId, imageId).numberFragment;
        List<Long> imageData = getListImageData();

        return Pbmethod.CommonVector.newBuilder()
                .addALong(albumId).addALong(imageId).addALong(0)
                .addALong(getNumberOpenFragment()).addALong(numberFragment)
                .addALong(CfgAlbum.getFeeOpenFragment(getNumberOpenFragment()))
                .addALong(-1L).addAllALong(imageData);
    }

    public String key() {
        return String.format("%s_%s", albumId, imageId);
    }

}
