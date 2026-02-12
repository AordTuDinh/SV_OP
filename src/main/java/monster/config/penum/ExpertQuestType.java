package monster.config.penum;

import grep.helper.StringHelper;
import monster.config.lang.Lang;
import monster.dao.mapping.main.ResPetEntity;
import monster.service.battle.common.config.HeroType;
import monster.service.resource.ResHero;
import monster.service.resource.ResMonster;

import java.util.HashMap;
import java.util.Map;

public enum ExpertQuestType {
    HERO_LEVEL(1, "[Cường hóa] Nâng tới cấp %s", "[Level Up] Up level to level %s", "NA", "NA"),

    WIN_ARENA_CRYSTAL(2, "[Đơn đấu] Khiêu chiến và thắng %s lần", "[League of Pirates] Fight and win %s times", "NA", "NA"),
    WIN_ARENA_TRIAL(3, "[Liên đấu] Khiêu chiến và thắng %s lần", "[League of MarineFord] Fight and win %s times", "NA", "NA"),
    WIN_ARENA(4, "[Chiến trường] Khiêu chiến và thắng %s lần", "[Arena] Fight and win %s times", "NA", "NA"),

    DAMAGE_MAX_IN_ARENA(5, "[Chiến trường] Khiêu chiến và sát thương cao nhất hơn %s điểm", "[Arena] Fight and deal damage over %s points", "NA", "NA"),
    DAMAGE_IN_ARENA_CRYSTAL(6, "[Đơn đấu] Khiêu chiến và sát thương được %s điểm", "[League of Pirates] Fight and deal damage over %s points", "NA", "NA"),
    DAMAGE_IN_ARENA_TRIAL(7, "[Liên đấu] Khiêu chiến và sát thương được %s điểm", "[League of MarineFord] Fight and deal damage over %s points", "NA", "NA"),
    DAMAGE_IN_ARENA(8, "[Chiến trường] Khiêu chiến và sát thương được %s điểm", "[Arena] Fight and deal damage over %s points", "NA", "NA"),

    HEAL_MAX_IN_ARENA(9, "[Chiến trường] Khiêu chiến và hồi phục cao nhất hơn %s máu", "[Arena] Fight and heal over HP over %s points", "NA", "NA"),
    HEAL_IN_ARENA_CRYSTAL(10, "[Đơn đấu] Khiêu chiến và hồi phục được %s máu", "[League of Pirates] Fight and heal over HP over %s points", "NA", "NA"),
    HEAL_IN_ARENA_TRIAL(11, "[Liên đấu] Khiêu chiến và hồi phục được %s máu", "[League of MarineFord] Fight and heal over HP over %s points", "NA", "NA"),
    HEAL_IN_ARENA(12, "[Chiến trường] Khiêu chiến và hồi phục được %s máu", "[Arena] Fight and heal over HP over %s points", "NA", "NA"),

    DEFENSE_IN_ARENA_CRYSTAL(13, "[Đơn đấu] Khiêu chiến và chống chịu được %s sát thương", "[League of Pirates] Fight and take damage over %s points", "NA", "NA"),
    DEFENSE_IN_ARENA_TRIAL(14, "[Liên đấu] Khiêu chiến và chống chịu %s sát thương", "[League of MarineFord] Fight and take damage over %s points ", "NA", "NA"),
    DEFENSE_IN_ARENA(15, "[Chiến trường] Khiêu chiến và chống chịu %s sát thương", "[Arena] Fight and take damage over %s points", "NA", "NA"),

