package monster.service.battle.dependence;

import com.google.gson.Gson;
import grep.database.DBJPA;
import grep.helper.DateTime;
import grep.helper.Filer;
import grep.log.Logs;
import lombok.NoArgsConstructor;
import monster.config.penum.BattleType;
import monster.dao.mapping.BattleFakeLogEntity;
import monster.dao.mapping.BattleLogEntity;
import monster.dao.mapping.BattleTestEntity;
import monster.dao.mapping.UserEntity;
import monster.protocol.CommonProto;
import monster.protocol.pbentity.PbJBattleResult;
import monster.protocol.pbentity.PbJListBattleResult;
import monster.service.battle.common.AMode;
import monster.service.battle.common.entity.HeroBattleEntity;
import monster.service.battle.dependence.entity.SimulateResult;
import protocol.Pbmethod;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

// để serialize thì không được có AMode và proto???
// mode: để lấy thông tin điểm sau trận đấu của 2 bên
@NoArgsConstructor
public class BattleResultEntity {
    public BattleType battleType = BattleType.NONE;
    public List<AMode> aMode = new ArrayList<>();
    public long battleId;
    public List<SimulateResult> aResult = new ArrayList<>();
    public int[] results = new int[2];
    public Pbmethod.PbListBattleResult.Builder builder = Pbmethod.PbListBattleResult.newBuilder();
    public PbJListBattleResult aJListResult = new PbJListBattleResult();
    public BattleTestEntity battleInput;
    public long atkPower = 0;

    public void setBattleId(long battleId) {
        this.battleId = battleId;
        builder.setBattleId(battleId);
        aJListResult.setBattleId(battleId);
    }

    public BattleResultEntity setBattleType(BattleType battleType) {
        this.battleType = battleType;
        return this;
    }

    public BattleResultEntity addBattle(AMode mode, protocol.Pbmethod.PbBattleResult.Builder battleResult, PbJBattleResult aJBattleResult) {
        int teamWin = mode.getTeamWin() - 1;
        if (teamWin < 0) teamWin = 1;
        this.aResult.add(mode.setEndBattleInfo(new SimulateResult()));
        this.aMode.add(mode);
        this.results[teamWin]++;
        this.builder.addABattle(battleResult);
        if (aJBattleResult != null) this.aJListResult.addABattle(aJBattleResult);
        if (atkPower < mode.atkPower) {
            atkPower = mode.atkPower;
        }
        return this;
    }

    public AMode getMode() {
        return aMode.get(0);
    }

    public int getTeamWin() {
        if (results[0] > results[1]) return 1;
        return 2;
    }

    public boolean isWin() {
        return getTeamWin() == 1;
    }

    public boolean isDraw() {
        return results[0] == results[1];
    }

    public long getHighestDamage() {
        if (aMode.isEmpty()) return 0;
        return aMode.get(aMode.size() - 1).highestTotalDamage;
    }

    public List<HeroBattleEntity> getAllHeroes() {
        List<HeroBattleEntity> allHeroes = new ArrayList<>(getMode().getAtkTeam());
        allHeroes.addAll(getMode().getDefTeam());

        return allHeroes;
    }

    //region Proto
    public Pbmethod.PbListBattleResult.Builder toProto(UserEntity attacker, UserEntity defender, String title) {
        if (attacker != null) {
            builder.setAttacker(CommonProto.getCommonIntVectorProto(Arrays.asList(attacker.getId(),
                    attacker.getAvatarType(), attacker.getAvatar(), attacker.getLevel()), Arrays.asList(attacker.getName())));
        }
        if (defender != null) {
            builder.setDefender(CommonProto.getCommonIntVectorProto(Arrays.asList(defender.getId(),
                    defender.getAvatarType(), defender.getAvatar(), defender.getLevel()), Arrays.asList(defender.getName())));
        }
        builder.setTeamWin(getTeamWin());
        saveLog(title);
        return builder;
    }

    public Pbmethod.PbListBattleResult.Builder toProto(UserEntity attacker, UserEntity defender, String title, boolean isFake) {
        if (attacker != null) {
            builder.setAttacker(CommonProto.getCommonIntVectorProto(Arrays.asList(attacker.getId(),
                    attacker.getAvatarType(), attacker.getAvatar(), attacker.getLevel()), Arrays.asList(attacker.getName())));
        }
        if (defender != null) {
            builder.setDefender(CommonProto.getCommonIntVectorProto(Arrays.asList(defender.getId(),
                    defender.getAvatarType(), defender.getAvatar(), defender.getLevel()), Arrays.asList(defender.getName())));
        }
        builder.setTeamWin(getTeamWin());
        saveLogFake(title);

        return builder;
    }

    public PbJListBattleResult toPbJ(UserEntity attacker, UserEntity defender, String title) {
        if (attacker != null) {
            aJListResult.setAttacker(attacker);
        }
        if (defender != null) {
            aJListResult.setDefender(defender);
        }
        aJListResult.setTeamWin(getTeamWin());
        saveLog(title);

        return aJListResult;
    }

    private void saveLog(String title) {
        try {
            String formatDate = DateTime.getDateyyyyMMdd(new Date());
            BattleLogEntity log = new BattleLogEntity(String.format("[%s]", title), battleType.value);
            if (DBJPA.save(log)) {
                File file = new File(battleType.logPath + "/" + formatDate + "/");
                if (!file.exists()) file.mkdirs();

                builder.setBattleId(log.getId());
                aJListResult.setBattleId(log.getId());
                this.battleId = log.getId();
                Filer.saveBinFile(battleType.logPath + "/" + formatDate + "/" + log.getId(), builder.build().toByteArray());
                Filer.saveFile(battleType.logPath + "/" + formatDate + "/" + log.getId() + ".input", new Gson().toJson(battleInput));
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    private void saveLogFake(String title) {
        try {
            String formatDate = DateTime.getDateyyyyMMdd(new Date());
            BattleFakeLogEntity log = new BattleFakeLogEntity(String.format("[%s]", title), battleType.value); // builder.build().toByteArray()
            if (DBJPA.save(log)) {
                File file = new File("battlefakelogs/" + formatDate + "/");
                if (!file.exists()) file.mkdirs();

                builder.setBattleId(log.getId());
                this.battleId = log.getId();
                Filer.saveBinFile("battlefakelogs/" + formatDate + "/" + log.getId(), builder.build().toByteArray());
                Filer.saveFile("battlefakelogs/" + formatDate + "/" + log.getId() + ".input", new Gson().toJson(battleInput));
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    public Pbmethod.PbListBattleResult.Builder toProto(UserEntity attacker, String title) {
        return toProto(attacker, null, title);
    }

    public PbJListBattleResult toPbJ(UserEntity attacker, String title) {
        return toPbJ(attacker, null, title);
    }

    //endregion
}
