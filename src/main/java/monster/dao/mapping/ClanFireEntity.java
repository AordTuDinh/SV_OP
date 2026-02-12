package monster.dao.mapping;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonPrimitive;
import com.google.gson.reflect.TypeToken;
import grep.database.DBJPA;
import grep.database.DBJPA2;
import grep.helper.DateTime;
import grep.helper.GsonUtil;
import grep.helper.StringHelper;
import grep.log.Logs;
import lombok.Data;
import lombok.NoArgsConstructor;
import monster.config.penum.BattleType;
import monster.task.dbcache.MaterialCache;
import monster.config.CfgClanFire;
import monster.config.lang.Lang;
import monster.config.penum.EventType;
import monster.config.penum.MaterialType;
import monster.config.penum.TeamType;
import monster.controller.AHandler;
import monster.dao.UserDAO;
import monster.object.BattleTeam;
import monster.object.MyUser;
import monster.service.battle.common.config.HeroType;
import monster.service.battle.common.entity.HeroInfoEntity;
import monster.service.battle.dependence.BattleResultEntity;
import monster.service.battle.dependence.BattleUtil;
import monster.service.battle.dependence.IMath;
import monster.service.monitor.EventMonitor;
import monster.service.monitor.UserOnline;
import monster.service.resource.ResHero;
import monster.service.resource.ResMonster;
import monster.service.user.Actions;
import monster.service.user.Bonus;
import monster.service.user.UserTeam;
import monster.util.DBHelper;
import protocol.Pbmethod;

import javax.persistence.*;
import java.util.*;
import java.util.stream.Collectors;

@Entity
@Table(name = "clan_fire")
@Data
@NoArgsConstructor
public class ClanFireEntity implements java.io.Serializable {

    public static final int STATUS_SIGNED_UP = 1, STATUS_ATTACK = 2;

    @Id
    private int clanId;
    @Id
    private String eventId;
    private long power, totalDamage;
    private boolean sendLastBonus;
    private String dataMonster, dataDamage = "[]";

    public ClanFireEntity(int clanId, String eventId) {
        this.clanId = clanId;
        this.eventId = eventId;
        genNewHero();
    }

    private void genNewHero() {
        HeroInfoEntity[] tmpHero = CfgClanFire.getAMonster();
        this.power = Arrays.stream(tmpHero).filter(hero -> hero != null)
                .mapToLong(hero -> IMath.getPower(hero.point)).sum();
        this.dataMonster = new Gson().toJson(tmpHero);
    }

    @Transient
    Date dateStart;

    public Date getDateStart() {
        if (dateStart == null) {
            try {
                dateStart = DateTime.get_yyyyMMdd().parse(eventId);
            } catch (Exception ex) {
                Logs.error(ex);
            }
        }
        return dateStart;
    }

    public boolean isSignUp() {
        int numberDay = (int) DateTime.numberDayPassed(getDateStart());
        return numberDay < 2;
    }

    public long countdown() {
        long timePassed = (System.currentTimeMillis() - getDateStart().getTime()) / 1000;
        if (timePassed <= DateTime.DAY_SECOND * 2) return DateTime.DAY_SECOND * 2 - timePassed;
        return DateTime.DAY_SECOND * 5 - timePassed;
    }

    public long getTotalTime() {
        if (isSignUp()) return DateTime.DAY_SECOND * 2;
        return DateTime.DAY_SECOND * 3;
    }

    public boolean sendBonus(String clanName) {
        if (DBJPA.update("clan_fire", Arrays.asList("send_last_bonus", 1), Arrays.asList("clan_id", clanId, "event_id", eventId))) {
            sendLastBonus = true;

            Calendar ca = Calendar.getInstance();
            ca.setTime(getDateStart());
            ca.add(Calendar.DATE, -5);

            String lastEventId = DateTime.getDateyyyyMMdd(ca.getTime());
            ClanFireEntity lastFire = (ClanFireEntity) DBJPA.getUnique("clan_fire", ClanFireEntity.class, "clan_id", clanId, "event_id", lastEventId);
            if (lastFire != null) lastFire.sendLastBonus(clanName);
            return true;
        }

//        Calendar ca = Calendar.getInstance();
//        ca.setTime(getDateStart());
//        ca.add(Calendar.DATE, -5);
//
//        String lastEventId = DateTime.getDateyyyyMMdd(ca.getTime());
//        ClanFireEntity lastFire = (ClanFireEntity) DBJPA.getUnique("clan_fire", ClanFireEntity.class, "clan_id", clanId, "event_id", lastEventId);
//        if (lastFire == null) {
//            DBJPA.update("clan_fire", Arrays.asList("send_last_bonus", 1), Arrays.asList("clan_id", clanId, "event_id", eventId));
//            sendLastBonus = true;
//            return true;
//        } else if (DBJPA.update("clan_fire", Arrays.asList("send_last_bonus", 1), Arrays.asList("clan_id", clanId, "event_id", eventId))) {
//            sendLastBonus = true;
//            lastFire.sendLastBonus(clanName);
//            return true;
//        }
        return false;
    }

