package monster.dao.mapping;

import com.google.gson.Gson;
import grep.database.DBJPA;
import grep.helper.*;
import grep.log.Logs;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import monster.config.CfgBossServer;
import monster.config.CfgHeroExpert;
import monster.config.lang.Lang;
import monster.config.penum.BattleType;
import monster.config.penum.EventType;
import monster.config.penum.MonsterType;
import monster.controller.AHandler;
import monster.dao.mapping.main.ResBossServerEntity;
import monster.dao.mapping.main.ResHeroEntity;
import monster.dao.mapping.main.ResMonsterEntity;
import monster.object.BattleTeam;
import monster.object.MyUser;
import monster.object.RankController;
import monster.protocol.pbentity.PbJDamage;
import monster.protocol.pbentity.PbJListDamage;
import monster.protocol.pbentity.PbJVector;
import monster.server.Constans;
import monster.service.battle.common.entity.HeroBattleEntity;
import monster.service.battle.common.entity.HeroInfoEntity;
import monster.service.battle.dependence.BattleConfig;
import monster.service.battle.dependence.BattleResultEntity;
import monster.service.battle.dependence.BattleUtil;
import monster.service.battle.dependence.Point;
import monster.service.monitor.EventMonitor;
import monster.service.monitor.UserOnline;
import monster.service.resource.ResHero;
import monster.service.resource.ResMonster;
import monster.service.user.Actions;
import monster.service.user.Bonus;
import protocol.Pbmethod;

import javax.persistence.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

@Entity
@Table(name = "boss_server")
@Data
@NoArgsConstructor
public class BossServerEntity implements java.io.Serializable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    int id;
    int serverId; //
    String bosses; // id của res_boss
    String percentHp; // % máu của các boss
    Date startTime; // thời gian hồi sinh boss
    String timeScale; //
    String dataBosses;
    String beAttacked;
    int selfDie;
    Date lastAttack;
    String selfDieDetail;
    String heroSummoned;
    Date lastTimeSummoned;

    @Transient
    List<ResBossServerEntity> randBosses = null;
    @Transient
    List<protocol.Pbmethod.PbListUser> topDamage = new ArrayList<>();
    @Transient
    Map<Integer, PbJListDamage> jTopDamage = new HashMap<>();
    @Transient
    BossInfo[] aBossInfo;
    @Transient
    List<Integer> newRandomHero = new ArrayList<>();

    public BossServerEntity(int serverId) {
        this.serverId = serverId;
//        randBosses = dbGetRandomBosses(); //Random boss
        randBosses = dbGetBosses(); // Không random
        List<Integer> bossIds = new ArrayList<>();
        for (int i = 0; i < CfgBossServer.config.getNumberBoss(); i++) {
            bossIds.add(randBosses.get(i).getId());
        }
        this.bosses = bossIds.toString();
        this.percentHp = CfgBossServer.str100;
        this.timeScale = CfgBossServer.str100;
        this.startTime = new Date();
        this.lastAttack = new Date();
        this.heroSummoned = CfgBossServer.getDefaultHeroSummoned();
        aBossInfo = new BossInfo[CfgBossServer.config.getNumberBoss()];
        List<Integer> aNewHeroKey = getNewRandomHero();
        genNewHero(aNewHeroKey);
        this.beAttacked = CfgBossServer.str0;
        this.selfDieDetail = CfgBossServer.str1;
        this.selfDie = 0;
        this.lastTimeSummoned = new Date();
    }

