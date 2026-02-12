package monster.controller;

import com.google.gson.Gson;
import grep.database.DBJPA;
import grep.helper.DateTime;
import grep.helper.GUtil;
import grep.helper.GsonUtil;
import grep.log.Logs;
import monster.config.CfgLabyrinth;
import monster.config.CfgLimitFunction;
import monster.config.CfgServer;
import monster.config.lang.Lang;
import monster.config.penum.EventType;
import monster.config.penum.LabyrinthMapType;
import monster.config.penum.MaterialType;
import monster.dao.mapping.*;
import monster.object.BattleTeam;
import monster.object.LabyrinthHero;
import monster.object.LabyrinthMap;
import monster.object.MyUser;
import monster.protocol.CommonProto;
import monster.service.battle.common.AMode;
import monster.service.battle.common.entity.HeroBattleEntity;
import monster.service.battle.common.entity.HeroInfoEntity;
import monster.service.battle.dependence.*;
import monster.service.monitor.BossMonitor;
import monster.service.monitor.EventMonitor;
import monster.service.user.Actions;
import monster.service.user.Bonus;
import protocol.Pbmethod;

import javax.persistence.EntityManager;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Mê cung mới
 */
public class LabyrinthHandler extends AHandler {
    private final String KEY_DATA = "relic";
    private final String KEY_DATA_RELIC = "relicCache";
    private int eventId = 1;
    private UserLabyrinthEntity uLabyrinth;

