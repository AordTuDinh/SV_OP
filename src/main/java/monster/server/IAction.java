package monster.server;

import java.util.Arrays;
import java.util.List;

public class IAction {

    // Special
    public static final int ADMIN_ACTION = 10000;
    public static final int HERO_HANDLER_TEXT = 9000;

    // Common Action 1-100
    public static final int MSG_TOAST = 1;
    public static final int MSG_POPUP = 2;
    public static final int MSG_SLIDE = 3;
    public static final int LIST_ACTION = 4;
    public static final int UPDATE_MONEY = 5;
    public static final int SHOP_REQUIRE = 6;
    public static final int SHOPPING_NOTIFY = 7;
    public static final int LOGIN_REQUIRE = 8;
    public static final int LEVEL_BONUS = 9;
    public static final int LIVESTREAM_PLAYER_INO = 89;
    public static final int LIVESTREAM_PLAYER_BATTLE = 90;
    public static final int BATTLE_REPLAY_WITH_MONGO = 91;
    public static final int CONFIRM_BONUS_GIFT = 92;
    public static final int SIMULATE_BATTLE = 95;
    public static final int HELP_VALUE = 96;
    public static final int BATTLE_REPLAY = 97;
    public static final int TEST_BATTLE_REPLAY = 93;
    public static final int TEST_BATTLE = 94;
    public static final int TEST_BATTLE_WITH_RELIC = 88;

    // User Action 100++
    public static final int LOGIN = 100;
    public static final int LOGIN_FAIL = 101;
    public static final int GLOBAL_CHAT = 102;
    public static final int GLOBAL_CHAT_LIST = 103;
    public static final int CLAN_CHAT = 104;
    public static final int CLAN_CHAT_LIST = 105;
    public static final int CHAT_HIDDEN_VIP = 106;
    public static final int CLAN_RECRUIT = 107;
    public static final int CLAN_RECRUIT_LIST = 108;
    public static final int SHARE_BATTLE = 109;
    public static final int LOCAL_NOTIFICATION = 130;
    public static final int SERVER_CHAT = 280;
    public static final int SERVER_CHAT_LIST = 281;

    public static final int UPDATE_NAME = 110;
    public static final int AVATAR_LIST = 111;
    public static final int AVATAR_CHOOSE = 112;
    public static final int USER_CONFIG = 113;
    public static final int USER_NOTIFY = 114;
    public static final int FEED_BACK = 115;
    public static final int UPDATE_BONUS = 116;
    public static final int ONLINE_BONUS_STATUS = 117;
    public static final int ONLINE_BONUS_RECEIVE = 118;
    public static final int USER_TEAM_INFO = 119;
    public static final int USER_UPDATE_NOTIFY = 126;
    public static final int UPDATE_NUMBER_HERO_SLOT = 127;
    public static final int AVATAR_UPDATE = 129;
    public static final int QUESTION_INFO = 275;
    public static final int QUESTION_ANSWER = 276;
    public static final int QUESTION_SELECT_BONUS = 277;

    //
    public static final int TRAINING_STATUS = 274;

