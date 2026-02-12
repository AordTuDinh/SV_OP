package monster.util;

import grep.helper.DateTime;
import monster.config.penum.MaterialType;
import org.apache.commons.lang.StringEscapeUtils;

import java.text.SimpleDateFormat;
import java.util.Date;

public class DBHelper {

    public static String sqlMail(int userId, String title, String bonus) {
        return String.format("insert into user_mail(user_id, title, bonus, mail_idx) values(%s,'%s','%s','%s')", userId, StringEscapeUtils.escapeSql(title), bonus, DateTime.getDateyyyyMMdd());
    }

    public static String sqlMail(int userId, String title, String bonus, Date availableTime) {
        SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        return String.format("insert into user_mail(user_id, title, bonus, mail_idx, available_time) values(%s,'%s','%s','%s','%s')", userId, StringEscapeUtils.escapeSql(title), bonus, DateTime.getDateyyyyMMdd(),df.format(availableTime));
    }

    public static String sqlMail(int userId, String title, String message, String bonus) {
        return String.format("insert into user_mail(user_id, title, message, bonus, mail_idx) values(%s,'%s','%s','%s','%s')", userId, StringEscapeUtils.escapeSql(title), StringEscapeUtils.escapeSql(message), bonus, DateTime.getDateyyyyMMdd());
    }

    public static String sqlMail(int userId, String title, String message, String bonus, Date availableTime) {
        SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        return String.format("insert into user_mail(user_id, title, message, bonus, mail_idx, available_time) values(%s,'%s','%s','%s','%s','%s')", userId, StringEscapeUtils.escapeSql(title), StringEscapeUtils.escapeSql(message), bonus, DateTime.getDateyyyyMMdd(),df.format(availableTime));
    }

    public static String sqlMailClan(int userId, String title, String message, String bonus) {
        return String.format("insert into user_mail(user_id, sender_id, title, message, bonus, mail_idx) values(%s,-1,'%s','%s','%s','%s')", userId, StringEscapeUtils.escapeSql(title), StringEscapeUtils.escapeSql(message), bonus, DateTime.getDateyyyyMMdd());
    }

    public static String sqlRandTavern(String k, int star) {
        String date = DateTime.getDateyyyyMMdd(new Date());
        return String.format("insert into dson_main.random_tavern(date_created, k, star, number) values('%s', '%s', '%s', 1) ON DUPLICATE KEY UPDATE number=number+1;", date, k, star);
    }

    public static String sqlRandHero(String k, int heroId) {
        String date = DateTime.getDateyyyyMMdd(new Date());
        return String.format("insert into dson_main.random_hero(date_created, k, hero_id, number) values('%s', '%s', '%s', 1) ON DUPLICATE KEY UPDATE number=number+1;", date, k, heroId);
    }

    public static String sqlRandScout(int userId, int killBoss, int haveBoss) {
        String date = DateTime.getDateyyyyMMdd(new Date());
        return String.format("insert into dson_main.random_boss_friend(date_created, user_id, kill_boss, have_boss) values('%s', '%s', '%s', '%s') " +
                "ON DUPLICATE KEY UPDATE kill_boss=kill_boss+'" + killBoss + "', have_boss=have_boss+'" + haveBoss + "';", date, userId, killBoss, haveBoss);
    }

    public static String sqlGem(int userId, int gem) {
        return String.format("update user set gem=gem+(%s) where id=%s", gem, userId);
    }
}