    // --------
    ARENA_ONE_KILL(16, "[Chiến trường] Khiêu chiến và đạt %s lần One Kill", "[Arena] Fight and get 1 Kill %s time", "NA", "NA"),
    ARENA_DOUBLE_KILL(17, "[Chiến trường] Khiêu chiến và đạt %s lần Double Kill", "[Arena] Fight and get 2 Kill %s time", "NA", "NA"),
    ARENA_TRIPLE_KILL(18, "[Chiến trường] Khiêu chiến và đạt %s lần Triple Kill", "[Arena] Fight and get 3 Kill %s time", "NA", "NA"),
    ARENA_QUADRA_KILL(19, "[Chiến trường] Khiêu chiến và đạt %s lần Quadra Kill", "[Arena] Fight and get 4 Kill %s time", "NA", "NA"),
    ARENA_PNETA_KILL(20, "[Chiến trường] Khiêu chiến và đạt %s lần Penta Kill", "[Arena] Fight and get 5 Kill %s time", "NA", "NA"),
    ARENA_HEXA_KILL(21, "[Chiến trường] Khiêu chiến và đạt %s lần Hexa Kill", "[Arena] Fight and get 6 Kill %s time", "NA", "NA"),

    TAVERN_4_STAR(22, "[Tổng bộ] Dùng %s hoàn thành %s lần nhiệm vụ 4 sao", "[Marine Headquarters] Using %s complete 4-star quest %s times", "NA", "NA"),
    TAVERN_5_STAR(23, "[Tổng bộ] Dùng %s hoàn thành %s lần nhiệm vụ 5 sao", "[Marine Headquarters] Using %s complete 5-star quest %s times", "NA", "NA"),
    TAVERN_6_STAR(24, "[Tổng bộ] Dùng %s hoàn thành %s lần nhiệm vụ 6 sao", "[Marine Headquarters] Using %s complete 6-star quest %s times", "NA", "NA"),
    WIN_CELESTIAL(25, "[Đảo trời] Tiêu diệt %s lần Boss đảo trời", "[Sky Island] Kill Boss %s times", "NA", "NA"),

    ARENA_TRIAL_NORMAL_ATTACK(26, "[Liên đấu] Đánh thường %s lần", "[League of MarineFord] Use normal attack %s times", "NA", "NA"),
    ARENA_NORMAL_ATTACK(27, "[Chiến trường] Đánh thường %s lần", "[Arena] Use normal attack %s times", "NA", "NA"),
    ARENA_TRIAL_ACTIVE_SKILL(28, "[Liên đấu] Xuất nộ %s lần", "[League of MarineFord] Use active skill %s times", "NA", "NA"),
    ARENA_ACTIVE_SKILL(29, "[Chiến trường] Xuất nộ %s lần", "[Arena] Use active skill %s times", "NA", "NA"),
    ARENA_TRIAL_COUNTER_ATTACK(30, "[Liên đấu] Phản công %s lần", "[League of MarineFord] Use counter attack %s times", "NA", "NA"),
    ARENA_COUNTER_ATTACK(31, "[Chiến trường] Phản công %s lần", "[Arena] Use counter attack %s times", "NA", "NA"),

    // chưa làm
    ARENA_TRIAL_WIN_TOGETHER_HERO(32, "[Liên đấu] Đi cùng %s và chiến thắng %s lần.", "[League of MarineFord] Teamup with %s and win %s times", "NA", "NA"),
    ARENA_WIN_TOGETHER_HERO(33, "[Chiến trường] Đi cùng %s và chiến thắng %s lần.", "[Arena] Teamup with %s and win %s times", "NA", "NA"),
    ARENA_TRIAL_WIN_TOGETHER_CLASS(34, "[Liên đấu] Cùng thuyền viên nghề %s và chiến thắng %s lần.", "[League of MarineFord Teamup with %s hero and win %s times", "NA", "NA"),
    ARENA_WIN_TOGETHER_CLASS(35, "[Chiến trường] Cùng thuyền viên nghề %s và chiến thắng %s lần.", "[Arena] Teamup with %s hero and win %s times", "NA", "NA"),
    ARENA_TRIAL_WIN_TOGETHER_FACTION(36, "[Liên đấu] Cùng thuyền viên Hệ %s và chiến thắng %s lần.", "[League of MarineFord] Teamup with %s hero and win %s times", "NA", "NA"),
    ARENA_WIN_TOGETHER_FACTION(37, "[Chiến trường] Cùng thuyền viên Hệ %s và chiến thắng %s lần.", "[Arena] Teamup with %s hero and win %s times", "NA", "NA"),
    ARENA_TRIAL_WIN_TOGETHER_PET(38, "[Liên đấu] Cùng chiến hạm %s chiến thắng %s lần.", "[League of MarineFord] Teamup with %s warship and win %s times", "NA", "NA"),
    ARENA_WIN_TOGETHER_PET(39, "[Chiến trường] Cùng chiến hạm %s chiến thắng %s lần.", "[Arena] Teamup with %s warship and win %s times", "NA", "NA"),