    // market
    public static final int MARKET_STATUS = 120;
    public static final int MARKET_BUY = 121;
    public static final int MARKET_REFRESH = 122;
    public static final int MARKET_IAP_VERIFY = 123;
    public static final int TOP_PLAYER = 124;
    public static final int TOP_PLAYER_ME = 125;
    public static final int MARKET_STATUS_NEW = 128;
    public static final int SHOP_NEW_STATUS = 131;
    public static final int SHOP_CRY_BUY = 132;
    // Hero Action
    public static final int HERO_LIST = 200;
    public static final int HERO_EQUIP_ITEM = 201;
    public static final int HERO_EQUIP_ARTIFACT = 202;
    public static final int HERO_EQUIP_AUTO = 203;
    public static final int HERO_LEVEL_UP = 204;
    public static final int HERO_LEVEL_UP_NEW = 470;
    public static final int HERO_TIER_UP = 205;
    public static final int HERO_AWAKEN = 206;
    public static final int ENABLE_OPEN_E = 249;
    public static final int HERO_UPDATE_INFO = 207;
    public static final int HERO_REMOVE_ITEM = 208;
    public static final int HERO_ALTAR = 209;
    public static final int HERO_BUY_SLOT = 234;
    public static final int HERO_ALTAR_PREVIEW = 237;
    public static final int HERO_POINT_TIER_UP = 239;
    public static final int HERO_LOCK_UNLOCK = 240;
    public static final int HERO_REPLACE = 241;
    public static final int HERO_DECAY = 242;
    public static final int HERO_CHOOSE_ESKILL = 243;
    public static final int HERO_REPLACE_INFO = 244;
    public static final int HERO_REPLACE_FEE = 278;
    public static final int REUP_HERO = 245;
    public static final int REUP_HERO_PREVIEW = 246;
    public static final int HERO_UNLOCK_ALL = 247;

    // hero treasure
    public static final int HERO_TREASURE_UNLOCK = 231;
    public static final int HERO_TREASURE_UPGRADE = 232;
    public static final int HERO_TREASURE_CONVERT = 235;
    public static final int HERO_TREASURE_INFO = 236;
    public static final int HERO_TREASURE_SAVE_CONVERT = 238;

    // hero special item
    public static final int SPECIAL_ITEM_UNLOCK = 264;
    public static final int SPECIAL_ITEM_ENHANCE = 265;
    public static final int SPECIAL_ITEM_UPGRADE = 266;
    public static final int SPECIAL_ITEM_INFO = 267;
    public static final int SPECIAL_ITEM_REUP = 268;

    // Summon Circle
    public static final int SUMMON_CIRCLE_STATUS = 210;
    public static final int SUMMON_CIRCLE_SUMMON = 211;
    public static final int SUMMON_CIRCLE_ENERGY = 233;

    // Prophet Tree
    public static final int PROPHET_TREE_SUMMON = 212;
    public static final int PROPHET_REPLACE_HERO = 213;
    public static final int PROPHET_CANCEL_NEW_HERO = 214;
    public static final int PROPHET_REPLACE_STATUS = 215;

    // Creation Circle
    public static final int CREATION_CIRCLE = 230;

    // Tower of Oblivion
    public static final int OBLIVION_STATUS = 216;
    public static final int OBLIVION_ATTACK = 217;
    public static final int OBLIVION_TOP = 218;
    public static final int OBLIVION_BUY = 257;
    public static final int OBLIVION_HISTORY = 258;
    public static final int OBLIVION_TEST = 760;

    // Tower 2
    public static final int TOWER2_STATUS = 580;
    public static final int TOWER2_ATTACK = 581;
    public static final int TOWER2_TOP = 582;
    public static final int TOWER2_BUY = 583;
    public static final int TOWER2_HISTORY = 584;
    public static final int TOWER2_STATUS2 = 585;
    public static final int TOWER2_DAILY_BONUS = 586;
    public static final int TOWER2_TEST = 761;

    // Mail
    public static final int MAIL_LIST = 219;
    public static final int MAIL_RECEIVE = 220;
    public static final int MAIL_DELETE = 221;

    // Tavern
    public static final int TAVERN_STATUS = 222;
    public static final int TAVERN_USE_ITEM = 223;
    public static final int TAVERN_REFRESH = 224;
    public static final int TAVERN_SPEED_UP = 225;
    public static final int TAVERN_LOCK_UNLOCK = 226;
    public static final int TAVERN_START = 227;
    public static final int TAVERN_RECEIVE = 228;
    public static final int TAVERN_CANCEL = 229;

