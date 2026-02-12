package monster.service.battle.common.config;

import monster.config.lang.Lang;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public enum HeroType {
    //faction
    FACTION_SHADOW(1, "shadow", "Sinh Khí", "Shadow"), // sinh khi
    FACTION_ABYSS(2, "abyss", "Bền Bỉ", "Abyss"), // ben bi
    FACTION_FORTRESS(3, "fortress", "Nhanh Nhẹn", "Fortress"), // nhanh nhen
    FACTION_FOREST(4, "forest", "Chính Xác", "Forest"), // chinh xac
    FACTION_DARK(5, "dark", "Thông Minh", "Dark"), // thong minh
    FACTION_LIGHT(6, "light", "Minh Mẫn", "Light"), // minh man

    // class
    CLASS_MAGE(1, "mage", "Chỉ Huy", "Mage"), //chi huy
    CLASS_WARRIOR(2, "warrior", "Đấu Sĩ", "Warrior"), //dau si
    CLASS_PRIEST(3, "priest", "Hỗ Trợ", "Priest"), //ho tro
    CLASS_RANGER(4, "ranger", "Xạ Thủ", "Ranger"), //xa thu
    CLASS_ASSASSIN(5, "assassin", "Kiếm Sĩ", "Assassin"); //kiem si

    public int value;
    public String name, nameVi, nameEn;

    HeroType(int value, String name, String nameVi, String nameEn) {
        this.value = value;
        this.name = name;
        this.nameVi = nameVi;
        this.nameEn = nameEn;
    }

    public String getName(Lang lang) {
        return lang.isVi() ? nameVi : nameEn;
    }

    private static Map<HeroType, HeroType> mKhacHe = new HashMap<HeroType, HeroType>() {{
        put(FACTION_DARK, FACTION_LIGHT);
        put(FACTION_LIGHT, FACTION_DARK);
        put(FACTION_SHADOW, FACTION_FORTRESS);
        put(FACTION_FORTRESS, FACTION_ABYSS);
        put(FACTION_ABYSS, FACTION_FOREST);
        put(FACTION_FOREST, FACTION_SHADOW);
    }};

    public static boolean isKhacHe(HeroType atkHero, HeroType defHero) {
        return mKhacHe.get(atkHero) == defHero;
    }

    private static Map<HeroType, Integer> mKhoiloi5 = new HashMap<HeroType, Integer>() {{
        put(FACTION_DARK, 358);
        put(FACTION_LIGHT, 359);
        put(FACTION_SHADOW, 354);
        put(FACTION_FORTRESS, 355);
        put(FACTION_ABYSS, 356);
        put(FACTION_FOREST, 357);
    }};
    private static Map<HeroType, Integer> mKhoiloi6 = new HashMap<HeroType, Integer>() {{
        put(FACTION_DARK, 352);
        put(FACTION_LIGHT, 353);
        put(FACTION_SHADOW, 348);
        put(FACTION_FORTRESS, 349);
        put(FACTION_ABYSS, 350);
        put(FACTION_FOREST, 351);
    }};
    private static Map<HeroType, Integer> mKhoiloi9 = new HashMap<HeroType, Integer>() {{
        put(FACTION_DARK, 314);
        put(FACTION_LIGHT, 315);
        put(FACTION_SHADOW, 310);
        put(FACTION_FORTRESS, 311);
        put(FACTION_ABYSS, 312);
        put(FACTION_FOREST, 313);
    }};
    private static Map<HeroType, Integer> mKhoiloi10 = new HashMap<HeroType, Integer>() {{
        put(FACTION_DARK, 326);
        put(FACTION_LIGHT, 327);
        put(FACTION_SHADOW, 322);
        put(FACTION_FORTRESS, 323);
        put(FACTION_ABYSS, 324);
        put(FACTION_FOREST, 325);
    }};

    public static int getLinhChi5(HeroType type) {
        return mKhoiloi5.get(type);
    }

    public static int getLinhChi6(HeroType type) {
        return mKhoiloi6.get(type);
    }

    public static int getLinhChi9(HeroType type) {
        return mKhoiloi9.get(type);
    }

    public static int getLinhChi10(HeroType type) {
        return mKhoiloi10.get(type);
    }

    static Map<String, HeroType> lookup = new HashMap<>();
    static Map<Integer, HeroType> lookupClass = new HashMap<>();
    static Map<Integer, HeroType> lookupFaction = new HashMap<>();

    public static Map<Integer, HeroType> mAllClass;
    public static Map<Integer, HeroType> mAllFaction;
    public static Set<Integer> factionNormal = new HashSet<>();
    public static Set<Integer> factionRare = new HashSet<>();

    static {
        for (HeroType heroType : HeroType.values()) lookup.put(heroType.name, heroType);

        lookupClass.put(CLASS_MAGE.value, CLASS_MAGE);
        lookupClass.put(CLASS_ASSASSIN.value, CLASS_ASSASSIN);
        lookupClass.put(CLASS_WARRIOR.value, CLASS_WARRIOR);
        lookupClass.put(CLASS_PRIEST.value, CLASS_PRIEST);
        lookupClass.put(CLASS_RANGER.value, CLASS_RANGER);

        lookupFaction.put(FACTION_DARK.value, FACTION_DARK);
        lookupFaction.put(FACTION_LIGHT.value, FACTION_LIGHT);
        lookupFaction.put(FACTION_ABYSS.value, FACTION_ABYSS);
        lookupFaction.put(FACTION_SHADOW.value, FACTION_SHADOW);
        lookupFaction.put(FACTION_FOREST.value, FACTION_FOREST);
        lookupFaction.put(FACTION_FORTRESS.value, FACTION_FORTRESS);

        factionRare.add(FACTION_LIGHT.value);
        factionRare.add(FACTION_DARK.value);

        factionNormal.add(FACTION_ABYSS.value);
        factionNormal.add(FACTION_SHADOW.value);
        factionNormal.add(FACTION_FOREST.value);
        factionNormal.add(FACTION_FORTRESS.value);

        mAllClass = new HashMap<>(lookupClass);
        mAllFaction = new HashMap<>(lookupFaction);
    }

    public static HeroType get(String name) {
        return lookup.get(name);
    }

    public static HeroType getFaction(int value) {
        return lookupFaction.get(value);
    }

    public static HeroType getClass(int value) {
        return lookupClass.get(value);
    }
}

