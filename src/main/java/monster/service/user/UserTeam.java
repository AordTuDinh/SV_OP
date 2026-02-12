package monster.service.user;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.google.gson.Gson;
import grep.database.DBJPA;
import monster.config.penum.TeamType;
import monster.dao.mapping.UserEntity;
import monster.dao.mapping.UserTeamEntity;
import monster.object.BattleTeam;
import monster.service.battle.common.entity.HeroInfoEntity;
import monster.service.battle.dependence.IMath;
import net.sf.json.JSONArray;
import net.sf.json.JSONObject;

import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

public class UserTeam {

    //region USER TEAM
    static LoadingCache<String, UserTeamEntity> cache = CacheBuilder.newBuilder().maximumSize(10000).expireAfterAccess(10, TimeUnit.MINUTES).build(new CacheLoader<String, UserTeamEntity>() {
        @Override
        public UserTeamEntity load(String k) throws Exception {
            String[] keys = k.split("_");
            return (UserTeamEntity) DBJPA.getUnique("user_team", UserTeamEntity.class, "user_id", keys[0], "team_id", keys[1]);
        }
    });

    public static BattleTeam getBattleTeam(int userId, TeamType teamType) {
        try {
            UserTeamEntity userTeam = cache.get(getKey(userId, teamType.value));
            if (userTeam != null) return new Gson().fromJson(userTeam.getData(), BattleTeam.class);
        } catch (Exception ex) {
        }
        return null;
    }

    public static UserTeamEntity getTeam(int userId, TeamType teamType) {
        try {
            return cache.get(getKey(userId, teamType.value));
        } catch (Exception ex) {
        }
        return null;
    }

    public static void saveOrUpdateUserTeam(UserEntity user, TeamType teamType, BattleTeam team, long realPower) {
        if (teamType.save) {
            HeroInfoEntity[] aHero = team.getAHero();
            UserTeamEntity uTeam = new UserTeamEntity(user.getId(), teamType.value, user.getServer());
            JSONArray arr = new JSONArray();
            for (HeroInfoEntity hero : aHero) {
                JSONObject obj = new JSONObject();
                if (hero != null) {
                    obj.put("id", hero.heroId);
                    obj.put("level", hero.level);
                    obj.put("star", hero.star);
                }
                arr.add(obj);
            }
            uTeam.setInfo(arr.toString());

            long power = Stream.of(aHero).filter(hero -> hero != null).mapToLong(hero -> IMath.getPower(hero.point)).sum();
            uTeam.setPower((int) power);
            uTeam.setData(new Gson().toJson(team));
            DBJPA.saveOrUpdate(uTeam);

            cache.put(getKey(uTeam.getUserId(), uTeam.getTeamId()), uTeam);

            if (teamType == TeamType.ARENA_CRYSTAL_ATK) {
                if (realPower > user.getRealPower()) {
                    DBJPA.rawSQL(String.format("update user set real_power=if(real_power<%s,%s,real_power) where id=%s", realPower, realPower, user.getId()));
                    user.setRealPower(realPower);
                }
                power = Stream.of(team.getAHero()).filter(hero -> hero != null).mapToLong(hero -> IMath.getPower(hero.point)).sum();
                if (power > user.getPower()) {
                    DBJPA.rawSQL(String.format("update user set power=if(power<%s,%s,power) where id=%s", power, power, user.getId()));
                    user.setPower(power);
                }
            } else if (teamType == TeamType.ARENA_SWAP_DEF) {

            }
        }
    }

    static String getKey(int userId, int teamId) {
        return String.format("%s_%s", userId, teamId);
    }

    public static long getSize() {
        return cache.size();
    }

    public static BattleTeam getFakeOneTeam() {
        String data = "{\"aHero\":[{\"id\":2080885,\"heroId\":89,\"position\":0,\"level\":1,\"star\":5,\"tier\":0,\"levelCalculate\":1,\"eSkills\":[],\"point\":{\"startHp\":-1,\"percentHp\":-1,\"maxHp\":-1,\"startHpPercent\":-1.0,\"values\":[113,63,861,206,0,0,0,0,0,0,0,0,0,0,113,63,861,206,100,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0]},\"addPercent\":[1.0,1.0,1.0,1.0],\"isBoss\":false},null,null,null,null,null],\"aPet\":[null]}";
        return new Gson().fromJson(data, BattleTeam.class);
    }

    public static BattleTeam getFakeThreeTeam() {
        String data = "{\"aHero\":[{\"id\":2080885,\"heroId\":89,\"position\":0,\"level\":1,\"star\":5,\"tier\":0,\"levelCalculate\":1,\"eSkills\":[],\"point\":{\"startHp\":-1,\"percentHp\":-1,\"maxHp\":-1,\"startHpPercent\":-1,\"values\":[113,63,861,206,0,0,0,0,0,0,0,0,0,0,113,63,861,206,100,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0]},\"addPercent\":[1,1,1,1],\"isBoss\":false},null,null,null,null,null,{\"id\":2080885,\"heroId\":89,\"position\":0,\"level\":1,\"star\":5,\"tier\":0,\"levelCalculate\":1,\"eSkills\":[],\"point\":{\"startHp\":-1,\"percentHp\":-1,\"maxHp\":-1,\"startHpPercent\":-1,\"values\":[113,63,861,206,0,0,0,0,0,0,0,0,0,0,113,63,861,206,100,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0]},\"addPercent\":[1,1,1,1],\"isBoss\":false},null,null,null,null,null,{\"id\":2080885,\"heroId\":89,\"position\":0,\"level\":1,\"star\":5,\"tier\":0,\"levelCalculate\":1,\"eSkills\":[],\"point\":{\"startHp\":-1,\"percentHp\":-1,\"maxHp\":-1,\"startHpPercent\":-1,\"values\":[113,63,861,206,0,0,0,0,0,0,0,0,0,0,113,63,861,206,100,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0]},\"addPercent\":[1,1,1,1],\"isBoss\":false},null,null,null,null,null],\"aPet\":[null,null,null]}";
        return new Gson().fromJson(data, BattleTeam.class);
    }

    public static void main(String[] args) {
        System.out.println(getFakeOneTeam().getAHero().length);
        for (HeroInfoEntity aHero : getFakeOneTeam().getAHero()) {
            System.out.println(new Gson().toJson(aHero));
            if (aHero != null) {
                System.out.println(aHero.point.getValues().length);
            }
        }
    }
    //endregion
}