    // Item Action
    public static final int ITEM_LIST = 250;
    public static final int MATERIAL_LIST = 251;
    public static final int FORGE_ITEM = 252;
    public static final int ARTIFACT_LIST = 253;
    public static final int USED_MATERIAL = 254;
    public static final int UPGRADE_ARTIFACT = 255;
    public static final int SELL_ITEM = 256;
    public static final int SELL_ARTIFACT = 259;
    public static final int SELL_USED_ITEM = 260;

    // Hero Expert Action
    public static final int EXPERT_STATUS = 270;
    public static final int EXPERT_HERO_DETAIL = 271;
    public static final int EXPERT_POINT_DETAIL = 272;
    public static final int EXPERT_RECEIVE = 273;

    // Campaign Action
    public static final int CAMPAIGN_STATUS = 300;
    public static final int CAMPAIGN_EQUIP_TEAM = 301;
    public static final int CAMPAIGN_GET_AWARDS = 302;
    public static final int CAMPAIGN_GET_LOOTS = 303;
    public static final int CAMPAIGN_BATTLE = 304;
    public static final int CAMPAIGN_TOP = 305;
    public static final int CAMPAIGN_SELECT_MAP_AUTO = 306;

    // Daily Quest2
    public static final int QUEST2_STATUS = 261;
    public static final int QUEST2_RECEIVE = 262;
    public static final int QUESST2_DONE = 263;

    // Daily Quest
    public static final int DAILY_QUEST_STATUS = 307;
    public static final int DAILY_QUEST_RECEIVE = 308;
    public static final int CHALLENGE_STATUS = 309;
    public static final int CHALLENGE_RECEIVE = 310;

    // Brave Trial
    public static final int BRAVETRIAL_COUNTDOWN = 311;
    public static final int BRAVETRIAL_STATUS = 312;
    public static final int BRAVETRIAL_OPEN_CHEST = 313;
    public static final int BRAVETRIAL_ATTACK = 314;
    public static final int BRAVETRIAL_UPDATE = 315;

    // Event Raid
    public static final int EVENTRAID_STATUS = 316;
    public static final int EVENTRAID_BATTLE = 317;
    public static final int EVENTRAID_BUY_TURN = 318;
    public static final int EVENTRAID_BATTLE_WITH_NUMBER = 349;

    // Casino
    public static final int CASINO_STATUS = 319;
    public static final int CASINO_REFRESH = 320;
    public static final int CASINO_ROTATE = 321;
    public static final int CASINO_RECORD = 322;
    public static final int CASINO_BUY_CHIP = 323;
    public static final int CASINO_SUPER_STATUS = 344;
    public static final int CASINO_SUPER_REFRESH = 324;
    public static final int CASINO_SUPER_ROTATE = 325;
    public static final int CASINO_SUPER_RECORD = 326;

    // Arena Crystal
    public static final int ARENA_STATUS = 327;
    public static final int CRYSTAL_STATUS = 328;
    public static final int CRYSTAL_RECORD = 329;
    public static final int CRYSTAL_REVENGE = 330;
    public static final int CRYSTAL_SAVE_DEFENSE_TEAM = 331;
    public static final int CRYSTAL_BUY_TICKET = 332;
    public static final int CRYSTAL_FIND_OPPONENT = 333;
    public static final int CRYSTAL_BATTLE = 334;
    public static final int CRYSTAL_BATTLE_RESULT = 335;
    public static final int CRYSTAL_TOP_USER = 340;
    public static final int CRYSTAL_HAS_RECORD = 345;
    public static final int CRYSTAL_LAST_SEASON = 347;

    // Arena Trial
    public static final int TRIAL_STATUS = 336;
    public static final int TRIAL_RECORD = 337;
    public static final int TRIAL_REVENGE = 338;
    public static final int TRIAL_SAVE_DEFENSE_TEAM = 339;
    public static final int TRIAL_FIND_OPPONENT = 341;
    public static final int TRIAL_BATTLE = 342;
    public static final int TRIAL_TOP_USER = 343;
    public static final int TRIAL_HAS_RECORD = 346;
    public static final int TRIAL_LAST_SEASON = 348;

