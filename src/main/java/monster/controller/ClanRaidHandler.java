package monster.controller;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import grep.database.DBJPA;
import grep.log.Logs;
import monster.config.CfgClanRaid;
import monster.config.lang.Lang;
import monster.dao.mapping.ClanEntity;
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

public class ClanRaidHandler extends AHandler {
    static final String KEY_DATA = "user_clan";
    UserClanEntity userClan;
    ClanEntity clan;

    @Override
    public AHandler newInstance() {
        return new ClanRaidHandler();
    }

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(CLAN_RAID_BATTLE, CLAN_RAID_STATUS, CLAN_RAID_TOP_DAMAGE, CLAN_RAID_HISTORY, CLAN_RAID_HISTORY);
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
        if (clan == null || clan.getRaid() == null) {
            addErrResponse(getLang(Lang.no_permission));
            return;
        }
        userClan = mUser.getCache().getUserClan(this, mUser);
        if (userClan == null) return;

        try {
            switch (actionId) {
                case CLAN_RAID_STATUS:
                    status();
                    break;
                case CLAN_RAID_TOP_DAMAGE:
                    topDamage();
                    break;
                case CLAN_RAID_BATTLE:
                    battle();
                    break;
                case CLAN_RAID_HISTORY:
                    history();
                    break;
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    //region Handle service
    void history() {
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

    void status() {
        ClanRaidEntity raid = clan.getRaid();
        if (raid.getLevel() <= 60) {
            long remainTime = userClan.getRaidRemainTime();
            int feeStatus = remainTime == 0 ? 0 : userClan.getRaidFee();
            if (feeStatus > 90) feeStatus = -1;
            if (raid.percentHp() == 0) feeStatus = -1;
            addResponse(Pbmethod.CommonVector.newBuilder().addALong(raid.getLevel()).addALong(raid.getMonsterId()).addALong(raid.getPower()).addALong(raid.percentHp())
                    .addALong(remainTime).addALong(feeStatus).build());
        } else addResponse(Pbmethod.CommonVector.newBuilder().addALong(61).addALong(0).addALong(0).addALong(0)
                .addALong(0).addALong(0).build());
    }

    void topDamage() {
        ClanRaidEntity raid = clan.getRaid();
        if (raid == null) addErrResponse();
        else addResponse(raid.getTopDamage());
    }

    void battle() {
        List<Long> heroIds = CommonProto.parseCommonVector(requestData).getALongList();
        if (heroIds.size() != BattleConfig.TEAM_INPUT) {
            addErrResponse(getLang(Lang.err_params));
            return;
        }
        clan.raidAttack(this, mUser, userClan, heroIds);
    }
    //endregion

    //region Logic
    //endregion

    //region Database Access
    //endregion

}
