package monster.service.monitor;

import com.google.gson.Gson;
import grep.database.DBJPA;
import grep.helper.GUtil;
import grep.helper.StringHelper;
import grep.log.Logs;
import grep.timer.ITimer;
import grep.timer.TimeCounter;
import grep.timer.TurnInfor;
import monster.config.CfgArenaCrystal;
import monster.config.CfgOblivion;
import monster.dao.mapping.*;
import monster.dao.mapping.main.ResOblivionTowerEntity;
import monster.dao.mapping.main.ResTower2Entity;
import monster.object.BattleTeam;
import monster.service.battle.common.AMode;
import monster.service.battle.common.entity.HeroBattleEntity;
import monster.service.battle.common.entity.HeroInfoEntity;
import monster.service.battle.common.entity.proto.HeroTurnEntity;
import monster.service.battle.dependence.*;

import javax.persistence.EntityManager;
import javax.persistence.Query;
import java.util.*;
import java.util.stream.Collectors;

public class BattleFakeProcess implements ITimer {

    @Override
    public void doExpireTurn(int turnId) {
        try {
            CfgArenaCrystal.clearCache(1); //Clear cache của các server test -> đồng bộ cập nhật lại đội hình thủ thách đấu
            List<UserBattleFakeEntity> aLUBattleFake = getUBattleFake();
//            if (aLUBattleFake == null) return;
            if (aLUBattleFake != null && !aLUBattleFake.isEmpty()) {
                //Lặp theo lần giả lập
                for (UserBattleFakeEntity uBattleFake : aLUBattleFake) {
                    int userId = uBattleFake.getUserId();
                    int groupId = uBattleFake.getGroupId();
                    int numberAttack = uBattleFake.getNumberAttack();
                    UserEntity dbAttUser = UserOnline.getDbUser(userId);
                    List<UserEntity> defUsers = new ArrayList<>();
                    if (groupId != 0) { // chay vao battle fake cua phuong
                        BattleFakeGroupEntity tGroup = dbGetGroup(groupId);
                        if (tGroup == null) continue;
                        defUsers = dbGetUser(tGroup);
                        //Check null
                        if (defUsers == null) {
                            continue;
                        }
                    }

                    if (dbAttUser == null) {
                        continue;
                    }

                    UserArenaCrystalEntity attUserArena = CfgArenaCrystal.getArenaCrystal(dbAttUser.getServer(), userId);
                    if (attUserArena == null) {
                        continue;
                    }

                    BattleTeam myTeam = attUserArena.getDefTeamEntity();
                    if (myTeam == null) continue;
                    if (groupId > 0) { // chay vao battle fake cua phuong
                        for (UserEntity defUser : defUsers) {
                            List<BattleFakeEntity> aLFake = new ArrayList<>();
                            List<Map<Integer, BattleFakeInfoEntity>> aLMFakeInfo = new ArrayList<>();
                            int defId = defUser.getId();
                            BattleFakeAvgNewEntity aAvg = new BattleFakeAvgNewEntity(uBattleFake.getId(), defId, 0, 0);
                            if (defId == userId) continue;
                            UserArenaCrystalEntity defUserArena = CfgArenaCrystal.getArenaCrystal(defUser.getServer(), defId);
                            if (!DBJPA.save(aAvg)) {
                                continue;
                            }

                            if (defUserArena == null) continue;

                            BattleTeam defTeam = defUserArena.getDefTeamEntity();
                            if (defTeam == null) {
                                continue;
                            }

                            if (!defTeam.isOk() || !myTeam.isOk()) continue;

                            //Lặp theo số lần đánh
                            for (int i = 0; i < numberAttack; i++) {
                                BattleFakeEntity aFake = new BattleFakeEntity();
                                Map<Integer, BattleFakeInfoEntity> aMFakeInfo = new HashMap<>();
                                BattleResultEntity battleResult = BattleUtil.battle(myTeam.getAHero(), myTeam.getAPet(), defTeam.getAHero(), defTeam.getAPet());
                                battleResult.toProto(dbAttUser, UserOnline.getDbUser(defId),
                                        String.format("Giả lập uBattleId = %s, defUserId = %s lần %s", uBattleFake.getId(), defId, i + 1), true);
                                AMode mode = battleResult.getMode();
                                List<HeroTurnEntity> aTurn = mode.simulate();
                                int roundEnd = 0;
                                for (HeroTurnEntity turn : aTurn) {
                                    if (turn.round > roundEnd) roundEnd = turn.round;
                                }
                                HeroTurnEntity lastTurn = aTurn.get(aTurn.size() - 1);
                                List<HeroBattleEntity> allHeroes = battleResult.getAllHeroes();
                                allHeroes = allHeroes.stream().filter(Objects::nonNull).filter(HeroBattleEntity::isHero).collect(Collectors.toList());

                                aFake.setBattleFake(aAvg.getId(), battleResult.battleId, mode.getTeamWin() == 1 ? 1 : 0, roundEnd);
                                aAvg.setNumWin(aAvg.getNumWin() + aFake.getIsWin());
                                aAvg.setAvgRoundEnd(aAvg.getAvgRoundEnd() + roundEnd);

                                if (!DBJPA.save(aFake)) {
                                    continue;
                                }
                                BattleAnalysis analysis = mode.analysis;
                                for (HeroBattleEntity hero : allHeroes) { //Lặp theo số hero trong trận
                                    BattleFakeInfoEntity aFakeInfo = new BattleFakeInfoEntity(aFake.getBattleId(), hero.id, hero.heroId, hero.team);
                                    BattleHeroAnalysis heroAnalysis = analysis.get(hero.id);
                                    if (heroAnalysis == null) continue;

                                    aFakeInfo.setHeroInfo(hero.logDamage, hero.logDamage - hero.logCritDamage,
                                            heroAnalysis.cntTotalDamageDot, hero.logHeal, heroAnalysis.cntMaxDamageTurn, heroAnalysis.cntAlive,
                                            mode.analysis.percentHp.get(hero.id).toString(), heroAnalysis.cntNormalAttack, heroAnalysis.cntActiveSkill,
                                            0, 0, 0, heroAnalysis.cntLostTurn, heroAnalysis.cntStun, heroAnalysis.cntStone,
                                            heroAnalysis.cntFreeze, heroAnalysis.cntWeaken, heroAnalysis.cntFear, heroAnalysis.cntExhaust);
                                    if (!DBJPA.save(aFakeInfo)) {
                                        continue;
                                    }
                                    aMFakeInfo.put(hero.id, aFakeInfo);
                                }
                                aLFake.add(aFake);
                                aLMFakeInfo.add(aMFakeInfo);
                            }
                            aAvg.setAvgRoundEnd(aAvg.getAvgRoundEnd() / numberAttack);
                            if (!dbUpdateAvg(aAvg)) {
                                continue;
                            }
                            setAMAvgInfo(myTeam.getAHero(), aAvg.getId(), aLMFakeInfo, 1, false);
                            setAMAvgInfo(defTeam.getAHero(), aAvg.getId(), aLMFakeInfo, 2, false);
                        }
                        dbUpdateQueue(uBattleFake.getId());
                    } else if (groupId == 0) { // chay vao battle tower cua tu
                        List<BattleFakeEntity> aLFake = new ArrayList<>();
                        List<Map<Integer, BattleFakeInfoEntity>> aLMFakeInfo = new ArrayList<>();
                        int tower = uBattleFake.getTower();
                        int towerLevel = uBattleFake.getLevelTower();
                        BattleFakeAvgTowerEntity aAvg = new BattleFakeAvgTowerEntity(uBattleFake.getId(), 0, uBattleFake.getTower(), uBattleFake.getLevelTower());
                        HeroInfoEntity[] defTeam;
                        if (tower == 1) {
                            ResOblivionTowerEntity oblivionTowerEntity = CfgOblivion.getOblivion(uBattleFake.getLevelTower());
                            defTeam = oblivionTowerEntity.getAMonster();
                        } else {
                            ResTower2Entity tower2 = CfgOblivion.getTower2(uBattleFake.getLevelTower());
                            defTeam = tower2 == null ? null : tower2.getAMonster();
                        }

                        if (defTeam == null) {
                            continue;
                        }

                        if (!DBJPA.save(aAvg)) {
                            continue;
                        }

                        //Lặp theo số lần đánh
                        for (int i = 0; i < numberAttack; i++) {
                            BattleFakeEntity aFake = new BattleFakeEntity();
                            Map<Integer, BattleFakeInfoEntity> aMFakeInfo = new HashMap<>();
                            BattleResultEntity battleResult = BattleUtil.battle(myTeam.getAHero(), myTeam.getAPet(), defTeam, null);
                            battleResult.toProto(dbAttUser, null,
                                    String.format("Giả lập uBattleId = %s, tower level = %s lần %s", uBattleFake.getId(), towerLevel, i + 1), true);
                            AMode mode = battleResult.getMode();
                            List<HeroTurnEntity> aTurn = mode.simulate();
                            int roundEnd = 0;
                            for (HeroTurnEntity turn : aTurn) {
                                if (turn.round > roundEnd) roundEnd = turn.round;
                            }
                            HeroTurnEntity lastTurn = aTurn.get(aTurn.size() - 1);
                            List<HeroBattleEntity> allHeroes = battleResult.getAllHeroes();
                            allHeroes = allHeroes.stream().filter(Objects::nonNull).filter(HeroBattleEntity::isHero).collect(Collectors.toList());

                            aFake.setBattleFake(aAvg.getId(), battleResult.battleId, mode.getTeamWin() == 1 ? 1 : 0, roundEnd);
                            aAvg.setNumWin(aAvg.getNumWin() + aFake.getIsWin());
                            aAvg.setAvgRoundEnd(aAvg.getAvgRoundEnd() + roundEnd);

                            if (!DBJPA.save(aFake)) {
                                continue;
                            }
                            BattleAnalysis analysis = mode.analysis;
                            for (HeroBattleEntity hero : allHeroes) { //Lặp theo số hero trong trận
                                BattleFakeInfoEntity aFakeInfo = new BattleFakeInfoEntity(aFake.getBattleId(), hero.id, hero.heroId, hero.team);
                                BattleHeroAnalysis heroAnalysis = analysis.get(hero.id);
                                if (heroAnalysis == null) continue;

                                aFakeInfo.setHeroInfo(hero.logDamage, hero.logDamage - hero.logCritDamage,
                                        heroAnalysis.cntTotalDamageDot, hero.logHeal, heroAnalysis.cntMaxDamageTurn, heroAnalysis.cntAlive,
                                        mode.analysis.percentHp.get(hero.id).toString(), heroAnalysis.cntNormalAttack, heroAnalysis.cntActiveSkill,
                                        0, 0, 0, heroAnalysis.cntLostTurn, heroAnalysis.cntStun, heroAnalysis.cntStone,
                                        heroAnalysis.cntFreeze, heroAnalysis.cntWeaken, heroAnalysis.cntFear, heroAnalysis.cntExhaust);
                                if (!DBJPA.save(aFakeInfo)) {
                                    continue;
                                }
                                aMFakeInfo.put(hero.id, aFakeInfo);
                            }
                            aLFake.add(aFake);
                            aLMFakeInfo.add(aMFakeInfo);
                        }
                        aAvg.setAvgRoundEnd(aAvg.getAvgRoundEnd() / numberAttack);
                        aAvg.setTowerLevel(uBattleFake.getLevelTower());
                        aAvg.setTower(uBattleFake.getTower());
                        if (!dbUpdateTowerAvg(aAvg)) {
                            continue;
                        }
                        boolean checkdone = dbUpdateQueue(uBattleFake.getId());
                        setAMAvgInfo(myTeam.getAHero(), aAvg.getId(), aLMFakeInfo, 1, false);
                        setAMAvgInfo(defTeam, aAvg.getId(), aLMFakeInfo, 2, true);


                    } else if (groupId == -1) { // auto battle tower
                        List<BattleFakeEntity> aLFake = new ArrayList<>();
                        List<Map<Integer, BattleFakeInfoEntity>> aLMFakeInfo = new ArrayList<>();
                        int towerLevel = uBattleFake.getLevelTower();
                        int towerLevelTo = uBattleFake.getLevelTowerTo();
                        int towerType = uBattleFake.getTower();

                        BattleFakeAvgTowerEntity aAvg = new BattleFakeAvgTowerEntity(uBattleFake.getId(), 0, uBattleFake.getTower(), uBattleFake.getLevelTower());


                        if (!DBJPA.save(aAvg)) {
                            continue;
                        }
                        int num = towerType == 1 ? 6 : 12;
                        HeroInfoEntity[] defTeam = new HeroInfoEntity[num];
                        BattleTeam myTeamTower = null;
                        if (towerType == 1) { // thap 1
                            UserOblivionEntity atk = dbGetTower1(userId);
                            myTeamTower = getBattleTeamEntity(atk.getTeamLastAttack());
                        } else {// thap 2
                            UserTower2Entity atk = dbGetTower2(userId);
                            myTeamTower = getBattleTeamEntity(atk.getTeamLastAttack());
                        }

                        if (attUserArena == null) {
                            continue;
                        }
                        //Lặp theo số lần đánh
                        for (int i = towerLevel; i <= towerLevelTo; i++) {

                            if (towerType == 1) {
                                ResOblivionTowerEntity oblivionTowerEntity = CfgOblivion.getOblivion(i);
                                defTeam = oblivionTowerEntity.getAMonster();
                            } else {
                                ResTower2Entity tower2 = CfgOblivion.getTower2(i);
                                defTeam = tower2.getAMonster();
                            }

                            if (defTeam == null) {
                                continue;
                            }

                            BattleFakeEntity aFake = new BattleFakeEntity();
                            Map<Integer, BattleFakeInfoEntity> aMFakeInfo = new HashMap<>();
                            BattleResultEntity battleResult = BattleUtil.battle(myTeamTower.getAHero(), myTeamTower.getAPet(), defTeam, null);
                            battleResult.toProto(dbAttUser, null,
                                    String.format("Giả lập uBattleId = %s, tower level = %s lần %s", uBattleFake.getId(), towerLevel, i + 1), true);
                            AMode mode = battleResult.getMode();
                            List<HeroTurnEntity> aTurn = mode.simulate();
                            int roundEnd = 0;
                            for (HeroTurnEntity turn : aTurn) {
                                if (turn.round > roundEnd) roundEnd = turn.round;
                            }
                            HeroTurnEntity lastTurn = aTurn.get(aTurn.size() - 1);
                            List<HeroBattleEntity> allHeroes = battleResult.getAllHeroes();
                            allHeroes = allHeroes.stream().filter(Objects::nonNull).filter(HeroBattleEntity::isHero).collect(Collectors.toList());

                            aFake.setBattleFake(aAvg.getId(), battleResult.battleId, mode.getTeamWin() == 1 ? 1 : 0, roundEnd);
                            aAvg.setNumWin(aAvg.getNumWin() + aFake.getIsWin());
                            aAvg.setAvgRoundEnd(aAvg.getAvgRoundEnd() + roundEnd);

                            if (!DBJPA.save(aFake)) {
                                continue;
                            }
                            BattleAnalysis analysis = mode.analysis;
                            for (HeroBattleEntity hero : allHeroes) { //Lặp theo số hero trong trận
                                BattleFakeInfoEntity aFakeInfo = new BattleFakeInfoEntity(aFake.getBattleId(), hero.id, hero.heroId, hero.team);
                                BattleHeroAnalysis heroAnalysis = analysis.get(hero.id);
                                if (heroAnalysis == null) continue;

                                aFakeInfo.setHeroInfo(hero.logDamage, hero.logDamage - hero.logCritDamage,
                                        heroAnalysis.cntTotalDamageDot, hero.logHeal, heroAnalysis.cntMaxDamageTurn, heroAnalysis.cntAlive,
                                        mode.analysis.percentHp.get(hero.id).toString(), heroAnalysis.cntNormalAttack, heroAnalysis.cntActiveSkill,
                                        0, 0, 0, heroAnalysis.cntLostTurn, heroAnalysis.cntStun, heroAnalysis.cntStone,
                                        heroAnalysis.cntFreeze, heroAnalysis.cntWeaken, heroAnalysis.cntFear, heroAnalysis.cntExhaust);
                                if (!DBJPA.save(aFakeInfo)) {
                                    continue;
                                }
                                aMFakeInfo.put(hero.id, aFakeInfo);
                            }
                            aLFake.add(aFake);
                            aLMFakeInfo.add(aMFakeInfo);
                            if (mode.getTeamWin() != 1) {
                                break;
                            }
                        }
                        aAvg.setAvgRoundEnd(aAvg.getAvgRoundEnd() / numberAttack);
                        aAvg.setTowerLevel(uBattleFake.getLevelTower());
                        aAvg.setTower(uBattleFake.getTower());
                        if (!dbUpdateTowerAvg(aAvg)) {
                            continue;
                        }
                        boolean checkdone = dbUpdateQueue(uBattleFake.getId());
                        setAMAvgInfo(myTeam.getAHero(), aAvg.getId(), aLMFakeInfo, 1, false);
                        setAMAvgInfo(defTeam, aAvg.getId(), aLMFakeInfo, 2, true);
                    }

                }
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
        addTimer();
    }

    public void addTimer() {
        TimeCounter.getInstance().addQueue(new TurnInfor(this, 1, 10));
    }

    static BattleFakeProcess instance;

    public static BattleFakeProcess getInstance() {
        if (instance == null) instance = new BattleFakeProcess();
        return instance;
    }

    public List<UserBattleFakeEntity> getUBattleFake() {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            String aStr = getQueueStr();
            if (aStr == null || "".equals(aStr)) return null;
            List<UserBattleFakeEntity> aLUBattleFake = session.createNativeQuery("select * from user_battle_fake where id in " + aStr, UserBattleFakeEntity.class).getResultList();

            return aLUBattleFake;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }

        return null;
    }

    private String getQueueStr() {
        List<Long> aLong = getQueue();
        if (aLong == null || aLong.isEmpty()) return null;
        if (aLong.size() == 1) return "(" + aLong.get(0) + ")";
        String aStr = aLong.toString();
        return "(" + aStr.substring(1, aStr.length() - 1) + ")";
    }

    private List<Long> getQueue() {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            List<Long> aLong = session.createNativeQuery("select * from battle_fake_queue_new").getResultList();

            return aLong;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }

        return null;
    }

