package monster.config.penum;

public enum QuestType {
    BASIC_SUMMON(1), // done
    HEROIC_SUMMON(2), // done
    HAND_OF_MIDAS(3),
    TAVERN(4), // done
    SEND_HEART(5),
    CASINO(6), // done
    BLACKSMITH(7), // done
    ARENA(8), // done
    CAMPAIGN_REWARD(9), // done
    EVENT_RAID(10), // done
    ;

    public int value;

    QuestType(int value) {
        this.value = value;
    }

}
