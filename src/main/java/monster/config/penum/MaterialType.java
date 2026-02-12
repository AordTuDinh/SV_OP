package monster.config.penum;

import java.util.HashMap;
import java.util.Map;

public enum MaterialType {

    // used item
    SPIRIT(1, 1),
    PROMOTION_STONE(1, 2, 6),
    MAGIC_DUST(1, 3, 37.5),
    ARENA_TICKET(1, 4),
    STONE_VOID(1, 5),
    GUILD_COIN(1, 6),
    SOUL_STONE_SHARD(1, 7),
    DRAGON_SCALE(1, 8),
    PROPHET_BLESSING(1, 9),
    CHIP(1, 10),
    MONSTER_SOUL(1, 11, 11.1),
    CHAOS_STONE(1, 12, 5),
    SUPER_CHIP(1, 13),
    BASIC_SUMMON(1, 14),
    HEROIC_SUMMON(1, 15),
    PROPHET_ORB(1, 16),
    QUEST_SCROLL(1, 17, 0.7),
    SENIOR_QUEST_SCROLL(1, 18, 0.1),
    GLORY_COIN(1, 19, -1),
    CHALLENGE_BADGE(1, 20, -1),
    //    HEART(1, 21, -1),
    ITEM_UP_HERO_SLOT(1, 2013, -1),
    HEART(2, 20000, -1),
    LUCKY_COIN(1, 22, -1),
    //    GUILD_EXP(1, 23, -1), // thêm vào cho client hiển thị không có trong store
    //    DEO_BIET_LA_GI(1, 24, -1), // thêm vào cho client hiển thị không có trong store
    BOSS_MEDAL(1, 25, -1),
    REPLACE_STONE(1, 33, -1),
    RUONG_THAN_BI(1, 44, -1),
    ALBUM_CARD(1, 100045, -1),

    VOID_STONE(1, 200019, -1), // nước mắt dùng nâng cấp void (germa)
//    VOID_STONE_SKILL(1, 2, -1),

    CRYSTAL_NORMAL(1, 49, -1),
    CRYSTAL_DARK_LIGHT(1, 50, -1),
    LABYRINTH_REVIVE_ITEM(1, 2049, -1),

    //Nguyên liệu up TB đặc biệt
    //Huy hiệu 5 hệ
    BADGE_CLASS_MAGE(1, 2015), //chỉ huy
    BADGE_CLASS_WARRIOR(1, 2016), //đấu sĩ
    BADGE_CLASS_ASSASSIN(1, 2017), //kiếm sĩ
    BADGE_CLASS_RANGE(1, 2018), //xạ thủ
    BADGE_CLASS_PRIEST(1, 2019), //hỗ trợ

    //Huy hiệu 6 vai trò
    BADGE_FACTION_FORTRESS(1, 2020), //nhanh nhẹn
    BADGE_FACTION_ABYSS(1, 2021), //bền bì
    BADGE_FACTION_FOREST(1, 2022), //chính xác
    BADGE_FACTION_SHADOW(1, 2023), //sinh khí
    BADGE_FACTION_DARK(1, 2024), //thông minh
    BADGE_FACTION_LIGHT(1, 2025), //minh mẫ

    //Huy hiệu 2 rank
    BADGE_RANK_5(1, 2026),
    BADGE_RANK_6(1, 2027),

    //Đá nâng đồ
    ENHANCE_STONE(1, 2028),
    FEE_REUP_SPECIAL_ITEM(1, 2033),

    //Dice
    DICE(1, 2087),
    DICE_LUCKY(1, 2088),

    //Interior
    WOOD_HARMER(1,2138),
    INTERIOR_CARD_GOLD(1,2139),
    INTERIOR_CARD_RED(1,2140),

    //Event sanji
    GOLDEN_SPOON(1,2141),

    //Event Impel Down
    IMPEL_DOWN_KEY(1,600645),

    // vật phẩm mới nhận phần thưởng ải luôn
    CAMPAIGN_GOLD_2H(1, 60, 2),
    CAMPAIGN_GOLD_5H(1, 61, 5),
    CAMPAIGN_GOLD_8H(1, 62, 8),
    CAMPAIGN_GOLD_12H(1, 63, 12),
    CAMPAIGN_GOLD_24H(1, 64, 24),
    CAMPAIGN_GOLD_72H(1, 65, 72),
    CAMPAIGN_SPIRIT_2H(1, 66, 2),
    CAMPAIGN_SPIRIT_5H(1, 67, 5),
    CAMPAIGN_SPIRIT_8H(1, 68, 8),
    CAMPAIGN_SPIRIT_12H(1, 69, 12),
    CAMPAIGN_SPIRIT_24H(1, 70, 24),
    CAMPAIGN_SPIRIT_72H(1, 71, 72),