    // Arena SWAP
    public static final int SWAP_STATUS = 550;
    public static final int SWAP_RECORD = 551;
    public static final int SWAP_SAVE_DEFENSE_TEAM = 552;
    public static final int SWAP_FIND_OPPONENT = 553;
    public static final int SWAP_BATTLE = 554;
    public static final int SWAP_TOP_RANK = 555;
    public static final int SWAP_HAS_RECORD = 556;
    public static final int SWAP_LAST_SEASON = 557;
    public static final int SWAP_FINAL = 558;
    public static final int SWAP_FINAL_RESULT = 559;
    public static final int SWAP_BUY_TICKET = 560;
    public static final int SWAP_TOP_POINT = 561;
    public static final int SWAP_BET = 562;
    public static final int SWAP_BET_HISTORY = 563;
    public static final int SWAP_FINAL_NEW = 564;

    // Hand of midas
    public static final int MIDAS_STATUS = 350;
    public static final int MIDAS_RECEIVE = 351;

    // Pet
    public static final int PET_LIST = 360;
    public static final int PET_UNLOCK = 361;
    public static final int PET_LEVEL_UP = 362;
    public static final int PET_EVOLVE = 363; // tien hoa
    public static final int PET_PASSIVE_UP = 364;
    public static final int PET_RESET = 365;
    public static final int PET_RUNE_LEVEL_UP = 366;

    // Clan action
    public static final int CLAN_CREATE = 400;
    public static final int CLAN_APPLICATION_LIST = 401;
    public static final int CLAN_REQ = 402;
    public static final int CLAN_ANSWER_REQ = 403;
    public static final int CLAN_MEMBER_LIST = 404;
    public static final int CLAN_INFO = 405;
    public static final int CLAN_KICK_MEMBER = 406;
    public static final int CLAN_LEAVE = 407;
    public static final int CLAN_FINDING = 408;
    public static final int CLAN_TOP = 409;
    public static final int CLAN_SET_POSITION = 410;
    public static final int CLAN_USER_UPDATE_STATE = 427;
    public static final int CLAN_MAIL_TO_MEMBER = 428;
    public static final int CLAN_CHANGE_NAME = 429;

    // Celestial island
    public static final int CELESTIAL_STATUS = 411;
    public static final int CELESTIAL_TOWER_UPGRADE = 412;
    public static final int CELESTIAL_MAKE_CONSTRUCTION = 413;
    public static final int CELESTIAL_DISMANTLE_MINE_FIELD = 414;
    public static final int CELESTIAL_BUILDING_UPGRADE = 415;
    public static final int CELESTIAL_GET_MINE_FIELD = 416;
    public static final int CELESTIAL_ISLAND_STATUS = 417;
    public static final int CELESTIAL_BOSS_STATUS = 418;
    public static final int CELESTIAL_ATTACK = 419;
    public static final int CELESTIAL_AUTO_ATTACK = 420;
    public static final int CELESTIAL_SMASH = 421;
    public static final int CELESTIAL_BUY_DAFFODIL = 422;
    public static final int CELESTIAL_USE_ASSIST = 423;
    public static final int CELESTIAL_TECH_UPGRADE = 424;
    public static final int CELESTIAL_MINE_UPDATE = 425;
    public static final int GET_DAFFODIL = 426;
    // Friend
    public static final int FRIEND_STATUS = 430;
    public static final int FRIEND_LIST = 431;
    public static final int FRIEND_LIST_REQ = 432;
    public static final int FRIEND_RECOMMENDED = 433;
    public static final int FRIEND_APPLY = 434;
    public static final int FRIEND_REP_APPLY = 435;
    public static final int FRIEND_DELETE = 436;
    public static final int FRIEND_SEND_MAIL = 437;
    public static final int FRIEND_FIGHT_FRIEND = 438;
    public static final int FRIEND_SCOUT_STATUS = 439;
    public static final int FRIEND_SEND_FRIENDSHIP = 440;
    public static final int FRIEND_RECEIVED_FRIENDSHIP = 441;
    public static final int FRIEND_HELP_FIGHT_BOSS = 442;
    public static final int FRIEND_FIGHT_BOSS = 443;
    public static final int FRIEND_GET_SCOUT = 444;
    public static final int FRIEND_SEND_AND_RECEIVE = 445;
    public static final int FRIEND_SMASH = 446;
    public static final int SMASH_HELP_FIGHT_BOSS = 447;
    public static final int FRIEND_LIST_NEW = 448;

