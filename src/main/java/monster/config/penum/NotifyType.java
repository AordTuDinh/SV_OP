package monster.config.penum;

public enum NotifyType {
    TAVERN(1),
    ASPEN_DUNGEON(2),
    BRAVE_TRIAL(3),
    SUMMON_CIRCLE(4),
    MAIL(5),
    QUEST(6),
    CHALLENGE(7),
    HAND_OF_MIDAS(8),

    CLAN_MILL_COMPLETE(9),
    CLAN_CHECK_IN(10),
    CLAN_WAR(11),
    CLAN_MEMBER_REQUEST(12),

    DIEM_DANH(13),
    FRIEND_REQUEST(14),
    CHAT(15),
    CLAN_RAID(16),
    CHAT_CLAN(17),
    CHAT_RECRUIT(18),
    ARENA_CRYSTAL(19),
    ARENA_TRIAL(20),
    CHAT_ADMIN(21),
    CHAT_SERVER(22),
    HERO_EXPERT(23),
    QUESTION(24),
    BOSS_SERVER(25),
    LABYRINTH_NOTIFY(26);

    public int value;

    NotifyType(int value) {
        this.value = value;
    }

}
