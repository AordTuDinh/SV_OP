package monster.object;

import lombok.Builder;
import monster.config.CfgLabyrinth;
import monster.config.penum.LabyrinthMapType;
import monster.service.battle.common.entity.HeroInfoEntity;
import monster.service.battle.dependence.IMath;
import protocol.Pbmethod;

import java.util.List;

@Builder
public class LabyrinthMap {
    public int type, row, slotIndex;
    public BattleTeam team;
    public List<HeroInfoEntity> aHero;
    public List<Long> aBonus;

    public boolean isPlayerPosition(int row, int slotIndex) {
        return this.row == row && this.slotIndex == slotIndex;
    }

    public boolean isValidPath(int row, int slotIndex) {
        if (this.row == row + 1) {
            if (row == 0) { // ô khởi đầu
                return true;
            } else if (row % 2 == 1) { // số ô 2
                if (row == 9) return true;
                if (slotIndex == 0) return this.slotIndex <= 1;
                else if (slotIndex == 1) return this.slotIndex >= 1;
            }
            // số ô 3
            if (slotIndex == 0) return this.slotIndex == 0;
            else if (slotIndex == 2) return this.slotIndex == 1;
            return true;
        }
        return false;
    }

    public Pbmethod.PbLabyrinthStage.Builder toProto(int playerRow, int playerSlotIndex) {
        Pbmethod.PbLabyrinthStage.Builder builder = Pbmethod.PbLabyrinthStage.newBuilder();
        builder.setRow(this.row);
        builder.setSlotIndex(this.slotIndex);
        builder.setType(getShowType(playerRow, playerSlotIndex));
        if (aBonus != null) builder.addAllABonus(aBonus);
        if (team != null) { // small monster or big monster
            if (team.aPet != null && team.aPet.length > 0 && team.aPet[0] != null) {
                builder.setPetId(team.aPet[0].getPetId()).setPetTier(team.aPet[0].getTier());
            }
            long totalPower = 0;
            for (HeroInfoEntity hero : team.aHero) {
                if (hero == null) builder.addAHero(Pbmethod.PbHero.newBuilder().build());
                else {
                    builder.addAHero(hero.toProto());
                    totalPower += IMath.getPower(hero.point);
                }
            }
            builder.setAtkPower(totalPower);
        } else if (aHero != null) { // choose support hero
            for (HeroInfoEntity hero : aHero) {
                if (hero == null) builder.addAHero(Pbmethod.PbHero.newBuilder().build());
                else builder.addAHero(hero.toProto().setInfo(0, (int) IMath.getPower(hero.point)));
            }
        }
        builder.setValidPath(isValidPath(playerRow, playerSlotIndex));
        builder.setPlayerPosition(isPlayerPosition(playerRow, playerSlotIndex));
        return builder;
    }

    //Dùng cho tính năng peak of time
    public Pbmethod.PbLabyrinthStage.Builder toProto() {
        Pbmethod.PbLabyrinthStage.Builder builder = Pbmethod.PbLabyrinthStage.newBuilder();
        builder.setType(this.type);

        if (team != null) { // small monster or big monster
            if (team.aPet != null && team.aPet.length > 0 && team.aPet[0] != null) {
                builder.setPetId(team.aPet[0].getPetId()).setPetTier(team.aPet[0].getTier());
            }
            long totalPower = 0;
            for (HeroInfoEntity hero : team.aHero) {
                if (hero == null) builder.addAHero(Pbmethod.PbHero.newBuilder().build());
                else {
                    builder.addAHero(hero.toProto());
                    totalPower += IMath.getPower(hero.point);
                }
            }
            builder.setAtkPower(totalPower);
        } else if (aHero != null) { // choose support hero
            for (HeroInfoEntity hero : aHero) {
                if (hero == null) builder.addAHero(Pbmethod.PbHero.newBuilder().build());
                else builder.addAHero(hero.toProto().setInfo(0, (int) IMath.getPower(hero.point)));
            }
        }

        return builder;
    }

    public int getShowType(int playerRow, int playerSlotIndex) {
        LabyrinthMapType mapType = LabyrinthMapType.get(type);
        if (mapType == LabyrinthMapType.BROWN_FLAG || mapType == LabyrinthMapType.RED_FLAG) {
            if (playerRow + 2 < this.row) return -1; // blind mode, không nhìn xa quá 2 ô
        }
        if (this.row == playerRow + 1 && !isValidPath(playerRow, playerSlotIndex)) return -1;
        if (this.row <= playerRow) return -1;
        return type;
    }
}
