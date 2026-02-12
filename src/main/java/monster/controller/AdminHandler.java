package monster.controller;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import grep.database.DBJPA;
import grep.helper.*;
import grep.log.Logs;
import grep.log.slib_Logger;
import monster.cache.redis.JCache;
import monster.cache.memcached.MCache;
import monster.cache.WarClanJob;
import monster.config.*;
import monster.config.penum.MaterialType;
import monster.dao.UserDAO;
import monster.dao.mapping.BattleLogEntity;
import monster.dao.mapping.BattleTestEntity;
import monster.dao.mapping.UserEntity;
import monster.dao.mapping.UserHeroEntity;
import monster.dao.mapping.main.ConfigEntity;
import monster.dao.mapping.main.ResHeroEntity;
import monster.dao.mapping.main.ResMonsterEntity;
import monster.dao.mapping.main.ResOblivionTowerEntity;
import monster.object.EventBonus;
import monster.object.MyUser;
import monster.server.Main;
import monster.service.Services;
import monster.service.battle.common.entity.HeroInfoEntity;
import monster.service.battle.dependence.BattleResultEntityNew;
import monster.service.battle.dependence.IMath;
import monster.service.battle.dependence.Point;
import monster.service.monitor.FileBattleData;
import monster.service.monitor.UserOnline;
import monster.service.resource.ResHero;
import monster.service.user.Bonus;
import monster.task.LiveTask;
import org.slf4j.Logger;
import protocol.Pbmethod;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.*;
import java.util.stream.Collectors;

/**
 * User Infomation
 */
public class AdminHandler extends AHandler {

    TextResult result = new TextResult();

