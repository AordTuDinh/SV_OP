package monster.config;

import com.google.gson.Gson;
import grep.database.DBJPA;
import monster.dao.mapping.main.ResAlbumImageEntity;
import monster.service.db.DBResource;

import java.util.*;

@SuppressWarnings({"rawtypes", "unchecked"})
public class CfgAlbum {
    public static DataConfig config;
    public static Map<Integer, List<ResAlbumImageEntity>> mAlbum = new HashMap<>();
    public static Map<String, ResAlbumImageEntity> mKeyAlbum = new HashMap<>();

    public static List<Integer> bonusIndex = Arrays.asList(2, 5, 9, 15);
    public static List<Integer> bonusNumber = Arrays.asList(100, 300, 500, 1000);
    private static int feeOpenFragment = 50;

    /**
     * lấy phí mở mảnh tiếp theo
     *
     * @param index 0 1 2 3 .. số mảnh đã mở
     * @return
     */
    public static int getFeeOpenFragment(int index) {
        return feeOpenFragment * (index + 1);
    }

    public static int getBonusFragment(int index) {
        for (int i = 0; i < bonusIndex.size(); i++) {
            if (bonusIndex.get(i) == index) return bonusNumber.get(i);
        }
        return 0;
    }

    public static ResAlbumImageEntity getImage(int albumId, int imageId) {
        for (ResAlbumImageEntity resAlbumImageEntity : mAlbum.get(albumId)) {
            if (resAlbumImageEntity.imageId == imageId) return resAlbumImageEntity;
        }
        return null;
    }

    public static List<ResAlbumImageEntity> getAlbum(int albumId) {
        return mAlbum.get(albumId);
    }

    public static void loadConfig(String strJson) {
        config = new Gson().fromJson(strJson, DataConfig.class);
        List<ResAlbumImageEntity> albumImages = DBResource.getInstance().getList(CfgServer.DB_MAIN + "res_album_image", ResAlbumImageEntity.class);
        mAlbum.clear();
        for (ResAlbumImageEntity image : albumImages) {
            if (image.isRelease()) {
                if (!mAlbum.containsKey(image.getAlbumId())) mAlbum.put(image.getAlbumId(), new ArrayList<>());
                mAlbum.get(image.getAlbumId()).add(image);
                mKeyAlbum.put(image.key(), image);
                image.numberFragment = image.splitCol * image.splitRow;
            }
        }
    }

    public class DataConfig {
    }

}