    public long[] getShardBonus() {
        int monsterId = getMonsterId();
        HeroType heroType = ResHero.getHero(ResMonster.getMonster(monsterId).getHeroLinkNew()).getHeroFaction();
        int shardId = 0, shardNumber = 25;
        switch (heroType) {
            case FACTION_ABYSS:
                shardId = MaterialType.HERO_SHARD_5ABYSS.id;
                break;
            case FACTION_FOREST:
                shardId = MaterialType.HERO_SHARD_5FOREST.id;
                break;
            case FACTION_FORTRESS:
                shardId = MaterialType.HERO_SHARD_5FORTRESS.id;
                break;
            case FACTION_SHADOW:
                shardId = MaterialType.HERO_SHARD_5SHADOW.id;
                break;
            case FACTION_DARK:
                shardNumber = 10;
                shardId = MaterialType.HERO_SHARD_5DARK.id;
                break;
            case FACTION_LIGHT:
                shardNumber = 10;
                shardId = MaterialType.HERO_SHARD_5LIGHT.id;
                break;
        }
        return new long[]{shardId, shardNumber};
    }

    private boolean sendLastBonus(String clanName) {
        long[] shardBonus = getShardBonus();
        String message = String.format(Lang.getTitle("content_clan_raid_last"), clanName);
        List<DamageEntity> aDamage = getADamage();
        List<UserEntity> aUser = new UserDAO().getListUser(aDamage.stream().map(DamageEntity::getUserId).collect(Collectors.toList()));
        if (aUser == null) return false; // Database error

        long totalDamage = aDamage.stream().mapToLong(ClanFireEntity.DamageEntity::getDamage).sum();
        long[] bonusRate = CfgClanFire.getBonusRate(totalDamage);

        List<String> aSql = new ArrayList<>();
        for (int i = 0; i < aDamage.size(); i++) {
            DamageEntity entity = aDamage.get(i);
            UserEntity user = aUser.stream().filter(tmp -> tmp.getId() == entity.userId).findFirst().orElse(null);
            if (user != null) {
                final int index = i + 1;
                if (user.getClan() == clanId) {
                    long guildBonus = CfgClanFire.config.guildCoin.get(i) * bonusRate[0] / 10;
                    if (guildBonus >= 30000) return true;
                    aSql.add(DBHelper.sqlMail(user.getId(), String.format(Lang.getTitle("title_boss_damage_top"), index),
                            message, String.format("[3,1,6,%s,3,2,%s,%s]", guildBonus, shardBonus[0], shardBonus[1])));
//                    aSql.add(DBHelper.sqlMail(user.getId(), "Phần thưởng top " + index + " sát thương Boss",
//                            message, String.format("[3,1,6,%s,3,2,%s,%s]", guildBonus, shardBonus[0], shardBonus[1])));
                } else {
                    aSql.add(DBHelper.sqlMail(user.getId(), String.format(Lang.getTitle("title_boss_damage_top"), index), Lang.getTitle("content_out_guild"), ""));
//                    aSql.add(DBHelper.sqlMail(user.getId(), "Phần thưởng top " + index + " sát thương Boss", "Không nhận được phần thưởng do đã rời Hạm Đội", ""));
                }
            }
        }
        if (dbSendBonus(aSql)) {
            return true;
        }
        return false;
    }

