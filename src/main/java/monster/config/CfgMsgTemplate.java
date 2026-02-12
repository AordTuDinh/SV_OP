package monster.config;

import java.util.List;

public class CfgMsgTemplate {
    /**
     * Template message
     */
    public static String TPL_THE_TUONG = "<color='#FF0000'><b>%s</b></color> <color='#FFFFFF'> vừa may mắn nhận được tướng </color> <color='#FF0000'><b>%s</b></color>";
    public static String TPL_OPEN_BOX_GEM = "<color='#FF0000'><b>%s</b></color> <color='#FFFFFF'> vừa mở </color> <color='#FF0000'><b>%s</b></color> <color='#FFFFFF'> và may mắn nhận được </color> <color='#FF0000'><b>%s</b></color> cấp %s";
    public static String TPL_OPEN_BOX_ITEM = "<color='#FF0000'><b>%s</b></color><color='#FFFFFF'> vừa mở </color> <color='#FFFF00'><b>%s</b></color> <color='#FFFFFF'> và may mắn nhận được trang bị %s <color='#FFFF00'><b>%s</b></color></color>";
    public static String TPL_OPEN_BOX_KUNGFU = "<color='#FF0000'><b>%s</b></color> <color='#FFFFFF'> vừa mở </color> <color='#FFFF00'><b>%s</b></color> <color='#FFFFFF'> và may mắn nhận được tuyệt thế võ công %s </color> <color='#FFFF00'><b>%s</b></color> ";
    public static String TPL_ROBBER_KUNGFU = "<color='#FF0000'><b>%s</b></color> <color='#FFFFFF'> vừa cướp của bạn một mảnh tàn chương võ công %s </color> <color='#FFFF00'><b>%s</b></color> ";
    public static String TPL_CLAN_CREATE1 = "Chào mừng bạn đến với liên minh <color='#FFFF00'>%s</color> ", TPL_CLAN_CREATE2 = "[]";
    public static String TPL_CLAN_JOIN = "<color='#FFFF00'><b>%s</b></color> <color='#FFFFFF'> tham gia vào liên minh</color> ";
    public static String TPL_CLAN_KICK = "<color='#FFFF00'><b>%s</b></color> <color='#FFFFFF'> bị đuổi khỏi liên minh bởi </color><color='#FFFF00'><b>%s</b></color>";
    public static String TPL_CLAN_LEAVE = "<color='#FFFF00'><b>%s</b></color> <color='#FFFFFF'> đã thoát liên minh</color> ";
    public static String TPL_BONUS_SILVER = "<color='#FFFF00'>Tiêu đề:</color> <color='#FFFFFF'>Thưởng bạc theo giờ</color> \n<color='#FFFF00'>Nội dung:</color> <color='#FFFFFF'>Bạn đã nhận được </color> <color='#FFFF00'>%s</color> <color='#FFFFFF'> bạc vì đã duy trì được thứ hạng </color> <color='#FFFF00'>%s</color> <color='#FFFFFF'> trong bảng xếp hạng cúp</color> ";
    public static String TPL_SYSMSG = "<color='#FFFF00'>%s</color> \n<color='#FFFF00'>Nội dung: </color> <color='#FFFFFF'>%s</color> ";
    public static String TPL_EVENTMSG = "<color='#FFFF00'>Sự kiện: </color> <color='#FFFFFF'>%s</color> \n<color='#FFFF00'>Thời gian: </color> <color='#FFFFFF'>%s</color> \n<color='#FFFF00'>Nội dung:</color> \n<color='#FFFFFF'>%s</color> ";
//    public static String TPL_VIP_LEVEL_UP = "<color='#FFFF00'>Xin chúc mừng bạn đã lên vip %s</color> \n\nQuyền lợi:<color='#FFFFFF'>\n\n%s</color> \n\n";
    public static String TPL_VIP_LEVEL_UP = "%s";

