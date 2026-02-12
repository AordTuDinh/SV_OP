package monster.protocol.pbentity;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class PbJBattleResult {
    private int teamWin;
    private List<PbJBattleHero> team1 = new ArrayList<>();
    private List<PbJBattleHero> team2= new ArrayList<>();
    private List<PbJHeroTurn> aTurn= new ArrayList<>();
    private Long team1Point;
    private Long team2Point;
    private int star;
    private int heroSilver;
    private int maxRound;
    private List<Long> team1Statistic= new ArrayList<>();
    private List<Long> team2Statistic= new ArrayList<>();
    private List<Integer> buffTeam= new ArrayList<>();
    private PbJBattleHero atkPet;
    private PbJBattleHero defPet;

    public int getTeam1Count(){
        return this.team1.size();
    }

    public int getTeam2Count(){
        return this.team2.size();
    }

    public void addBuffTeam(int value){
        this.buffTeam.add(value);
    }

    public void addTeam1(PbJBattleHero hero){
        this.team1.add(hero);
    }

    public void addTeam2(PbJBattleHero hero){
        this.team2.add(hero);
    }

    public void addATurn(PbJHeroTurn value){
        this.aTurn.add(value);
    }
}
