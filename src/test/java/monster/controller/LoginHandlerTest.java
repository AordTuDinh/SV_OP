package monster.controller;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import grep.database.DBJPA;
import grep.helper.Filer;
import grep.helper.GUtil;
import grep.helper.GsonUtil;
import grep.log.Logs;
import monster.config.CfgHero;
import monster.config.CfgServer;
import monster.dao.mapping.BattleTestEntity;
import monster.protocol.CommonProto;
import monster.server.IAction;
import monster.service.battle.dependence.BattleResultEntity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import javax.persistence.EntityManager;
import javax.persistence.Query;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Stream;

class LoginHandlerTest extends AbstractTest {
    @ParameterizedTest
    @MethodSource("SummonProvider")
    void getHelp(int userId) {
        String value = DBJPA.getUniqueColumn(CfgServer.DB_MAIN + "config_api", Arrays.asList("k", "hero_list_open"), "v");
        if (value != null) {
            try {
                SimpleDateFormat sfd = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                Date curDate = new Date();
                JsonArray arr = GsonUtil.parseJsonArray(value);
                Map<Integer, Integer> map = new HashMap<>();
                for (int i = 0; i < arr.size(); i++) {
                    JsonObject obj = arr.get(i).getAsJsonObject();
                    int serverId = obj.get("serverId").getAsInt();
                    int maxStar = obj.get("star").getAsInt();
                    Date date = sfd.parse(obj.get("open").getAsString());
                    if (curDate.after(date)) {
                        if (!map.containsKey(serverId) || map.get(serverId) < maxStar) map.put(serverId, maxStar);
                    }
                }
                { // set value
                    map.forEach((k, v) -> CfgHero.mMaxStar.put(k, v));
                    Object[] obj = CfgHero.mMaxStar.keySet().toArray();
                    for (Object o : obj) {
                        if (!map.containsKey(o)) CfgHero.mMaxStar.remove(o);
                    }
                }
                System.out.println("map = " + new Gson().toJson(map));
                System.out.println("CfgHero.mMaxStar = " + new Gson().toJson(CfgHero.mMaxStar));
            } catch (Exception ex) {
                String errMsg = GUtil.exToString(ex);
                Logs.error(errMsg);
            }
        }
    }

    private boolean hasMail(int userId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            String sql = "select 1 from user_mail where user_id=%s and receive=0 and (available_time is null or available_time<now()) limit 1";
            List list = session.createNativeQuery(String.format(sql, userId)).getResultList();
            return !list.isEmpty();
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }
        return false;
    }

    @Test
    void battleTest() {
        List<String> data = new ArrayList<>();
        List<Integer> ids = Arrays.asList(20307947);
        for (Integer id : ids) {
            data.add(Filer.getHttpContent("http://123.30.106.79:6663/admin/cfg/battle/" + id));
        }
        BattleTestEntity testEntity = new Gson().fromJson(data.get(new Random().nextInt(data.size())), BattleTestEntity.class);
        BattleResultEntity result = testEntity.replay();
        System.out.println(result.builder.build().toString());
    }

    private static Stream SummonProvider() {
        return Stream.of(
                Arguments.of(7, IAction.SUMMON_CIRCLE_SUMMON)
        );
    }
}