package monster.config.lang;

import monster.config.CfgServer;
import monster.dao.mapping.main.ConfigLanguage;
import monster.dao.mapping.main.ConfigResLanguage;
import monster.dao.mapping.main.ResTitleEntity;
import monster.service.db.DBResource;

import java.io.Serializable;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public abstract class Lang implements Serializable {

    public static String LOCALE_VI = "vi", LOCALE_EN = "en", LOCALE_TH = "th", LOCALE_ZH = "zh";
    static int NUMBER_LANGUAGE = 2, VI = 0, EN = 1, TH = 2, ZH = 3;
    static Map<String, Integer> keyIndex = new HashMap<String, Integer>();
    static Map<String, String> keyMap = new HashMap<String, String>();
    //    static String[][] aLang;
    static String[] errCode = {"Lỗi ngôn ngữ", "Language not found"};
    private static Map<String, Lang> mlang = new HashMap<String, Lang>() {{
        put(LOCALE_VI, LangVi.instance());
        put(LOCALE_EN, LangEn.instance());
        put(LOCALE_TH, LangTh.instance());
        put(LOCALE_ZH, LangZh.instance());
    }};
//    private static HashMap<String, String> mEn = new HashMap<>();
//    private static HashMap<String, String> mVi = new HashMap<>();
//    private static HashMap<String, String> mTH = new HashMap<>();
//    private static HashMap<String, String> mZH = new HashMap<>();

    static {
        List<ConfigLanguage> tmp = DBResource.getInstance().getList(CfgServer.DB_MAIN + "config_language", ConfigLanguage.class);
//        aLang = new String[NUMBER_LANGUAGE][tmp.size()];
        for (int i = 0; i < tmp.size(); i++) {
            ConfigLanguage cLang = tmp.get(i);
            keyIndex.put(cLang.getK(), i);
            keyMap.put(LOCALE_VI + "_" + cLang.getK(), cLang.getVi());
            keyMap.put(LOCALE_EN + "_" + cLang.getK(), cLang.getEn());
            keyMap.put(LOCALE_TH + "_" + cLang.getK(), cLang.getTh());
            keyMap.put(LOCALE_ZH + "_" + cLang.getK(), cLang.getZh());
//            aLang[VI][i] = cLang.getVi();
//            aLang[EN][i] = cLang.getEn();
//            aLang[TH][i] = cLang.getTh();
//            aLang[ZH][i] = cLang.getZh();
        }
        List<ResTitleEntity> listTitle = DBResource.getInstance().getList(CfgServer.DB_MAIN + "res_title", ResTitleEntity.class);
        for (int i = 0; i < listTitle.size(); i++) {
//            mEn.put(listTitle.get(i).getKey(), listTitle.get(i).getEn());
//            mVi.put(listTitle.get(i).getKey(), listTitle.get(i).getVi());
//            mTH.put(listTitle.get(i).getKey(), listTitle.get(i).getTh());
//            mZH.put(listTitle.get(i).getKey(), listTitle.get(i).getZh());
            keyMap.put(LOCALE_VI + "_" + listTitle.get(i).getKey(), listTitle.get(i).getVi());
            keyMap.put(LOCALE_EN + "_" + listTitle.get(i).getKey(), listTitle.get(i).getEn());
            keyMap.put(LOCALE_TH + "_" + listTitle.get(i).getKey(), listTitle.get(i).getTh());
            keyMap.put(LOCALE_ZH + "_" + listTitle.get(i).getKey(), listTitle.get(i).getZh());
        }
        List<ConfigResLanguage> resLanguages = DBResource.getInstance().getList(CfgServer.DB_MAIN + "config_res_language", ConfigResLanguage.class);
        for (int i = 0; i < resLanguages.size(); i++) {
            ConfigResLanguage resLanguage = resLanguages.get(i);
            keyMap.put(LOCALE_VI + "_" + resLanguage.getK(), resLanguage.getVi());
            keyMap.put(LOCALE_EN + "_" + resLanguage.getK(), resLanguage.getEn());
            keyMap.put(LOCALE_TH + "_" + resLanguage.getK(), resLanguage.getTh());
            keyMap.put(LOCALE_ZH + "_" + resLanguage.getK(), resLanguage.getZh());
        }
    }

    public static String getTitle(String key) {
//        if (instance().isVi()) {
//            return mVi.get(key) == null ? "NA " : mVi.get(key);
//        }
//        return mEn.get(key) == null ? "NA " : mEn.get(key);
        return instance().get(key);
    }

    public static Lang instance() {
        return instance(CfgServer.config.mainLanguage);
    }

    public static Lang instance(String locale) {
        locale = locale == null ? "en" : locale;
        locale = getValidLang(locale.toLowerCase());
        Lang lang = mlang.get(locale);
        return lang == null ? instance() : lang;
    }

    String locale = "";

    public String getLocale() {
        return locale;
    }

    public boolean isEn() {
        return locale.equalsIgnoreCase(LOCALE_EN);
    }

    public boolean isVi() {
        return locale.equalsIgnoreCase(LOCALE_VI);
    }

    public abstract String get(String key);

    public String get(String key, String languageCode) {
        String value = keyMap.get(languageCode + "_" + key);
        return value == null ? "NA" : value;
    }

    public static String format(String input, String[] replace) {
        return String.format(input, replace);
    }

    static List<String> validLanguage = Arrays.asList("en", "vi", "zh", "th");

    public static String getValidLang(String value) {
        if (validLanguage.contains(value)) {
            return value;
        }
        return validLanguage.get(0);
    }

    // Auth
    public static String auth_invalid = "auth_invalid";
    public static String auth_user_not_exist = "auth_user_not_exist";
    public static String auth_user_block = "auth_user_block";

    // Common
    public static String name_err_2 = "name_err_2"; // Tên không hợp lệ
    public static String name_err_1 = "name_err_1"; // Tên không được chưa ký tự '<', '>'
    public static String err_system_down = "err_system_down";
    public static String err_not_enough_gold = "err_not_enough_gold"; // Không đủ xu
    public static String err_not_enough_gem = "err_not_enough_gem"; // Không đủ vàng
    public static String err_not_enough_material = "err_not_enough_material";
    public static String err_params = "err_params";
    public static String err_number_attack = "err_number_attack"; // Không đủ lượt đánh
    public static String bonus_already_received = "bonus_already_received";
    public static String quest_unfinished = "quest_unfinished";
    public static String err_not_enough_level = "err_not_enough_level";
    public static String wait_for_data = "wait_for_data";
    public static String not_enough_stone_of_void = "not_enough_stone_of_void";
    public static String not_enough_item = "not_enough_item";
    public static String boss_was_killed = "boss_was_killed";
    public static String no_permission = "no_permission";
    public static String data_processing = "data_processing";
    public static String max_level = "max_level"; // Cấp tối đa!
    public static String not_enough_times_buy = "not_enough_times_buy";
    public static String battle_not_found = "battle_not_found"; // Không tìm thấy trận đánh
    public static String err_team_invalid = "err_team_invalid"; // Đội hình không hợp lệ
    public static String level_passed = "level_passed"; // Bạn đã qua ải này rồi
    public static String no_reward_yet = "no_reward_yet"; // Chưa có phần thưởng
    public static String err_ranking_board = "err_ranking_board"; // Không có bảng xếp hạng tương ứng
    public static String err_data_not_found = "err_data_not_found"; // Không tìm thấy dữ liệu
    public static String err_event_not_start = "err_event_not_start"; // Sự kiện chưa diễn ra
    public static String err_number_positive = "err_number_positive"; // Giá trị nhập phải lơn hơn 0
    public static String quest_incomplete = "quest_incomplete";
    public static String quest_completed = "quest_completed";
    public static String err_not_pass_level = "err_not_pass_level";
    public static String err_event_max_buy = "err_event_max_buy";
    public static String err_max_level = "err_max_level";
    public static String err_max_buy = "err_max_buy";
    public static String err_max_buy_turn_attack = "err_max_buy_turn_attack";
    public static String err_not_time = "err_not_time";
    public static String err_box_not_found = "err_box_not_found";
    public static String err_event_not_join = "err_event_not_join";
    public static String err_material_too_many = "err_material_too_many"; //Số lượng nguyên liệu quá lớn

    // hero
    public static String hero_not_own = "hero_not_own";
    public static String item_not_own = "item_not_own";
    public static String item_is_unavailable = "item_is_unavailable";
    public static String item_can_not_use = "item_can_not_use";
    public static String hero_upgrade_tier = "hero_upgrade_tier";
    public static String hero_max_level = "hero_max_level";
    public static String hero_max_tier = "hero_max_tier";
    public static String hero_used = "hero_used";
    public static String hero_replace_err1 = "hero_replace_err1"; // Chỉ đổi được tướng trên 10 sao
    public static String hero_replace_err2 = "hero_replace_err2"; // Chỉ đổi được tướng cùng hệ
    public static String hero_replace_err3 = "hero_replace_err3"; // Tướng đích không được phép chuyển
    public static String hero_replace_err4 = "hero_replace_err4"; // Không đủ số lượng, tướng bị khóa hoặc không đủ điều kiện
    public static String hero_decay_err1 = "hero_decay_err1"; // Chỉ phân rã được tướng 10 sao trở lên
    public static String hero_altar_err1 = "hero_altar_err1"; // Lên cấp 70 để huyết tế tướng 5 sao
    public static String hero_altar_err2 = "hero_altar_err2"; // Chưa được huyết tế tướng 10 sao
    public static String hero_altar_err3 = "hero_altar_err3";
    public static String hero_altar_err4 = "hero_altar_err4";
    public static String hero_altar_err5 = "hero_altar_err5"; // Tướng của bạn đang ở trên chiến thuyền
    public static String hero_max_star = "hero_max_star"; // Tướng đã lên sao tối đa
    public static String hero_summon_point_err = "hero_summon_point_err"; // Bạn chưa đủ điểm chiêu mộ tướng
    public static String hero_tin_soldier = "hero_tin_soldier"; // Không áp dụng với lính chì
    public static String hero_not_found = "hero_not_found"; // Không tìm thấy tướng tương ứng
    public static String hero_expert_not_enough_point = "hero_expert_not_enough_point"; // Chưa đủ điểm
    public static String hero_full_hp = "hero_full_hp";
    public static String hero_not_dead = "hero_not_dead";
    public static String server_hero_max_star = "server_hero_max_star"; //Còn %s ngày mở khóa %s sao hoặc có ít nhất %s thuyền viên đạt %s sao

    // chat
    public static String chat_block = "chat_block";
    public static String chat_required_level = "chat_required_level";
    public static String chat_msg_invalid = "chat_msg_invalid";
    public static String chat_too_quick = "chat_too_quick";

    // clan
    public static String clan_no_clan = "clan_no_clan";
    public static String clan_name_exist = "clan_name_exist"; // Tên bang hội đã tồn tại
    public static String clan_level_function = "clan_level_function";
    public static String clan_not_found = "clan_not_found";
    public static String clan_kick_error = "clan_kick_error";
    public static String clan_kick_too_many = "clan_kick_too_many";
    public static String clan_new_position_error = "clan_new_position_error";
    public static String clan_wait_leave = "clan_wait_leave";
    public static String clan_wait_leave1 = "clan_wait_leave1"; // Người chơi phải chờ %s giờ trước khi gia nhập bang hội mới
    public static String clan_max_member = "clan_max_member";
    public static String clan_leader_leave_error = "clan_leader_leave_error";
    public static String clan_not_enough_position = "clan_not_enough_position"; // Không đủ quyền thực hiện chức năng này
    public static String clan_edit_info = "clan_edit_info"; // %s sửa thông tin bang hội
    public static String clan_create_fee = "clan_create_fee"; // Phí lập bang là %s vàng
    public static String clan_name_min_length = "clan_name_min_length"; // Tên bang tối thiểu 4 ký tự
    public static String clan_leave_first = "clan_leave_first"; // Bạn phải rời bang trước đã!
    public static String clan_request_too_quick = "clan_request_too_quick"; // Bạn xin gia nhập bang hội quá nhanh
    public static String clan_level_upgrade_required = "clan_level_upgrade_required"; // Lên bang cấp %s để mở chức năng này
    public static String clan_mill_need_finish = "clan_mill_need_finish"; // Phải hoàn thành nhiệm vụ cũ trước khi nhận nhiệm vụ mới
    public static String clan_mill_info = "clan_mill_info"; // Tăng %s% phần thưởng\nNhận tối đa %s nhiệm vụ
    public static String clan_leader_required = "clan_leader_required"; // Chỉ bang chủ mới thực hiện được chứng năng này
    public static String clan_leader_coleader_required = "clan_leader_coleader_required"; // Chỉ bang chủ, bang phó mới thực hiện được chứng năng này
    public static String clan_name_character = "clan_name_character"; // Tên bang hội phải có ít nhất 1 ký tự chữ cái
    public static String clan_skill_reset_error = "clan_skill_reset_error"; // Cấp tối thiểu, không cần reset
    public static String clan_name_change = "clan_name_change";
    public static String clan_skill_upgrade = "clan_skill_upgrade";
    public static String clan_skill_message_1 = "clan_skill_message_1"; // Cần nâng cấp kỹ năng trước tối thiểu Level 10
    public static String clan_mail_length = "clan_mail_length";
    public static String clan_application_processing = "clan_application_processing";
    public static String clan_application_rejected = "clan_application_rejected";
    public static String clan_message_1 = "clan_message_1"; // %s thành lập Hạm Đội %s
    public static String clan_message_2 = "clan_message_2"; // %s đuổi %s khỏi Hạm Đội
    public static String clan_message_3 = "clan_message_3"; // %s vừa tham gia vào Hạm Đội
    public static String clan_message_4 = "clan_message_4"; // %s rời Hạm Đội
    public static String clan_message_5 = "clan_message_5"; // Thành viên không tồn tại
    public static String clan_message_6 = "clan_message_6"; // Không đủ quyền để đặt chức vụ cho thành viên này
    public static String clan_message_7 = "clan_message_7"; // Không đặt được chức vụ lớn hơn bản thân
    public static String clan_message_8 = "clan_message_8"; // Người chơi offline quá 5 ngày không được làm Thuyền trưởng
    public static String clan_message_9 = "clan_message_9"; // %s vừa được bổ nhiệm làm %s bởi %s
    public static String clan_message_10 = "clan_message_10"; // %s vừa giáng chức làm %s bởi %s
    public static String clan_message_11 = "clan_message_11"; // %s vừa được bổ nhiệm làm %s, vì %s không đăng nhập trên 5 ngày


    // user
    public static String user_name_exist = "user_name_exist"; // Tên đã tồn tại
    public static String user_not_found = "user_not_found"; // Người chơi không tồn tại
    public static String user_not_allow_function = "user_not_allow_function";
    public static String user_in_clan = "user_in_clan";
    public static String user_function_level_required = "user_function_level_required"; // Lên cấp %s để mở chức năng này
    public static String user_max_hero_slot = "user_max_hero_slot"; // Chỗ chứa tướng đã đầy. Hãy huyết tế hoặc mua thêm chỗ trống
    public static String user_number_hero_slot = "user_number_hero_slot"; // Số ô chưa tướng tối đa là %s
    public static String user_max_buy_eventraid = "user_max_buy_eventraid";
    public static String user_function_level_or_vip_required = "user_function_level_or_vip_required"; // Lên cấp %s hoặc VIP %s để mở chức năng này.
    public static String user_function_vip_required = "user_function_vip_required"; // Lên VIP %s để mở chức năng này
    public static String user_function_closed = "user_function_closed";
    public static String user_function_not_open = "user_function_not_open";
    public static String user_function_maintain = "user_function_maintain";
    public static String user_team_not_found = "user_team_not_found"; // Người chơi chưa xếp đội hình
    public static String user_arena_ticket_err = "user_arena_ticket_err"; // "Đã hết thẻ Thách Đấu"

    // Tavern
    public static String not_exist_quest = "not_exist_quest";
    public static String err_not_lock_quest = "err_not_lock_quest";
    public static String err_hero_not_fit_condition = "err_hero_not_fit_condition";
    public static String no_need_refresh = "no_need_refresh";

    //Celestial
    public static String not_exist_mine_field = "not_exist_mine_field";
    public static String require_tower_level = "require_tower_level";
    public static String require_tech_level = "require_tech_level";
    public static String island_destroyed = "island_destroyed";
    public static String select_one_hero = "select_one_hero";
    public static String no_output_yet = "no_output_yet";
    public static String tower_max_level = "tower_max_level";

    // friend
    public static String no_friend_in_list = "no_friend_in_list";
    public static String request_add_friend_success = "request_add_friend_success";
    public static String max_number_friend = "max_number_friend"; // Người chơi đạt số bạn bè tối đa
    public static String send_mail_successful = "send_mail_successful";
    public static String mail_from_to = "mail_from_to";
    public static String err_not_enough_friendship = "err_not_enough_friendship";
    public static String require_level_fight_boss = "require_level_fight_boss";
    public static String player_was_applied = "player_was_applied";
    public static String friend_boss_die = "friend_boss_die"; // Quái vật đã bị tiêu diệt
    public static String friend_max_receive_heart = "friend_max_receive_heart"; // Mỗi ngày chỉ nhận được tối đa 30 bình rượu
    public static String friend_max_help_boss_daily = "friend_max_help_boss_daily"; // Mỗi ngày chỉ được giúp tối đa ba người bạn
    public static String friend_already_send = "friend_already_send"; // Bạn đã gửi rượu cho bạn này rồi
    public static String friend_already_receive = "friend_already_receive"; // Bạn đã nhận rượu từ bạn này rồi
    public static String friend_max_heart = "friend_max_heart"; // Bạn đã tích đủ số bình rượu tối đa
    public static String friend_not_same_server = "friend_not_same_server"; // Chỉ kết bạn được với người chơi cùng server
    public static String friend_already_be = "friend_already_be"; // Người này đã là bạn bè

    // casino
    public static String label_spin = "label_spin";
    public static String not_enough_chip = "not_enough_chip";

    // shop
    public static String shop_empty = "shop_empty"; // Không có vật phẩm nào được bán

    // item forge
    public static String item_forge_err1 = "item_forge_err1"; // Chỉ được rèn tối đa 100 vật phẩm

    // pet
    public static String pet_not_own = "pet_not_own"; // Chiến xa chưa sở hữa
    public static String pet_lowest_level = "pet_lowest_level"; // Chiến xa đã ở cấp thấp nhất
    public static String pet_already_unlock = "pet_already_unlock"; // Bạn đã mở khóa Chiến xa này rồi
    public static String pet_max_level = "pet_max_level"; // Cấp độ tối đa
    public static String pet_max_tier = "pet_max_tier"; // Tiến hóa tối đa
    public static String pet_max_skill = "pet_max_skill"; // Kỹ năng đạt cấp tối đa
    public static String pet_required_evolution = "pet_required_evolution"; // Tiến hóa Chiến xa để mở kỹ năng
    public static String pet_required_runeup = "pet_required_runeup";

    // war
    public static String war_battle_end = "war_battle_end"; // Đã hết thời gian chiến tranh
    public static String war_not_start = "war_not_start"; // Liên minh chiến không diễn ra
    public static String war_in_analysis = "war_in_analysis"; // Đang trong thời gian thống kê và trao thưởng liên minh chiến, vui lòng trở lại sau!
    public static String war_no_history = "war_no_history"; // Liên minh chưa có trận đấu nào
    public static String war_end_prepared_time = "war_no_history"; // Đã hết giờ chuẩn bị
    public static String war_equip_only_one = "war_equip_only_one"; // Chỉ được đăng ký đội hình 1 lần duy nhất
    public static String war_battle_time_err = "war_battle_time_err"; // Chưa đến giờ chiến đấu
    public static String war_user_invalid = "war_user_invalid"; // Rất tiếc, bạn không nằm trong danh sách tham chiến lần này
    public static String war_opp_not_found1 = "war_opp_not_found1"; // Không tìm thấy thông tin đối thủ
    public static String war_opp_not_found2 = "war_opp_not_found1"; // %s không nằm trong danh sách tham chiến lần này
    public static String war_already_atk = "war_already_atk"; // Bạn đã tấn công đối thủ này
    public static String war_could_not_atk = "war_could_not_atk"; // Không thể tấn công
    public static String war_no_clan = "war_no_clan"; // Bạn chưa tham gia liên minh
    public static String war_clan_not_join = "war_clan_not_join"; // Chưa đủ level 10 hoặc 10 members
    public static String war_clan_opp_not_join = "war_clan_opp_not_join"; // Liên minh đối phương không tham gia chiến đấu
    public static String war_prepared_end = "war_prepared_end"; // Đã hết thời gian chuẩn bị
    public static String war_number_user_invalid = "war_number_user_invalid"; // Số lượng thành viên tham gia không hợp lệ
    public static String war_leader_only = "war_leader_only"; // Chỉ bang chủ mới thực hiện đươc chức năng này
    public static String war_number_attack = "war_number_attack"; // Thuyền trưởng chỉ được đánh %s lượt
    public static String war_register_time = "war_register_time"; // Thời gian đăng kí Hạm Chiến: từ 10h đến 23h59 thứ 6 hàng tuần

    //tower
    public static String tower2_lock = "tower2_lock"; // Leo tầng 100 đậu thần đơn để mở khóa cây đậu thần đôi
    public static String tower_max_level_daily = "tower_max_level_daily"; // Xin nghỉ ngơi. Thuyền trưởng có thể vượt qua tối đa %s tầng mỗi ngày.
    public static String tower_max_level2 = "tower_max_level2"; // Tầng tiếp theo chưa mở

    //labyrinth
    public static String labyrinth_way_invalid = "labyrinth_way_invalid"; // Đường đi không phù hợp
    public static String labyrinth_max_stair = "labyrinth_max_stair"; // Đã lên tầng cao nhất
    public static String labyrinth_position_invalid = "labyrinth_position_invalid"; // Vị trí không phù hợp
    public static String labyrinth_position_not_found = "labyrinth_position_not_found"; // Không tìm thấy vị trí tương ứng

    //pray
    public static String pray_require = "pray_require"; // Tiêu diệt toàn bộ boss Hạm Đội để mở chức năng này
    public static String pray_time_over = "pray_time_over"; // Đã hết thời gian đăng ký
    public static String pray_not_battle_time = "pray_not_battle_time"; // Chưa tới thời gian chiến đấu

    //arena
    public static String arena_not_open = "arena_not_open"; // Server chưa được tham gia Thiên Hạ Võ Đấu
    public static String arena_attack_self = "arena_attack_self"; // Không thể tự tấn công bản thân
    public static String arena_state_final = "arena_state_final"; // Vòng loại đã kết thúc
    public static String arena_rank_changed = "arena_rank_changed"; // Hạng của đối thủ đã thay đổi, thuyền trưởng hãy tìm đối thủ mới
    public static String arena_formation = "arena_formation"; // Vòng chung kết không xem được đội hình đối thủ
    public static String wait_time_revenge_arena = "wait_time_revenge_arena"; // Chờ %s giây để trả thù

    //question
    public static String question_finished = "question_finished"; // Thuyền trưởng đã trả lời hết số câu hỏi trong ngày rồi

    //special item
    public static String special_item_required1 = "special_item_required1"; // Mở khóa khi thuyền viên lên level %s
    public static String special_item_required2 = "special_item_required2"; // Chỉ áp dụng với tướng rank %s trở lên
    public static String special_item_lock1 = "special_item_lock1"; // Nâng cấp thuyền viên lên cấp %s để mở khóa cấp độ tiếp theo
    public static String special_item_lock2 = "special_item_lock2"; // Cường hóa trang bị đặc thù lên cấp %s để mở khóa phẩm tiếp theo
    public static String special_item_max_tier = "special_item_max_tier"; // Phẩm đồ đạt tối đa

    //boss server
    public static String boss_server_wait_attack = "boss_server_wait_attack"; // Đợi 30s để tiếp tục tấn công
    public static String boss_server_buy_turn = "boss_server_buy_turn"; // Cấp vip hiện tại chỉ mua được tối đa %s lượt
    public static String boss_server_time_respawn = "boss_server_time_respawn"; // Chưa đến thời gian tham chiến
    public static String boss_server_hero_attacked = "boss_server_hero_attacked"; // Thuyền viên chỉ được tham gia đánh boss %s lần trong ngày
    public static String boss_server_level_require_hero = "boss_server_level_require_hero"; // Tướng tham chiến cần đạt level %s trở lên

    //dice
    public static String dice_not_enough_dice = "dice_not_enough_dice"; // Thuyền trưởng đã hết xúc xắc
    public static String dice_max_buy_dice = "dice_max_buy_dice"; // Mỗi ngày chỉ được mua tối đa %s  xúc xắc
    public static String dice_max_round = "dice_max_round"; // Đã đạt số vòng tối đa

    //interior
    public static String interior_set_hero_required = "interior_set_hero_required"; //Cần có ít nhất 1 thuyền viên nào trong phòng
    public static String interior_first_time_create = "interior_first_time_create"; //Hãy chế tạo lần đầu trước
    public static String interior_hero_already_set = "interior_hero_already_set"; //Tướng đã ở trong một phòng khác
    public static String interior_item_not_existed = "interior_item_not_existed"; //Chưa sở hữu đồ nột thất
    public static String interior_wallpaper_not_existed = "interior_wallpaper_not_existed"; //Chưa sở hữu dấy gián tường
    public static String interior_hero_not_enough_star = "interior_hero_not_enough_star"; //Thuyền viên phải đạt 15 sao trở lên
    public static String interior_recycle_require_remove = "interior_recycle_require_remove"; //Không thể tái chế đồ đã lắp đặt
    public static String interior_max_number_furniture = "interior_max_number_furniture"; //Hòm đồ chứa tối đa %s đồ nội thất
    public static String interior_wrong_place = "interior_wrong_place"; //Sai vị trí đặt đồ

    // void
    public static String void_required_e5 = "void_required_e5"; // Lên E5 để sử dụng tính năng này
    public static String void_required_hero10star = "void_required_hero10star"; // Cần %s tướng 10 sao để làm nguyên liệu
    public static String void_required_void_level = "void_required_void_level"; // Cần nâng cấp tối đã kỹ năng void thấp hơn
    public static String void_hero_disable = "void_hero_disable"; // Tướng chưa đủ điều kiện lên void
    public static String void_required_number_e5 = "void_required_number_e5"; // Cần đủ 6 tướng e5 để sử dụng tính năng
    public static String void_replace_hero_err = "void_replace_hero_err"; // Tướng của bạn đã nâng cấp Germa, không chuyển được sang tướng chưa hỗ trợ tính năng này
    public static String void_reset_err1 = "void_reset_err1"; // Không thể hoàn trả thuyền viên chưa sử dụng Công nghệ Germa
    public static String hero_void_upgraded = "hero_void_upgraded"; // Không thể hoàn trả thuyền viên đã sử dụng Công nghệ Germa

    //peak of time
    public static String pot_invalid_way = "pot_invalid_way"; // Sai đường đi

    //event sanji
    public static String event_sanji_unqualified = "event_sanji_unqualified"; // Không đủ điều kiện
    public static String event_sanji_accomplished = "event_sanji_accomplished"; // Đã hoàn thành sự kiện
    public static String event_sanji_out_of_stock = "event_sanji_out_of_stock"; // Hết lượt mua
    public static String event_sanji_not_enough_stock = "event_sanji_not_enough_stock"; // Không đủ lượt mua
    public static String event_sanji_no_item = "event_sanji_no_item"; // Không có vật phẩm

    public static String function_is_completed = "function_is_complete"; // Thuyền trưởng đã hoàn thành lượt chơi ngày hôm này rồi

    // aspen dungeon
    public static String heal_percent_hp = "heal_percent_hp"; // Hồi %s% máu
    public static String increase_percent_attack = "increase_percent_attack"; // Tăng %s% công
    public static String increase_percent_crit = "increase_percent_crit"; // Tăng %s% Chí mạng
    public static String increase_speed = "increase_speed"; // Tăng %s tốc độ

    // vip privilege
    public static String require_free_hand_card = "require_free_hand_card";
    public static String complete_all_daily_task = "complete_all_daily_task"; // Hoàn thành tất cả nhiệm vụ hàng ngày
}
