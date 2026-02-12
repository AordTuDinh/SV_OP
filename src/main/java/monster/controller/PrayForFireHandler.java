package monster.controller;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import grep.database.DBJPA;
import grep.log.Logs;
import monster.config.CfgClanFire;
import monster.config.CfgClanRaid;
import monster.config.lang.Lang;
import monster.dao.mapping.ClanEntity;
import monster.dao.mapping.ClanFireEntity;
import monster.dao.mapping.ClanRaidEntity;
import monster.dao.mapping.UserClanEntity;
import monster.protocol.CommonProto;
import monster.service.battle.dependence.BattleConfig;
import monster.service.monitor.ClanMonitor;
import protocol.Pbmethod;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public class PrayForFireHandler extends AHandler {
    static final String KEY_DATA = "user_clan";
    UserClanEntity userClan;
    ClanEntity clan;

    @Override
    public AHandler newInstance() {
        return new PrayForFireHandler();
    }

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(PRAY_FIRE, PRAY_FIRE_BATTLE, PRAY_FIRE_BONUS, PRAY_FIRE_TOP, PRAY_FIRE_SIGNUP);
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
        clan = ClanMonitor.getClan(user.getClan());
        if (clan == null || clan.getRaidLevel() <= 60) {
            addErrResponse(getLang(Lang.pray_require));
            return;
        }
        if (clan.getFire() == null) {
            addErrResponse(getLang(Lang.no_permission));
            return;
        }
        userClan = mUser.getCache().getUserClan(this, mUser);
        if (userClan == null) return;

        try {
            switch (actionId) {
                case PRAY_FIRE:
                    status();
                    break;
                case PRAY_FIRE_SIGNUP:
                    signUp();
                    break;
                case PRAY_FIRE_TOP:
                    topDamage();
                    break;
                case PRAY_FIRE_BATTLE:
                    battle();
                    break;
                case PRAY_FIRE_BONUS:
                    listBonus();
                    break;
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    //region Handle service
    void listBonus() {
        ClanFireEntity fire = clan.getFire();
        List<ClanFireEntity.DamageEntity> aDamage = fire.getADamage();
        long totalDamage = aDamage.stream().mapToLong(ClanFireEntity.DamageEntity::getDamage).sum();
        long[] bonusRate = CfgClanFire.getBonusRate(totalDamage);
        long[] shardBonus = fire.getShardBonus();
        Pbmethod.ListCommonVector.Builder builder = Pbmethod.ListCommonVector.newBuilder();
        {
            builder.addAVector(Pbmethod.CommonVector.newBuilder().addAString("1")
                    .addAllALong(Arrays.asList(3l, 2l, shardBonus[0], shardBonus[1])).addAllALong(Arrays.asList(3l, 1l, 6l, bonusRate[0] * 2500 / 10)).build());
        }
        {
            builder.addAVector(Pbmethod.CommonVector.newBuilder().addAString("2")
                    .addAllALong(Arrays.asList(3l, 2l, shardBonus[0], shardBonus[1])).addAllALong(Arrays.asList(3l, 1l, 6l, bonusRate[0] * 2400 / 10)).build());
        }
        {
            builder.addAVector(Pbmethod.CommonVector.newBuilder().addAString("3")
                    .addAllALong(Arrays.asList(3l, 2l, shardBonus[0], shardBonus[1])).addAllALong(Arrays.asList(3l, 1l, 6l, bonusRate[0] * 2300 / 10)).build());
        }
        {
            builder.addAVector(Pbmethod.CommonVector.newBuilder().addAString("4-10")
                    .addAllALong(Arrays.asList(3l, 2l, shardBonus[0], shardBonus[1])).addAllALong(Arrays.asList(3l, 1l, 6l, bonusRate[0] * 2200 / 10)).build());
        }
        {
            builder.addAVector(Pbmethod.CommonVector.newBuilder().addAString("11-20")
                    .addAllALong(Arrays.asList(3l, 2l, shardBonus[0], shardBonus[1])).addAllALong(Arrays.asList(3l, 1l, 6l, bonusRate[0] * 2100 / 10)).build());
        }
        {
            builder.addAVector(Pbmethod.CommonVector.newBuilder().addAString("21-N")
                    .addAllALong(Arrays.asList(3l, 2l, shardBonus[0], shardBonus[1])).addAllALong(Arrays.asList(3l, 1l, 6l, bonusRate[0] * 2000 / 10)).build());
        }
        addResponse(builder.build());
    }

    void status() {
        ClanFireEntity fire = clan.getFire();
        Pbmethod.ListCommonVector.Builder builder = Pbmethod.ListCommonVector.newBuilder();
        {
            builder.addAVector(Pbmethod.CommonVector.newBuilder()
                    .addALong(fire.isSignUp() ? 1 : 2).addALong(fire.countdown()).addALong(fire.getTotalTime()).build());
        }
        {
            Pbmethod.CommonVector.Builder cmm = Pbmethod.CommonVector.newBuilder();
            List<ClanFireEntity.DamageEntity> aDamage = fire.getADamage();
            long totalDamage = aDamage.stream().mapToLong(ClanFireEntity.DamageEntity::getDamage).sum();
            long[] bonusRate = CfgClanFire.getBonusRate(totalDamage);
            ClanFireEntity.DamageEntity myDamage = aDamage.stream().filter(damageEntity -> damageEntity.getUserId() == user.getId()).findFirst().orElse(null);
            cmm.addALong(myDamage == null ? 0 : 1);
            cmm.addALong(bonusRate[0] * 10 - 100).addALong(bonusRate[1]).addALong(totalDamage);
            cmm.addALong(fire.getMonsterId());
            cmm.addALong(userClan.getNumberAtk()).addALong(CfgClanFire.config.maxAtk).addALong(userClan.getFeeFire());
            builder.addAVector(cmm);
        }
        addResponse(builder.build());
    }

    void signUp() {
        ClanFireEntity fire = clan.getFire();
        if (!fire.isSignUp()) {
            addErrResponse(getLang(Lang.pray_time_over));
            return;
        }
        List<ClanFireEntity.DamageEntity> aDamage = fire.getADamage();
        for (ClanFireEntity.DamageEntity damageEntity : aDamage) {
            if (damageEntity.getUserId() == user.getId()) {
                addResponse(null);
                return;
            }
        }
        if (aDamage.size() >= 50) {
            addErrResponse("Đạt tối đa 50 thuyền viên đăng ký");
            return;
        }
        if (fire.signUp(user)) {
            addResponse(null);
        } else addErrResponse();
    }

    private void history() {
        int raidLevel = (int) CommonProto.parseCommonVector(requestData).getALong(0);
        ClanRaidEntity raid = (ClanRaidEntity) DBJPA.getUnique("clan_raid", ClanRaidEntity.class, "clan_id", user.getClan(), "level", raidLevel);
        if (raid == null) addResponse(Pbmethod.PbListUser.newBuilder().build());
        else {
            List<ClanRaidEntity.DamageEntity> aTop = new Gson().fromJson(raid.getDataDamage(), new TypeToken<List<ClanRaidEntity.DamageEntity>>() {
            }.getType());
            aTop.sort(Comparator.comparing(ClanRaidEntity.DamageEntity::getDamage).reversed());
            if (aTop == null) addResponse(Pbmethod.PbListUser.newBuilder().build());
            else {
                Pbmethod.PbListUser.Builder builder = Pbmethod.PbListUser.newBuilder();
                for (int i = 0; i < aTop.size(); i++) {
                    Pbmethod.PbUser.Builder pbUser = aTop.get(i).toProto();
                    if (i + 1 == 1)
                        pbUser.getInfoBuilder().addAllALong(Arrays.asList(1L, (long) CfgClanRaid.config.final1Gold.get(raidLevel - 1), 3L, 1L, 6L, (long) CfgClanRaid.config.final1Coin.get(raidLevel - 1)));
                    else if (i + 1 == 2)
                        pbUser.getInfoBuilder().addAllALong(Arrays.asList(1L, (long) CfgClanRaid.config.final2Gold.get(raidLevel - 1), 3L, 1L, 6L, (long) CfgClanRaid.config.final2Coin.get(raidLevel - 1)));
                    else if (i + 1 == 3)
                        pbUser.getInfoBuilder().addAllALong(Arrays.asList(1L, (long) CfgClanRaid.config.final3Gold.get(raidLevel - 1), 3L, 1L, 6L, (long) CfgClanRaid.config.final3Coin.get(raidLevel - 1)));
                    else if (i + 1 <= 10)
                        pbUser.getInfoBuilder().addAllALong(Arrays.asList(1L, (long) CfgClanRaid.config.final10Gold.get(raidLevel - 1), 3L, 1L, 6L, (long) CfgClanRaid.config.final10Coin.get(raidLevel - 1)));
                    else if (i + 1 <= 15)
                        pbUser.getInfoBuilder().addAllALong(Arrays.asList(1L, (long) CfgClanRaid.config.final15Gold.get(raidLevel - 1), 3L, 1L, 6L, (long) CfgClanRaid.config.final15Coin.get(raidLevel - 1)));
                    else if (i + 1 <= 20)
                        pbUser.getInfoBuilder().addAllALong(Arrays.asList(1L, (long) CfgClanRaid.config.final20Gold.get(raidLevel - 1), 3L, 1L, 6L, (long) CfgClanRaid.config.final20Coin.get(raidLevel - 1)));
                    else
                        pbUser.getInfoBuilder().addAllALong(Arrays.asList(1L, (long) CfgClanRaid.config.final30Gold.get(raidLevel - 1), 3L, 1L, 6L, (long) CfgClanRaid.config.final30Coin.get(raidLevel - 1)));
                    builder.addAUser(pbUser);
                }
                addResponse(builder.build());
            }
        }
    }

    void topDamage() {
        ClanFireEntity clanFire = clan.getFire();
        if (clanFire == null) addErrResponse();
        else addResponse(clanFire.getTopDamage());
    }

    void battle() {
        ClanFireEntity fire = clan.getFire();
        if (fire.isSignUp()) {
            addErrResponse(getLang(Lang.pray_not_battle_time));
            return;
        }
        List<Long> heroIds = CommonProto.parseCommonVector(requestData).getALongList();
        if (heroIds.size() != BattleConfig.TEAM_INPUT) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }
        clan.fireAttack(this, mUser, userClan, heroIds);
    }
    //endregion

    //region Logic
    //endregion

    //region Database Access
    //endregion

}
