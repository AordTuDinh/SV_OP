package monster.service.battle.dependence;

import com.google.gson.Gson;
import grep.database.DBJPA;
import grep.helper.DateTime;
import grep.log.Logs;
import lombok.NoArgsConstructor;
import monster.config.penum.BattleType;
import monster.dao.mapping.BattleLogEntity;
import monster.dao.mapping.BattleTestEntity;
import monster.dao.mapping.UserEntity;
import monster.protocol.CommonProto;
import monster.service.battle.dependence.entity.SimulateResult;
import monster.service.monitor.FileBattleData;
import protocol.Pbmethod;

import java.io.File;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

// để serialize thì không được có AMode và proto???
// mode: để lấy thông tin điểm sau trận đấu của 2 bên

@NoArgsConstructor
public class BattleResultEntityNew implements Serializable {
    BattleType battleType = BattleType.NONE;
    public long battleId;
    public List<SimulateResult> aResult = new ArrayList<>();
    public int[] results = new int[2];
    public long atkPower = 0;

    // log info
    public String logInput;
    public byte[] logBin;

    public transient BattleTestEntity input;

    public void setBattleId(long battleId) {
        this.battleId = battleId;
    }

    public BattleResultEntityNew addBattle(SimulateResult simulateResult) {
//        this.aMode.add(mode);
        int teamWin = simulateResult.teamWin - 1;
        if (teamWin < 0) teamWin = 1;
        this.aResult.add(simulateResult);
        this.results[teamWin]++;
        if (atkPower < simulateResult.atkPower) {
            atkPower = simulateResult.atkPower;
        }
        return this;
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

    //region Proto
    public Pbmethod.PbListBattleResult.Builder toReplayProto() {
        Pbmethod.PbListBattleResult.Builder builder = Pbmethod.PbListBattleResult.newBuilder();
        for (SimulateResult simulateResult : aResult) {
            Pbmethod.PbBattleResult.Builder battleBuilder = Pbmethod.PbBattleResult.newBuilder();
            battleBuilder.setTeamWin(simulateResult.teamWin);
            battleBuilder.addAllBuffTeam(simulateResult.buffTeam);
            simulateResult.team1.forEach(hero -> battleBuilder.addTeam1(hero.toProto()));
            simulateResult.team2.forEach(hero -> battleBuilder.addTeam2(hero.toProto()));
            if (simulateResult.atkPet != null) battleBuilder.setAtkPet(simulateResult.atkPet.toPetProto());
            if (simulateResult.defPet != null) battleBuilder.setDefPet(simulateResult.defPet.toPetProto());
            simulateResult.aTurn.forEach(turn -> battleBuilder.addATurn(turn.toProto()));
            builder.addABattle(battleBuilder);
        }
        builder.setTeamWin(getTeamWin());
        return builder;
    }

    public Pbmethod.PbListBattleResult.Builder toProto(UserEntity attacker, UserEntity defender, String title) {
        Pbmethod.PbListBattleResult.Builder builder = Pbmethod.PbListBattleResult.newBuilder();

        for (SimulateResult simulateResult : aResult) {
            Pbmethod.PbBattleResult.Builder battleBuilder = Pbmethod.PbBattleResult.newBuilder();
            battleBuilder.setTeamWin(simulateResult.teamWin);
            battleBuilder.addAllBuffTeam(simulateResult.buffTeam);
            simulateResult.team1.forEach(hero -> battleBuilder.addTeam1(hero.toProto()));
            simulateResult.team2.forEach(hero -> battleBuilder.addTeam2(hero.toProto()));
            if (simulateResult.atkPet != null) battleBuilder.setAtkPet(simulateResult.atkPet.toPetProto());
            if (simulateResult.defPet != null) battleBuilder.setDefPet(simulateResult.defPet.toPetProto());
            simulateResult.aTurn.forEach(turn -> battleBuilder.addATurn(turn.toProto()));
            builder.addABattle(battleBuilder);
        }

        if (attacker != null) {
            builder.setAttacker(CommonProto.getCommonIntVectorProto(Arrays.asList(attacker.getId(),
                    attacker.getAvatarType(), attacker.getAvatar(), attacker.getLevel()), Arrays.asList(attacker.getName())));
        }
        if (defender != null) {
            builder.setDefender(CommonProto.getCommonIntVectorProto(Arrays.asList(defender.getId(),
                    defender.getAvatarType(), defender.getAvatar(), defender.getLevel()), Arrays.asList(defender.getName())));
        }
        builder.setTeamWin(getTeamWin());
        saveLog(builder, title);
        return builder;
    }

    private void saveLog(Pbmethod.PbListBattleResult.Builder builder, String title) {
        try {
            String formatDate = DateTime.getDateyyyyMMdd(new Date());
            BattleLogEntity log = new BattleLogEntity(String.format("[%s]", title), battleType.value); // builder.build().toByteArray()
            if (DBJPA.save(log)) {
                File file = new File("battlelogs/" + formatDate + "/");
                if (!file.exists()) file.mkdirs();

                builder.setBattleId(log.getId());
                this.battleId = log.getId();

                this.logBin = builder.build().toByteArray();
                this.logInput = new Gson().toJson(input);
//                Files.saveBinFile("battlelogs/" + formatDate + "/" + log.getId(), this.logBin);
//                Files.saveFile("battlelogs/" + formatDate + "/" + log.getId() + ".input", logInput);
                FileBattleData.save(formatDate, log.getId(), this.logBin, logInput);
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    public Pbmethod.PbListBattleResult.Builder toProto(UserEntity attacker, String title) {
        return toProto(attacker, null, title);
    }

    public int getTotalRound() {
        return aResult.stream().mapToInt(result -> result.numberRound).sum();
    }
    //endregion
}
