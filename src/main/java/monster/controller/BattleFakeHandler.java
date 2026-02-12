package monster.controller;

import grep.database.DBJPA;
import grep.helper.DateTime;
import grep.helper.Filer;
import grep.helper.GUtil;
import grep.log.Logs;
import monster.config.CfgArenaCrystal;
import monster.config.CfgOblivion;
import monster.config.CfgServer;
import monster.config.lang.Lang;
import monster.config.penum.TeamType;
import monster.dao.mapping.*;
import monster.dao.mapping.main.ResOblivionTowerEntity;
import monster.dao.mapping.main.ResTower2Entity;
import monster.object.BattleTeam;
import monster.protocol.CommonProto;
import monster.server.AppConfig;
import monster.service.battle.common.entity.HeroInfoEntity;
import monster.service.battle.dependence.IMath;
import monster.service.monitor.UserOnline;
import monster.service.user.UserTeam;
import net.sf.json.JSONArray;
import protocol.Pbmethod;

import javax.persistence.EntityManager;
import javax.persistence.Query;
import java.util.*;

public class BattleFakeHandler extends AHandler {
    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(BATTLE_FAKE_ADD_GROUP, BATTLE_FAKE_STATUS, BATTLE_FAKE_ATTACK,
                BATTLE_TOWER_LOG, BATTLE_FAKE_INFO_AVG, BATTLE_FAKE_INFO_BATTLE, BATTLE_FAKE_INFO_BATTLE_DETAIL, BATTLE_FAKE_HISTORY, BATTLE_FAKE_REPLAY,
                AUTO_BATTLE_TOWER);
        actions.forEach(action -> mHandler.put(action, this));
    }

    @Override
    public AHandler newInstance() {
        return new BattleFakeHandler();
    }

    @Override
    public void handle(protocol.Pbmethod.ResponseData.Builder response, String session, int actionId, byte[] requestData) {
        super.handle(response, session, actionId, requestData);

        try {
            switch (actionId) {
                case BATTLE_FAKE_STATUS: // khong lam
                    status();
                    break;
                case BATTLE_FAKE_ATTACK:
                    attack();
                    break;
                case BATTLE_FAKE_INFO_AVG:
                    infoAvg();
                    break;
                case BATTLE_FAKE_INFO_BATTLE:
                    infoBattle();
                    break;
                case BATTLE_FAKE_INFO_BATTLE_DETAIL:
                    infoBattleDetail();
                    break;
                case BATTLE_FAKE_HISTORY:
                    history();
                    break;
                case BATTLE_FAKE_ADD_GROUP: // khong lam
                    addGroup();
                    break;
                case BATTLE_FAKE_REPLAY: // khong lam
                    replayBattleFake();
                    break;
                case BATTLE_TOWER_LOG:
                    towerAttack();
                    break;
                case AUTO_BATTLE_TOWER:
                    towerAutoAttack();
                    break;
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    //region Handle service
    void addGroup() {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        List<String> aStr = CommonProto.parseCommonVector(requestData).getAStringList();
        BattleFakeGroupEntity aGroup = new BattleFakeGroupEntity(aLong.toString(), aStr.get(0));
        if (!dbAddGroup(aGroup)) {
            addErrResponse("Thất bại");
            return;
        }
        addErrResponse("Thành công");
    }

    void status() {
        //Declare
        List<BattleFakeGroupEntity> listTestGroup = DBJPA.getList(CfgServer.DB_MAIN + "battle_fake_group", BattleFakeGroupEntity.class);
        List<String> aStr = new ArrayList<>();
        List<Long> aLong = new ArrayList<>();

        //Check null
        if (listTestGroup == null || listTestGroup.isEmpty()) {
            addErrResponse("null roi kia`");
            return;
        }

        listTestGroup.forEach(group -> {
            aStr.add(group.getDesc());
            aLong.add((long) group.getId());
        });

        //Client
        addResponse(protocol.Pbmethod.CommonVector.newBuilder().addAllALong(aLong).addAllAString(aStr).build());
    }

    void attack() {
        if (!AppConfig.cfg.battleFake) return;
        //Declare
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int userId = aLong.get(0).intValue();
        int groupId = aLong.get(1).intValue();
        int numberAttack = aLong.get(2).intValue();

        UserEntity dbAttUser = UserOnline.getDbUser(userId);
        BattleFakeGroupEntity tGroup = dbGetGroup(groupId);
        List<UserEntity> defUsers = dbGetUser(tGroup);
        UserBattleFakeEntity newUBattleFake = new UserBattleFakeEntity(userId, groupId, numberAttack, 0, 0, 0);
        if (!DBJPA.save(newUBattleFake)) {
            addErrResponse("Chưa lưu được thông tin uBattleFake id = " + newUBattleFake.getId());
            return;
        }

        if (!DBJPA.save(new BattleFakeQueueNewEntity(newUBattleFake.getId()))) {
            addErrResponse("Chưa lưu được BattleFakeQueue");
            return;
        }

        //Check null
        if (tGroup == null || dbAttUser == null) {
            addErrResponse();
            return;
        }

        UserArenaCrystalEntity attUserArena = CfgArenaCrystal.getArenaCrystal(dbAttUser.getServer(), userId);
        if (attUserArena == null) {
            addErrResponse("User tấn công chưa setup đội hình");
            return;
        }

        BattleTeam myTeam = attUserArena.getDefTeamEntity();

        if (myTeam == null || !myTeam.isOk()) {
            addErrResponse("User tấn công chưa setup đội hình");
            return;
        }

        if (defUsers == null) {
            addErrResponse("Không tìm thấy data của user phòng thủ nào trong group");
            return;
        }

        for (UserEntity defUser : defUsers) {
            UserArenaCrystalEntity defUserArena = CfgArenaCrystal.getArenaCrystal(defUser.getServer(), defUser.getId());
            if (defUserArena == null) {
                addErrResponse("User phòng thủ userId = " + defUser.getId() + " chưa setup đội hình");
                return;
            }

            BattleTeam defTeam = attUserArena.getDefTeamEntity();

            if (defTeam == null || !defTeam.isOk()) {
                addErrResponse("User phòng thủ userId = " + defUser.getId() + " chưa setup đội hình");
                return;
            }

        }

        //Client
        addResponse(getCommonVector(newUBattleFake.getId()));
    }

    void towerAutoAttack() {
        if (!AppConfig.cfg.battleFakeTower) return;
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int userId = aLong.get(0).intValue();
        int towerFrom = aLong.get(1).intValue();
        int towerTo = aLong.get(2).intValue();
        int towerType = aLong.get(3).intValue();
        if (towerFrom < towerTo) {
            addErrResponse("level tháp sau phải lớn hơn tháp trước");
            return;
        }
        UserBattleFakeEntity newUBattleFake = new UserBattleFakeEntity(userId, -1, 0, towerFrom, towerType, towerTo);
        if (!DBJPA.save(newUBattleFake)) {
            addErrResponse("Chưa lưu được thông tin uBattleFake id = " + newUBattleFake.getId());
            return;
        }
        if (!DBJPA.save(new BattleFakeQueueNewEntity(newUBattleFake.getId()))) {
            addErrResponse("Chưa lưu được BattleFakeQueue");
            return;
        }
        //Client
        addResponse(getCommonVector(newUBattleFake.getId()));
    }

    void towerAttack() {
        if (!AppConfig.cfg.battleFakeTower) return;
        //Declare
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int tower = aLong.get(0).intValue();
        int userId = aLong.get(1).intValue();
        int levelTower = aLong.get(2).intValue();
        int numberAttack = aLong.get(3).intValue();
        UserEntity dbAttUser = UserOnline.getDbUser(userId);
        UserBattleFakeEntity newUBattleFake = new UserBattleFakeEntity(userId, 0, numberAttack, levelTower, tower, 0);
        if (!DBJPA.save(newUBattleFake)) {
            addErrResponse("Chưa lưu được thông tin uBattleFake id = " + newUBattleFake.getId());
            return;
        }

        if (!DBJPA.save(new BattleFakeQueueNewEntity(newUBattleFake.getId()))) {
            addErrResponse("Chưa lưu được BattleFakeQueue");
            return;
        }

        UserArenaCrystalEntity attUserArena = CfgArenaCrystal.getArenaCrystal(dbAttUser.getServer(), userId);
        if (attUserArena == null) {
            addErrResponse("User tấn công chưa setup đội hình");
            return;
        }

        BattleTeam myTeam = attUserArena.getDefTeamEntity();

        if (myTeam == null || !myTeam.isOk()) {
            addErrResponse("User tấn công chưa setup đội hình");
            return;
        }

        //Client
        addResponse(getCommonVector(newUBattleFake.getId()));
    }

    void infoAvg() {
        //Declare
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        long avgId = aLong.get(0);
        List<BattleFakeAvgInfoEntity> aLAvgInfo = dbGetAvgInfo(avgId);
        if (aLAvgInfo == null) {
            addErrResponse();
            return;
        }
        Pbmethod.ListCommonVector.Builder builder = Pbmethod.ListCommonVector.newBuilder();
        aLAvgInfo.forEach(aAvgInfo -> builder.addAVector(getCommonVector(aAvgInfo.getInfo())));
        addResponse(builder.build());
    }

    void infoBattle() {
        //Declare
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        long avgId = aLong.get(0);
        BattleFakeAvgNewEntity aAvg = dbGetAvg(avgId);
        if (aAvg == null) {
            addErrResponse();
            return;
        }
        List<BattleFakeEntity> aLFake = dbGetBattleFake(avgId);
        if (aLFake == null) {
            addErrResponse();
            return;
        }
        addResponse(getCommonVector(getBattleResults(aLFake)));
    }

    void infoBattleDetail() {
        //Declare
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        long battleId = aLong.get(0);
        List<BattleFakeInfoEntity> aLFakeInfo = dbGetFakeInfo(battleId);
        if (aLFakeInfo == null) {
            addErrResponse();
            return;
        }
        Pbmethod.ListCommonVector.Builder builder = Pbmethod.ListCommonVector.newBuilder();
        aLFakeInfo.forEach(aFakeInfo -> builder.addAVector(Pbmethod.CommonVector.newBuilder().addAllALong(aFakeInfo.getInfo()).addAString(aFakeInfo.getRoundStartPercentHp())));
        addResponse(builder.build());
    }

    void history() {
        //Declare
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int uBattleFakeId = aLong.get(0).intValue();
        UserBattleFakeEntity uBattleFake = dbGetUBattleFake(uBattleFakeId);

        if (uBattleFake == null) {
            addErrResponse();
            return;
        }

        if (uBattleFake.getIsDone() == 0) {
            addErrResponse("Chưa tính toán xong!");
            return;
        }

        int userId = uBattleFake.getUserId();
        int groupId = uBattleFake.getGroupId();
        int numberAttack = uBattleFake.getNumberAttack();
        UserEntity dbAttUser = UserOnline.getDbUser(userId);
        List<UserEntity> defUsers = new JSONArray();
        if (groupId != 0) { // chay vao battle fake cua phuong
            BattleFakeGroupEntity tGroup = dbGetGroup(groupId);
            defUsers = dbGetUser(tGroup);
            //Check null
            if (defUsers == null || tGroup == null || dbAttUser == null) {
                addErrResponse();
                return;
            }
        } else { // chay vao battle tower cua Tu

        }


        UserArenaCrystalEntity attUserArena = CfgArenaCrystal.getArenaCrystal(dbAttUser.getServer(), userId);
        if (attUserArena == null) {
            addErrResponse(getLang(Lang.user_team_not_found));
            return;
        }

        BattleTeam myTeam = attUserArena.getDefTeamEntity();

        //Client
        protocol.Pbmethod.PbListUser.Builder builder = protocol.Pbmethod.PbListUser.newBuilder();
        Pbmethod.PbUser.Builder attPbUser = dbAttUser.toProto().toBuilder();
        BattleTeam.toPbUserProto(attPbUser, myTeam);
        attPbUser.setInfo(getCommonVector(uBattleFake.getId()));
        builder.addAUser(attPbUser);
        if (groupId != 0) { // chay vao battle fake cua phuong
            defUsers.forEach(defUser -> {
                BattleFakeAvgNewEntity aAvg = dbGetAvg(uBattleFakeId, defUser.getId());
                if (aAvg == null) {
                    addErrResponse();
                    return;
                }
                Pbmethod.PbUser.Builder defPbUser = defUser.toProto().toBuilder();
                BattleTeam.toPbUserProto(defPbUser, UserTeam.getBattleTeam(defUser.getId(), TeamType.ARENA_CRYSTAL_DEF));
                defPbUser.setInfo(Pbmethod.CommonVector.newBuilder().addALong(aAvg.getId())
                        .addALong(aAvg.getNumWin()).addALong(numberAttack));
                builder.addAUser(defPbUser);
            });
        } else { // chay vao battle tower cua Tu
            BattleFakeAvgNewEntity aAvg = dbGetAvgBytower(uBattleFakeId, uBattleFake.getLevelTower(), uBattleFake.getTower());
            if (aAvg == null) {
                addErrResponse();
                return;
            }
            Pbmethod.PbUser.Builder defPbUser = Pbmethod.PbUser.newBuilder();
            defPbUser.setName("Tháp " + uBattleFake.getTower() + " Tầng : " + uBattleFake.getLevelTower());
            HeroInfoEntity[] defTeam = new HeroInfoEntity[6];
            if (uBattleFake.getTower() == 1) {
                ResOblivionTowerEntity oblivionTowerEntity = CfgOblivion.getOblivion(uBattleFake.getLevelTower());
                defTeam = oblivionTowerEntity.getAMonster();
            } else {
                ResTower2Entity tower2 = CfgOblivion.getTower2(uBattleFake.getLevelTower());
                defTeam = tower2.getAMonster();
            }
            long power = 0;
            for (HeroInfoEntity heroEntity : defTeam) {
                if (heroEntity != null) {
                    defPbUser.addTeam(heroEntity.protoTeamHero());
                    power += IMath.getPower(heroEntity.point);
                } else defPbUser.addTeam(protocol.Pbmethod.PbTeamHeroInfo.newBuilder());
            }
            defPbUser.setPower(power);
            defPbUser.setInfo(Pbmethod.CommonVector.newBuilder().addALong(aAvg.getId())
                    .addALong(aAvg.getNumWin()).addALong(numberAttack));
            builder.addAUser(defPbUser);
        }
        addResponse(builder.build());
    }

    void replayBattleFake() {
        long battleId = CommonProto.parseCommonVector(requestData).getALong(0);
        BattleFakeLogEntity battleFakeLog = (BattleFakeLogEntity) DBJPA.getUnique("battle_fake_log", BattleFakeLogEntity.class, "id", battleId);
        if (battleFakeLog == null) addErrResponse(getLang(Lang.battle_not_found));
        else {
            String tmp = DateTime.getDateyyyyMMdd(battleFakeLog.getDateCreated());
            byte[] data = Filer.readBinFile("battlefakelogs/" + tmp + "/" + battleId);
            if (data == null || data.length < 10) addErrResponse(getLang(Lang.battle_not_found));
            else {
                addRawResponse(BATTLE_FAKE_REPLAY, data);
            }
        }
    }

    //endregion

    //region Logic
    private List<Long> getBattleResults(List<BattleFakeEntity> aLFake) {
        List<Long> result = new ArrayList<>();
        aLFake.forEach(aFake -> {
            result.add(aFake.getBattleId());
            result.add((long) aFake.getIsWin());
        });

        return result;
    }

//    private BattleFakeAvgInfoEntity cntAvgInfo(long avgId, int heroId, List<BattleFakeEntity> aLFake, List<Map<Integer, BattleFakeInfoEntity>> aLMFakeInfo) {
//
//        BattleFakeAvgInfoEntity aAvgInfo = new BattleFakeAvgInfoEntity(avgId, heroId);
//        aLMFakeInfo.forEach(aMFakeInfo -> {
//            aAvgInfo.setAvgDamage(aAvgInfo.getAvgDamage() + aMFakeInfo.get(heroId).getTotalDamage() / aLMFakeInfo.size()); //Sát thương tổng TB
//            aAvgInfo.setAvgDamageNormal(aAvgInfo.getAvgDamageNormal() + aMFakeInfo.get(heroId).getTotalDamageNormal() / aLMFakeInfo.size()); //Sát thương thường TB
//            aAvgInfo.setAvgDamageDot(aAvgInfo.getAvgDamageDot() + aMFakeInfo.get(heroId).getTotalDamageDot() / aLMFakeInfo.size()); //Sát thương đốt(độc,..) TB
//            aAvgInfo.setAvgHpHeal(aAvgInfo.getAvgHpHeal() + aMFakeInfo.get(heroId).getTotalHpHeal() / aLMFakeInfo.size()); //Tổng hồi máu TB
//            aAvgInfo.setAvgMaxDamageTurn(aAvgInfo.getAvgMaxDamageTurn() + aMFakeInfo.get(heroId).getMaxDamageTurn() / aLMFakeInfo.size()); //Sát thương max theo lượt TB
//            aAvgInfo.setAvgTurnAlive(aAvgInfo.getAvgTurnAlive() + aMFakeInfo.get(heroId).getTurnAlive() / aLMFakeInfo.size()); //Turn còn sống TB
//            aAvgInfo.setAvgNumAttackNormal(aAvgInfo.getAvgNumAttackNormal() + aMFakeInfo.get(heroId).getNumAttackNormal() / aLMFakeInfo.size()); //Số lần đánh thường TB
//            aAvgInfo.setAvgNumActive(aAvgInfo.getAvgNumActive() + aMFakeInfo.get(heroId).getNumActive() / aLMFakeInfo.size()); //Số lần skill active TB
//            aAvgInfo.setAvgNumPassive1(aAvgInfo.getAvgNumPassive1() + aMFakeInfo.get(heroId).getNumPassive1() / aLMFakeInfo.size()); //Số lần skill bị động 1 TB
//            aAvgInfo.setAvgNumPassive2(aAvgInfo.getAvgNumPassive2() + aMFakeInfo.get(heroId).getNumPassive2() / aLMFakeInfo.size()); //Số lần skill bị động 2 TB
//            aAvgInfo.setAvgNumPassive3(aAvgInfo.getAvgNumPassive3() + aMFakeInfo.get(heroId).getNumPassive3() / aLMFakeInfo.size()); //Số lần skill bị động 3 TB
//            aAvgInfo.setAvgNumLostTurn(aAvgInfo.getAvgNumLostTurn() + aMFakeInfo.get(heroId).getNumLostTurn() / aLMFakeInfo.size()); //Số lần mất lượt TB
//            aAvgInfo.setAvgNumStun(aAvgInfo.getAvgNumStun() + aMFakeInfo.get(heroId).getNumStun() / aLMFakeInfo.size()); //Số lần choáng TB
//            aAvgInfo.setAvgNumStone(aAvgInfo.getAvgNumStone() + aMFakeInfo.get(heroId).getNumStone() / aLMFakeInfo.size()); //Số lần hóa đá TB
//            aAvgInfo.setAvgNumFreeze(aAvgInfo.getAvgNumFreeze() + aMFakeInfo.get(heroId).getNumFreeze() / aLMFakeInfo.size()); //Số lần đóng băng TB
//            aAvgInfo.setAvgNumFear(aAvgInfo.getAvgNumFear() + aMFakeInfo.get(heroId).getNumFear() / aLMFakeInfo.size()); //Số lần hoảng sợ TB
//            aAvgInfo.setAvgNumWeaken(aAvgInfo.getAvgNumWeaken() + aMFakeInfo.get(heroId).getNumWeaken() / aLMFakeInfo.size()); //Số lần tàn phế TB
//            aAvgInfo.setAvgNumExhaust(aAvgInfo.getAvgNumExhaust() + aMFakeInfo.get(heroId).getNumExhaust() / aLMFakeInfo.size()); //Số lần suy nhược TB
////            aAvgInfo.setAvgNumMark(aAvgInfo.getAvgNumMark() + aMFakeInfo.get(heroId).getNumMark() / aLMFakeInfo.size()); //Số lần khắc dấu TB
//        });
//
//        if (!dbUpdateEntity(aAvgInfo)) {
//            addErrResponse("Chưa lưu được thông tin trung bình avgId = " + avgId + ", heroId: " + heroId);
//        }
//
//        return aAvgInfo;
//    }

//    private Map<Integer, BattleFakeAvgInfoEntity> getAMAvgInfo(BattleTeam battleTeam, long avgId, List<BattleFakeEntity> aLFake,
//                                                               List<Map<Integer, BattleFakeInfoEntity>> aLMFakeInfo) {
//        Map<Integer, BattleFakeAvgInfoEntity> aMAvgInfo = new HashMap<>();
//        for (int i = 0; i < battleTeam.getAHero().length; i++) {
//            int heroId = battleTeam.getAHero()[i].id;
//            aMAvgInfo.put(heroId, cntAvgInfo(avgId, heroId, aLFake, aLMFakeInfo));
//        }
//
//        return aMAvgInfo;
//    }

//    private List<UserEntity> getDefUsers(List<BattleFakeUserEntity> aTUser) {
//        List<UserEntity> aLUser = new ArrayList<>();
//
//        for (BattleFakeUserEntity tUser : aTUser) {
//            UserEntity dbUser = UserOnline.getDbUser(tUser.getId());
//            if (dbUser != null) {
//                aLUser.add(dbUser);
//            }
//        }
//
//        return aLUser;
//    }
    //endregion

    //region Database access
    private BattleFakeAvgNewEntity dbGetAvg(long avgId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            Query query = session.createNativeQuery("select * from battle_fake_avg_new where id =:value", BattleFakeAvgNewEntity.class);
            query.setParameter("value", avgId);
            List<BattleFakeAvgNewEntity> aLAvg = query.getResultList();

            return aLAvg.get(0);
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }

        return null;
    }

    private BattleFakeAvgNewEntity dbGetAvg(long uBattleFakeId, long defenderId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            Query query = session.createNativeQuery("select * from battle_fake_avg_new where user_battle_fake_id =:value1 and defender_id=:value2 and avg_round_end > 0", BattleFakeAvgNewEntity.class);
            query.setParameter("value1", uBattleFakeId);
            query.setParameter("value2", defenderId);
            List<BattleFakeAvgNewEntity> aLAvg = query.getResultList();

            return aLAvg.get(0);
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }

        return null;
    }

    private BattleFakeAvgNewEntity dbGetAvgBytower(long uBattleFakeId, long towerLever, long tower) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            Query query = session.createNativeQuery("select * from battle_fake_avg_new where user_battle_fake_id =:user_battle_fake_id and tower_level=:towerLever and tower =:tower", BattleFakeAvgNewEntity.class);
            query.setParameter("user_battle_fake_id", uBattleFakeId);
            query.setParameter("towerLever", towerLever);
            query.setParameter("tower", tower);
            List<BattleFakeAvgNewEntity> aLAvg = query.getResultList();

            return aLAvg.get(0);
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }

        return null;
    }

    private String listAvgId(long uBattleFakeId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            Query query = session.createNativeQuery("select id from battle_fake_avg_new where user_battle_fake_id =:value");
            query.setParameter("value", uBattleFakeId);
            List<Long> aLAvgInfo = query.getResultList();
            if (aLAvgInfo.isEmpty()) return null;
            String aStr = aLAvgInfo.toString();
            return "(" + aStr.substring(1, aStr.length() - 1) + ")";
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }

        return null;
    }

    private List<BattleFakeAvgInfoEntity> dbGetAvgInfo(long avgId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            Query query = session.createNativeQuery("select * from battle_fake_avg_info where avg_id =:par1", BattleFakeAvgInfoEntity.class);
            query.setParameter("par1", avgId);
            List<BattleFakeAvgInfoEntity> aLAvgInfo = query.getResultList();

            return aLAvgInfo;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }

        return null;
    }

    private List<BattleFakeInfoEntity> dbGetFakeInfo(long battleId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            Query query = session.createNativeQuery("select * from battle_fake_info where battle_id =:par1", BattleFakeInfoEntity.class);
            query.setParameter("par1", battleId);
            List<BattleFakeInfoEntity> aLFakeInfo = query.getResultList();

            return aLFakeInfo;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }

        return null;
    }

    private List<BattleFakeEntity> dbGetBattleFake(long avgId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            Query query = session.createNativeQuery("select * from battle_fake where avg_id =:value", BattleFakeEntity.class);
            query.setParameter("value", avgId);
            List<BattleFakeEntity> aLFake = query.getResultList();

            return aLFake;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }

        return null;
    }

