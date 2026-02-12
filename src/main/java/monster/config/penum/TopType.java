package monster.config.penum;

import java.util.HashMap;
import java.util.Map;

public enum TopType {
    CAMPAIGN(0, "CAMPAIGN",
            "select u.*, d.level as trophy from user u, user_campaign d where u.server=%s and u.id=d.user_id order by d.level desc limit 20",
            "select count(*) number from user_campaign where server_id=%s and LEVEL>=(SELECT LEVEL FROM user_campaign WHERE user_id=%s)",
            "select u.*, d.level as trophy from user u, user_campaign d where u.id=%s and u.id=d.user_id"),
    ARENA_CRYSTAL_CROWN(1, "CRYSTAL_CROWN", ""),
    ASPEN_DUNGEON(2, "ASPEN_DUNGEON",
            "select u.*, d.dungeon_level as trophy from user u, user_data d where u.server=%s and u.id=d.user_id order by d.dungeon_level desc limit 20",
            "select count(*) number from user_data d, user u WHERE d.user_id=u.id AND u.server=%s and dungeon_level>=(SELECT dungeon_level FROM user_data WHERE user_id=%s)",
            "select u.*, d.dungeon_level as trophy from user u, user_data d where u.id=%s and u.id=d.user_id"),
    TOWER_OF_OBLIVION(3, "TOWER_OF_OBLIVION",
            "select u.*, d.level as trophy from user u, user_oblivion d where u.server=%s and u.id=d.user_id order by d.level desc limit 20",
            "select count(*) number from user_oblivion where server_id=%s and LEVEL>=(SELECT LEVEL FROM user_oblivion WHERE user_id=%s)",
            "select u.*, d.level as trophy from user u, user_oblivion d where u.id=%s and u.id=d.user_id"),
    MILL_DONATE(4, "MILL_DONATE",
            "select u.*, d.mill_donate as trophy from user u, user_clan d where u.id=d.user_id and clan=%s order by d.mill_donate desc"),
    TOWER_2(7, "TOWER2_OF_OBLIVION",
            "select u.*, d.level as trophy from user u, user_tower2 d where u.server=%s and u.id=d.user_id order by d.level desc limit 20",
            "select count(*) number from user_tower2 where server_id=%s and LEVEL>=(SELECT LEVEL FROM user_tower2 WHERE user_id=%s)",
            "select u.*, d.level as trophy from user u, user_tower2 d where u.id=%s and u.id=d.user_id"),;

    public int value;
    public String name, sql, sqlMyRank, sqlMyInfo;

    TopType(int value, String name, String sql, String sqlMyRank, String sqlMyInfo) {
        this.value = value;
        this.name = name;
        this.sql = sql;
        this.sqlMyRank = sqlMyRank;
        this.sqlMyInfo = sqlMyInfo;
    }

    TopType(int value, String name, String sql) {
        this.value = value;
        this.name = name;
        this.sql = sql;
    }

    //region Lookup
    static Map<Integer, TopType> lookUp = new HashMap<>();

    static {
        for (TopType topType : values())
            lookUp.put(topType.value, topType);
    }

    public static TopType get(int value) {
        return lookUp.get(value);
    }
    //endregion
}