    public synchronized void attack(AHandler handler, MyUser mUser, UserClanEntity userClan, List<Long> heroIds, ClanEntity clan) {
        if (!isUserSignedUp(mUser.getUser().getId())) {
            handler.addErrResponse(handler.getLang(Lang.err_event_not_join));
            return;
        }
        int feeAtk = userClan.getFeeFire();
        int numberAtk = userClan.getNumberAtk();
        if (numberAtk == 0) {
            handler.addErrResponse(handler.getLang(Lang.err_number_attack));
            return;
        }
        if (mUser.getUser().getGem() < feeAtk) {
            handler.addErrResponse(handler.getLang(Lang.err_not_enough_gem));
            return;
        }

        BattleTeam myTeam = BattleTeam.getInstance(mUser, heroIds);
        UserMaterialEntity materialEntity = mUser.getResources().getMaterial(MaterialType.GUILD_COIN);
        if (materialEntity == null) {
            handler.addErrResponse();
            return;
        }

        HeroInfoEntity[] aMonster = getAMonster();
        BattleResultEntity battleResult = BattleUtil.battle(BattleType.CLAN_FIRE, myTeam.getAHero(), myTeam.getAPet(), aMonster, null);//BattleUtil.battle(myTeam, aMonster);

        int addGold = CfgClanFire.config.atkGold, guildExp = CfgClanFire.config.atkExp, guildCoin = CfgClanFire.config.atkCoin;
        long totalDamage = battleResult.getMode().totalDamageByTeam1;

        String strDataDamage = addDamage(mUser.getUser(), totalDamage);
        String strDataMonster = new Gson().toJson(aMonster);

        JsonArray arrFire = GsonUtil.parseJsonArray(userClan.getPrayFire());
        arrFire.set(1, new JsonPrimitive(arrFire.get(1).getAsInt() + 1));
        if (dbUpdateBattle(mUser, strDataMonster, strDataDamage, addGold, guildCoin, guildExp, feeAtk, arrFire.toString())) {
            MaterialCache.getInstance().addValue(materialEntity, guildCoin);
            userClan.setPrayFire(arrFire.toString());

            UserEntity user = mUser.getUser();
            user.addGold(addGold);
            user.addGem(-feeAtk);
            clan.addExp(guildExp);
//            materialEntity.add(guildCoin);

            dataMonster = strDataMonster;
            dataDamage = strDataDamage;

            cacheTopDamage();

            String title = Lang.getTitle("title_clan_fire");
            Pbmethod.PbListBattleResult.Builder builder = battleResult.toProto(mUser.getUser(), title);
            builder.addAllABonus(Arrays.asList((long) Bonus.BONUS_GOLD, user.getGold(), (long) addGold));
            if (feeAtk > 0) {
                builder.addAllABonus(Arrays.asList((long) Bonus.BONUS_GEM, user.getGem(), (long) -feeAtk));
                Actions.logGem(user, "clan_fire", -feeAtk);
            }
            builder.addAllABonus(Arrays.asList((long) Bonus.BONUS_MATERIAL, (long) MaterialType.TYPE_USED_ITEM, (long) materialEntity.materialId, (long) materialEntity.getNumber(), (long) guildCoin));
            builder.getInfoBuilder().addALong(user.getGold()).addALong(user.getGem()).addALong(materialEntity.getNumber()).addALong(clan.getLevel()).addALong(clan.getExp());
            handler.addResponse(builder.build());
            UserTeam.saveOrUpdateUserTeam(mUser.getUser(), TeamType.BOSS_CLAN, myTeam, battleResult.atkPower);
            Actions.logGold(user, "clan_fire", addGold);
            Actions.logMaterial(user, "clan_fire", materialEntity, guildCoin);
            EventMonitor.getInstance().addDropItem(user.getId(), EventType.BOSS_CLAN_ATTACK);
        } else {
            addDamage(mUser.getUser(), -totalDamage);
            handler.addErrResponse();
        }
    }

    private boolean isUserSignedUp(int userId) {
        return getADamage().stream().filter(damageEntity -> damageEntity.getUserId() == userId).findFirst().orElse(null) != null;
    }

    public int getMonsterId() {
        HeroInfoEntity[] aMonster = getAMonster();
        for (HeroInfoEntity monster : aMonster) {
            if (monster != null) return monster.id;
        }
        return 0;
    }

    private String addDamage(UserEntity user, long damage) {
        List<DamageEntity> aDamage = getADamage();
        DamageEntity damageEntity = aDamage.stream().filter(entity -> entity.userId == user.getId()).findFirst().orElse(null);
        if (damageEntity != null) damageEntity.damage += damage;
        else aDamage.add(new DamageEntity(user, damage));
        return new Gson().toJson(aDamage);
    }

    public boolean signUp(UserEntity user) {
        String strData = addDamage(user, 0);
        if (DBJPA.update("clan_fire", Arrays.asList("data_damage", strData), Arrays.asList("clan_id", clanId, "event_id", eventId))) {
            dataDamage = strData;
            return true;
        }
        return false;
    }

    private void cacheTopDamage() {
        List<DamageEntity> aDamage = getADamage();
        aDamage.sort(Comparator.comparingLong(DamageEntity::getDamage).reversed());
        Pbmethod.PbListUser.Builder builder = Pbmethod.PbListUser.newBuilder();
        for (int i = aDamage.size() - 1; i >= 0; i--) {
            UserEntity user = UserOnline.getDbUser(aDamage.get(i).userId);
            if (user != null) builder.addAUser(protoDamage(user, aDamage.get(i).damage));
        }
        topDamage = builder.build();
    }