    @Override
    public AHandler newInstance() {
        return new AdminHandler();
    }

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(ADMIN_ACTION);
        actions.forEach(action -> mHandler.put(action, this));
    }

    @Override
    public void handle(Pbmethod.ResponseData.Builder response, String session, int actionId, byte[] requestData) {
    }

    @Override
    public String handleText(SocketAddress address, String uri, byte[] requestData) {
        super.handleText(address, uri, requestData);
        uri = uri.substring(7); // remove /admin/
        String ip = ((InetSocketAddress) address).getAddress().toString();
        if (ip.startsWith("/")) ip = ip.substring(1);
//        List<String> allowIp = Arrays.asList("127.0.0.1", "115.84.178.84", "222.252.29.3", "27.73.51.165", "118.71.192.116");
//        if (!allowIp.contains(ip)) {
//            return "_";
//        }
        long curTime = System.currentTimeMillis();
        String input = new String(requestData);
        getLogger().info(String.format("%s -> %s -> input=[%s], output=[%s]", ip, uri, input, result.toString()));
        try {
            String args[] = uri.split("/");
            if (args[0].equals("user")) {
                switch (args[1]) {
                    case "bonus":
                        bonusUser(input);
                        break;
                    case "addInventory":
                        addInventory(new Integer(args[2]), new Integer(args[3]), new Integer(args[4]), args[5]);
                        break;
                    case "getGold":
                        getGem(new Integer(args[2]));
                        break;
                    case "getSilver":
                        getGold(new Integer(args[2]));
                        break;
                    case "block":
                        block(new Integer(args[2]));
                        break;
                    case "kick":
                        UserEntity user = UserOnline.getDbUser(new Integer(args[2]));
                        if (user != null)
                            MCache.getInstance().deleteNormal("s:" + CfgCluster.getRealUsername(user.getUsername()));
                        return "kick thành công";
                }
            } else if (args[0].equals("cfg")) {
                switch (args[1]) {
                    case "liveTask":
                        return new LiveTask().doTask(new ArrayList(Arrays.asList(args)).subList(2, args.length));
                    case "reloadSysMail":
                        CfgServer.reloadSystemMail();
                        return "Cập nhật thư hệ thống thành công";
                    case "reloadSysChat":
                        Services.chatService.reloadSystemChat();
                        return "Cập nhật chat hệ thống thành công";
                    case "reloadInvalidChat":
                        CfgChat.aChatInvalid = CfgChat.getList("select k from dson_main.res_chat_invalid");
                        return "Cập nhật server thành công";
                    case "reload": // /admin/cfg/reload/config_account
                        if (args.length > 2) return reloadConfig(args[2]);
                        else Main.initConfig();
                        break;
                    case "weight":
                        changeWeight(args);
                        break;
                    case "pointRate":
                        changePointRate(args);
                        break;
                    case "aspen":
                        changeAspenMonster(args);
                        break;
                    case "aspenPower":
                        return aspenPower();
                    case "towerPower":
                        return towerPower();
                    case "heroMax":
                        return resetHeroMax();
                    case "battle":
                        return getBattle(args[2]);
                    case "start": // http://123.30.106.79:6663/admin/cfg/start
                        return startLMC();
                    case "attack": // http://123.30.106.79:6663/admin/cfg/attack
                        return attackLMC();
                    case "award": // http://123.30.106.79:6663/admin/cfg/award
                        return awardLCM();
                }
            } else if (args[0].equals("simulate")) {
                return simulate(args[1]);
            } else if (args[0].equals("test")) {
                return test(args[1]);
            } else {
                return index();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            result.error(ex.toString());
            getLogger().error(String.format("%s -> %s -> %s -> %s", ip, uri, input, GUtil.exToString(ex)));
        }
        getLogger().info(String.format("%s %s -> %s -> input=[%s], output=[%s]", System.currentTimeMillis() - curTime, ip, uri, input, result.toString()));
        return result.toString();
    }

    //region Handler service
    private String block(int userId) {
        return "ok";
    }

    private String simulate(String key) {
        try {
//        BattleTestEntity battleTestEntity = (BattleTestEntity) MCache.getInstance().getNormal(key);
            String data = FileBattleData.readFile("./battleInput/" + key);
            BattleTestEntity battleTestEntity = new Gson().fromJson(data, BattleTestEntity.class);
            if (battleTestEntity == null) return result.error("Không tìm thấy battle tương ứng").toString();

            BattleResultEntityNew battleResult = battleTestEntity.replayNew();
            if (result == null) return result.error("Lỗi Trận đánh").toString();

//        MCache.getInstance().setNormal(key + ":result", battleResult, MCache.EXPIRE_5M);
            JCache.getInstance().setValue(key + ":result", new Gson().toJson(battleResult), JCache.EXPIRE_5S);

            return result.success("").toString();
        } catch (Exception ex) {
            return result.error(key + " " + ex.toString()).toString();
        }
    }

    private String test(String keyCache) {
        return "ok";
    }

    private String reloadConfig(String k) throws Exception {
        ConfigEntity cfg = (ConfigEntity) DBJPA.getUnique(CfgServer.getCfgTable(), ConfigEntity.class, "k", k);
        if (cfg != null) {
            Main.setConfig(cfg.getK(), cfg.getV());
            return String.format("ok %s -> %s", cfg.getK(), cfg.getV());
        }
        return "false config not found";
    }

    private String getBattle(String battleId) {
        if (battleId.startsWith("b")) { // b for binary file
            try {
                battleId = battleId.substring(1);
                BattleLogEntity battleLog = (BattleLogEntity) DBJPA.getUnique("battle_log", BattleLogEntity.class, "id", battleId);
                String tmp = DateTime.getDateyyyyMMdd(battleLog.getDateCreated());
                byte[] data = FileBattleData.readBinFile("battlelogs/" + tmp + "/" + battleId);
                List<Integer> aInt = new ArrayList<>();
                for (byte value : data) {
                    aInt.add((int) value);
                }
                return aInt.stream().map(v -> String.valueOf(v)).collect(Collectors.joining(","));
            } catch (Exception ex) {
                ex.printStackTrace();
            }
            return "false ^_^";
        } else if (battleId.startsWith("r")) {
            try {
                battleId = battleId.substring(1);
                BattleLogEntity battleLog = (BattleLogEntity) DBJPA.getUnique("battle_log", BattleLogEntity.class, "id", battleId);
                String tmp = DateTime.getDateyyyyMMdd(battleLog.getDateCreated());
                byte[] data = FileBattleData.readBinFile("battlelogs/" + tmp + "/" + battleId);

                Pbmethod.PbListBattleResult builder = Pbmethod.PbListBattleResult.parseFrom(data);
                return builder.toString();
            } catch (Exception ex) {
                ex.printStackTrace();
            }
            return "false ^_^";
        }
        BattleLogEntity battleLog = (BattleLogEntity) DBJPA.getUnique("battle_log", BattleLogEntity.class, "id", battleId);
        String tmp = DateTime.getDateyyyyMMdd(battleLog.getDateCreated());
        String data = FileBattleData.readFile("battlelogs/" + tmp + "/" + battleId + ".input");
        return data;
    }

    private String startLMC() {
        CfgWarClan.fakePrepared = true;
        int warId = CfgWarClan.getWarId();
        DBJPA.rawSQL("delete from war_clan_attack_log where war_id=" + warId,
                "delete from war_clan_history where war_id=" + warId,
                "delete from war_clan_log where war_id=" + warId,
                "delete from war_clan_user where war_id=" + warId);
        new WarClanJob().findOpponentTest(warId);
//        Utils.resetServer();
        return "ok -> " + warId;
    }

    private String attackLMC() {
        CfgWarClan.fakePrepared = false;
        return "ok";
    }

    private String awardLCM() {
        int warId = CfgWarClan.getWarId();
        new WarClanJob().updateWarResult(warId);
        new WarClanJob().updateClanRank();
        return "ok";
    }


    private String resetHeroMax() {
        String debug = "";
        UserDAO uDao = new UserDAO();
        UserEntity user = uDao.getUser(1);
        MyUser mUser = new MyUser(user);
        List<ResHeroEntity> aHero = DBJPA.getList(CfgServer.DB_MAIN + "res_hero", ResHeroEntity.class);
        for (ResHeroEntity hero : aHero) {
            try {
                UserHeroEntity uHero = new UserHeroEntity(user.getId(), hero);
                uHero.setTier(CfgHero.getMaxTier(uHero.getStar()));
                uHero.setLevel(CfgHero.getMaxLevel(uHero));
                uHero.calculatePointHero(mUser);
                Point point = uHero.getPoint();
                DBJPA.rawSQL(String.format("update dson_main.res_hero set point='%s' where id=%s", point.toString(), uHero.getHeroId()));
            } catch (Exception ex) {
                Logs.error(hero.getId() + " -> " + GUtil.exToString(ex));
                debug += "-> errId = " + hero.getId();
            }
        }
        return debug.length() == 0 ? "ok" : debug;
    }

    private String index() {
        JsonObject info = new JsonObject();
        info.add("userOnline", UserOnline.getInfo());
        info.add("skill1", new JsonPrimitive(new Gson().toJson(ResHero.getSkill(685))));
        info.add("skill2", new JsonPrimitive(new Gson().toJson(ResHero.getSkill(684))));
        return info.toString();
    }

    private String towerPower() {
        String debug = "";
        int size = CfgOblivion.mTower.size();
        for (int i = 0; i < size; i++) {
            ResOblivionTowerEntity tower = CfgOblivion.getOblivion(i + 1);
            if (tower != null) {
                HeroInfoEntity[] aMonster = tower.getAMonster();
//            Arrays.stream(aMonster).filter(Objects::nonNull).forEach(monster -> System.out.println(monster.id + " " + monster.point.toString()));
                long power = Arrays.stream(aMonster).filter(Objects::nonNull).mapToLong(monster -> IMath.getPower(monster.point)).sum();
                long atk = Arrays.stream(aMonster).filter(Objects::nonNull).mapToLong(monster -> monster.point.getAttack()).sum();
                long def = Arrays.stream(aMonster).filter(Objects::nonNull).mapToLong(monster -> monster.point.getArmor()).sum();
                long hp = Arrays.stream(aMonster).filter(Objects::nonNull).mapToLong(monster -> monster.point.getHP()).sum();
                debug += String.format("%s %s %s %s %s\n", i + 1, hp, atk, def, power);
            } else debug += String.format("%s null\n", i + 1);
        }
        return debug;
    }

    private String aspenPower() {
        String debug = "";
        List<List<Integer>> monsters = CfgDungeon.config.monster;
        for (int i = 0; i < monsters.size(); i++) {
            ResMonsterEntity[] aMonster = CfgDungeon.getMonster(i + 1);
            long power = Arrays.stream(aMonster).filter(Objects::nonNull).mapToLong(monster -> IMath.getPower(monster.getPoint())).sum();
            long atk = Arrays.stream(aMonster).filter(Objects::nonNull).mapToLong(monster -> monster.getPoint().getAttack()).sum();
            long def = Arrays.stream(aMonster).filter(Objects::nonNull).mapToLong(monster -> monster.getPoint().getArmor()).sum();
            long hp = Arrays.stream(aMonster).filter(Objects::nonNull).mapToLong(monster -> monster.getPoint().getHP()).sum();
            debug += String.format("%s %s %s %s %s\n", i + 1, hp, atk, def, power);
        }
        return debug;
    }

    private void changeAspenMonster(String args[]) {
        JsonArray monster = GsonUtil.parseJsonArray("[" + args[2].replaceAll("]\\[", "],[") + "]");
        JsonArray position = GsonUtil.parseJsonArray("[" + args[2].replaceAll("]\\[", "],[") + "]");
    }

    private void changePointRate(String args[]) {
        JsonArray guildBoss = GsonUtil.parseJsonArray("[" + args[2] + "]");
        JsonArray campaign = GsonUtil.parseJsonArray("[" + args[3] + "]");
        JsonArray towerOblivion = GsonUtil.parseJsonArray("[" + args[4] + "]");
        JsonArray island = GsonUtil.parseJsonArray("[" + args[5] + "]");
        JsonArray islandCreep = GsonUtil.parseJsonArray("[" + args[6] + "]");
        JsonArray dungeon = GsonUtil.parseJsonArray("[" + args[7] + "]");
        JsonObject obj = new JsonObject();
        obj.add("guildBoss", guildBoss);
        obj.add("campaign", campaign);
        obj.add("towerOblivion", towerOblivion);
        obj.add("island", island);
        obj.add("islandCreep", islandCreep);
        obj.add("dungeon", dungeon);
        DBJPA.update("dson_main.config", Arrays.asList("v", obj.toString()), Arrays.asList("k", "config_pointRate"));
        CfgPointRate.loadConfig(obj.toString());
        result.success(obj.toString());
    }

    private void changeWeight(String args[]) {
        Logs.warn(String.format("change weight = %s", new Gson().toJson(args)));
        IMath.HP_WEIGHT_7 = new Integer(args[2]);
        IMath.ATTACK_WEIGHT_7 = new Integer(args[3]);
        IMath.HP_WEIGHT_8 = new Integer(args[4]);
        IMath.ATTACK_WEIGHT_8 = new Integer(args[5]);
        IMath.HP_WEIGHT_9 = new Integer(args[6]);
        IMath.ATTACK_WEIGHT_9 = new Integer(args[7]);
        String newValue = String.format("{\"hp7\":%s,\"atk7\":%s,\"hp8\":%s,\"atk8\":%s,\"hp9\":%s,\"atk9\":%s}",
                IMath.HP_WEIGHT_7, IMath.ATTACK_WEIGHT_7,
                IMath.HP_WEIGHT_8, IMath.ATTACK_WEIGHT_8,
                IMath.HP_WEIGHT_9, IMath.ATTACK_WEIGHT_9);
        DBJPA.update("dson_main.config", Arrays.asList("v", newValue), Arrays.asList("k", "config_iMath"));
        result.success(String.format("[%s,%s,%s,%s,%s,%s]", IMath.HP_WEIGHT_7, IMath.ATTACK_WEIGHT_7, IMath.HP_WEIGHT_8, IMath.ATTACK_WEIGHT_8, IMath.HP_WEIGHT_9, IMath.ATTACK_WEIGHT_9));
    }

    private void getGem(int userId) {
        UserEntity user = UserOnline.getDbUser(userId);
        if (user == null) result.error("User không tồn tại");
        else {
            MyUser mUser = UserOnline.getMyUserFromUsername(user.getUsername());
            if (mUser != null) {
                if (mUser.getUser().getId() != user.getId()) {
                    result.error("User không online");
                } else {
                    result.bonus = String.valueOf(mUser.getUser().getGem());
                }
            } else result.error("User không online");
        }
    }

    private void getGold(int userId) {
        UserEntity user = UserOnline.getDbUser(userId);
        if (user == null) result.error("User không tồn tại");
        else {
            MyUser mUser = UserOnline.getMyUserFromUsername(user.getUsername());
            if (mUser != null) {
                if (mUser.getUser().getId() != user.getId()) {
                    result.error("User không online");
                } else {
                    result.bonus = String.valueOf(mUser.getUser().getGold());
                }
            } else result.error("User không online");
        }
    }

    private void bonusUser(String data) {
        EventBonus bonus = new Gson().fromJson(data, EventBonus.class);
        UserEntity user = UserOnline.getDbUser(bonus.userId);
        if (user == null) result.error("User không tồn tại");
        else {
            MyUser mUser = UserOnline.getMyUserFromUsername(user.getUsername());
            if (mUser == null) {
                result.error("User không online");
            } else if (mUser.getUser().getId() != user.getId()) {
                result.error("User không online");
            } else {
                bonus.process(mUser);
                if (StringHelper.isEmpty(bonus.strError)) {
                    if (bonus.removeRequiredHero(null, this, mUser)) {
                        List<Long> aLong = Bonus.receiveListItem(mUser, bonus.keyLog, bonus.aBonus);
                        result.success(aLong.toString());
                    } else result.error(bonus.strError);
                } else {
                    result.error(bonus.strError);
                }
            }
        }
    }

    private void addInventory(int userId, int materialId, int number, String keyLog) {
        UserEntity user = UserOnline.getDbUser(userId);
        if (user == null) result.error("User không tồn tại");
        else {
            MyUser mUser = UserOnline.getMyUserFromUsername(user.getUsername());
            if (mUser != null) {
                if (mUser.getUser().getId() != user.getId()) {
                    result.error("User không online");
                } else {
                    List<Long> aBonus = Bonus.viewMaterial(MaterialType.getUsedItem(materialId), number);
                    aBonus = Bonus.receiveListItem(mUser, StringHelper.isEmpty(keyLog) ? "admin" : keyLog, aBonus);
                    if (aBonus.isEmpty()) result.error("Lỗi hệ thống");
                    else result.bonus = aBonus.toString();
                }
            } else result.error("User không online");
        }
    }
    //endregion

    //<editor-fold desc="Logic">
    private Logger getLogger() {
        return slib_Logger.access();
    }
//</editor-fold>

//<editor-fold desc="Database">
//</editor-fold>

    class TextResult {
        int status;
        String message, bonus;

        private TextResult success(String msg) {
            this.status = 1;
            this.message = "";
            this.bonus = msg;
            return this;
        }

        private TextResult error(String message) {
            this.status = 0;
            this.message = message;
            this.bonus = "";
            return this;
        }

        public String toString() {
            return new Gson().toJson(this);
        }
    }
}
