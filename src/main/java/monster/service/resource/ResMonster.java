package monster.service.resource;

import com.google.gson.Gson;
import grep.database.DBJPA;
import monster.config.CfgServer;
import monster.dao.mapping.main.ResMonsterEntity;
import monster.dao.mapping.main.ResPetEntity;
import monster.service.db.DBResource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ResMonster {

    private static List<ResMonsterEntity> aMonster = new ArrayList<>();
    private static Map<Integer, ResMonsterEntity> mMonster = new HashMap<>();
    private static Map<Integer, ResPetEntity> mPet = new HashMap<>();

    public static ResMonsterEntity getMonster(int id) {
        ResMonsterEntity monster = mMonster.get(id);
        Gson gson = new Gson();
        return gson.fromJson(gson.toJson(monster), ResMonsterEntity.class);
    }

    public static ResPetEntity getPet(int id) {
        return mPet.get(id);
    }

    public static void init() {
        mMonster.clear();
        aMonster = DBResource.getInstance().getList(CfgServer.DB_MAIN + "res_monster", ResMonsterEntity.class);
        aMonster.forEach(resMonster -> mMonster.put(resMonster.getId(), resMonster));

        mPet.clear();
        List<ResPetEntity> aPet = DBResource.getInstance().getList(CfgServer.DB_MAIN + "res_pet", ResPetEntity.class);
        for (ResPetEntity pet : aPet) {
            pet.init();
            mPet.put(pet.getId(), pet);
        }
    }

    public static void lazyInit() {
        aMonster.forEach(resMonster -> resMonster.init());
    }
}
