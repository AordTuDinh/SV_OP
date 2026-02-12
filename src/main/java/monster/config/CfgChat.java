package monster.config;

import com.google.gson.Gson;
import grep.database.DBJPA;
import grep.helper.GUtil;
import grep.log.Logs;
import monster.service.Services;
import monster.service.aop.CacheInGame;

import javax.persistence.EntityManager;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

public class CfgChat {
    public static DataConfig config;
    public static List<String> aChatInvalid;
    static String validCharacter = "\\s\", \\.'\\*?/:;\\-_+=#$%&Z*!<>\\[{}\\]()“”~&^0123456789ABCDEFGHIJKLMNOPQRSTXYUWZVĂÂĐÊÔƠƯÀẢÃÁẠĂẰẲẴẮẶÂẦẨẪẤẬĐÈẺẼÉẸÊỀỂỄẾỆÌỈĨÍỊÒỎÕÓỌÔỒỔỖỐỘƠỜỞỠỚỢÙỦŨÚỤƯỪỬỮỨỰỲỶỸÝỴzxcvbnmasdfghjklqwertyuiopăâđêôơưàảãáạăằẳẵắặâầẩẫấậđèẻẽéẹêềểễếệìỉĩíịòỏõóọôồổỗốộơờởỡớợùủũúụưừửữứựỳỷỹýỵ";
    static String checkCharacter = "ABCDEFGHIJKLMNOPQRSTXYUWZVĂÂĐÊÔƠƯÀẢÃÁẠĂẰẲẴẮẶÂẦẨẪẤẬĐÈẺẼÉẸÊỀỂỄẾỆÌỈĨÍỊÒỎÕÓỌÔỒỔỖỐỘƠỜỞỠỚỢÙỦŨÚỤƯỪỬỮỨỰỲỶỸÝỴzxcvbnmasdfghjklqwertyuiopăâđêôơưàảãáạăằẳẵắặâầẩẫấậđèẻẽéẹêềểễếệìỉĩíịòỏõóọôồổỗốộơờởỡớợùủũúụưừửữứựỳỷỹýỵ";

    public static void checkBlockChat(int mainId, String udid) {
        // list return mainId, udid, blockReason
        List listBlockChat = getListBLockChat(mainId, udid);
        if (listBlockChat != null && !listBlockChat.isEmpty()) {
            try {
                Object obj = listBlockChat.get(0);
                if (obj.getClass().getTypeName().contains("List")) {
                    List data = (List) obj;
                    if (((Double) data.get(0)).intValue() != mainId) {
                        DBJPA.insert("dson_main.auth_user_chat", Arrays.asList("user_id", "udid", "block_until", "block_reason", "is_auto"),
                                Arrays.asList(mainId, "", "2023-01-01 00:00:00", data.get(2).toString(), 1));
                    }
                } else {
                    Object[] data = (Object[]) obj;
                    if ((Integer) data[0] != mainId) {
                        DBJPA.insert("dson_main.auth_user_chat", Arrays.asList("user_id", "udid", "block_until", "block_reason", "is_auto"),
                                Arrays.asList(mainId, "", "2023-01-01 00:00:00", data[2].toString(), 1));
                    }
                }
            } catch (Exception ex) {
                ex.printStackTrace();
                Logs.error(ex);
            }
        }
//        String blockMsg = getBockChatMsgByUdid(udid);
//        if (!StringHelper.isEmpty(blockMsg)) {
//            DBJPA.insert("dson_main.auth_user_chat", Arrays.asList("user_id", "udid", "block_until", "block_reason", "is_auto"),
//                    Arrays.asList(mainId, "", "2023-01-01 00:00:00", blockMsg, 1));
//        }
    }

    /**
     * trả về block chat message if không có thì trả về "" là không block chat
     *
     * @param mainId
     * @return
     */
    @CacheInGame
    public static String getBlockChatMsg(int mainId) {
        return Services.daoChat.getBlockChatMsg(mainId);
    }

    @CacheInGame(expire = 300)
    public static List getListBLockChat(int mainId, String udid) {
        return Services.daoChat.getListBLockChat(mainId, udid);
    }

    public static boolean isValidName2(String screenname) {
        screenname = screenname.toLowerCase().trim();
        String tmp = screenname;
        for (int i = 0; i < config.invalidUser.size(); i++) {
            if (tmp.contains(config.invalidUser.get(i))) {
                return false;
            }
        }
        return true;
    }

    public static boolean isValidName(String screenname) {
        screenname = screenname.toLowerCase().trim();
        String tmp = "";
        for (int i = 0; i < screenname.length(); i++) {
            String newChar = String.valueOf(screenname.charAt(i));
            if (!validCharacter.contains(newChar)) {
                return false;
            }
            if (checkCharacter.contains(newChar)) {
                tmp += newChar;
            }
        }
        for (int i = 0; i < config.invalidUser.size(); i++) {
            if (tmp.contains(config.invalidUser.get(i))) {
                return false;
            }
        }
        return true;
    }

    public static boolean isValidChat(String newMsg, String lastMsg) {
        if (newMsg.contains("<") || newMsg.contains(">")) return false;
        if (true) return true;
        newMsg = newMsg.toLowerCase();
        lastMsg = lastMsg.toLowerCase();
        String newTmp = "", lastTmp = "";
        for (int i = 0; i < newMsg.length(); i++) {
            String newChar = String.valueOf(newMsg.charAt(i));
            if (checkCharacter.contains(newChar)) {
                newTmp += newChar;
            }
        }

        for (int i = 0; i < lastMsg.length(); i++) {
            String newChar = String.valueOf(lastMsg.charAt(i));
            if (checkCharacter.contains(newChar)) {
                lastTmp += newChar;
            }
        }

        if (lastMsg.equals(newMsg)) {
            return false;
        }

//        for (int i = 0; i < config.invalidChat.size(); i++) {
//            if (newTmp.contains(config.invalidChat.get(i))) {
//                return false;
//            }
//        }
        return true;
    }

    public static String replaceInvalidWord(String msg) {
        if (true) return msg;
        String newMsg = "";
        for (int i = 0; i < msg.length(); i++) {
            String newChar = String.valueOf(msg.charAt(i));
            if (validCharacter.contains(newChar)) {
                newMsg += newChar;
            }
        }
//        for (String word : config.invalidChat) {
//            newMsg = newMsg.replaceAll("(?i)" + word, "***");
//        }
        for (String word : aChatInvalid) {
            newMsg = newMsg.replaceAll("(?i)" + Pattern.quote(word), "***");
        }
        return replacePhoneNumber(newMsg);
    }

    public static String replacePhoneNumber(String msg) {
        return msg.replaceAll("\\d{8,}", "***");
    }

    public static String formatChat(String msg) {
        msg = msg.replaceAll("\r", "");
        String[] tmp = msg.split("\n");
        int size = tmp.length < 3 ? tmp.length : 3;
        String output = tmp[0].trim();
        for (int i = 1; i < size; i++) {
            output += "\n" + tmp[i].trim();
        }
        return output;
    }

    public static void loadConfig(String strJson) {
        config = new Gson().fromJson(strJson, DataConfig.class);

        aChatInvalid = getList("select k from dson_main.res_chat_invalid");
    }

    public class DataConfig {
        public List<String> invalidChat, invalidUser;
        public int userLevelForChatGlobal;
    }

    public static List getList(String sql) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            return session.createNativeQuery(sql).getResultList();
        } catch (Exception ex) {
            ex.printStackTrace();
            Logs.error(GUtil.exToString(ex));
        } finally {
            DBJPA.closeSession(session);
        }
        return null;
    }
}