//    private TestGroupEntity dbGetAllGroup() {
//        EntityManager session = null;
//        try {
//            session = DBJPA.getEntityManager();
//            List<TestGroupEntity> aTGroup = session.createNativeQuery("select * from test_group ", TestGroupEntity.class).getResultList();
//
//            return aTGroup.get(0);
//        } catch (Exception ex) {
//            Logs.error(GUtil.exToString(ex));
//        } finally {
//            closeSession(session);
//        }
//
//        return null;
//    }

    private BattleFakeGroupEntity dbGetGroup(int groupId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            Query query = session.createNativeQuery("select * from dson_main.battle_fake_group where id =:value", BattleFakeGroupEntity.class);
            query.setParameter("value", groupId);
            List<BattleFakeGroupEntity> aTGroup = query.getResultList();

            return aTGroup.get(0);
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }

        return null;
    }

    private boolean dbAddGroup(BattleFakeGroupEntity aGroup) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            Query query = session.createNativeQuery("insert into dson_main.battle_fake_group (users,`desc`) values (:par1,:par2)");
            query.setParameter("par1", aGroup.getUsers());
            query.setParameter("par2", aGroup.getDesc());
            query.executeUpdate();
            session.getTransaction().commit();
            return true;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }

        return false;
    }

    private UserBattleFakeEntity dbGetUBattleFake(int uBattleFakeId) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            Query query = session.createNativeQuery("select * from user_battle_fake where id =:value", UserBattleFakeEntity.class);
            query.setParameter("value", uBattleFakeId);
            List<UserBattleFakeEntity> aLUBattleFake = query.getResultList();


            return aLUBattleFake == null || aLUBattleFake.isEmpty() ? null : aLUBattleFake.get(0);
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }

        return null;
    }

    private List<UserEntity> dbGetUser(BattleFakeGroupEntity tGroup) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            String strUserIds = tGroup.getUsers();
            strUserIds = strUserIds.substring(1, strUserIds.length() - 1);
            List<UserEntity> testUser = session.createNativeQuery("select * from user where id in (" + strUserIds + ")", UserEntity.class).getResultList();

            return testUser;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }

        return null;
    }

