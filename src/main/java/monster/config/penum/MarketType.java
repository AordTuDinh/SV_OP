package monster.config.penum;

import java.util.HashMap;
import java.util.Map;

public enum MarketType {
    MARKETPLACE(1, 4, "marketplace"),
    CASINO(2, 1, "shop_casino"),
    ALTAR(3, 1, "shop_altar"),
    GUILD(4, 2, "shop_guild"),
    ARENA_TRIAL(5, 3, "shop_arena"),
    BRAVE_TRIAL(6, 3, "shop_trial"),
    VO_DAU(7, 3, "shop_vo_dau"),
    HUYET_THACH_TUONG(8, 3, "shop_tuong"),
    BAO_VAT(9, 3, "shop_bao_vat"),
    ME_CUNG(10, 3, "shop_me_cung"),
    SHOP_HT(11, 6, "shop_ht"),
    SHOP_GUILD_NEW(12, 6, "shop_guild"),
    SHOP_LABYRINTH(13, 3, "shop_labyrinth"),
    SHOP_CRY(14, 0, "shop_cry"),
    ;

    public static final int SHOP_TYPE_REFRESH = 1;
    public static final int SHOP_TYPE_STOCK = 2;
    public static final int SHOP_TYPE_UNLIMITED = 3;
    public static final int SHOP_TYPE_REFRESH_DAILY = 4;
    public static final int SHOP_SEQUENCE = 5;
    public static final int SHOP_TYPE_REFRESH_MONTH = 6;
    //
    public static final int ITEM_AVAILABLE = 1;
    public static final int ITEM_OUT_OF_STOCK = 0;

    public int id, type;
    public String key;

    MarketType(int id, int type, String key) {
        this.id = id;
        this.type = type;
        this.key = key;
    }

    // lookup
    static Map<Integer, MarketType> lookup = new HashMap<>();

    static {
        for (MarketType market : values())
            lookup.put(market.id, market);
    }

    public static MarketType get(int id) {
        return lookup.get(id);
    }

}