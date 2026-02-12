package monster.config.penum;

public enum EventRewardType {

    ARENA_CRYSTAL_DAILY(1),
    ARENA_TRIAL_SEASON(2),
    ARENA_CRYSTAL_SEASON(3),
    ARENA_SWAP_SEASON(4),
    ;

    public int value;

    EventRewardType(int value) {
        this.value = value;
    }

}