    // Clan Skill
    public static final int CLAN_SKILL_STATUS = 450;
    public static final int CLAN_SKILL_UPGRADE = 451;
    public static final int CLAN_SKILL_RESET = 452;
    public static final int CLAN_SKILL_RESET_FEE = 467;

    public static final int CLAN_SKILL2_STATUS = 468;
    public static final int CLAN_SKILL2_UPGRADE = 469;

    // Clan Raid
    public static final int CLAN_RAID_STATUS = 453;
    public static final int CLAN_RAID_TOP_DAMAGE = 454;
    public static final int CLAN_RAID_BATTLE = 455;
    public static final int CLAN_RAID_HISTORY = 465;

    // Clan Mill
    public static final int CLAN_MILL_ORDER_STATUS = 456;
    public static final int CLAN_MILL_ORDER_UPGRADE = 457;
    public static final int CLAN_MILL_ORDER_PROCESS = 458;
    public static final int CLAN_MILL_ORDER_GET = 459;
    public static final int CLAN_MILL_STATUS = 460;
    public static final int CLAN_MILL_DONATE = 461;
    public static final int CLAN_MILL_DONATE_RANKING = 462;
    public static final int CLAN_CHECK_IN = 463;
    public static final int CLAN_MILL_ORDER_BONUS = 464;

    // clan
    public static final int CLAN_CHANGE_AVATAR_AND_STATUS = 466;

    // Aspen Dungeon
    public static final int ASPEN_STATUS = 500;
    public static final int ASPEN_REQUIRED_SELECT_HERO = 501;
    public static final int ASPEN_SELECT_HERO = 502;
    public static final int ASPEN_FIRST_BONUS = 503;
    public static final int ASPEN_BATTLE = 504;
    public static final int ASPEN_BUY_IN_BATTLE = 505;
    public static final int ASPEN_MERCHANT_LIST = 506;
    public static final int ASPEN_MERCHANT_BUY = 507;
    public static final int ASPEN_RANK = 508;
    public static final int ASPEN_CLOSED = 509;
    public static final int ASPEN_USED_PORTION = 510;

    // Pray for fire
    public static final int PRAY_FIRE = 511;
    public static final int PRAY_FIRE_TOP = 512;
    public static final int PRAY_FIRE_BONUS = 513;
    public static final int PRAY_FIRE_BATTLE = 514;
    public static final int PRAY_FIRE_SIGNUP = 515;

    // Event service support Truong
    public static final int BROKEN_SPACE = 600;
    public static final int BROKEN_BUY = 601;
    public static final int BROKEN_SPACE_NEW = 602;

    // Seal land island
    public static final int SEALLAND_STATUS = 650;
    public static final int SEALLAND_SMASH = 651;
    public static final int SEALLAND_BATTLE = 652;
    public static final int SEALLAND_BUY_ATTACK = 653;
    public static final int SEALLAND_REWARD = 654;

    // Brave Trial new
    public static final int BRAVETRIAL2_COUNTDOWN = 655;
    public static final int BRAVETRIAL2_STATUS = 656;
    public static final int BRAVETRIAL2_BUY_BADGE = 657;
    public static final int BRAVETRIAL2_ATTACK = 658;
    public static final int BRAVETRIAL2_REVIVE_HERO = 659;
    public static final int BRAVETRIAL2_HEAL_HERO = 660;
    public static final int BRAVETRIAL2_BUFF_TEAM = 661;
    public static final int BRAVETRIAL2_BUY_BOX = 662;