    public BattleTeam getBattleTeamEntity(String team) {
        return new Gson().fromJson(team, BattleTeam.class);
    }

    private BattleFakeGroupEntity dbGetGroup(int groupId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            Query query = session.createNativeQuery("select * from dson_main.battle_fake_group where id =:value", BattleFakeGroupEntity.class);
            query.setParameter("value", groupId);
            List<BattleFakeGroupEntity> aTGroup = query.getResultList();

            return aTGroup.isEmpty() ? null : aTGroup.get(0);
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }

        return null;
    }

    private List<UserEntity> dbGetUser(BattleFakeGroupEntity tGroup) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            String strUserIds = tGroup.getUsers();
            strUserIds = strUserIds.substring(1, strUserIds.length() - 1);
            List<UserEntity> testUser = session.createNativeQuery("select * from dson.user where id in (" + strUserIds + ")", UserEntity.class).getResultList();

            return testUser;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }

        return null;
    }

    private UserOblivionEntity dbGetTower1(int userId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            List<UserOblivionEntity> oUser = session.createNativeQuery("select * from dson.user_oblivion where user_id =" + userId, UserOblivionEntity.class).getResultList();
            return oUser.get(0);
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }
        return null;
    }

    private UserTower2Entity dbGetTower2(int userId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            List<UserTower2Entity> oUser = session.createNativeQuery("select * from dson.user_tower2 where user_id =" + userId, UserTower2Entity.class).getResultList();
            return oUser.get(0);
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }
        return null;
    }

    private boolean dbUpdateAvg(BattleFakeAvgNewEntity aAvg) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            Query query = session.createNativeQuery("update battle_fake_avg_new set num_win=:par1 , avg_round_end=:par2 where id=:par3");
            query.setParameter("par1", aAvg.getNumWin());
            query.setParameter("par2", aAvg.getAvgRoundEnd());
            query.setParameter("par3", aAvg.getId());
            query.executeUpdate();
            session.getTransaction().commit();

            return true;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }

        return false;
    }

    private boolean dbUpdateTowerAvg(BattleFakeAvgTowerEntity aAvg) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            Query query = session.createNativeQuery("update battle_fake_avg_tower set num_win=:par1 , avg_round_end=:par2, tower_level =:tower_level, tower =:tower  where id=:par3");
            query.setParameter("par1", aAvg.getNumWin());
            query.setParameter("par2", aAvg.getAvgRoundEnd());
            query.setParameter("par3", aAvg.getId());
            query.setParameter("tower_level", aAvg.getTowerLevel());
            query.setParameter("tower", aAvg.getTower());
            query.executeUpdate();
            session.getTransaction().commit();

            return true;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }

        return false;
    }

    private void setAMAvgInfo(HeroInfoEntity[] aHero, long avgId,
                              List<Map<Integer, BattleFakeInfoEntity>> aLMFakeInfo, int team, boolean isBot) {
        if (aHero == null) return;
        int index = 0;
        for (HeroInfoEntity hero : aHero) {
            if (hero == null) continue;
            int heroId = hero.id;
            int heroKey = hero.heroId;
            BattleFakeAvgInfoEntity aAvgInfo = new BattleFakeAvgInfoEntity(avgId, heroId, heroKey, team);
            if (isBot) {
                aAvgInfo.setHeroId(heroId + index);
                index++; // lam cach nay vi tower co quai chung heroid =) Fk
            }
            aLMFakeInfo.forEach(aMFakeInfo -> {
                aAvgInfo.setAvgDamage(aAvgInfo.getAvgDamage() + aMFakeInfo.get(heroId).getTotalDamage()); //Sát thương tổng TB
                aAvgInfo.setAvgDamageNormal(aAvgInfo.getAvgDamageNormal() + aMFakeInfo.get(heroId).getTotalDamageNormal()); //Sát thương thường TB
                aAvgInfo.setAvgDamageDot(aAvgInfo.getAvgDamageDot() + aMFakeInfo.get(heroId).getTotalDamageDot()); //Sát thương đốt(độc,..) TB
                aAvgInfo.setAvgHpHeal(aAvgInfo.getAvgHpHeal() + aMFakeInfo.get(heroId).getTotalHpHeal()); //Tổng hồi máu TB
                aAvgInfo.setAvgMaxDamageTurn(aAvgInfo.getAvgMaxDamageTurn() + aMFakeInfo.get(heroId).getMaxDamageTurn()); //Sát thương max theo lượt TB
                aAvgInfo.setAvgRoundAlive(aAvgInfo.getAvgRoundAlive() + aMFakeInfo.get(heroId).getRoundAlive()); //Turn còn sống TB
                aAvgInfo.setAvgNumAttackNormal(aAvgInfo.getAvgNumAttackNormal() + aMFakeInfo.get(heroId).getNumAttackNormal()); //Số lần đánh thường TB
                aAvgInfo.setAvgNumActive(aAvgInfo.getAvgNumActive() + aMFakeInfo.get(heroId).getNumActive()); //Số lần skill active TB
                aAvgInfo.setAvgNumPassive1(aAvgInfo.getAvgNumPassive1() + aMFakeInfo.get(heroId).getNumPassive1()); //Số lần skill bị động 1 TB
                aAvgInfo.setAvgNumPassive2(aAvgInfo.getAvgNumPassive2() + aMFakeInfo.get(heroId).getNumPassive2()); //Số lần skill bị động 2 TB
                aAvgInfo.setAvgNumPassive3(aAvgInfo.getAvgNumPassive3() + aMFakeInfo.get(heroId).getNumPassive3()); //Số lần skill bị động 3 TB
                aAvgInfo.setAvgNumLostTurn(aAvgInfo.getAvgNumLostTurn() + aMFakeInfo.get(heroId).getNumLostTurn()); //Số lần mất lượt TB
                aAvgInfo.setAvgNumStun(aAvgInfo.getAvgNumStun() + aMFakeInfo.get(heroId).getNumStun()); //Số lần choáng TB
                aAvgInfo.setAvgNumStone(aAvgInfo.getAvgNumStone() + aMFakeInfo.get(heroId).getNumStone()); //Số lần hóa đá TB
                aAvgInfo.setAvgNumFreeze(aAvgInfo.getAvgNumFreeze() + aMFakeInfo.get(heroId).getNumFreeze()); //Số lần đóng băng TB
                aAvgInfo.setAvgNumFear(aAvgInfo.getAvgNumFear() + aMFakeInfo.get(heroId).getNumFear()); //Số lần hoảng sợ TB
                aAvgInfo.setAvgNumWeaken(aAvgInfo.getAvgNumWeaken() + aMFakeInfo.get(heroId).getNumWeaken()); //Số lần tàn phế TB
                aAvgInfo.setAvgNumExhaust(aAvgInfo.getAvgNumExhaust() + aMFakeInfo.get(heroId).getNumExhaust()); //Số lần suy nhược TB
//            aAvgInfo.setAvgNumMark(aAvgInfo.getAvgNumMark() + aMFakeInfo.get(heroId).getNumMark() / aLMFakeInfo.size()); //Số lần khắc dấu TB
            });

            aAvgInfo.setAvgDamage(aAvgInfo.getAvgDamage() / aLMFakeInfo.size()); //Sát thương tổng TB
            aAvgInfo.setAvgDamageNormal(aAvgInfo.getAvgDamageNormal() / aLMFakeInfo.size()); //Sát thương thường TB
            aAvgInfo.setAvgDamageDot(aAvgInfo.getAvgDamageDot() / aLMFakeInfo.size()); //Sát thương đốt(độc,..) TB
            aAvgInfo.setAvgHpHeal(aAvgInfo.getAvgHpHeal() / aLMFakeInfo.size()); //Tổng hồi máu TB
            aAvgInfo.setAvgMaxDamageTurn(aAvgInfo.getAvgMaxDamageTurn() / aLMFakeInfo.size()); //Sát thương max theo lượt TB
            aAvgInfo.setAvgRoundAlive(aAvgInfo.getAvgRoundAlive() / aLMFakeInfo.size()); //Turn còn sống TB
            aAvgInfo.setAvgNumAttackNormal(aAvgInfo.getAvgNumAttackNormal() / aLMFakeInfo.size()); //Số lần đánh thường TB
            aAvgInfo.setAvgNumActive(aAvgInfo.getAvgNumActive() / aLMFakeInfo.size()); //Số lần skill active TB
            aAvgInfo.setAvgNumPassive1(aAvgInfo.getAvgNumPassive1() / aLMFakeInfo.size()); //Số lần skill bị động 1 TB
            aAvgInfo.setAvgNumPassive2(aAvgInfo.getAvgNumPassive2() / aLMFakeInfo.size()); //Số lần skill bị động 2 TB
            aAvgInfo.setAvgNumPassive3(aAvgInfo.getAvgNumPassive3() / aLMFakeInfo.size()); //Số lần skill bị động 3 TB
            aAvgInfo.setAvgNumLostTurn(aAvgInfo.getAvgNumLostTurn() / aLMFakeInfo.size()); //Số lần mất lượt TB
            aAvgInfo.setAvgNumStun(aAvgInfo.getAvgNumStun() / aLMFakeInfo.size()); //Số lần choáng TB
            aAvgInfo.setAvgNumStone(aAvgInfo.getAvgNumStone() / aLMFakeInfo.size()); //Số lần hóa đá TB
            aAvgInfo.setAvgNumFreeze(aAvgInfo.getAvgNumFreeze() / aLMFakeInfo.size()); //Số lần đóng băng TB
            aAvgInfo.setAvgNumFear(aAvgInfo.getAvgNumFear() / aLMFakeInfo.size()); //Số lần hoảng sợ TB
            aAvgInfo.setAvgNumWeaken(aAvgInfo.getAvgNumWeaken() / aLMFakeInfo.size()); //Số lần tàn phế TB
            aAvgInfo.setAvgNumExhaust(aAvgInfo.getAvgNumExhaust() / aLMFakeInfo.size()); //Số lần suy nhược TB
//            aAvgInfo.setAvgNumMark(aAvgInfo.getAvgNumMark() + aMFakeInfo.get(heroId).getNumMark() / aLMFakeInfo.size()); //Số lần khắc dấu TB
            DBJPA.save(aAvgInfo);
        }
    }

    private boolean dbUpdateQueue(long uBattleFakeId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            Query query = session.createNativeQuery("delete from battle_fake_queue_new where user_battle_fake_id =:par1");
            query.setParameter("par1", uBattleFakeId);
            query.executeUpdate();
            query = session.createNativeQuery("update user_battle_fake set is_done = 1 where id =:par1");
            query.setParameter("par1", uBattleFakeId);
            query.executeUpdate();
            session.getTransaction().commit();

            return true;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }

        return false;
    }
}