//    public static void main(String[] args) {
//        BossServerEntity aBoss = new BossServerEntity(1);
//        System.out.println(aBoss.fullHp);
//    }

    public void attack(AHandler handler, UserBossServerEntity uBoss, List<protocol.Pbmethod.CommonVector> aCommon, String[] args, BossServerStatisticEntity statistic) {
        //Declare
        List<Long> heroIds = new ArrayList<>();
        int bossIndex = Integer.parseInt(args[4]);
        for (int i = 5; i < args.length; i++) {
            heroIds.add(Long.parseLong(args[i]));
        }

        if (bossIndex >= CfgBossServer.config.getNumberBoss()) {
            handler.addErrResponse();
            return;
        }

        //region Cũ
//        //Check hp boss
//        if (getPercentHp(bossIndex) == 0) {
//            handler.addErrResponse(handler.getLang(Lang.boss_was_killed));
//
//            return;
//        }
        //endregion

        MyUser mUser = handler.getMUser();

        //Check team
        if (heroIds.size() != BattleConfig.TEAM_INPUT) {
            handler.addErrResponse(handler.getLang(Lang.err_params));
            return;
        }

        //Check number turn
        if (uBoss.getNumberTurn() <= 0) {
            handler.addErrResponse(handler.getLang(Lang.err_number_attack));
            return;
        }

        //Check time
        if ((new Date().getTime() - uBoss.getLastTime().getTime()) / 1000 < 5) {
            handler.addErrResponse(handler.getLang(Lang.boss_server_wait_attack));
            return;
        }

        BattleTeam myTeam = BattleTeam.getInstance(mUser, heroIds);

        //region Cũ
//        Check hero đã đánh boss r (có tính pet)
        if (!isOK(uBoss, heroIds)) {
            handler.addErrResponse(handler.getLang(Lang.boss_server_hero_attacked));
            return;
        }
        //endregion

        //Check level của mỗi hero
        for (int i = 0; i < myTeam.getAHero().length; i++) {
            if (myTeam.getAHero()[i] == null) continue;

            if (myTeam.getAHero()[i].level < CfgBossServer.config.getLevelRequireHero()) {
                handler.addErrResponse(String.format(handler.getLang(Lang.boss_server_level_require_hero), CfgBossServer.config.getLevelRequireHero()));
                return;
            }
        }

        HeroInfoEntity[] aMonster = getABossInfo()[bossIndex].infoHeroes;
        BattleResultEntity battleResult = BattleUtil.battle(BattleType.BOSS_SERVER, myTeam.getAHero(), myTeam.getAPet(), aMonster, null); //BattleUtil.battle(myTeam, aMonster);

        long damage = battleResult.getMode().totalDamageByTeam1; // Lấy ra damage

        Date newCreateTime = startTime;
        int addScale = 0;
//        boolean isAllDead = isAllDead(bossIndex, battleResult);
        boolean isAllDead = !isStarted();
        boolean isDead = battleResult.getMode().getPercentDie(false) == 100;
        String newSelfDieDetail = selfDieDetail;

        //region Cũ
//        //Create time mới + time scale nếu cả 5 boss đã chết
//        if (isAllDead) {
////            newCreateTime.setTime(DateTime.getNextMSFromMin(3));
//            newCreateTime.setTime(DateTime.getNextMSHour(CfgBossServer.config.getNumberHourClose()));
////            newCreateTime.setTime(DateTime.getNextMSFromMin(2));
//
//        }

//        if (isDead) {
////            addScale = getList("beAttacked").get(bossIndex) > CfgBossServer.config.getNumAttackedToScale() ? 0 : 10;
//            newSelfDieDetail = getNewSelfDieDetail(bossIndex);
//        }
        //endregion

        String newDataBosses = newDataBosses(bossIndex, battleResult.getMode().getDefTeam());
        String newHpPercent = newHpPercent(bossIndex, battleResult.getMode().getDefTeam());
        String newTimeScale = getNewTimeScale(bossIndex, getScale(bossIndex) + addScale);
        String newBeAttacked = getNewBeAttacked(bossIndex);
//        String newHeroAttacked = uBoss.getNewHeroAttacked(heroIds);
        String newHeroAttacked = "";
        int newNumberTurnFree = Math.max(uBoss.numberTurnFree - 1, 0);

        //Update db

        if (!dbUpdateBattle(handler, uBoss, bosses, newHpPercent, newDataBosses, newCreateTime, newTimeScale,
                uBoss.getNumberTurn() - 1, newNumberTurnFree, damage, bossIndex, isAllDead, newHeroAttacked, newBeAttacked, newSelfDieDetail)) {
            handler.addErrResponse();
            return;
        }
        // Update cache
        this.percentHp = newHpPercent;
        this.dataBosses = newDataBosses;
        this.aBossInfo = new Gson().fromJson(newDataBosses, BossInfo[].class);
        this.beAttacked = newBeAttacked;
        this.timeScale = newTimeScale;
        this.startTime = newCreateTime; // set time hoi sinh
        this.lastAttack = new Date();
        this.selfDieDetail = newSelfDieDetail;

        uBoss.setNumberTurn(uBoss.getNumberTurn() - 1); // Giảm lượt đánh
        uBoss.setNumberTurnFree(newNumberTurnFree); // Giảm lượt đánh
        uBoss.setDamageAndRank(this, bossIndex, damage); // Update damage và rank
        cacheTopDamage(true, bossIndex); //cach lại rankcontroller
        uBoss.setLastTime(new Date()); // Update last time đánh boss
        uBoss.setHeroesAttacked(newHeroAttacked); // 1 tướng chỉ được đánh 1 lần


//        SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

//        if (!statistic.userAttacked.contains(uBoss.userId)) {
//
//            if (DBJPA.update("boss_server_statistic", Arrays.asList("number_user_attack", statistic.numberUserAttack + 1, "total_power", statistic.totalPower + mUser.getUser().getPower()),
//                    Arrays.asList("server_id", serverId, "date_statistic", DateTime.getStartOfDay(new Date())))) {
//                statistic.numberUserAttack++;
//                statistic.userAttacked.add(uBoss.userId);
//                statistic.totalPower += mUser.getUser().getPower();
//            }
//        }

//        if (isAllDead) {
//            String key = "boss_server";
//            if (!updateUBoss("update user_boss_server set last_season_receive = '" + CfgBossServer.str0 + "' where server_id = " + serverId,
//                    String.format("SET @%s=0", key),
//                    String.format("UPDATE user_boss_server SET last_rank1 = @%s\\:=(@%s +1) where total_damage1 > 0 and server_id =" + serverId + " ORDER BY total_damage1 DESC limit " + CfgBossServer.config.getNumberTop(), key, key),
//                    String.format("SET @%s=0", key),
//                    String.format("UPDATE user_boss_server SET last_rank2 = @%s\\:=(@%s +1) where total_damage2 > 0 and server_id =" + serverId + " ORDER BY total_damage2 DESC limit " + CfgBossServer.config.getNumberTop(), key, key),
//                    String.format("SET @%s=0", key),
//                    String.format("UPDATE user_boss_server SET last_rank3 = @%s\\:=(@%s +1) where total_damage3 > 0 and server_id =" + serverId + " ORDER BY total_damage3 DESC limit " + CfgBossServer.config.getNumberTop(), key, key),
//                    String.format("SET @%s=0", key),
//                    String.format("UPDATE user_boss_server SET last_rank4 = @%s\\:=(@%s +1) where total_damage4 > 0 and server_id =" + serverId + " ORDER BY total_damage4 DESC limit " + CfgBossServer.config.getNumberTop(), key, key),
//                    String.format("SET @%s=0", key),
//                    String.format("UPDATE user_boss_server SET last_rank5 = @%s\\:=(@%s +1) where total_damage5 > 0 and server_id =" + serverId + " ORDER BY total_damage5 DESC limit " + CfgBossServer.config.getNumberTop(), key, key))) {
//                handler.addErrResponse();
//                return;
//            }
//            CfgBossServer.clearCache(serverId);
//
//        }

//        //Thống kê
//        String str = getStr(bossIndex);
//        statistic.setDamage(bossIndex, damage);
//
//        List<Integer> aInt = getList("beAttacked");
//        int isUserKill = isAllDead ? 1 : -1;
//        String sql = "update boss_server_statistic set be_attacked1 = " + aInt.get(0) + ",is_user_kill = " + isUserKill + ", percent_hp ='" + percentHp +
//                "', be_attacked2 = " + aInt.get(1) + ", be_attacked3 = " + aInt.get(2) + ", be_attacked4 = " + aInt.get(3) +
//                ", be_attacked5 = " + aInt.get(4) + str + statistic.getDamage(bossIndex) +
//                " where server_id = " + serverId + " and date_statistic = '" + df.format(DateTime.getStartOfDay(new Date())) + "'";
//        if (DBJPA.rawSQL(sql)) {
//            statistic.beAttacked1 = aInt.get(0);
//            statistic.beAttacked2 = aInt.get(1);
//            statistic.beAttacked3 = aInt.get(2);
//            statistic.beAttacked4 = aInt.get(3);
//            statistic.beAttacked5 = aInt.get(4);
//            statistic.setIsUserKill(isUserKill);
//        }

        SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        String title = Lang.getTitle("title_boss_server");
        Pbmethod.PbListBattleResult.Builder builder = battleResult.toProto(mUser.getUser(), title);

        List<Long> aBonus = Bonus.receiveListItem(mUser, "boss_server_attack", CfgBossServer.getRandomBonus());
        if (aBonus.isEmpty()) {
            handler.addErrResponse();
            return;
        }
        builder.addAllABonus(aBonus);
        handler.addResponse(builder.build());
        { // hero expert here
            CfgHeroExpert.checkUpdate(mUser, battleResult.aResult, myTeam, 3);
            EventMonitor.getInstance().addDropItem(uBoss.getUserId(), EventType.BOSS_SERVER_ATTACK, 1);
        }
        Actions.save(handler.getUser(), "boss_server", "attack", "battle_id", builder.getBattleId(), "bonus", aBonus, "boss", bossIndex, "hp", percentHp, "start_time", df.format(startTime),
                "damage", damage);
    }

    public Date getStartBreak() {
        return DateTime.getStartOfDay(new Date(startTime.getTime() + CfgBossServer.config.getNumberDayOpen() * DateTime.DAY_MILLI_SECOND));
    }

    public Date getEndBreak() {
        return DateTime.getStartOfDay(new Date(startTime.getTime() + (CfgBossServer.config.getNumberDayOpen() + CfgBossServer.config.getNumberDayClose()) * DateTime.DAY_MILLI_SECOND));
    }

    public boolean isBreakTime() {
        return new Date().after(getStartBreak()) && new Date().before(getEndBreak());
    }

    public boolean isNewEvent() {
        return new Date().after(getEndBreak());
    }

    public String getLogInfo() {
        String info = "";
        BossInfo[] bossInfos = aBossInfo == null ? new Gson().fromJson(dataBosses, BossInfo[].class) : aBossInfo;
        for (int i = 0; i < bossInfos.length; i++) {
            long hp = 0;
            long startHp = 0;
            float percentFloat = 0f;
            for (int j = 0; j < bossInfos[i].infoHeroes.length; j++) {
                hp += bossInfos[i].infoHeroes[0].point.getHP();
                startHp += bossInfos[i].infoHeroes[0].point.getStartHp();
                percentFloat += bossInfos[i].infoHeroes[0].point.percentHpFloat();
            }
            info += "bosss " + i + 1 + " -> hp: " + hp + " - startHp: " + startHp + " - percentFl: " + percentFloat;
        }

        return info;
    }

    public String getNewSummoned(List<Integer> aNewHeroKey) {
        boolean isNew = StringHelper.isEmpty(this.heroSummoned);
        List<List<Integer>> aSummoned;
        if (isNew) {
            aSummoned = new ArrayList<>();
            if (aNewHeroKey == null) return null;

            for (int i = 0; i < CfgBossServer.config.getNumberBoss(); i++) {
                List<Integer> summoned;
                summoned = new ArrayList<>();
                summoned.add(aNewHeroKey.get(i));
                aSummoned.add(summoned);
            }

            return StringHelper.toDBString(aSummoned);
        }

        aSummoned = GsonUtil.strTo2ListInt(this.heroSummoned);
        if (aNewHeroKey == null) return null;

        for (int i = 0; i < CfgBossServer.config.getNumberBoss(); i++) {
            List<Integer> summoned;
            summoned = aSummoned.get(i);
            summoned.add(aNewHeroKey.get(i));
            aSummoned.set(i, summoned);
        }

        return StringHelper.toDBString(aSummoned);
    }

    public List<Integer> getNewRandomHero() {
        List<List<Integer>> aSummoned = GsonUtil.strTo2ListInt(this.heroSummoned);
        List<Integer> aHeroKey = new ArrayList<>();
        for (int i = 0; i < CfgBossServer.config.getNumberBoss(); i++) {
            List<Integer> summoned = aSummoned.isEmpty() ? new ArrayList<>() : aSummoned.get(i);
            ResBossServerEntity resBoss = getListBosses().get(i);
            List<Integer> team = GsonUtil.strToListInt(resBoss.getTeam());
            if (summoned.size() == team.size()) return null;
            int heroKey = LogicUtil.getRandom(team);

            while (isSummoned(heroKey, summoned)) {
                heroKey = LogicUtil.getRandom(team);
            }
            aHeroKey.add(heroKey);
        }

        return aHeroKey;
    }

    public boolean isSummoned(int heroId, List<Integer> aSummoned) {
        for (Integer integer : aSummoned) {
            if (integer == heroId) {
                return true;
            }
        }

        return false;
    }

    public String newHpPercent(int bossIndex, List<HeroBattleEntity> aHero) {
        List<Long> aLong = GsonUtil.strToListLong(getPercentHp());
        aLong.set(bossIndex, getNewPercentHp(aHero));

        return aLong.toString();
    }

    public String newDataBosses(int bossIndex, List<HeroBattleEntity> aHero) {
        BossInfo[] newABossInfo = new BossInfo[CfgBossServer.config.getNumberBoss()];
        for (int i = 0; i < newABossInfo.length; i++) {
            newABossInfo[i] = aBossInfo[i];
        }

        for (int i = 0; i < newABossInfo[bossIndex].infoHeroes.length; i++) {
            if (aHero.get(i).isHero()) {
//                float percentFloat = aHero.get(i).point.percentHpFloat();
//                if (percentFloat == 0 && aHero.get(i).point.getHP() > 0) percentFloat = 0.0001f;
//                newABossInfo[bossIndex].infoHeroes[i].point.setStartHpPercent(percentFloat);
                newABossInfo[bossIndex].infoHeroes[i].point.setStartHpPercent(-1);
                newABossInfo[bossIndex].infoHeroes[i].point.set(Point.REVIVED, aHero.get(i).point.getRevived());
            }
//            if (newABossInfo[bossIndex].infoHeroes[i] != null && newABossInfo[bossIndex].infoHeroes[i].point.getHP() >= 0) {
//                newABossInfo[bossIndex].infoHeroes[i].point.setStartHp(aHero.get(i).point.getHP()); // percentHp
//                newABossInfo[bossIndex].infoHeroes[i].point.setMaxHp(aHero.get(i).point.getMaxHp());
//                newABossInfo[bossIndex].infoHeroes[i].point.set(Point.REVIVED, aHero.get(i).point.getRevived());
//            }
        }

        return new Gson().toJson(newABossInfo);
    }

