package monster.backdoor;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import grep.database.DBJPA;
import grep.log.slib_Logger;
import io.undertow.server.HttpHandler;
import io.undertow.server.HttpServerExchange;
import io.undertow.util.Headers;
import monster.cache.memcached.MCache;
import monster.config.CfgDropItem;
import monster.config.CfgServer;
import monster.config.CfgSummonRate;
import monster.config.CfgSummonSS;
import monster.config.lang.Lang;
import monster.config.penum.MaterialType;
import monster.dao.mapping.UserEntity;
import monster.dao.mapping.UserMaterialEntity;
import monster.dao.mapping.main.ResItemUseRandomEntity;
import monster.service.battle.common.config.HeroType;
import monster.service.user.Bonus;
import org.apache.commons.collections.map.HashedMap;
import org.slf4j.Logger;

import java.util.*;

public class RateHandler implements HttpHandler {

    @Override
    public void handleRequest(HttpServerExchange exchange) throws Exception {
        String output = "";
        HttpRequestData requestData = new HttpRequestData(exchange);
        try {
            output = process(requestData);

            exchange.getResponseHeaders().put(Headers.CONTENT_TYPE, "application/json");
            exchange.getResponseSender().send(output);
        } catch (Exception ex) {
            getLogger().error("handleRequest", ex);
            output = ex.toString();
        }

        getLogger().info(String.format("%s -> %s -> input=<%s>, output=<%s>", requestData.getIp(), requestData.getUri(), requestData.getInputStr(), output));
    }

    private String process(HttpRequestData requestData) {
        String[] args = requestData.getArgs();
        try {
            switch (args[1]) {
                case "summon":
                    rateOrb(requestData, new Integer(args[2]), new Integer(args[3]));
                    break;
                case "item":
                    rateItem(requestData, new Integer(args[2]), new Integer(args[3]));
                    break;
                case "eventDrop":
                    rateEventDrop(requestData);
                    break;
            }
        } catch (Exception ex) {
            getLogger().error("process", ex);
        }
        return requestData.getResult().toString();
    }

    //region Handler service
    private void rateEventDrop(HttpRequestData requestData) {
        Map<Integer, Integer> mItems = CfgDropItem.testEventLoots(200);
        requestData.getResult().success(new Gson().toJson(mItems));
    }

    private void rateItem(HttpRequestData requestData, int materialId, int number) {
        List<ResItemUseRandomEntity> randomCfg = DBJPA.getList(CfgServer.DB_MAIN + "res_item_use_random", Arrays.asList("item_id", materialId), "", ResItemUseRandomEntity.class);
        if (randomCfg == null || randomCfg.isEmpty())
            requestData.getResult().error("không tìm thấy vật phẩm tương ứng");
        else {
            Random rand = new Random();
            Map<String, Integer> map = new HashMap<>();
            for (int i = 1; i < randomCfg.size(); i++) randomCfg.get(i).addRate(randomCfg.get(i - 1).getRate());
            for (int i = 0; i < number; i++) {
                float rate = rand.nextFloat() * 100;
                ResItemUseRandomEntity randBonus = randomCfg.stream().filter(cfg -> rate < cfg.getRate()).findFirst().orElse(null);
                String key = randBonus.getBonus().toString();
                if (!map.containsKey(key)) map.put(key, 0);
                map.put(key, map.get(key) + 1);
            }
            requestData.getResult().success(new Gson().toJson(map));
        }
    }

    private void rateOrb(HttpRequestData requestData, int summonType, int number) {
        Map<Integer, Integer> map = new HashMap<>();
        for (int i = 0; i < number; i++) {
            Integer value = CfgSummonRate.summonFragmentHero(summonType).get(0);
            if (!map.containsKey(value)) map.put(value, 0);
            map.put(value, map.get(value) + 1);
        }
        requestData.getResult().success(new Gson().toJson(map));
    }
    //endregion

    private Logger getLogger() {
        return slib_Logger.access();
    }

}
