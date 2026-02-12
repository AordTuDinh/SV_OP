package monster.controller;

import com.google.gson.JsonObject;
import grep.database.DBJPA;
import grep.helper.GsonUtil;
import monster.config.CfgBuffTeam;
import monster.config.CfgOblivion;
import monster.dao.mapping.ClanEntity;
import monster.dao.mapping.UserEntity;
import monster.dao.mapping.UserMaterialEntity;
import monster.dao.mapping.WarClanHistoryEntity;
import monster.dao.mapping.main.ResTower2Entity;
import monster.server.IAction;
import monster.service.battle.common.entity.HeroBattleEntity;
import monster.service.battle.common.entity.HeroInfoEntity;
import monster.service.battle.dependence.IMath;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.util.stream.Stream;

public class SaveJobTest extends AbstractTest {

    @ParameterizedTest
    @MethodSource("SummonProvider")
    void updateWinLooseStraight(int userId, int action) {
        List<ClanEntity> aClan = DBJPA.getList("clan", ClanEntity.class);
        for (ClanEntity clan : aClan) {
            List<WarClanHistoryEntity> history = DBJPA.getList("war_clan_history", Arrays.asList("clan_id", clan.getId()),
                    "order by id asc", WarClanHistoryEntity.class);
            if (history.size() > 0) {
                int count = 1, result = history.get(history.size() - 1).getResult();
                for (int i = history.size() - 2; i >= 0; i--) {
                    if (history.get(i).getResult() == result) count++;
                    else break;
                }
                System.out.println(clan.getId() + " " + result + " " + count);
                if (result == 2) {
                    DBJPA.update("update clan set win_straight=" + count + ",loose_straight=0 where id=" + clan.getId());
                } else {
                    DBJPA.update("update clan set win_straight=0,loose_straight=" + count + " where id=" + clan.getId());
                }
            }
        }
    }

    @ParameterizedTest
    @MethodSource("SummonProvider")
    void arenaSwap(int userId, int action) {
//        CfgArenaSwap.setupFinalRound();
//        CfgArenaSwap.processFinalRound();
    }

    public void calculateTower2Power() {
        for (int i = 1; i <= 300; i++) {
            ResTower2Entity tower = CfgOblivion.getTower2(i);
            HeroInfoEntity[] hero = tower.getAMonster();
            long power = Arrays.stream(hero).filter(Objects::nonNull).mapToLong(h -> IMath.getPower(h.point)).sum();
            DBJPA.update("dson_main.res_tower2", Arrays.asList("power", power), Arrays.asList("id", i));
        }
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