    BOSS_SERVER_NUMBER_ATTACK(40, "[Boss] Đánh boss % lần", "[Boss] Fight %s times", "NA", "NA"),
    BOSS_SERVER_DEFENSE(41, "[Boss] Khiêu chiến và chống chịu được %s sát thương ", "[Boss] Fight and take damage over %s points", "NA", "NA"),
    BOSS_SERVER_HEAL(42, "[Boss] Khiêu chiến và hồi phục được %s máu", "[Boss] Fight and heal over HP over %s points", "NA", "NA"),
    BOSS_SERVER_DAMAGE(43, "[Boss] Khiêu chiến và sát thương được %s điểm", "[Boss] Fight and deal damage over %s points", "NA", "NA"),
    BOSS_SERVER_ACTIVE_SKILL(44, "[Boss] Xuất nộ %s lần", "[Boss] Use active skill %s times", "NA", "NA"),
    BOSS_SERVER_NORMAL_ATTACK(45, "[Boss] Đánh thường %s lần", "[Boss] Use normal attack %s times", "NA", "NA"),
    BOSS_SERVER_COUNTER_ATTACK(46, "[Boss] Phản công %s lần ", "[Boss] Use counter attack %s times", "NA", "NA"),

    // các nhiệm vụ sau chưa làm
    WINNER_WITH_FRIEND(99, "Thuyền viên %s đạt %s lần chiến thắng cùng thuyền viên %s tại đấu trường đơn đấu", "%s wins %s times when teamup with %s in Arena", "NA", "NA"),
    COMPLETE_ALL(100, "Hoàn thành tất cả nhiệm vụ", "All Quests completed", "NA", "NA"),
    ;

    public int id;
    public String nameEn, nameVi, nameThai, nameChina;

    ExpertQuestType(int id, String nameVi, String nameEn, String nameThai, String nameChina) {
        this.id = id;
        this.nameEn = nameEn;
        this.nameVi = nameVi;
        this.nameThai = nameThai;
        this.nameChina = nameChina;
    }

    public String getName(Lang lang) {
//        return nameEn == null || StringHelper.isEmpty(nameEn) || lang.isEn() ? nameEn : nameVi;
        return lang.get("expert_quest_type_" + id);
    }

    public String getName(Lang lang, int heroId, long value1, long value2) {
        String name = getName(lang);
        if (id == 22 || id == 23 || id == 24) {
            return String.format(name, ResHero.getHero(heroId).getShowName(), value1);
        } else if (id == 32 || id == 33) {
            return String.format(name, ResHero.getHero((int) value2).getName(), value1);
        } else if (id == 34 || id == 35) {
            return String.format(name, HeroType.getClass((int) value2).getName(lang), value1);
        } else if (id == 36 || id == 37) {
            return String.format(name, HeroType.getFaction((int) value2).getName(lang), value1);
        } else if (id == 38 || id == 39) {
            return String.format(name, ResMonster.getPet((int) value2).getName(lang), value1);
        }
        return String.format(name, value1);
    }

    // lookup
    static Map<Integer, ExpertQuestType> lookup = new HashMap<>();

    static {
        for (ExpertQuestType quest2 : values()) {
            lookup.put(quest2.id, quest2);
        }
    }

    public static ExpertQuestType get(int value) {
        return lookup.get(value);
    }

}