//    public boolean dbUpdateEntity(Object value) {
//        EntityManager session = null;
//        try {
//            session = DBJPA.getEntityManager();
//            session.getTransaction().begin();
//            session.persist(value);
//            session.getTransaction().commit();
//
//            return true;
//        } catch (Exception ex) {
//            Logs.error(GUtil.exToString(ex));
//        } finally {
//            closeSession(session);
//        }
//
//        return false;
//    }

//    public boolean dbUpdateAvg(BattleFakeAvgEntity aAvg) {
//        EntityManager session = null;
//        try {
//            session = DBJPA.getEntityManager();
//            session.getTransaction().begin();
//            Query query = session.createNativeQuery("update battle_fake_avg set num_win=:par1 , avg_round_end=:par2 where id=:par3");
//            query.setParameter("par1", aAvg.getNumWin());
//            query.setParameter("par2", aAvg.getAvgRoundEnd());
//            query.setParameter("par3", aAvg.getId());
//            session.getTransaction().commit();
//
//            return true;
//        } catch (Exception ex) {
//            Logs.error(GUtil.exToString(ex));
//        } finally {
//            closeSession(session);
//        }
//
//        return false;
//    }

//    public List<UserBattleFakeEntity> getLUBattleFake() {
//        EntityManager session = null;
//        try {
//            session = DBJPA.getEntityManager();
//            List<UserBattleFakeEntity> aList = session.createNativeQuery("select * from user_battle_fake where is_done = 0",UserBattleFakeEntity.class).getResultList();
//
//            return aList;
//        } catch (Exception ex) {
//            Logs.error(GUtil.exToString(ex));
//        } finally {
//            closeSession(session);
//        }
//
//        return null;
//    }

//    public boolean dbUpdateUBFakeIsDone(long uBattleFakeId) {
//        EntityManager session = null;
//        try {
//            session = DBJPA.getEntityManager();
//            session.getTransaction().begin();
//            Query query = session.createNativeQuery("update battle_fake_avg set is_done = 1 where id =:par1");
//            query.setParameter("par1", uBattleFakeId);
//            session.getTransaction().commit();
//
//            return true;
//        } catch (Exception ex) {
//            Logs.error(GUtil.exToString(ex));
//        } finally {
//            closeSession(session);
//        }
//
//        return false;
//    }
    //endregion
}