    // Labyrinth
    public static final int LABYRINTH_STATUS = 610;
    public static final int LABYRINTH_ATTACK = 611;
    public static final int LABYRINTH_CHOOSE_SUPPORT = 612;
    public static final int LABYRINTH_CHOOSE_RELIC = 613;
    public static final int LABYRINTH_FOUNTAIN = 614;
    public static final int LABYRINTH_UPSTAIR = 615;
    public static final int LABYRINTH_HERO_RES = 616;
    public static final int LABYRINTH_REVIVE_ITEM = 617;
    public static final int LABYRINTH_TEXT = 618;

    // ************* WarClan ***********
    public static final int WAR_CLAN_STATUS = 2100;
    public static final int WAR_CLAN_REGISTER = 2101;
    public static final int WAR_CLAN_GET_TEAM = 2102;
    public static final int WAR_CLAN_MEMBER = 2103;
    public static final int WAR_CLAN_CHOOSE_MEMBER = 2104;
    public static final int WAR_CLAN_ATTACK = 2105;
    public static final int WAR_CLAN_ACTIVITY = 2106;
    public static final int WAR_CLAN_HISTORY = 2107;
    public static final int WAR_CLAN_BONUS = 2108;

    public static final int ADMIN_CHAT = 700;
    public static final int ADMIN_CHAT_LIST = 701;

    // Album collection
    public static final int ALBUM_STATUS = 710;
    public static final int ALBUM_GET_FRAGMENT_IMAGE = 711;

    //Boss server
    public static final int BOSS_SERVER_STATUS = 720;
    public static final int BOSS_SERVER_STATUS_DETAIL = 724;
    public static final int BOSS_SERVER_TOP = 721;
    public static final int BOSS_SERVER_ATTACK = 722;
    public static final int BOSS_SERVER_BUY_TURN = 723;

    //Dice
    public static final int DICE_STATUS = 725;
    public static final int DICE_GO = 726;
    public static final int DICE_OPEN_CARD = 727;
    public static final int DICE_BUY_DICE = 728;
    public static final int DICE_FREE_DICE = 729;
    public static final int DICE_VIEW_STAR_REWARD = 730;

    //Interior
    public static final int INTERIOR_LIST_HERO = 731;
    public static final int INTERIOR_SAVE = 737;
    public static final int INTERIOR_HERO_SET = 738;
    public static final int INTERIOR_LIST_ITEM = 739;
    public static final int INTERIOR_CREATE = 740;
    public static final int INTERIOR_RECYCLE = 741;
    public static final int INTERIOR_WISHLIST = 742;
    public static final int INTERIOR_QUEST_STATUS = 743;
    public static final int INTERIOR_QUEST_RECEIVE = 745;
    public static final int INTERIOR_CHOOSE_ITEM = 744;
    public static final int INTERIOR_GALLERY = 746;
    public static final int INTERIOR_AUTO_SET_ITEM = 747;
    public static final int INTERIOR_UNLOCK_BOAT = 748;

    //Peak of time
    public static final int POT_STATUS = 732;
    public static final int POT_STATUS_MAP = 733;
    public static final int POT_STATUS_HERO = 734;
    public static final int POT_INTERACT = 735;
    public static final int POT_ATTACK_MONSTER = 736;
    public static final int POT_CHOOSE_RELIC = 749;
    public static final int POT_CHOOSE_SUPPORT = 783;
    public static final int POT_HEAL_HP = 784;
    public static final int POT_REVIVE = 785;
    public static final int POT_UPDATE_MAP = 786;

    // Hero void
    public static final int VOID_STATUS = 750;
    public static final int VOID_UPGRADE = 751;
    public static final int VOID_UPGRADE_SKILL = 752;
    public static final int VOID_RESET = 753;

