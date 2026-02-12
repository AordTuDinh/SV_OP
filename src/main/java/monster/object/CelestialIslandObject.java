package monster.object;

import java.util.ArrayList;
import java.util.List;

public class CelestialIslandObject {
    public List<Integer> idBoss = new ArrayList<>();
    public List<Integer> levelBoss = new ArrayList<>();
    public List<Long> currHp = new ArrayList<>();
    public List<Long> hp = new ArrayList<>();
    public int typeIsland;
    public int idIsland;
    public int enableAttack;// 0 disable, 1 enable
    //boss
    public int currAssast, maxAssast;
}