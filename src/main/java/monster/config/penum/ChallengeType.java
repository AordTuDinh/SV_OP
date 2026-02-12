package monster.config.penum;

public enum ChallengeType {
    UPGRADE_LEVEL(1), // user level
    GET_HERO_4STAR(2), // summon circle, use shard
    GET_HERO_5STAR(3), // summon circle, use shard
    GET_HERO_6STAR(4), // fuse
    GET_HERO_9STAR(5), // awaken
    GET_HERO_10STAR(6), // awaken
    DISASSEMBLE_HERO(7), // altar
    GET_SET_EQUIPMENT_GREEN(8), // green
    GET_SET_EQUIPMENT_ORANGE(9), // orange
    GET_SET_EQUIPMENT_RED(10), // red
    ARENA_WIN_CRYSTAL_CROWN(11), // arena crystal
    ARENA_POINT_CRYSTAL_CROWN(12), // arena crystal
    STRONG_HOLD(13),
    VIP(14, false),
    COMPLETE_QUEST_4STAR(15),
    COMPLETE_QUEST_5STAR(16),
    COMPLETE_QUEST_6STAR(17),
    SEARCH_MARAUDERS(18),
    BRAVE_TRIAL_WIN_LEVEL(19), // Brave trial
    GET_HERO_5STAR_IN_CASINO(20),
    PROPHET_SUMMON(21), // prophet summon
    HEROIC_SUMMON(22), // heroic summon
    LINK_REGISTER_ACCOUNT(23),
    GET_HERO_7STAR(24), // sở hữu hero 7 sao
    GET_HERO_8STAR(25), // sở hữu hero 8 sao
    OBLIVION_TOWER(26), //đậu thần đơn
    TOWER_2(27), //đậu thần đôi
    GET_HERO_13STAR(28), //sở hữu hero 13 sao
    GET_HERO_15STAR(29), //sở hữu hero 15 sao
    GET_SPECIAL_ITEM_LEVEL(30), // cấp độ tb đặt thù
    GET_SPECIAL_ITEM_TIER(31), // phẩm tb đặt thù
    //
    GET_HERO_GERMA_1(32), // Sở hữu %s thuyền viên nâng cấp germa 1
    GET_HERO_GERMA_2(33), // Sở hữu %s thuyền viên nâng cấp germa 2
    GET_HERO_GERMA_3(34), // Sở hữu %s thuyền viên nâng cấp germa 3
    GET_HERO_GERMA_4(35), // Sở hữu %s thuyền viên nâng cấp germa 4
    ;

    public int value, index;
    public boolean enable;

    ChallengeType(int value) {
        this.value = value;
        this.index = (value - 1) * 2;
    }

    ChallengeType(int value, boolean enable) {
        this.value = value;
        this.index = (value - 1) * 2;
        this.enable = false;
    }
}
