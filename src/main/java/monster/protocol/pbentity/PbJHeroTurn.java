package monster.protocol.pbentity;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class PbJHeroTurn {
    private int round, team, position, anger;
    private List<PbJHeroAttack> aAttack = new ArrayList<>();

    public PbJHeroTurn setRound(int round){
        this.round = round;

        return this;
    }

    public PbJHeroTurn setTeam(int team){
        this.team = team;

        return this;
    }

    public PbJHeroTurn setPosition(int position){
        this.position = position;

        return this;
    }

    public PbJHeroTurn setAnger(int anger){
        this.anger = anger;

        return this;
    }

    public void addAAttack(PbJHeroAttack value){
        this.aAttack.add(value);
    }
}
