package monster.controller;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import grep.database.DBJPA;
import grep.helper.GsonUtil;
import grep.log.Logs;
import grep.log.slib_Logger;
import monster.config.CfgBuffTeam;
import monster.config.CfgClanSkill;
import monster.config.CfgClanSkill2;
import monster.config.CfgOblivion;
import monster.config.lang.Lang;
import monster.config.lang.LangVi;
import monster.controller.logic.AlbumServiceKt;
import monster.dao.mapping.*;
import monster.protocol.CommonProto;
import monster.server.IAction;
import monster.service.battle.common.config.HeroType;
import monster.service.battle.common.entity.HeroBattleEntity;
import monster.service.battle.common.entity.HeroInfoEntity;
import monster.service.battle.dependence.IMath;
import monster.service.resource.ResHero;
import monster.service.user.Actions;
import monster.service.user.Bonus;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.slf4j.Logger;

import javax.persistence.EntityManager;
import javax.persistence.Query;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.util.stream.Stream;

public class SummonCircleHandlerTest extends AbstractTest {

    static Logger logger = slib_Logger.root();

    List<UserDataEntity> data;

    @ParameterizedTest
    @MethodSource("SummonProvider")
    void summon(int userId, int action) {
        List<Integer> aId = Arrays.asList(1832018, 1854958, 1911091, 1917558, 1945441, 2003206, 2006770, 2032342, 2044360, 2046460, 2047638, 2112409, 2414309, 2448989, 2459463, 2489282, 2599137, 2735157, 2759346, 2792128, 2813698, 2903501, 2905629, 2932617, 2948239, 2994391, 3015341, 3033105, 3033910, 3043511, 3078859, 3082669, 3098543, 3113918, 3114013, 3117429, 3120233, 3132380, 3154992, 3160643, 3161906, 3177531, 3178475, 3184273, 3185959, 3208225, 3215015, 3232616, 3234946, 3267363, 3274427, 3313073, 3317813, 3326537, 3335837, 3340618, 3355551, 3357503, 3368150, 3384721, 3388599, 3419742, 3434652, 3448102, 3460125, 3465792, 3475278, 3489714, 3516308, 3519579, 3521833, 3573676, 3586234, 3594714, 3600278, 3603003, 3612751, 3613152, 3667440, 3676855, 3677005, 3677137, 3700939, 3704545, 3743387, 3743626, 3754368, 3767080, 3773138, 3781789, 3788725, 3796319, 3802249, 3812416, 3813789, 3873604, 3878786, 3881446, 3955637, 3972808, 4173403, 4178027, 4186223, 4213010, 4223453, 4246522, 4266306, 4289603, 4313314, 4320243, 4322807, 4324590, 4335840, 4346774, 4356211, 4373760, 4383721, 4390929, 4404260, 4439404, 4454565, 4479783, 4483349, 4539908, 4546955, 4550642, 4554841, 4581081, 4598915, 4599933, 4614363, 4629171, 4629425, 4639500, 4641659, 4664811, 4683967, 4690403, 4692886, 4695229, 4716502, 4758163, 4778905, 4781466, 4787695, 4788340, 4789561, 4792290, 4794284, 4796653, 4806931, 4827147, 4857847, 4858664, 4861270, 4898324, 4901190, 4930158, 4945008, 4955736, 4958154, 4965579, 4974159, 4976748, 4983268, 4984955, 4990495, 4999093, 5008036, 5024075, 5027811, 5029066, 5035661, 5035699, 5041598, 5058499, 5061974, 5082684, 5095729, 5096775, 5112502, 5114312, 5134521, 5140130, 5145790, 5159018, 5172007, 5177695, 5182528, 5184148, 5185595, 5191310, 5197200, 5203164, 5204513, 5213083, 5214549, 5216616, 5224475, 5226997, 5227961, 5228183, 5230279, 5236775, 5237762, 5238729, 5243123, 5243297, 5249187, 5253147, 5258522, 5260428, 5264892, 5273287, 5279571, 5286735, 5288260, 5289361, 5295469, 5299749, 5306644, 5317373, 5322730, 5325140, 5325818, 5328602, 5334026, 5337754, 5338574, 5339377, 5339944, 5349966, 5350018, 5351042, 5356844, 5362042, 5364865, 5367569, 5375762, 5379754, 5382076, 5386894, 5387594, 5394083, 5404161, 5405491, 5405872, 5406034, 5414692, 5414811, 5415122, 5416673, 5425672, 5427121, 5430614, 5437613, 5441300, 5457689, 5460686, 5462337, 5468927, 5471613, 5474744, 5476002, 5477633, 5486447, 5488450, 5495242, 5496708, 5501888, 5504251, 5514799, 5517630, 5518991, 5529112, 5534258, 5534826, 5536366, 5536467, 5538755, 5542153, 5544757, 5548410, 5549083, 5550739, 5558420, 5561074, 5562163, 5563164, 5563416, 5566592, 5569252, 5569536, 5573651, 5583419, 5585829, 5586001, 5588293, 5589507, 5591500, 5593967, 5595594, 5598123, 5599585, 5609506, 5611363, 5614644, 5616659, 5622164, 5622728, 5624971, 5625297, 5625761, 5626363, 5628033, 5628258, 5642219, 5642918, 5643409, 5647199, 5648763, 5656547, 5657929, 5664927, 5671914, 5672388, 5693207, 5702938, 5704482, 5709380, 5711276, 5713726, 5715592, 5715635, 5717242, 5721089, 5722324, 5724438, 5724871, 5727069, 5743873, 5746820, 5748673, 5751464, 5754041, 5759520, 5765478, 5765585, 5768198, 5769981, 5774165, 5789326, 5790592, 5790855, 5792174, 5805403, 5806300, 5807285, 5816443, 5820997, 5823921, 5824098, 5835616, 5838019, 5841623, 5845701, 5850342, 5854296, 5855331, 5856964, 5862064, 5863285, 5864923, 5866389, 5868104, 5881538, 5881570, 5886458, 5887771, 5887819, 5890528, 5892465, 5893701, 5896249, 5896830, 5901015, 5911696, 5913419, 5919605, 5920431, 5922798, 5992490, 5996715, 6003542, 6009811, 6022716, 6028352, 6031659, 6035627, 6050025, 6072724, 6082030, 6084140, 6090990, 6105061, 6106674, 6112699, 6113566, 6116378, 6127134, 6132556, 6134741, 6137918, 6143016, 6151611, 6165714, 6168907, 6173450, 6173744, 6186305, 6188119, 6190822, 6192220, 6206056, 6214054, 6224844, 6257006, 6266608, 6269647, 6291705, 6292383, 6292791, 6298978, 6300751, 6308865, 6313186, 6318414, 6320266, 6330650, 6337514, 6338377, 6340086, 6340580, 6341206, 6347703, 6348954, 6359896, 6369676, 6375561, 6376959, 6380506, 6389929, 6395628, 6402408, 6416607, 6432855, 6436854, 6441083, 6458119, 6461858, 6471858, 6473461, 6495843, 6498291, 6503124, 6513152, 6515448, 6522218, 6528015, 6567508, 6570740, 6579301, 6580497, 6586807, 6586871, 6591383, 6597857, 6598968, 6612397, 6622711, 6630763, 6662786, 6664550, 6666384, 6670348, 6671051, 6679223, 6686134, 6690139, 6721098, 6745956, 6746472);
        for (Integer userId1 : aId) {
            UserClanEntity userClan = (UserClanEntity) DBJPA.getUnique("user_clan", UserClanEntity.class, "user_id", userId1);
            List<Long> aLong = new ArrayList<>();
            for (int i = 0; i < 5; i++) {
                int classIndex = i;
                // TODO tinh fee reset
                JsonArray arrSkills1 = GsonUtil.parseJsonArray(userClan.getSkills());
                List<Long> aLong1 = CfgClanSkill.calculateReturnResource(arrSkills1.get(classIndex).getAsJsonArray());
                if (aLong1 == null) {
                    System.out.println("------------- error 1");
                    return;
                }

                JsonArray arrSkills2 = GsonUtil.parseJsonArray(userClan.getSkills2());
                List<Long> aLong2 = CfgClanSkill2.calculateReturnResource(arrSkills2.get(classIndex).getAsJsonArray());
                if (aLong2 == null) {
                    System.out.println("------------- error 2");
                    return;
                }
                List<Long> aLongx = Bonus.merge(aLong1, aLong2);
                aLong = Bonus.merge(aLong, aLongx);
            }
            System.out.println(aLong); // [1, 184890, 3, 1, 6, 373]
            if (dbResetSkill(userId1, "[[0,0,0,0,0,0,0,0],[1,0,0,0,0,0,0,0],[0,0,0,0,0,0,0,0],[0,0,0,0,0,0,0,0],[0,0,0,0,0,0,0,0]]", "[[8,0,0,0,0,0,0,0],[1,0,0,0,0,0,0,0],[0,0,0,0,0,0,0,0],[0,0,0,0,0,0,0,0],[0,0,0,0,0,0,0,0]]", 0)) {
                long gold = aLong.get(1);
                long guildCoin = aLong.get(5);
                System.out.println(String.format("update dson.user set gold=gold+%s where id=%s;", gold, userId1));
                System.out.println(String.format("update dson.user_material set number=number+%s where user_id=%s and type_id=1 and material_id=6;", guildCoin, userId1));
            } else {
                System.out.println("fail");
            }
        }
//        userId = 344888;
////        initUser(userId);
////        mUser.setLang(Lang.instance(Lang.LOCALE_VI));
//
//        UserClanEntity userClan = (UserClanEntity) DBJPA.getUnique("user_clan", UserClanEntity.class, "user_id", userId);
//        List<Long> aLong = new ArrayList<>();
//        for (int i = 0; i < 5; i++) {
//            int classIndex = i;
//            // TODO tinh fee reset
//            JsonArray arrSkills1 = GsonUtil.parseJsonArray(userClan.getSkills());
//            List<Long> aLong1 = CfgClanSkill.calculateReturnResource(arrSkills1.get(classIndex).getAsJsonArray());
//            if (aLong1 == null) {
//                System.out.println("------------- error 1");
//                return;
//            }
//
//            JsonArray arrSkills2 = GsonUtil.parseJsonArray(userClan.getSkills2());
//            List<Long> aLong2 = CfgClanSkill2.calculateReturnResource(arrSkills2.get(classIndex).getAsJsonArray());
//            if (aLong2 == null) {
//                System.out.println("------------- error 2");
//                return;
//            }
//            List<Long> aLongx = Bonus.merge(aLong1, aLong2);
//            aLong = Bonus.merge(aLong, aLongx);
//        }
//        System.out.println(aLong); // [1, 184890, 3, 1, 6, 373]
//        if (dbResetSkill(userId, "[[0,0,0,0,0,0,0,0],[1,0,0,0,0,0,0,0],[0,0,0,0,0,0,0,0],[0,0,0,0,0,0,0,0],[0,0,0,0,0,0,0,0]]", "[[8,0,0,0,0,0,0,0],[1,0,0,0,0,0,0,0],[0,0,0,0,0,0,0,0],[0,0,0,0,0,0,0,0],[0,0,0,0,0,0,0,0]]", 0)) {
//            long gold = aLong.get(1);
//            long guildCoin = aLong.get(5);
//            System.out.println(String.format("update dson.user set gold=gold+%s where id=%s;", gold, userId));
//            System.out.println(String.format("update dson.user_material set number=number+%s where user_id=%s and type_id=1 and material_id=6;", guildCoin, userId));
//        } else {
//            System.out.println("fail");
//        }
//        arrSkills1.set(classIndex, GsonUtil.parseJsonArray("[0,0,0,0,0,0,0,0]"));
//        arrSkills2.set(classIndex, GsonUtil.parseJsonArray("[0,0,0,0,0,0,0,0]"));
//        if (dbResetSkill(arrSkills1.toString(), arrSkills2.toString(), -feeGem, arr.toString())) {
//            userClan.setSkills(arrSkills1.toString());
//            userClan.setSkills2(arrSkills2.toString());
//            userClan.setSkillsReset(arr.toString());
//
//            HeroType heroClass = CfgClanSkill.mIndexToClass.get(classIndex);
//            mUser.getResources().heroes.stream()
//                    .filter(hero -> ResHero.getHero(hero.getHeroId()).getHeroClass() == heroClass)
//                    .forEach(hero -> hero.calculatePointHero(mUser));
//        }
    }

    boolean dbResetSkill(int userId, String skill1Data, String skill2Data, int gemRequired) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();

            Query query = session.createNativeQuery("update user_clan set skills=:skill, skills2=:skill2 where user_id=" + userId);
            query.setParameter("skill", skill1Data);
            query.setParameter("skill2", skill2Data);
            query.executeUpdate();

            session.getTransaction().commit();
            return true;
        } catch (Exception ex) {
            Logs.error(ex);
        } finally {
            DBJPA.closeSession(session);
        }
        return false;
    }

    public synchronized UserDataEntity pop() {
        if (data != null && !data.isEmpty()) {
            UserDataEntity d = data.get(0);
            data.remove(0);
            if (data.size() % 1000 == 0) System.out.println(data.size());
            return d;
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