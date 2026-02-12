package tmp;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import grep.helper.GsonUtil;
import grep.helper.NumberUtil;

import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public class Test {


    List<List<Integer>> listBoxSpecialId = new ArrayList<>();

    public static void main(String[] args) throws Exception {
        for (int i = 0; i < 10000; i++) {
            new Test().start();
        }
    }

    public void start() {
        for (int i = 0; i < 10; i++) {
            listBoxSpecialId.add(new ArrayList<>());
            for (int j = 0; j < new Random().nextInt(50); j++) {
                listBoxSpecialId.get(i).add(new Random().nextInt(50) + 1);
            }
        }
//        System.out.println("listBoxSpecialId = " + listBoxSpecialId);
        for (int i = 0; i < 50; i++) {
            openBoxSpecial(100);
        }

    }

    public void openBoxSpecial(int boxId) {
        System.out.println(listBoxSpecialId);
        int totalPet = 0;
        for (int i = 0; i < listBoxSpecialId.size(); i++) {
            totalPet = totalPet + listBoxSpecialId.get(i).size();
        }
        if (totalPet == 0) return;
        int index = NumberUtil.getRandom(totalPet);
        int petId = getPetId(index);
        if (petId > 0) {
            System.out.println("petId = " + petId);
        } else System.out.println("pet id error");
    }

    private int getPetId(int _index) {
        int preTotal = 0;
        int curTotal = 0;
        for (int i = 0; i < listBoxSpecialId.size(); i++) {
            if (listBoxSpecialId.get(i).size() > 0) {
                preTotal = curTotal;
                curTotal = curTotal + listBoxSpecialId.get(i).size();
                if (_index == 0 || _index < curTotal) {
                    int indexPet = 0;
                    if (_index == 0 || i == 0) {
                        indexPet = _index;
                    } else {
                        indexPet = _index - preTotal;
                    }
                    int petId = listBoxSpecialId.get(i).get(indexPet);
                    listBoxSpecialId.get(i).set(indexPet, listBoxSpecialId.get(i).get(listBoxSpecialId.get(i).size() - 1));
                    listBoxSpecialId.get(i).remove(listBoxSpecialId.get(i).size() - 1);
                    return petId;
                }
            }
        }
        return 0;
    }

}
