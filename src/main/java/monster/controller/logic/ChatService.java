package monster.controller.logic;

import grep.database.DBJPA;
import grep.log.Logs;
import monster.config.CfgServer;
import monster.dao.mapping.UserAdminChatEntity;
import monster.dao.mapping.UserDataEntity;
import monster.dao.mapping.UserEntity;
import monster.dao.mapping.main.SystemChatEntity;
import monster.dao.mysql.ChatDAO;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class ChatService {

    private List<SystemChatEntity> cacheSystemChat;
    private ChatDAO dao = new ChatDAO();

    public boolean hasAdminChatNotify(UserEntity user, UserDataEntity data) {
        long lastAdminChat = data.getLastRecruitChat();
        List<UserAdminChatEntity> chats = getAdminChat(user);
        for (int i = 0; i < chats.size(); i++) {
            if (lastAdminChat < chats.get(i).getDateCreated().getTime()) return true;
        }
        return false;
    }

    /**
     * tổng hợp chat trong db với chat hệ thống thành 1 list chung
     * theo thời gian, lấy tối đa 10 chat
     *
     * @param user
     */
    public List<UserAdminChatEntity> getAdminChat(UserEntity user) {
        List<UserAdminChatEntity> chats = dao.getAdminChat(user.getId());
        List<SystemChatEntity> systemChats = getOkSystemChat(user);
        for (int i = 0; i < systemChats.size(); i++) {
            chats.add(systemChats.get(i).toUserAdminChat(user));
        }
        chats.sort(Comparator.comparing(UserAdminChatEntity::getDateCreated));
        while (chats.size() > 10) chats.remove(0);
        return chats;
    }

    /**
     * Các chat admin phù hợp với user này
     *
     * @param user
     * @return
     */
    public List<SystemChatEntity> getOkSystemChat(UserEntity user) {
        List<SystemChatEntity> chats = new ArrayList<>();
        try {
            List<SystemChatEntity> systemChats = cacheSystemChat;
            if (systemChats != null) {
                for (SystemChatEntity chat : systemChats) {
                    if (chat.getServerId() == 0 || chat.getServerId() == user.getServer()) {
                        if (chat.getIsEnabled() == 2) { //  || (mail.getIsEnabled() == 1 && accTestMail.contains(user.getMainId()))
                            if (chat.getFromVip() <= user.getVip() && user.getVip() <= chat.getToVip()) {
                                chats.add(chat);
                            }
                        }
                    }
                }
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            Logs.error(ex);
        }
        return chats;
    }

    public void reloadSystemChat() {
        cacheSystemChat = DBJPA.getList(CfgServer.DB_MAIN + "system_chat", new ArrayList<>(), "where is_enabled>0 and now() between date_start and date_end", SystemChatEntity.class);
    }
}