//    public long getResponseTimePast() {
//        if (startTime == null) return 0;
//        long value = (startTime.getTime() - new Date().getTime()) / 1000;
//        return value > 0 ? value : 0;
//    }

    public Long getPercent(int bossIndex) {
        return GsonUtil.strToListLong(percentHp).get(bossIndex);
    }

    public boolean isAllDead() {
        if (StringHelper.isEmpty(getPercentHp())) return false;
        return CfgBossServer.str0.equals(getPercentHp().replace(" ", ""));
    }

    public boolean isAllDead(int bossIndex, BattleResultEntity battleResult) {
        if (StringHelper.isEmpty(getPercentHp())) return false;
        List<Integer> percent = getList("percentHp");
        for (int i = 0; i < percent.size(); i++) {
            if (i == bossIndex) continue;
            if (percent.get(i) != 0) return false;
        }

        return battleResult.getMode().getPercentDie(false) == 100;
    }

    public void setNewABossServer(List<Integer> aNewHeroKey) {
//        bosses = dbGetRandomBosses().toString();
        randBosses = dbGetBosses(); // Không random
        List<Integer> bossIds = new ArrayList<>();
        for (int i = 0; i < CfgBossServer.config.getNumberBoss(); i++) {
            bossIds.add(randBosses.get(i).getId());
        }
        bosses = bossIds.toString();
        percentHp = CfgBossServer.str100;
        beAttacked = CfgBossServer.str0;
        genNewHero(aNewHeroKey);
        if (isNewEvent()) {
            this.startTime = new Date();
            jTopDamage.clear();
            initRank();
        }
        selfDie = 0;
        this.lastTimeSummoned = new Date();
    }


