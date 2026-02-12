package monster.config;

import com.google.gson.Gson;
import monster.object.PointDescArtifactEntity;

import java.util.HashMap;
import java.util.Map;

@SuppressWarnings({"rawtypes", "unchecked"})
public class CfgItemSet {

    static ItemSetEntity[] aSet;
    static Map<Integer, Integer> mSetIndex = new HashMap<>();

    public static ItemSetEntity getSetFromItemId(int itemId) {
        int setIndex = setIndex(itemId) - 1;
        if (setIndex >= 0 && setIndex < aSet.length)
            return aSet[setIndex];
        return null;
    }

    public static ItemSetEntity getSet(int index) {
        return aSet[index - 1];
    }

    public static int setIndex(int itemId) {
        if (mSetIndex.containsKey(itemId)) return mSetIndex.get(itemId);
        return 0;
    }

    public static int numberSet() {
        return aSet.length;
    }

    public static void loadConfig(String value) {
        aSet = new Gson().fromJson(value, ItemSetEntity[].class);

        mSetIndex.clear();
        for (ItemSetEntity setEntity : aSet) {
            for (int itemId : setEntity.set) {
                mSetIndex.put(itemId, setEntity.id);
            }
        }
    }

    public class ItemSetEntity {
        public int id;
        public String name;
        public PointDescArtifactEntity[] effect;
        public int[] set;
    }
}
