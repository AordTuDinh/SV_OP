package monster.config.penum;

public enum Status {
    BLOCK_CHAT(1),
    BLOCK_LOGIN(2),

    MISSION_NONE(0),
    MISSION_FINISH(1),
    MISSION_RECEIVED(2);
    //
    public int value;

    Status(int value) {
        this.value = value;
    }

}