    @Override
    public AHandler newInstance() {
        return new LabyrinthHandler();
    }

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(LABYRINTH_STATUS, LABYRINTH_ATTACK, LABYRINTH_CHOOSE_RELIC, LABYRINTH_CHOOSE_SUPPORT,
                LABYRINTH_FOUNTAIN, LABYRINTH_UPSTAIR, LABYRINTH_REVIVE_ITEM, LABYRINTH_HERO_RES, LABYRINTH_TEXT);
        actions.forEach(action -> mHandler.put(action, this));
    }

    @Override
    public void handle(Pbmethod.ResponseData.Builder response, String session, int actionId, byte[] requestData) {
        super.handle(response, session, actionId, requestData);
        if (!validateSession(session)) {
            addResponse(LOGIN_REQUIRE, null);
            return;
        }
        checkTimeMonitor("s");
        if (user.getLevel() < 65) {
            addErrResponse(String.format(getLang(Lang.user_function_level_required), 65));
            return;
        }

        eventId = CfgLabyrinth.getEventId();
        uLabyrinth = getUserLabyrinth();
        if (uLabyrinth != null) {
            try {
                switch (actionId) {
                    case LABYRINTH_STATUS:
                        status();
                        break;
                    case LABYRINTH_ATTACK:
                        attack();
                        break;
                    case LABYRINTH_CHOOSE_RELIC:
                        chooseRelic();
                        break;
                    case LABYRINTH_CHOOSE_SUPPORT: // chọn tướng
                        chooseSupport();
                        break;
                    case LABYRINTH_FOUNTAIN: // + 50% hp all hero
                        fountain();
                        break;
                    case LABYRINTH_UPSTAIR: // lên tầng
                        upstairs();
                        break;
                    case LABYRINTH_HERO_RES: // hồi sinh random hero
                        heroRes();
                        break;
                    case LABYRINTH_REVIVE_ITEM:
                        reviveItem();
                        break;
                    case LABYRINTH_TEXT:
                        addResponse(Pbmethod.CommonVector.newBuilder()
                                .addAString("Ốc sên:\"Nhận một thuyền viên hỗ trợ\" ")
                                .addAString("Cơm rang : \"Mọi thuyền viên sống sót đều được hồi phục 50% máu\"")
                                .addAString("Lọ hồi sinh:  \"Hồi sinh  một thuyền viên bất kỳ, nếu không có thuyền viên nào bị chết thì sẽ hồi phục toàn bộ máu của thuyền viên bị thương nặng nhất\"")
                                .build());
                        break;
                }
            } catch (Exception ex) {
                Logs.error(ex);
            }
        } else {
            addErrResponse();
        }
    }

    //region Handle service

    /**
     * Sử dụng item hồi sinh tất cả tướng
     */
    private void reviveItem() {
        UserMaterialEntity uMaterial = mUser.getResources().getMaterial(MaterialType.LABYRINTH_REVIVE_ITEM);
        if (uMaterial.getNumber() <= 0) {
            addErrResponse(getLang(Lang.err_not_enough_material));
            return;
        }
        Map<Integer, LabyrinthHero> mHero = uLabyrinth.getMHero();
        List<LabyrinthHero> aHero = mHero.values().stream().collect(Collectors.toList());
        LabyrinthHero aliveHero = aHero.stream().filter(hero -> hero.percentHp < LabyrinthHero.MAX_PERCENT_HP).findFirst().orElse(null);
        if (aliveHero == null) {
            addErrResponse("Không có thuyền viên nào cần hồi sinh");
            return;
        }

        List<Long> aBonus = Bonus.receiveListItem(mUser, KEY_DATA + "_revive", Bonus.viewMaterial(MaterialType.LABYRINTH_REVIVE_ITEM, -1));
        if (aBonus.isEmpty()) {
            addErrResponse();
        } else {
            Pbmethod.ListCommonVector.Builder builder = Pbmethod.ListCommonVector.newBuilder();
            builder.addAVector(getCommonVector(aBonus));
            {
                Pbmethod.CommonVector.Builder cmm = Pbmethod.CommonVector.newBuilder();
                for (LabyrinthHero hero : aHero) {
                    if (!hero.isFullHp()) {
                        hero.percentHp = LabyrinthHero.MAX_PERCENT_HP;
                        cmm.addALong(hero.id).addALong(hero.percentHp);
                    }
                }
                uLabyrinth.fileUpdateMyHeroes(new Gson().toJson(mHero));
                builder.addAVector(cmm);
            }
            addResponse(builder.build());
        }
    }

    /**
     * Sử dụng item hồi sinh 1 tướng ngẫu nhiên
     */
    private void heroRes() {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int row = aLong.get(0).intValue(), slotIndex = aLong.get(1).intValue();
        LabyrinthMap map = uLabyrinth.getMap(row, slotIndex);
        if (LabyrinthMapType.get(map.type) == LabyrinthMapType.HERO_RES && map.isValidPath(uLabyrinth.getPosRow(), uLabyrinth.getPosSlot())) {
            Map<Integer, LabyrinthHero> mHero = uLabyrinth.getMHero();
            List<LabyrinthHero> aHero = mHero.values().stream().collect(Collectors.toList());
            Collections.shuffle(aHero);
            LabyrinthHero hero = aHero.stream().filter(labyrinthHero -> labyrinthHero.percentHp == 0).findFirst().orElse(null);
            if (hero == null) {
                hero = aHero.stream().min(Comparator.comparing(LabyrinthHero::getPercentHp)).orElse(null);
            }
            if (hero != null) {
                hero.percentHp = 10000;
            }
            if (uLabyrinth.dbUpdate(Arrays.asList("pos_row", row, "pos_slot", slotIndex)) && uLabyrinth.fileUpdateMyHeroes(new Gson().toJson(mHero))) {
                uLabyrinth.setPosRow(row);
                uLabyrinth.setPosSlot(slotIndex);
                if (hero == null) {
                    addResponse(Pbmethod.CommonVector.newBuilder().build());
                } else {
                    addResponse(Pbmethod.CommonVector.newBuilder().addALong(hero.id).addALong(hero.getShowPercentHp()).build());
                }
            }
        } else {
            addErrResponse(getLang(Lang.labyrinth_way_invalid));
        }
    }

    /**
     * lên tầng cao hơn
     */
    private void upstairs() {
        if (uLabyrinth.getFloor() >= CfgLabyrinth.maxFloor) {
            addErrResponse(getLang(Lang.labyrinth_max_stair));
            return;
        }
        if (uLabyrinth.getPosRow() <= 9) {
            addErrResponse("Bạn chưa vượt qua thử thách");
            return;
        }
        int mode = (int) CommonProto.parseCommonVector(requestData).getALong(0);
        if (uLabyrinth.getFloor() != 1 || mode == 0) mode = CfgLabyrinth.mapModeEasy;
        else mode = CfgLabyrinth.mapModeHard;
        String mapData = uLabyrinth.genMap(mUser, uLabyrinth.getMHero(), mode, uLabyrinth.getFloor() + 1);
        if (uLabyrinth.dbUpdate("pos_row", 0, "pos_slot", 0, "floor", uLabyrinth.getFloor() + 1, "map_mode", mode)) {
            uLabyrinth.setPosRow(0);
            uLabyrinth.setPosSlot(0);
            uLabyrinth.setFloor(uLabyrinth.getFloor() + 1);
            uLabyrinth.setMapMode(mode);
            uLabyrinth.fileUpdateMaps(mapData);
            uLabyrinth.setAMap(null);
            addResponse(uLabyrinth.toProto(mUser));

            Actions.save(mUser.getUser(), KEY_DATA, "upstair", "floor", uLabyrinth.getFloor(), "mode", mode);
        } else addErrResponse();
    }

    /**
     * hồi 50% máu tất cả các tướng
     */
    private void fountain() {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int row = aLong.get(0).intValue(), slotIndex = aLong.get(1).intValue();
        LabyrinthMap map = uLabyrinth.getMap(row, slotIndex);
        if (LabyrinthMapType.get(map.type) == LabyrinthMapType.FOUNTAIN && map.isValidPath(uLabyrinth.getPosRow(), uLabyrinth.getPosSlot())) {
            if (uLabyrinth.dbUpdatePos(map.row, map.slotIndex)) {
                int percentBuffFountain = uLabyrinth.getBuffFountain();
                Pbmethod.CommonVector.Builder builder = Pbmethod.CommonVector.newBuilder();
                Map<Integer, LabyrinthHero> mHero = uLabyrinth.getMHero();
                mHero.forEach((idHero, hero) -> {
                    if (hero.percentHp > 0) {
                        hero.percentHp += 5000 + 5000 * percentBuffFountain / 100;
                        if (hero.percentHp > 10000) hero.percentHp = 10000;
                        builder.addALong(hero.id).addALong(hero.getShowPercentHp());
                    }
                });
                uLabyrinth.fileUpdateMyHeroes(new Gson().toJson(mHero));
                addResponse(builder.build());
                Actions.save(mUser.getUser(), KEY_DATA, "fountain", "floor", uLabyrinth.getFloor(), "mode", uLabyrinth.getMapMode(), "pos", row + "_" + slotIndex);
            } else addErrResponse();
        } else {
            addErrResponse(getLang(Lang.labyrinth_way_invalid));
        }
    }

    /**
     * chọn 1 tướng bất kỳ từ hệ thống
     */
    private void chooseSupport() {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int row = aLong.get(0).intValue(), slotIndex = aLong.get(1).intValue(), heroIndex = aLong.get(2).intValue();
        LabyrinthMap map = uLabyrinth.getMap(row, slotIndex);
        if (LabyrinthMapType.get(map.type) == LabyrinthMapType.WAGON && map.isValidPath(uLabyrinth.getPosRow(), uLabyrinth.getPosSlot())) {
            if (heroIndex < 0 || heroIndex > map.aHero.size()) {
                addErrResponse(getLang(Lang.labyrinth_position_invalid));
                return;
            }
            HeroInfoEntity sppHero = map.aHero.get(heroIndex);
            if (addSppHero(sppHero, row, slotIndex)) {
                LabyrinthHero newHero = uLabyrinth.getMyHero(sppHero.id);
                addResponse(newHero.toProto(mUser).build());
            } else addErrResponse();
        } else {
            addErrResponse(getLang(Lang.labyrinth_way_invalid));
        }
    }

    private void status() {
        //Thống kê
        BossServerStatisticEntity statistic = BossMonitor.getStatistic(user.getServer(), new Date());
        if (!statistic.challengeStatus.contains(user.getId())) {
            if (DBJPA.update("boss_server_statistic", Arrays.asList("number_challenge_status", statistic.getNumberChallengeStatus() + 1),
                    Arrays.asList("server_id", user.getServer(), "date_statistic", DateTime.getStartOfDay(new Date())))) {
                statistic.setNumberChallengeStatus(statistic.getNumberChallengeStatus() + 1);
                statistic.challengeStatus.add(user.getId());
            }
        }

        addResponse(uLabyrinth.toProto(mUser));
    }

    /**
     * Nếu gặp mini boss đánh thua sẽ bỏ trốn ???
     */
    private void attack() {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int row = aLong.get(0).intValue(), slotIndex = aLong.get(1).intValue();
        List<Long> heroIds = aLong.subList(2, aLong.size());

        // check valid input id: có heroId và không bị trùng
        for (int i = 0; i < heroIds.size(); i++) {
            if (heroIds.get(i) != 0) {
                for (int j = i + 1; j < heroIds.size(); j++) {
                    if (heroIds.get(j) != 0 && heroIds.get(i) == heroIds.get(j)) {
                        addErrResponse(getLang(Lang.err_params));
                        return;
                    }
                }
            }
        }

        LabyrinthMap map = uLabyrinth.getMap(row, slotIndex);
        if (map == null) {
            addErrResponse(getLang(Lang.labyrinth_position_not_found));
            return;
        }
        if (!LabyrinthMapType.isAtkType(map.type) || !map.isValidPath(uLabyrinth.getPosRow(), uLabyrinth.getPosSlot())) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }

        BattleTeam team = getBattleTeam(mUser, heroIds);
        if (team == null) {
            addErrResponse();
            return;
        }

        // build lại battle thêm các skill từ relic
        BattleBuilder builder = new BattleBuilder(team, map.team);
        builder.getRelicController().addListRelic(uLabyrinth.getListRelic());

        BattleResultEntity battleResult = builder.battle();
        boolean isWin = battleResult.getMode().isAllOpponentDie() ? true : false;