    public static String TPL_EVENT_BONUS = "<color='#FFFF00'>Phần thưởng sự kiện\n</color> Chúc mừng bạn đã đạt thứ hạng cao trong sự kiện. Hệ thống gửi tặng bạn giftcode:\n%s\nHãy nhập giftcode trong menu hoạt động để nhận thưởng";
    public static String TPL_KINGDOM_BATTLE = "Tướng %s <color='#FFFF00'>%s</color>  vừa đánh bại đại tướng %s <color='#FFFF00'>%s</color> ";
    public static String TPL_ARENA_BATTLE = "Đấu sĩ <color='#FFFF00'>%s</color>  vừa hạ gục <color='#FFFF00'>%s</color>  trong lôi đài và chiếm hạng <color='#FFFF00'>%s</color> ";
    public static String TPL_BOSS_LASTHIT = "Đấu sĩ <color='#FFFF00'>%s</color>  - bang <color='#FFFF00'>%s</color>  đã may mắn hạ gục Boss <color='#FFFF00'>%s</color>  và nhận được  <color='#EE00FF>%s</color> ";
    public static String TPL_BOSS_RANK = "Đấu sĩ <color='#FFFF00'>%s</color>  đã gây sát thương chí mạng lên Boss <color='#FFFF00'>%s</color>  và đưa bang <color='#FFFF00'>%s</color>  lên đầu bảng xếp hạng";
    public static String TPL_JACKPOT = "Xin chúc mừng người chơi <color='#FFFF00'>%s</color>  đã vô cùng may mắn ăn dược JACKPOT trị giá <color='#FFFF00'>%s</color>  vàng";

    public static String tplJackpot(String screenname, String gold) {
        return String.format(TPL_JACKPOT, screenname, gold);
    }

    public static String tplBossRankUp(String screenname, String clanName, String bossName) {
        return String.format(TPL_BOSS_RANK, screenname, bossName, clanName);
    }

    public static String tplBosLastHit(String screenname, String clanName, String bossName, String itemName) {
        return String.format(TPL_BOSS_LASTHIT, screenname, clanName, bossName, itemName);
    }

    public static String tplArenaBattle(List<String> content) {
        return String.format(TPL_ARENA_BATTLE, content.get(0), content.get(1), content.get(2));
    }

    public static String tplKingdomBattle(List<String> content) {
        return String.format(TPL_KINGDOM_BATTLE, content.get(0), content.get(1), content.get(2), content.get(3));
    }

    public static String tplEventBonus(String giftcode) {
        return String.format(TPL_EVENT_BONUS, giftcode);
    }

//    public static String tplVipLevelUp(int vipLevel) {
//        ItemShop iShop = CfgResource.getItemShop(200 + vipLevel - 1);
//        return String.format(TPL_VIP_LEVEL_UP, JSONObject.fromObject(iShop.getDescription()).getString("tempo_vip"));
//    }

    public static String tplBonusSilver(long silver, int rank) {
        return String.format(TPL_BONUS_SILVER, String.valueOf(silver), String.valueOf(rank));
    }

    public static String tplTheTuong(String screenname, String heroName) {
//        System.out.println("TPL_THE_TUONG----------->" + TPL_THE_TUONG);
        return String.format(TPL_THE_TUONG, screenname, heroName);
    }

//    public static String tplBoxGem(String screenname, String boxName, int gemId, String level) {
//        return String.format(TPL_OPEN_BOX_GEM, screenname, boxName, Constans.GEM_NAME[gemId - 1], level);
//    }
//
//    public static String tplBoxItem(String screenname, String boxName, int itemType, String itemName) {
//        return String.format(TPL_OPEN_BOX_ITEM, screenname, boxName, Constans.ITEM_COLOR[itemType - 1], itemName);
//    }
//
//    public static String tplBoxKungfu(String screenname, String boxName, int kungfuType, String kungfuName) {
//        return String.format(TPL_OPEN_BOX_KUNGFU, screenname, boxName, Constans.ITEM_COLOR[kungfuType - 1], kungfuName);
//    }
//
//    public static String tplRobberKungfu(String screenname, int kungfuType, String kungfuName) {
//        return String.format(TPL_ROBBER_KUNGFU, screenname, Constans.ITEM_COLOR[kungfuType - 1], kungfuName);
//    }

    public static String tplClanJoin(String screenname) {
        return String.format(TPL_CLAN_JOIN, screenname);
    }

    public static String tplClanKick(String name, String kickName) {
        return String.format(TPL_CLAN_KICK, kickName, name);
    }

    public static String tplClanLeave(String screenname) {
        return String.format(TPL_CLAN_LEAVE, screenname);
    }

    public static String[] tplClanCreate(String clanName) {
        String[] tmp = {String.format(TPL_CLAN_CREATE1, clanName), TPL_CLAN_CREATE2};
        return tmp;
    }

    public static String tplSysMsg(String title, String content) {
        return String.format(TPL_SYSMSG, title, content);
    }

    public static String tplEventMsg(String time, String title, String content) {
        return String.format(TPL_EVENTMSG, title, time, content);
    }
}
