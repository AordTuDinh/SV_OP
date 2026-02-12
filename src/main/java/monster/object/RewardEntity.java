package monster.object;

import java.util.List;

public class RewardEntity {
    public int[] rank;
    public List<Long> bonus;

    public boolean inRank(int curRank) {
        if (rank[1] == -1) return rank[0] <= curRank;
        return rank[0] <= curRank && curRank <= rank[1];
    }
}