    //region init
    @Transient
    HeroInfoEntity[] aMonster;
    @Transient
    Pbmethod.PbListUser topDamage;
    @Transient
    List<DamageEntity> aDamage;

    public List<DamageEntity> getADamage() {
        synchronized (this) {
            if (aDamage == null) {
                if (StringHelper.isEmpty(dataDamage)) aDamage = new ArrayList<>();
                else aDamage = new Gson().fromJson(dataDamage, new TypeToken<ArrayList<DamageEntity>>() {
                }.getType());
                cacheTopDamage();
            }
//            if (aDamage != null && !aDamage.isEmpty()) {
//                for (int i = aDamage.size() - 1; i >= 0; i--) {
//                    if (aDamage.get(i).getDamage() == 0) aDamage.remove(i);
//                }
//            }
        }
        return aDamage;
    }

    public Pbmethod.PbListUser getTopDamage() {
        if (topDamage == null) cacheTopDamage();
        return topDamage;
    }

    private HeroInfoEntity[] getAMonster() {
        if (aMonster == null) {
            aMonster = new Gson().fromJson(dataMonster, HeroInfoEntity[].class);
        }
        return aMonster;
    }
    //endregion

    //region proto
    private Pbmethod.PbUser.Builder protoDamage(UserEntity user, long damage) {
        Pbmethod.PbUser.Builder builder = Pbmethod.PbUser.newBuilder();
        builder.setId(user.getId());
        builder.setName(user.getName());
        builder.setLevel(user.getLevel());
        builder.addAvatar(user.getAvatarType()).addAvatar(user.getAvatar());
        builder.setInfo(Pbmethod.CommonVector.newBuilder().addALong(damage).build());
        return builder;
    }
    //endregion

    //region Database
    private boolean dbSendBonus(List<String> sql) {
        EntityManager session = null;
        try {
            session = DBJPA2.getEntityManager();
            session.getTransaction().begin();
            for (String value : sql) {
                session.createNativeQuery(value).executeUpdate();
            }
            session.getTransaction().commit();
            return true;
        } catch (Exception ex) {
            Logs.error(ex);
            Logs.error(new Gson().toJson(sql));
        } finally {
            DBJPA2.closeSession(session);
        }
        return false;
    }

    private boolean dbUpdateBattle(MyUser mUser, String strDataMonster, String strDamage, int addGold, int addGuildCoin, int addGuildExp, int addGem, String prayFire) {
        int userId = mUser.getUser().getId();
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            session.createNativeQuery("update clan set exp=exp+" + addGuildExp + " where id=" + clanId).executeUpdate();
//            session.createNativeQuery(DBHelper.sqlUpdateMaterial(userId, MaterialType.GUILD_COIN, addGuildCoin)).executeUpdate();
            if (addGem == 0)
                session.createNativeQuery("update user set gold=gold+" + addGold + " where id=" + userId).executeUpdate();
            else
                session.createNativeQuery("update user set gold=gold+" + addGold + ", gem=gem-" + addGem + " where id=" + userId).executeUpdate();
            session.createNativeQuery("update user_clan set pray_fire='" + prayFire + "' where user_id=" + userId).executeUpdate();

            String sql = "update clan_fire set data_monster=:dataMonster, data_damage=:dataDamage where clan_id=" + clanId + " and event_id='" + eventId + "'";
            Query query = session.createNativeQuery(sql);
            query.setParameter("dataMonster", strDataMonster);
            query.setParameter("dataDamage", strDamage);
            query.executeUpdate();

            session.getTransaction().commit();
            return true;
        } catch (Exception ex) {
            ex.printStackTrace();
            Logs.error(ex);
        } finally {
            DBJPA.closeSession(session);
        }
        return false;
    }

    //endregion

    @Data
    public class DamageEntity {
        int userId, avatar, avatarType;
        long damage;
        String name;

        public DamageEntity(UserEntity user, long damage) {
            this.userId = user.getId();
            this.name = user.getName();
            this.avatar = user.getAvatar();
            this.avatarType = user.getAvatarType();
            this.damage = damage;
        }

        public String strUserId() {
            return String.valueOf(userId);
        }

        public Pbmethod.PbUser.Builder toProto() {
            Pbmethod.PbUser.Builder builder = Pbmethod.PbUser.newBuilder();
            builder.setId(userId).addAvatar(avatarType).addAvatar(avatar);
            builder.setName(name);
            builder.getInfoBuilder().addALong(damage);
            return builder;
        }

    }
}