//        if (CfgServer.isTestServer()) isWin = true;
        List<Integer> aRelicId = new ArrayList<>();
        if (isWin && !uLabyrinth.isFinalMap()) {
            aRelicId = CfgLabyrinth.getRandomRelic(map.type);
        }
        if (updateBattle(map, battleResult, isWin)) {
            if (isWin && map.aBonus != null) {
                battleResult.builder.addAllABonus(Bonus.receiveListItem(mUser, KEY_DATA + "_atk", map.aBonus));
            }
            battleResult.builder.setInfo(getCommonIntVector(aRelicId));
            String title = Lang.getTitle("title_labyrinth");
            addResponse(battleResult.toProto(mUser.getUser(), String.format(title, uLabyrinth.getFloor(), uLabyrinth.getPosRow())).build());
            mUser.getCache().set(KEY_DATA_RELIC, aRelicId);
            if (!aRelicId.isEmpty()) {
                DBJPA.rawSQL(String.format("update " + CfgServer.DB_MAIN + "res_relic set number_appear=number_appear+1 where id in (%s)",
                        aRelicId.stream().map(value -> String.valueOf(value)).collect(Collectors.joining(","))));
            }
            DBJPA.rawSQL(String.format("insert into log_labyrinth(user_id, server_id, event_id, map_mode, floor, pos_row, battle_id, is_win, date_created)" +
                            " values(%s,%s,%s,%s,%s,%s,%s,%s,now());", user.getId(), user.getServer(), uLabyrinth.getEventId(), uLabyrinth.getMapMode(),
                    uLabyrinth.getFloor(), uLabyrinth.getPosRow(), battleResult.battleId, isWin ? 1 : 0));

            Actions.save(mUser.getUser(), KEY_DATA, "attack", "floor", uLabyrinth.getFloor(), "mode", uLabyrinth.getMapMode(), "pos", row + "_" + slotIndex, "win", isWin);
            if (uLabyrinth.getPosRow() == 10) {
                EventMonitor.getInstance().addDropItem(user.getId(), EventType.LABYRINTH_ATTACK_LAST_BOSS);
            }
        } else addErrResponse();
    }

    /**
     * Chọn vật phẩm hỗ trợ sau khi vượt ải
     */
    private void chooseRelic() {
        int relicIndex = (int) CommonProto.parseCommonVector(requestData).getALong(0);
        List<Integer> cacheRelicsIds = (List<Integer>) mUser.getCache().get(KEY_DATA_RELIC);
        if (cacheRelicsIds == null || cacheRelicsIds.size() <= relicIndex) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }
        int chooseRelicId = cacheRelicsIds.get(relicIndex);
        List<Integer> relicIds = uLabyrinth.getListRelic();
        relicIds.add(chooseRelicId);
        if (uLabyrinth.dbUpdate("relic", relicIds.toString())) {
            uLabyrinth.setRelic(relicIds.toString());
            addResponse(getCommonVector(cacheRelicsIds.get(relicIndex)));
            mUser.getCache().del(KEY_DATA_RELIC);
            DBJPA.rawSQL(String.format("update " + CfgServer.DB_MAIN + "res_relic set number_choose=number_choose+1 where id=%s", chooseRelicId));
            Actions.save(mUser.getUser(), KEY_DATA, "choose", "id", chooseRelicId);
        } else {
            addErrResponse();
            relicIds.remove(relicIds.size() - 1);
        }
    }
    //endregion

    //region Logic
    private boolean updateBattle(LabyrinthMap map, BattleResultEntity battleResult, boolean isWin) {
        int percentHealAfterBattle = uLabyrinth.getBuffHpAfterBattle(); // buff theo % máu mất
        AMode mode = battleResult.getMode();
        { // team1
            List<HeroBattleEntity> battleTeam = mode.getAtkTeam();
            for (int i = 0; i < battleTeam.size(); i++) {
                HeroBattleEntity hero = battleTeam.get(i);
                if (hero.isHero()) {
                    float percentFloat = hero.point.percentHpFloat();
                    if (percentFloat == 0 && hero.point.getHP() > 0) percentFloat = 0.01f;

                    LabyrinthHero cacheHero = uLabyrinth.getMyHero(hero.id);
                    cacheHero.percentHp = (long) (percentFloat * 100);
                    if (cacheHero.percentHp > 0) {
                        cacheHero.percentHp += (10000 - cacheHero.percentHp) * percentHealAfterBattle / 100;
                    }
                    if (cacheHero.percentHp > 10000) cacheHero.percentHp = 10000; // buff theo % máu mất
                    cacheHero.revive = hero.point.getRevived();
                }
            }
        }
        { // team2
            List<HeroBattleEntity> battleTeam = mode.getDefTeam();
            for (int i = 0; i < battleTeam.size(); i++) {
                HeroBattleEntity hero = battleTeam.get(i);
                if (hero.isHero()) {
                    float percentFloat = hero.point.percentHpFloat();
                    if (percentFloat == 0 && hero.point.getHP() > 0) percentFloat = 0.01f;

                    HeroInfoEntity cacheHero = map.team.getAHero()[i];
                    cacheHero.point.setStartHpPercent(percentFloat);
                    cacheHero.point.set(Point.REVIVED, hero.point.getRevived());
                }
            }
        }
        String strMyHeroes = GsonUtil.toJson(uLabyrinth.getMHero());
        String strMaps = GsonUtil.toJson(uLabyrinth.getAMap());
        if (isWin || map.type == LabyrinthMapType.MINI_BOSS.id) { // nếu miniboss thì quái sẽ bỏ trốn
            if (!uLabyrinth.dbUpdate("pos_row", map.row, "pos_slot", map.slotIndex)) {
                return false;
            }
            uLabyrinth.setPosRow(map.row);
            uLabyrinth.setPosSlot(map.slotIndex);

            // update thông tin cửa khó nhất user đi được
            if (uLabyrinth.getMapMode() == CfgLabyrinth.mapModeHard) {
                if (map.row > uLabyrinth.getMaxHardRow()) {
                    DBJPA.update("user_labyrinth", Arrays.asList("max_hard_row", map.row), Arrays.asList("user_id", uLabyrinth.getUserId()));
                }
            } else {
                if (uLabyrinth.getFloor() >= uLabyrinth.getMaxFloor() && map.row > uLabyrinth.getMaxRow()) {
                    DBJPA.update("user_labyrinth", Arrays.asList("max_floor", uLabyrinth.getFloor(), "max_row", map.row), Arrays.asList("user_id", uLabyrinth.getUserId()));
                }
            }
        }
        uLabyrinth.fileUpdateMyHeroes(strMyHeroes);
        uLabyrinth.fileUpdateMaps(strMaps);
        return true;
    }

    private boolean addSppHero(HeroInfoEntity sppHero, int row, int slotIndex) {
        Map<Integer, LabyrinthHero> mHero = uLabyrinth.getMHero();
        int idHero = -mHero.size();
        sppHero.id = idHero;
        mHero.put(idHero, LabyrinthHero.builder().id(idHero).anger(0).percentHp(10000).hero(sppHero).build());
        String strMyHeroes = GsonUtil.toJson(mHero);
        if (uLabyrinth.dbUpdate(Arrays.asList("pos_row", row, "pos_slot", slotIndex))) {
            uLabyrinth.setPosRow(row);
            uLabyrinth.setPosSlot(slotIndex);
            uLabyrinth.fileUpdateMyHeroes(strMyHeroes);
            return true;
        }
        mHero.remove(idHero);
        return false;
    }

    private UserLabyrinthEntity getUserLabyrinth() {
        UserLabyrinthEntity uLabyrinth = (UserLabyrinthEntity) mUser.getCache().get(KEY_DATA);
        if (uLabyrinth == null) {
            uLabyrinth = dbGetUserLabyrinth();
            if (uLabyrinth == null || !uLabyrinth.getFileData()) {
                addErrResponse();
                return null;
            }
            mUser.getCache().set(KEY_DATA, uLabyrinth);
        }
        if (uLabyrinth.checkNewEvent(mUser, eventId)) {
            return uLabyrinth;
        }
        return null;
    }

    private BattleTeam getBattleTeam(MyUser mUser, List<Long> heroIds) {
        if (heroIds.size() == BattleConfig.TEAM_INPUT) {
            HeroInfoEntity[] teamHero = new HeroInfoEntity[BattleConfig.TEAM_HERO_SIZE];
            UserPetEntity[] teamPet = new UserPetEntity[1];
            teamPet[0] = mUser.getResources().getPet(heroIds.get(BattleConfig.TEAM_INPUT - 1).intValue());
            for (int i = 0; i < BattleConfig.TEAM_INPUT - 1; i++) {
                int idHero = heroIds.get(i).intValue();
                LabyrinthHero labyrinthHero = uLabyrinth.getMyHero(idHero);
                if (labyrinthHero != null && labyrinthHero.percentHp > 0) {
                    if (labyrinthHero.id > 0) {
                        UserHeroEntity uHero = mUser.getResources().getHero(labyrinthHero.id);
                        if (uHero != null) {
                            teamHero[i] = uHero.toHeroInfo();
                            teamHero[i].point.setStartHpPercent((float) labyrinthHero.percentHp / 100);
                            teamHero[i].point.set(Point.REVIVED, labyrinthHero.revive);
                        }
                    } else {
                        teamHero[i] = labyrinthHero.hero.cloneHero();
                        teamHero[i].point.setStartHpPercent((float) labyrinthHero.percentHp / 100);
                        teamHero[i].point.set(Point.REVIVED, labyrinthHero.revive);
                    }
                }
            }
            return BattleTeam.builder().aHero(teamHero).aPet(teamPet).build();
        }
        return BattleTeam.builder().aHero(null).aPet(null).build();
    }

    //endregion

    //region Database
    private UserLabyrinthEntity dbGetUserLabyrinth() {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            List<UserLabyrinthEntity> aLabyrinth = session.createNativeQuery("select * from user_labyrinth where user_id=" + user.getId(), UserLabyrinthEntity.class).getResultList();
            if (aLabyrinth.isEmpty()) {
                UserLabyrinthEntity uLabyrinth = new UserLabyrinthEntity(user, eventId);
                session.getTransaction().begin();
                session.persist(uLabyrinth);
                session.getTransaction().commit();
                return uLabyrinth;
            }
            return aLabyrinth.get(0);
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return null;
    }
    //endregion

}