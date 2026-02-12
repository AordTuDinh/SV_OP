package monster.controller;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import grep.database.DBJPA;
import grep.database.DBJPA2;
import grep.helper.GsonUtil;
import grep.log.Logs;
import monster.config.CfgBuffTeam;
import monster.config.CfgClanRaid;
import monster.config.CfgOblivion;
import monster.config.lang.Lang;
import monster.dao.ClanDAO;
import monster.dao.mapping.*;
import monster.server.IAction;
import monster.service.battle.common.entity.HeroBattleEntity;
import monster.service.battle.common.entity.HeroInfoEntity;
import monster.service.battle.dependence.IMath;
import monster.util.DBHelper;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import javax.persistence.EntityManager;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class ClanRaidHandlerTest extends AbstractTest {

//    ID Clan: 24203 - trả thưởng boss bang 24 ( nó k nói nên e hok biết luôn)

    @ParameterizedTest
    @MethodSource("SummonProvider")
    void summon(int userId, int action) {
        List<Integer> aId = Arrays.asList(19513, 16);
        for (int i = 0; i < aId.size(); i += 2) {
            int clanId = aId.get(i);
            int raidLevel = aId.get(i + 1);
            System.out.println(clanId + " " + raidLevel);
            ClanEntity clan = (ClanEntity) DBJPA.getUnique("clan", ClanEntity.class, "id", clanId);
            ClanRaidEntity raid = new ClanDAO().getClanRaid(clanId, raidLevel);
            sendBonus(clan.getName(), raid);
            System.out.println("done");
        }
    }

    public void sendBonus(String clanName, ClanRaidEntity raid) {
        int level = raid.getLevel();
        String message = String.format(Lang.getTitle("content_clan_raid_kill"), raid.getClanId(), raid.getLevel());
//        String message = String.format("Hạm đội : %s\nĐã tiêu diệt boss Hạm Đội cấp độ %s", raid.getClanId(), raid.getLevel());
        List<ClanRaidEntity.DamageEntity> aDamage = raid.getADamage();
        List<UserClanEntity> aUserClan = dbListUserClan(aDamage.stream().map(ClanRaidEntity.DamageEntity::getUserId).collect(Collectors.toList()));
        if (aUserClan == null) return; // Database error
        List<String> aSql = new ArrayList<>();
        for (int i = 0; i < aDamage.size(); i++) {
            ClanRaidEntity.DamageEntity entity = aDamage.get(i);
            UserClanEntity userClan = aUserClan.stream().filter(user -> user.getUserId() == entity.getUserId()).findFirst().orElse(null);
            if (userClan != null) {
                final int index = i + 1;
                JsonArray arr = GsonUtil.parseJsonArray(userClan.getBossRaid());
                if (arr.contains(new JsonPrimitive(raid.getLevel()))) {
                    aSql.add(DBHelper.sqlMail(userClan.getUserId(), String.format(Lang.getTitle("title_boss_damage_top"), index), Lang.getTitle("content_clan_raid_recevied"), ""));
//                    aSql.add(DBHelper.sqlMail(userClan.getUserId(), "Phần thưởng top " + index + " sát thương Boss", "Bạn đã nhận phần thưởng cho boss này ở bang cũ. Mỗi boss chỉ được nhận thưởng tối đa một lần", ""));
                } else {
                    arr.add(raid.getLevel());
                    aSql.add(DBJPA.getUpdateQuery("user_clan", Arrays.asList("boss_raid", arr.toString()), Arrays.asList("user_id", userClan.getUserId())));
                    if (index == 1)
                        aSql.add(DBHelper.sqlMail(userClan.getUserId(), String.format(Lang.getTitle("title_boss_damage_top"), index),
                                message, String.format("[1,%s,3,1,6,%s]", CfgClanRaid.config.final1Gold.get(level - 1), CfgClanRaid.config.final1Coin.get(level - 1))));
//                        aSql.add(DBHelper.sqlMail(userClan.getUserId(), "Phần thưởng top " + index + " sát thương Boss",
//                                message, String.format("[1,%s,3,1,6,%s]", CfgClanRaid.config.final1Gold.get(level - 1), CfgClanRaid.config.final1Coin.get(level - 1))));
                    else if (index == 2)
                        aSql.add(DBHelper.sqlMail(userClan.getUserId(), String.format(Lang.getTitle("title_boss_damage_top"), index),
                                message, String.format("[1,%s,3,1,6,%s]", CfgClanRaid.config.final2Gold.get(level - 1), CfgClanRaid.config.final2Coin.get(level - 1))));
//                        aSql.add(DBHelper.sqlMail(userClan.getUserId(), "Phần thưởng top " + index + " sát thương Boss",
//                                message, String.format("[1,%s,3,1,6,%s]", CfgClanRaid.config.final2Gold.get(level - 1), CfgClanRaid.config.final2Coin.get(level - 1))));
                    else if (index == 3)
                        aSql.add(DBHelper.sqlMail(userClan.getUserId(), String.format(Lang.getTitle("title_boss_damage_top"), index),
                                message, String.format("[1,%s,3,1,6,%s]", CfgClanRaid.config.final3Gold.get(level - 1), CfgClanRaid.config.final3Coin.get(level - 1))));
//                        aSql.add(DBHelper.sqlMail(userClan.getUserId(), "Phần thưởng top " + index + " sát thương Boss",
//                                message, String.format("[1,%s,3,1,6,%s]", CfgClanRaid.config.final3Gold.get(level - 1), CfgClanRaid.config.final3Coin.get(level - 1))));
                    else if (index <= 10)
                        aSql.add(DBHelper.sqlMail(userClan.getUserId(), String.format(Lang.getTitle("title_boss_damage_top"), index),
                                message, String.format("[1,%s,3,1,6,%s]", CfgClanRaid.config.final10Gold.get(level - 1), CfgClanRaid.config.final10Coin.get(level - 1))));
//                        aSql.add(DBHelper.sqlMail(userClan.getUserId(), "Phần thưởng top " + index + " sát thương Boss",
//                                message, String.format("[1,%s,3,1,6,%s]", CfgClanRaid.config.final10Gold.get(level - 1), CfgClanRaid.config.final10Coin.get(level - 1))));
                    else if (index <= 15)
                        aSql.add(DBHelper.sqlMail(userClan.getUserId(), String.format(Lang.getTitle("title_boss_damage_top"), index),
                                message, String.format("[1,%s,3,1,6,%s]", CfgClanRaid.config.final15Gold.get(level - 1), CfgClanRaid.config.final15Coin.get(level - 1))));
//                        aSql.add(DBHelper.sqlMail(userClan.getUserId(), "Phần thưởng top " + index + " sát thương Boss",
//                                message, String.format("[1,%s,3,1,6,%s]", CfgClanRaid.config.final15Gold.get(level - 1), CfgClanRaid.config.final15Coin.get(level - 1))));
                    else if (index <= 20)
                        aSql.add(DBHelper.sqlMail(userClan.getUserId(), String.format(Lang.getTitle("title_boss_damage_top"), index),
                                message, String.format("[1,%s,3,1,6,%s]", CfgClanRaid.config.final20Gold.get(level - 1), CfgClanRaid.config.final20Coin.get(level - 1))));
//                        aSql.add(DBHelper.sqlMail(userClan.getUserId(), "Phần thưởng top " + index + " sát thương Boss",
//                                message, String.format("[1,%s,3,1,6,%s]", CfgClanRaid.config.final20Gold.get(level - 1), CfgClanRaid.config.final20Coin.get(level - 1))));
                    else
                        aSql.add(DBHelper.sqlMail(userClan.getUserId(), String.format(Lang.getTitle("title_boss_damage_top"), index),
                                message, String.format("[1,%s,3,1,6,%s]", CfgClanRaid.config.final30Gold.get(level - 1), CfgClanRaid.config.final30Coin.get(level - 1))));
//                        aSql.add(DBHelper.sqlMail(userClan.getUserId(), "Phần thưởng top " + index + " sát thương Boss",
//                                message, String.format("[1,%s,3,1,6,%s]", CfgClanRaid.config.final30Gold.get(level - 1), CfgClanRaid.config.final30Coin.get(level - 1))));
                }
            }
        }
        DBJPA2.rawSQL(aSql);
    }

    private List<UserClanEntity> dbListUserClan(List<Integer> userIds) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            String strIds = userIds.stream().map(value -> String.valueOf(value)).collect(Collectors.joining(","));
            return session.createNativeQuery("select * from user_clan where user_id in (" + strIds + ")", UserClanEntity.class).getResultList();
        } catch (Exception ex) {
            Logs.error(ex);
        } finally {
            DBJPA.closeSession(session);
        }
        return null;
    }

    public void calculateTowerPower() {
        CfgOblivion.mTower.forEach((key, value) -> {
            long totalPower = 0;
            HeroInfoEntity[] aHero = value.getAMonster();
            for (HeroInfoEntity hero : aHero) {
                if (hero != null) totalPower += IMath.getPower(hero.point);
            }
            DBJPA.update("dson_main.res_oblivion_tower", Arrays.asList("power", totalPower), Arrays.asList("id", key));
        });
    }

    public static boolean checkBonusFormation(List<HeroBattleEntity> team) {
        int[] countFaction = new int[7];
        team.stream().filter(HeroBattleEntity::isHero).forEach(hero -> countFaction[hero.faction.value]++);
        CfgBuffTeam.BuffInfo buffInfo = CfgBuffTeam.getPointDesc(countFaction);
        if (buffInfo != null) {
            return true;
        }
        return false;
    }

    private static Stream SummonProvider() {
        return Stream.of(
                Arguments.of(7, IAction.SUMMON_CIRCLE_SUMMON)
        );
    }

    private void test(String file) {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = Files.newBufferedReader(Paths.get(file))) {

            // read line by line
            Map<Integer, Hoho> mHoho = new HashMap<>();
            String line;
            while ((line = br.readLine()) != null) {
                // 2019-07-24 00:26:23	10u125690 receive hero_level_up {"type":"gold","value":"341729","addValue":"-1169"}
                if (line.contains("hero_shard") && line.contains("material")) {
                    String[] tmp = line.split(" ");
                    int userId = new Integer(tmp[1].substring(tmp[1].indexOf("u") + 1));
                    JsonObject obj = GsonUtil.parseJsonObject(tmp[4]);
                    if (obj.has("addValue") && obj.get("addValue").getAsInt() > 0) {
//                        if (!mHoho.containsKey(userId)) mHoho.put(userId, new Hoho(userId));
//                        mHoho.get(userId).add(obj);
                        System.out.println(line);
                    }
                }
            }

//            mHoho.forEach((key, value) -> {
//                UserEntity user = new UserDAO().getUser(key);
//                value.print(user);
//            });
//            System.out.println("-------------------");
//            mmm.forEach((key, value) -> {
//                System.out.println(key);
//            });
        } catch (IOException e) {
            System.err.format("IOException: %s%n", e);
        }

        System.out.println(sb);
    }

    public static Map<Integer, Integer> mmm = new HashMap<>();

    public class Hoho {
        int userId;
        Map<String, Integer> mValue = new HashMap<>();

        public Hoho(int userId) {
            this.userId = userId;
        }

        public void add(JsonObject obj) {
            String key = obj.get("id").getAsString();
            if (!mValue.containsKey(key)) mValue.put(key, 0);
            mValue.put(key, mValue.get(key) + obj.get("addValue").getAsInt());
        }

        public void print(UserEntity user) {
            int userId = user.getId();
            mValue.forEach((key, value) -> {
                String[] a = key.split("_");
                UserMaterialEntity material = (UserMaterialEntity) DBJPA.getUnique("user_material", UserMaterialEntity.class, "user_id", userId, "type_id", a[0], "material_id", a[1]);
                if (material.getNumber() < value) {
                    mmm.put(userId, 1);
//                    System.out.println(user.getId() + " " + user.getVip());
                    System.out.println(userId + " -> " + key + " -> " + value + " " + material.getNumber());
                } else {
//                    System.out.println(userId + " -> " + key + " -> " + value + " " + material.getNumber());
//                    System.out.println(String.format("update user_material set number=number-%s where user_id=%s and type_id=%s and material_id=%s;", value, userId, a[0], a[1]));
                }
            });
        }

    }
}