    //Event Impel Down
    public static final int EVENT_IMPEL_DOWN_STATUS = 780;
    public static final int EVENT_IMPEL_DOWN_FLOOR_STATUS = 781;
    public static final int EVENT_IMPEL_DOWN_UNLOCK = 782;

    public static final int EVENT_IMPEL_DOWN_GET_REWARD = 787;

    //Mermaid Island
    public static final int MERMAID_ISLAND_STATUS = 790;
    public static final int CANDY_RAIN = 791;
    public static final int MOUSE_MASHING = 792;
    public static final int ZORO_CHALLENGE_FIND_OPP = 793;
    public static final int ZORO_CHALLENGE_FIGHT = 794;

    //Abyss
    public static final int ABYSS_STATUS = 795;
    public static final int ABYSS_STATUS_DETAIL = 798;
    public static final int ABYSS_ATTACK = 796;
    public static final int ABYSS_CHOOSE_REWARD = 797;

    // Hero Skin
    public static final int HERO_SKIN_LIST = 770;
    public static final int HERO_SKIN_EQUIP = 771;
    public static final int HERO_SKIN_UNEQUIP = 772;

    // Event By Tu'
    public static final int EVENT_SANJI_STATUS = 800;
    public static final int EVENT_SANJI_SEND_DISH = 801;
    public static final int EVENT_SANJI_RANK = 802;
    public static final int EVENT_SANJI_ACCUMULATE_STATUS = 803;
    public static final int EVENT_SANJI_ACCUMULATE_RECEIVE = 804;
    public static final int EVENT_SANJI_CHEF = 805;
    public static final int EVENT_SANJI_CHEF_BUY = 806;
    public static final int EVENT_SANJI_BUY_DISH= 807;

    //region Monitor service 10000
    public static final int INDEX = 10000;
    public static final int PING = 10001;
    public static final int RELOAD_CONFIG = 10002;
    public static final int PING_IDLE = 10003;
    public static final int UPDATE_BATTLE_RESULT = 10004;
    public static final int SEND_MSG_ALL = 10005;
    public static final int SEND_MSG_USER = 10006;
    public static final int ADMIN_KICK_PLAYER = 10007;
    public static final int SERVER_STATUS = 10008;
    //endregion

    //Battle fake
    public static final int BATTLE_FAKE_STATUS = 11000;
    public static final int BATTLE_FAKE_ATTACK = 11001;
    public static final int BATTLE_FAKE_INFO_AVG = 11002;
    public static final int BATTLE_FAKE_INFO_BATTLE = 11003;
    public static final int BATTLE_FAKE_INFO_BATTLE_DETAIL = 11004;
    public static final int BATTLE_FAKE_HISTORY = 11005;
    public static final int BATTLE_FAKE_ADD_GROUP = 11006;
    public static final int BATTLE_FAKE_REPLAY = 11007;
    public static final int BATTLE_TOWER_LOG = 11008;
    public static final int AUTO_BATTLE_TOWER = 11009;

    public static List<Integer> allowMultiAction = Arrays.asList(USER_CONFIG, USER_NOTIFY, UPDATE_BONUS,
            CELESTIAL_MINE_UPDATE, SWAP_RECORD,
            HERO_LIST, ITEM_LIST, MATERIAL_LIST, HERO_SKIN_LIST, GLOBAL_CHAT_LIST);

    public static final int PROXY_ARENA_SWAP = 1;

    public static List<Integer> allArenaSwapAction = Arrays.asList(SWAP_STATUS, SWAP_RECORD, SWAP_SAVE_DEFENSE_TEAM,
            SWAP_FIND_OPPONENT, SWAP_BATTLE, SWAP_TOP_RANK, SWAP_LAST_SEASON, SWAP_TOP_POINT,
            SWAP_FINAL, SWAP_FINAL_RESULT, SWAP_BUY_TICKET,
            SWAP_BET, SWAP_BET_HISTORY, SWAP_FINAL_NEW);
}
