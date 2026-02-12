package monster.controller;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import grep.database.DBJPA;
import grep.helper.DateTime;
import monster.dao.mapping.ClanFireEntity;
import org.junit.jupiter.api.Test;

import java.text.ParseException;
import java.util.*;

class PrayForFireHandlerTest extends AbstractTest {

    int userId = 199;

    @Test
    void status() throws Exception {
        test();
//        initUser(userId, new PrayForFireHandler());

//        PrayForFireHandler handler = (PrayForFireHandler) this.handler;
//        handler.clan = getClan(mUser.getUser().getClan());
//        handler.userClan = mUser.getCache().getUserClan(handler, mUser);
//
//        updateTotalDam();
    }

    void test() throws Exception {
        Date date = DateTime.get_yyyyMMdd().parse("20191218");
        Calendar ca = Calendar.getInstance();
        ca.setTime(date);

        for (int i = 0; i < 10; i++) {
            ca.add(Calendar.DATE, 5);
            System.out.println(DateTime.get_yyyyMMdd().format(ca.getTime()));
        }

    }

    void updateTotalDam() {
        try {
            List<ClanFireEntity> aFire = DBJPA.getList("dson.clan_fire", Arrays.asList("total_damage", 0), "", ClanFireEntity.class);
            System.out.println(aFire.size());
            for (ClanFireEntity fire : aFire) {
                List<ClanFireEntity.DamageEntity> aDamage = new Gson().fromJson(fire.getDataDamage(), new TypeToken<ArrayList<ClanFireEntity.DamageEntity>>() {
                }.getType());
                long total = aDamage.stream().mapToLong(ClanFireEntity.DamageEntity::getDamage).sum();
                if (total > 0)
                    DBJPA.update("clan_fire", Arrays.asList("total_damage", total), Arrays.asList("clan_id", fire.getClanId(), "event_id", fire.getEventId()));
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    void battle() {
        PrayForFireHandler handler = (PrayForFireHandler) this.handler;
        handler.setRequestData(getCommonVector(2923399, 0, 0, 0, 0, 0, 0).toByteArray());
        handler.battle();
    }

    void topDamage() {
        PrayForFireHandler handler = (PrayForFireHandler) this.handler;
        handler.topDamage();
    }

    void testStatus() {
        PrayForFireHandler handler = (PrayForFireHandler) this.handler;
        handler.status();
    }

    void signUp() {
        PrayForFireHandler handler = (PrayForFireHandler) this.handler;
    }

}