//    public List<HeroInfoEntity[]> getDataMonsters() {
//        List<HeroInfoEntity[]> listMonsters = new ArrayList<>();
//        for (int i = 0; i < CfgBossServer.config.getNumberBoss(); i++) {
//            listMonsters.add(getListBosses().get(i).getAMonster(timeScale));
//        }
//
//        return listMonsters;
//    }

    public int getScale(int bossIndex) {
        return GsonUtil.strToListLong(this.timeScale).get(bossIndex).intValue();
    }

    public List<Integer> getList(String property) {
        List<Integer> aInt = new ArrayList<>();
        if (property == null) return aInt;
        if (property.equals("timeScale")) aInt.addAll(GsonUtil.strToListInt(this.timeScale));
        if (property.equals("beAttacked")) aInt.addAll(GsonUtil.strToListInt(this.beAttacked));
        if (property.equals("percentHp")) aInt.addAll(GsonUtil.strToListInt(this.percentHp));
        if (property.equals("bosses")) aInt.addAll(GsonUtil.strToListInt(this.bosses));
        if (property.equals("selfDieDetail")) aInt.addAll(GsonUtil.strToListInt(this.selfDieDetail));

        return aInt;
    }


    public List<Long> getAllPower() {
        List<Long> aLong = new ArrayList<>();
        for (int i = 0; i < CfgBossServer.config.getNumberBoss(); i++) {
            aLong.add(getListBosses().get(i).getPower());
        }

        return aLong;
    }

    public List<Integer> getAHeroKey() {
        List<Integer> aInt = new ArrayList<>();
        for (int i = 0; i < getABossInfo().length; i++) {
            aInt.add(getABossInfo()[i].infoHeroes[0].heroId);
        }

        return aInt;
    }

    public List<ResBossServerEntity> getListBosses() {
        List<Integer> listBossId = GsonUtil.strToListInt(bosses);
        if (randBosses == null) {
            randBosses = new ArrayList<>();
            randBosses.addAll(dbGetBosses(listBossId));

            return randBosses;
        }

        return randBosses;
    }

    public void cacheTopDamage(boolean isJson, int bossIndex) {
        Set<String> topUser = rankController[bossIndex].getTop();
        try {
            if (topUser != null && !topUser.isEmpty()) {
                PbJListDamage aPbListJDamage = new PbJListDamage();
                Iterator<String> iterator = topUser.iterator();
                while (iterator.hasNext()) {
                    Integer userId = new Integer(iterator.next());
                    UserBossServerEntity userBoss = CfgBossServer.getUserBoss(serverId, userId);
                    if (userBoss == null) return;
                    UserEntity user = UserOnline.getDbUser(userBoss.getUserId());
                    if (user == null) return;
                    aPbListJDamage.addAPbJDamage(new PbJDamage(user, userBoss.getDamage(bossIndex)));
                }
                jTopDamage.put(bossIndex, aPbListJDamage);
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
//        if (isJson) {
//            if (topUser != null && !topUser.isEmpty()) {
//                PbJListDamage aPbListJDamage = new PbJListDamage();
//                Iterator<String> iterator = topUser.iterator();
//                while (iterator.hasNext()) {
//                    Integer userId = new Integer(iterator.next());
//                    UserBossServerEntity userBoss = CfgBossServer.getUserBoss(serverId, userId);
//                    if (userBoss == null) return;
//                    UserEntity user = UserOnline.getDbUser(userBoss.getUserId());
//                    if (user == null) return;
//                    aPbListJDamage.addAPbJDamage(new PbJDamage(user, userBoss.getDamage(bossIndex)));
//                }
//                jTopDamage.put(bossIndex, aPbListJDamage);
//            }
//        } else {
//            if (topUser != null && !topUser.isEmpty()) {
//                protocol.Pbmethod.PbListUser.Builder builder = protocol.Pbmethod.PbListUser.newBuilder();
//                Iterator<String> iterator = topUser.iterator();
//                while (iterator.hasNext()) {
//                    Integer userId = new Integer(iterator.next());
//                    UserBossServerEntity userBoss = CfgBossServer.getUserBoss(serverId, userId);
//                    UserEntity user = UserOnline.getDbUser(userBoss.getUserId());
//                    if (userBoss != null && user != null) {
//                        Pbmethod.PbUser.Builder pbUser = user.protoTinyUser();
//                        pbUser.setInfo(Pbmethod.CommonVector.newBuilder().addALong(userBoss.getTotalDamage1()));
//                        builder.addAUser(pbUser);
//                    }
//                }
//                topDamage.set(bossIndex, builder.build());
//            }
//        }
    }

    public long getPercentHp(int bossIndex) {
        return GsonUtil.strToListLong(getPercentHp()).get(bossIndex);
    }

    public long getNewPercentHp(List<HeroBattleEntity> aHero) {
//        float percent = 0;
//        for (HeroBattleEntity hero : aHero) {
//            if (hero != null) {
//                float percentFloat = hero.point.percentHpFloat();
//                if (percentFloat == 0 && hero.point.getHP() > 0) percentFloat = 0.01f;
//                percent += percentFloat;
//            }
//        }
//        percent = percent / 6;
//        return (percent > 0 && percent < 1) ? 1 : (long) percent;

        return 100;
    }

    public boolean isNotify(UserBossServerEntity uBoss) {
        if (uBoss.getNumberTurn() > 0 && isAllDead())
            return true;

        return false;
    }

//    public boolean isTimeRespawn() {
//        return new Date().after(startTime) && new Date().after(new Date(lastAttack.getTime() + CfgBossServer.config.getNumberHourClose() * DateTime.HOUR_MILLI_SECOND));
//    }

    public long getTimeForClient() {
        if (isStarted()) {
            return (getStartBreak().getTime() - new Date().getTime()) / 1000;
        }

        return (getEndBreak().getTime() - new Date().getTime()) / 1000;
    }
    //region init

    public PbJListDamage getJTopDamage(int bossIndex) {
//        cacheTopDamage(true, bossIndex);
        PbJListDamage top50 = new PbJListDamage();

        if (!jTopDamage.isEmpty() && jTopDamage.get(bossIndex) != null) {
            for (int i = 0; i < Math.min(50, jTopDamage.get(bossIndex).getAPbJListDamage().size()); i++) {
                top50.addAPbJDamage(jTopDamage.get(bossIndex).getAPbJListDamage().get(i));
            }
        }

        return top50;
    }

    public List<String> getTop1() {
        List<String> aString = new ArrayList<>();
        for (int i = 0; i > CfgBossServer.config.getNumberBoss(); i++) {
            aString.add(getTop1(i));
        }

        return aString;
    }

    public String getTop1(int bossIndex) {
        int top1Id = new Integer(rankController[bossIndex].getListTop().get(0));

        UserEntity user = UserOnline.getDbUser(top1Id);
        String userName = "";
        if (user != null) {
            userName = user.getUsername();
        }

        return userName;
    }

    public boolean isOK(UserBossServerEntity uBoss, List<Long> heroIds) {
        List<Long> heroesAttacked = uBoss.getListHeroesAttacked();
        for (Long heroAttacked : heroesAttacked) {
            for (Long heroId : heroIds) {
                if (heroId == -1 || heroId == 0) continue;
                if (heroAttacked.equals(heroId)) return false;
            }
        }

        return true;
    }

    public String getNewTimeScale(int bossIndex, int newTimeScale) {
        List<Integer> newScale = new ArrayList<>(getList("timeScale"));
        newScale.set(bossIndex, newTimeScale);
        return newScale.toString();
    }

    public String getNewBeAttacked(int bossIndex) {
        List<Integer> newBeAttacked = new ArrayList<>(getList("beAttacked"));
        newBeAttacked.set(bossIndex, newBeAttacked.get(bossIndex) + 1);
        return newBeAttacked.toString();
    }

    public String getNewSelfDieDetail(int bossIndex) {
        List<Integer> newBeAttacked = new ArrayList<>(getList("selfDieDetail"));
        newBeAttacked.set(bossIndex, 0);
        return newBeAttacked.toString();
    }

    private BossInfo[] getABossInfo() {
        if (aBossInfo == null) {
            aBossInfo = new Gson().fromJson(dataBosses, BossInfo[].class);
        }
        return aBossInfo;
    }

    public void genNewHero(List<Integer> aNewHeroKey) {
        aBossInfo = new BossInfo[CfgBossServer.config.getNumberBoss()];
        this.aBossInfo = getGenNewHero(aNewHeroKey);
        this.heroSummoned = getNewSummoned(aNewHeroKey);
        this.dataBosses = new Gson().toJson(aBossInfo);
    }

    public BossInfo[] getGenNewHero(List<Integer> aNewHeroKey) {
        BossInfo[] info = new BossInfo[CfgBossServer.config.getNumberBoss()];
        for (int i = 0; i < CfgBossServer.config.getNumberBoss(); i++) {
            // HeroInfoEntity[] tmpHero = getNewMonster(i, getScale(i), CfgBossServer.mPower.get(serverId), aNewHeroKey.get(i));
            HeroInfoEntity[] tmpHero = getNewMonster(i, getScale(i), 1, aNewHeroKey.get(i));
            info[i] = new BossInfo(tmpHero);
        }
        return info;
    }

    public int getNewHero(int bossIndex) {
        List<List<Integer>> aSummoned = GsonUtil.strTo2ListInt(this.heroSummoned);
        List<Integer> summoned = aSummoned.get(bossIndex);
        return LogicUtil.getLast(summoned);
    }


    public HeroInfoEntity[] getNewMonster(int bossIndex, int timeScale, int scale, int heroKey) {
        BossInfo newBossInfo = new BossInfo(new HeroInfoEntity[BattleConfig.TEAM_HERO_SIZE]);
        ResBossServerEntity resBoss = getListBosses().get(bossIndex);
        List<Integer> aHero = resBoss.getAHero();
        List<Integer> aLevel = resBoss.getALevel();
        int level = 1;

        for (int i = 0; i < aHero.size(); i++) {
            if (aHero.get(i) == heroKey) level = aLevel.get(i);
        }

        for (int i = 0; i < BattleConfig.TEAM_HERO_SIZE; i++) {
            if (i != 0) {
                newBossInfo.infoHeroes[i] = null;
                continue;
            }
            long arrLevelScaled = timeScale > 0 ? (long) (level * timeScale * scale) / 100 : level;
            ResMonsterEntity monster = ResMonster.getMonster(heroKey);
            if (monster != null) {
                monster.setLevel((int) arrLevelScaled);
//                    monster.setLevelShow(arrLevel.get(i).getAsInt());
                monster.init();
                newBossInfo.infoHeroes[0] = monster.get(MonsterType.BOSS_SERVER).toHeroInfo();
            }
        }

        return newBossInfo.infoHeroes;
    }

    private String getStr(int bossIndex) {
        switch (bossIndex) {
            case 0:
                return ",damage1=";
            case 1:
                return ",damage2=";
            case 2:
                return ",damage3=";
            case 3:
                return ",damage4=";
            case 4:
                return ",damage5=";
        }

        return ",damage1=";
    }


    public boolean isStarted() {
        return new Date().after(startTime) && !isBreakTime();
    }


    public PbJVector getSkillInfo(int bossIndex) {
        PbJVector vector = new PbJVector();

        for (int i = 0; i < CfgBossServer.config.getNumberBoss(); i++) {
            if (i != bossIndex) continue;
            HeroInfoEntity[] heroInfo = getABossInfo()[i].infoHeroes;
            ResHeroEntity resHero = ResHero.getHero(heroInfo[0].heroId);
            try {
                vector.addALong(resHero.getPassive1());
                vector.addALong(resHero.getPassive2());

                return vector;
            } catch (Exception e) {
                Logs.error("heroKey: " + heroInfo[0].heroId + "\n------->" + GUtil.exToString(e));
            }
        }

        return null;
    }

    public List<String> getNameBoss() {
        List<String> aStr = new ArrayList<>();
        for (int i = 0; i < CfgBossServer.config.getNumberBoss(); i++) {
            HeroInfoEntity[] heroInfo = getABossInfo()[i].infoHeroes;
            ResHeroEntity resHero = ResHero.getHero(heroInfo[0].heroId);
            try {
                aStr.add(resHero.getName());
            } catch (Exception e) {
                Logs.error("heroKey: " + heroInfo[0].heroId + "\n------->" + GUtil.exToString(e));
            }
        }

        return aStr;
    }

    public int getCountSummoned() {
        List<List<Integer>> aListInt = GsonUtil.strTo2ListInt(heroSummoned);
        return aListInt.get(0).size();
    }

    public boolean canRandomNewDay() {
        return (DateTime.getDayDiff(lastTimeSummoned, new Date()) >= 1 && !isBreakTime() && getCountSummoned() < CfgBossServer.config.getNumberDayOpen()) || isNewEvent();
    }
    //endregion

    //region Database access
    List<ResBossServerEntity> dbGetBosses() {
        List<ResBossServerEntity> resBosses = new ArrayList<>();
        for (int i = 0; i < CfgBossServer.config.getNumberBoss(); i++) {
            resBosses.add(CfgBossServer.listResBoss.get(i));
        }

        return resBosses;
//        EntityManager session = null;
//        try {
//            session = DBJPA.getEntityManager();
//            String aString = listBossId.toString();
//            aString = aString.substring(1, aString.length() - 1);
//            List<ResBossServerEntity> listBosses = session.createNativeQuery(
//                    "select * from dson_main.res_boss_server where id in (" + aString + ")", ResBossServerEntity.class).getResultList();
//
////            session.getTransaction().begin();
////            session.persist(listBosses);
////            session.getTransaction().commit();
//
//            return listBosses;
//        } catch (Exception ex) {
//            Logs.error(GUtil.exToString(ex));
//        } finally {
//            assert session != null;
//            session.close();
//        }
//
//        return null;
    }

    List<ResBossServerEntity> dbGetBosses(List<Integer> listBossId) {
        List<ResBossServerEntity> resBosses = new ArrayList<>();
        for (ResBossServerEntity resBoss : CfgBossServer.listResBoss) {
            for (int bossId : listBossId) {
                if (bossId == resBoss.getId()) resBosses.add(resBoss);
            }
        }

        return resBosses;
//        EntityManager session = null;
//        try {
//            session = DBJPA.getEntityManager();
//            String aString = listBossId.toString();
//            aString = aString.substring(1, aString.length() - 1);
//            List<ResBossServerEntity> listBosses = session.createNativeQuery(
//                    "select * from dson_main.res_boss_server where id in (" + aString + ")", ResBossServerEntity.class).getResultList();
//
////            session.getTransaction().begin();
////            session.persist(listBosses);
////            session.getTransaction().commit();
//
//            return listBosses;
//        } catch (Exception ex) {
//            Logs.error(GUtil.exToString(ex));
//        } finally {
//            assert session != null;
//            session.close();
//        }
//
//        return null;
    }

    boolean dbUpdateBattle(AHandler handler, UserBossServerEntity uBoss, String bosses, String percentHp, String dataBosses, Date createTime,
                           String timeScale, int numberTurn, int newNumberTurnFree, long damage, int bossIndex, boolean isAllDead, String heroIds,
                           String beAttacked, String newSelfDieDetail) {
        MyUser mUser = handler.getMUser();
        int userId = mUser.getUser().getId();
        SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            if (!isAllDead) {
                session.createNativeQuery("update boss_server set percent_hp = '" + percentHp + "', time_scale = '" + timeScale +
                        "', data_bosses='" + dataBosses + "', be_attacked = '" + beAttacked + "', start_time='" + df.format(createTime) +
                        "',last_attack ='" + df.format(new Date()) + "',self_die_detail='" + newSelfDieDetail + "' where server_id=" + serverId).executeUpdate();
            } else {
                //Cả 5 boss chết mới update create time
                session.createNativeQuery("update boss_server set bosses='" + bosses + "' , percent_hp='" + percentHp + "', time_scale = '" + timeScale +
                        "',data_bosses='" + dataBosses + "', start_time='" + df.format(createTime) + "', time_scale='" + timeScale +
                        "', be_attacked='" + beAttacked + "',last_attack='" + df.format(new Date()) + "',self_die_detail='" + newSelfDieDetail + "' where server_id=" + serverId).executeUpdate();
            }
            //Update user_boss_server
            session.createNativeQuery(CfgBossServer.sqlUpdateUBoss(uBoss, numberTurn, newNumberTurnFree, damage, bossIndex, serverId, userId, heroIds)).executeUpdate();
            session.getTransaction().commit();

            return true;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }

        return false;
    }

    public boolean dbUpdateNewABoss(int serverId, List<Integer> aNewHeroKey) {
        EntityManager session = null;
        try {
            SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            List<Integer> bossIds = new ArrayList<>();
            for (int i = 0; i < CfgBossServer.config.getNumberBoss(); i++) {
                bossIds.add(dbGetBosses().get(i).getId());
            }
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            if (isNewEvent()) {
                session.createNativeQuery("update boss_server set bosses='" + bossIds.toString() + "', percent_hp='" + CfgBossServer.str100 + "' , data_bosses = '" + new Gson().toJson(getGenNewHero(aNewHeroKey)) +
                        "',hero_summoned = '" + getNewSummoned(aNewHeroKey) + "', be_attacked = '" + CfgBossServer.str0 + "', self_die=0, last_time_summoned = '" + df.format(new Date()) + "', start_time = '" + df.format(new Date()) + "' where server_id=" + serverId).executeUpdate();
                session.createNativeQuery("update user_boss_server set total_damage1=0,total_damage2=0,total_damage3=0,total_damage4=0,total_damage5=0" +
                        ",heroes_attacked ='', number_turn=" + CfgBossServer.config.getBaseMaxTurn() + ",number_turn_free=" + CfgBossServer.config.getBaseMaxTurn() +
                        ",number_buy_daily=0 where server_id=" + serverId).executeUpdate();
            } else {
                session.createNativeQuery("update boss_server set bosses='" + bossIds.toString() + "', percent_hp='" + CfgBossServer.str100 + "' , data_bosses = '" + new Gson().toJson(getGenNewHero(aNewHeroKey)) +
                        "',hero_summoned = '" + getNewSummoned(aNewHeroKey) + "', be_attacked = '" + CfgBossServer.str0 + "', self_die=0, last_time_summoned = '" + df.format(new Date()) + "' where server_id=" + serverId).executeUpdate();
            }
            session.getTransaction().commit();
            if (isNewEvent()) CfgBossServer.clearCache(serverId);
            return true;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }

        return false;
    }

//    public boolean dbUpdateABoss(AHandler handler) {
//        MyUser mUser = handler.getMUser();
//        int serverId = mUser.getUser().getServer();
//        EntityManager session = null;
//        try {
//            List<Integer> bossIds = new ArrayList<>();
//            for (int i = 0; i < CfgBossServer.config.getNumberBoss(); i++) {
//                bossIds.add(dbGetBosses().get(i).getId());
//            }
//            session = DBJPA.getEntityManager();
//            session.getTransaction().begin();
//            session.createNativeQuery("update boss_server set bosses='" + bossIds.toString() + "' , percent_hp='" + CfgBossServer.str100 + "' , data_bosses = '" + new Gson().toJson(getGenNewHero()) +
//                    "',be_attacked = '" + CfgBossServer.str0 + "'where server_id=" + serverId).executeUpdate();
//            session.createNativeQuery("update user_boss_server set total_damage1=0,total_damage2=0,total_damage3=0,total_damage4=0,total_damage5=0 where server_id=" + serverId).executeUpdate();
//            session.getTransaction().commit();
//
//            return true;
//        } catch (Exception ex) {
//            Logs.error(GUtil.exToString(ex));
//        } finally {
//            assert session != null;
//            session.close();
//        }
//
//        return false;
//    }

    private boolean updateUBoss(String... sqls) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            for (String sql : sqls) {
                session.createNativeQuery(sql).executeUpdate();
            }
            session.getTransaction().commit();
            return true;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }
        return false;
    }

    //region RankController
    @Getter
    @Transient
    private RankController[] rankController;

    public void initRank() {
        rankController = new RankController[CfgBossServer.config.getNumberBoss()];
        int numberTop = CfgBossServer.config.getNumberTop();
        rankController[0] = RankController.builder().serverId(serverId).numberTop(numberTop).key(String.format("%s:rank:bossServer1", serverId))
                .sql(String.format("select user_id, total_damage1 from user_boss_server where server_id=%s and total_damage1>0 order by total_damage1 desc limit 0,%s", serverId, Constans.numberMaxRank)).build();
        rankController[1] = RankController.builder().serverId(serverId).numberTop(numberTop).key(String.format("%s:rank:bossServer2", serverId))
                .sql(String.format("select user_id, total_damage2 from user_boss_server where server_id=%s and total_damage2>0 order by total_damage2 desc limit 0,%s", serverId, Constans.numberMaxRank)).build();
        rankController[2] = RankController.builder().serverId(serverId).numberTop(numberTop).key(String.format("%s:rank:bossServer3", serverId))
                .sql(String.format("select user_id, total_damage3 from user_boss_server where server_id=%s and total_damage3>0 order by total_damage3 desc limit 0,%s", serverId, Constans.numberMaxRank)).build();
        rankController[3] = RankController.builder().serverId(serverId).numberTop(numberTop).key(String.format("%s:rank:bossServer4", serverId))
                .sql(String.format("select user_id, total_damage4 from user_boss_server where server_id=%s and total_damage4>0 order by total_damage4 desc limit 0,%s", serverId, Constans.numberMaxRank)).build();
        rankController[4] = RankController.builder().serverId(serverId).numberTop(numberTop).key(String.format("%s:rank:bossServer5", serverId))
                .sql(String.format("select user_id, total_damage5 from user_boss_server where server_id=%s and total_damage5>0 order by total_damage5 desc limit 0,%s", serverId, Constans.numberMaxRank)).build();
        for (RankController controller : rankController) {
            controller.init();
        }
    }

    public void updateUserRank(int bossIndex, int userId, long totalDamage) {
        rankController[bossIndex].updatePoint(userId, totalDamage);
    }

    public List<Integer> getTopUserId(int bossIndex) {
        Set<String> aSet = rankController[bossIndex].getTop();
        return aSet.stream().map(value -> new Integer(value)).collect(Collectors.toList());
    }

    public int getURank(int bossIndex, UserBossServerEntity uBoss) {
        int rank = rankController[bossIndex].getRank(uBoss.getUserId(), RankController.bossServer);

        return rank > CfgBossServer.config.getNumberTop() && uBoss.getDamage(bossIndex) <= 0 ? -1 : rank;
    }
    //endregion

    class BossInfo {
        public HeroInfoEntity[] infoHeroes;

        public BossInfo(HeroInfoEntity[] info) {
            this.infoHeroes = info;
        }
    }
}
