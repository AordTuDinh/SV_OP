package monster.service.monitor;

import grep.helper.DateTime;
import grep.helper.Filer;
import grep.log.Logs;
import monster.config.penum.MaterialType;
import monster.dao.mapping.UserEntity;
import monster.dao.mapping.UserMaterialEntity;
import monster.object.MyUser;

import java.net.URLEncoder;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public class MailNotify {
    public static String MAIL_URL = "http://khanhtanquangcao.com/mailmail?email=%s&subject=%s&html=%s&pwd=thuongthoiquebac";
    public static String[] MAILS = {"viethabg@gmail.com", "quan@grepgame.com", "dang@grepgame.com"};
    public static Map<String, Integer> notified = new HashMap<>();

    public static void alertMoney(MyUser mUser, int type, long number) {
        try {
            switch (type) {
                case 1: // gem
                    if (number >= 50000 && !hasKey("gem" + mUser.getUser().getId())) {
                        addKey("gem" + mUser.getUser().getId());
                        CompletableFuture.runAsync(() -> {
                            UserEntity user = mUser.getUser();
                            String html = "Người chơi\n" +
                                    "- id = %s, mainId = %s, server = %s\n" +
                                    "- username = %s, name = %s\n" +
                                    "Gem = %s, Gold = %s\n" +
                                    "Add Gem = %s";
                            html = String.format(html, user.getId(), user.getMainId(), user.getServer(), user.getUsername(), user.getName(),
                                    user.getGem(), user.getGold(), number);

                            for (String mail : MAILS) {
                                if (mail.length() > 0) {
                                    sendMail(mail, "[WARNING] User Money", html);
                                }
                            }
                        });
                    }
                    break;
                case 2: // gold
                    break;
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    public static void alertMaterial(MyUser mUser, UserMaterialEntity materialEntity, long number) {
        try {
//            if (materialEntity.getTypeId() == MaterialType.HEART.type && materialEntity.getMaterialId() == MaterialType.HEART.id && number >= 50 && !hasKey("heart")) {
//                CompletableFuture.runAsync(() -> alertHeart(mUser, number));
//            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    private static void alertHeart(MyUser mUser, int number) {
        addKey("heart");
        UserEntity user = mUser.getUser();
        String html = "Người chơi\n" +
                "- id = %s, mainId = %s, server = %s\n" +
                "- username = %s, name = %s\n" +
                "Số bình rượu hiện tại: %s\n" +
                "Số bình rượu thêm: %s";
        html = String.format(html, user.getId(), user.getMainId(), user.getServer(), user.getUsername(), user.getName(),
                mUser.getResources().getMaterial(MaterialType.HEART).getNumber(), number);

        for (String mail : MAILS) {
            if (mail.length() > 0) {
                sendMail(mail, "[WARNING] User Resources", html);
            }
        }
    }

    private static boolean hasKey(String k) {
        return notified.containsKey(k);
    }

    private static void addKey(String k) {
        notified.put(k, 1);
    }

    private static void sendMail(String email, String subject, String html) {
//        Filer.getHttpContent(String.format(MAIL_URL, URLEncoder.encode(email), URLEncoder.encode(subject), URLEncoder.encode(html)));
        teleNotify(subject + "\n" + html);
    }

    public static void main(String[] rags) {
        String html = "Người chơi\n" +
                "- id = %s, mainId = %s, server = %s\n" +
                "- username = %s, name = %s\n" +
                "Số bình rượu hiện tại: %s\n" +
                "Số bình rượu thêm: %s\n";

        System.out.println(String.format(html, "1", "1", "1", "1", "1", "1", "1"));
    }

    /**
     * Only 10 msg / per hour
     *
     * @param msg
     * @return
     */
    private static int hour = 0, countMsg = 0;

    public static String teleNotify(String msg) {
//        int curHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
//        if (curHour != hour) {
//            hour = curHour;
//            countMsg = 0;
//        }
//        if (countMsg < 10) {
//            countMsg++;
//            String url = "https://api.telegram.org/bot1183017738:AAGIm8dZxjpsXzKWZtqhLLbd7Pk5yyrUmeg/sendMessage";
//            int chatId = -422420629;
//            Map<String, String> params = new HashMap<>();
//            params.put("chat_id", String.valueOf(chatId));
//            params.put("text", msg);
//            return Filer.getPostContent(url, params, true);
//        }
        return "limited";
    }

}
