package monster.config.penum;

import grep.helper.DateTime;
import grep.log.Logs;

import java.util.Date;

public enum EventType {

    KIM_NGUYEN_BAO(1000),
    XU(1001),
    EXP(1002),
    HEROIC_SUMMON(1003), // xong
    ARENA_1(1004), // xong
    ARENA_3(1005), // xong
    PROPHET_SUMMON(1006), // xong
    CASINO(1007), // xong
    SUPER_CASINO(1113), // xong
    FUSE_5STAR(1008), // xong
    FUSE_6STAR(1009), // xong
    TAVERN_4STAR(1010), // xong
    TAVERN_5STAR(1011), // xong
    TAVERN_6STAR(1012), // xong
    TAVERN_7STAR(1013), // xong
    GET_HERO_LIGHT(1014), // xong
    GET_HERO_DARK(1015), // xong
    GET_HERO_FORTRESS(1016), // xong
    GET_HERO_ABYSS(1017), // xong
    GET_HERO_FOREST(1018), // xong
    GET_HERO_SHADOW(1019), // xong
    FUSE_9STAR(1020), // xong
    FUSE_10STAR(1021), // xong
    USER_LEVEL_UP(1022), // xong
    TOPUP_125GEM(1023), // Không cần gửi
    TOPUP_250GEM(1024), // Không cần gửi
    TOPUP_500GEM(1025), // Không cần gửi
    TOPUP_750GEM(1026), // Không cần gửi
    TOPUP_1250GEM(1027), // Không cần gửi
    TOPUP_2500GEM(1028), // Không cần gửi
    TOPUP_5000GEM(1029), // Không cần gửi
    TOPUP_12500GEM(1030), // Không cần gửi
    BOSS_BROKEN_SPACE(1031), // xong
    VIP_EXP(1033), // xong
    CAMPAIGN_LEVEL(1034), // xong -> level hiện tại
    ARENA_CRYSTAL_RANK(1035), // xong -> level hiện tại
    TOWER_OBLIVION(1036), // xong -> level hiện tại
    CELESTIAL_KILL_ISLAND(1037), // xong
    CELESTIAL_BUILD_ISLAND(1038), // xong
    FORGE_ITEM(1039), // xong
    MAKE_FRIEND(1040), // xong -> level hiện tại
    BOSS_CLAN_ATTACK(1041), // xong
    UPGRADE_SKILL_CLAN(1042), // xong
    CELESTIAL_BUY_DAFFODIL(1043), // xong
    BUY_ATTACK_BROKEN_SPACE(1044), // xong
    BUY_SHOP_ALTAR(1045), // xong
    BUY_SHOP_CASINO(1046), // xong
    BUY_SHOP_CLAN(1047), // xong
    BUY_SHOP_ARENA(1048), // xong
    FUSE_7STAR(1049), // xong
    PROPHET_REPLACE(1050), // xong
    RUONG_THAN_BI(1052), // xong
    HUYET_TE_3_SAO(1053), //
    GET_HERO_5STAR(1054), //
    GET_HERO_4STAR(1055), //
    //
    BRAVE_TRIAL_DAY(1059),
    BRAVE_TRIAL_NIGHT(1060),
    //
    GEM_MINUS(2001),
    GEM_PLUS(2002),
    GET_SS_HERO(2005),
    NUBMER_ATK_TOWER_ZERO(2006),
    FUSE_8STAR(2009),
    GET_RARE_SS_HERO(2035),
    //
    TOWER2_LEVEL(2037),
    // Gói trang bị đặc thù
    SPECIAL_ITEM_CLASS_WARRIOR_LEVEL(2038),
    SPECIAL_ITEM_CLASS_CLASS_MAGE_LEVEL(2039),
    SPECIAL_ITEM_CLASS_RANGER_LEVEL(2040),
    SPECIAL_ITEM_CLASS_ASSASSIN_LEVEL(2041),
    SPECIAL_ITEM_CLASS_PRIEST_LEVEL(2042),
    //
    SPECIAL_ITEM_RANK_S(2061),
    SPECIAL_ITEM_RANK_SS(2062),

    GET_HERO_E1(2044),
    GET_HERO_E2(2045),
    GET_HERO_E3(2046),
    GET_HERO_E4(2047),
    GET_HERO_E5(2048),
    // Nhiệm vụ sổ tay đại hải trình
    COMPLETE_DAILY_MISSION(2103),
    GIVE_FRIEND_HEART(2104),
    MIDAS(2106),
    CAMPAIGN_LOOT(2107),
    BUY_MARKETPLACE(2108),
    HERO_ALTAR(2109),
    EVENT_RAID(2112),
    WAR_CLAN_JOIN(2113),
    CLAN_CHECK_IN(2114),
    TOWER1_ATTACK(2116),
    TOWER2_ATTACK(2117),
    BROKEN_SPACE_ATTACK(2118),
    LABYRINTH_ATTACK_LAST_BOSS(2119),
    CLAN_MILL_ORDER_5STAR(2120),
    BOSS_SERVER_ATTACK(2121),
    //
    TOP_USER_POWER(600637),
    EVENT_VOID_STONE(200019),
    //
    TIME_DAY_IN_WEEK(1),

    TIME_MINUTE_IN_DAY(1),
    ;

    public static Date startTime;

    public int value;

    EventType(int value) {
        this.value = value;
    }

    static {
        try {
            startTime = DateTime.get_yyyyMMdd().parse("20181201");
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }
}