    //Phần thưởng khi quay cốc, thùng bia ra tướng SS
    CHOCOLATE_SUMMON(1,200043),

    // hero shard
    HERO_SHARD(2, 0),
    HERO_SHARD_3(2, 10000, 12),
    HERO_SHARD_3SHADOW(2, 10001, 12),
    HERO_SHARD_3ABYSS(2, 10002, 12),
    HERO_SHARD_3FORTRESS(2, 10003, 12),
    HERO_SHARD_3FOREST(2, 10004, 12),
    HERO_SHARD_3DARK(2, 10005, 12),
    HERO_SHARD_3LIGHT(2, 10006, 12),
    HERO_SHARD_4(2, 20000, 3),
    HERO_SHARD_4SHADOW(2, 20001, 3),
    HERO_SHARD_4ABYSS(2, 20002, 3),
    HERO_SHARD_4FORTRESS(2, 20003, 3),
    HERO_SHARD_4FOREST(2, 20004, 3),
    HERO_SHARD_4DARK(2, 20005, 3),
    HERO_SHARD_4LIGHT(2, 20006, 3),
    HERO_SHARD_5(2, 30000, 0.6),
    HERO_SHARD_5SHADOW(2, 30001, 0.6),
    HERO_SHARD_5ABYSS(2, 30002, 0.6),
    HERO_SHARD_5FORTRESS(2, 30003, 0.6),
    HERO_SHARD_5FOREST(2, 30004, 0.6),
    HERO_SHARD_5DARK(2, 30005, 0.6),
    HERO_SHARD_5LIGHT(2, 30006, 0.6),
    HERO_SHARD_GOD(2, 40000, 0.6),
    HERO_SS_L1(2, 40014, 0.6),
    HERO_SS_L2(2, 40015, 0.6),

    // artifact shard
    ARTIFACT_SHARD_ORANGE(3, 1, 0.2),
    ARTIFACT_SHARD_RED(3, 2, 1.8),
    ARTIFACT_SHARD_RED_EXCLUSIVE(3, 3, 1.8),
    ARTIFACT_SHARD_GREEN(3, 4, 5),
    ARTIFACT_SHARD_PURPLE(3, 5, 20),
    ARTIFACT_SHARD_ORANGE_EXCLUSIVE(3, 6, 0),

    //Thẻ rảnh tay
    FREE_HAND_CARD(1,200078);

    public static final int TYPE_USED_ITEM = 1;
    public static final int TYPE_HERO_SHARD = 2;
    public static final int TYPE_ARTIFACT_SHARD = 3;

    public int type, id;
    public double rate; // rate drop in campaign
    public String key;

    static Map<Integer, MaterialType> mUsedItem = new HashMap<>();
    static Map<Integer, MaterialType> mArtifactShard = new HashMap<>();
    static Map<Integer, MaterialType> mHeroShard = new HashMap<>();

    MaterialType(int type, int id) {
        this.type = type;
        this.id = id;
        this.key = String.format("%s_%s", type, id);
    }

    MaterialType(int type, int id, double rate) {
        this.type = type;
        this.id = id;
        this.rate = rate;
        this.key = String.format("%s_%s", type, id);
    }

    public static MaterialType getUsedItem(int usedItemId) {
        return mUsedItem.get(usedItemId);
    }

    public static MaterialType getArtifactShard(int artifactId) {
        return mArtifactShard.get(artifactId);
    }

    public static MaterialType getHeroShard(int heroShardId) {
        return mHeroShard.get(heroShardId);
    }

    //region lookup
    static {
        for (MaterialType materialType : values()) {
            if (materialType.type == TYPE_USED_ITEM) mUsedItem.put(materialType.id, materialType);
            else if (materialType.type == TYPE_HERO_SHARD) mHeroShard.put(materialType.id, materialType);
            else if (materialType.type == TYPE_ARTIFACT_SHARD) mArtifactShard.put(materialType.id, materialType);
        }
    }

    public boolean compared(int materialType, int materialId) {
        return type == materialType && id == materialId;
    }
}