package monster.service;

import monster.controller.logic.*;
import monster.dao.mongo.TowerDAO;
import monster.dao.mysql.ChatDAO;

public class Services {

    public static ChatService chatService = new ChatService();
    public static VoidService srvVoid = new VoidService();
    public static TowerOfOblivionService towerOfOblivionService = new TowerOfOblivionService();
    public static Tower2Service tower2Service = new Tower2Service();

    public static UserHeroService heroService = new UserHeroService();
    public static UserService userService = new UserService();

    public static TowerDAO daoTower = new TowerDAO();
    public static ChatDAO daoChat = new ChatDAO();

}
