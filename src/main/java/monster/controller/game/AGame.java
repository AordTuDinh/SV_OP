package monster.controller.game;

import grep.database.DBJPA;
import lombok.NoArgsConstructor;
import monster.config.CfgCluster;
import monster.controller.AHandler;
import monster.server.IAction;

import javax.persistence.EntityManager;
import java.util.Map;

/**
 * Dành cho các tính năng, sự kiện chung.
 * Chỉ tạo ra 1 instance class
 */
@NoArgsConstructor
public abstract class AGame extends IAction {

    int serverId;

    public AGame(Map<String, AGame> mGameHandler, int serverId) {
        this.serverId = serverId;
        initAction(mGameHandler);
    }

    public abstract void initAction(Map<String, AGame> mGameHandler);

    public abstract void doAction(AHandler handler);

    protected String getKey(Object actionId) {
        return CfgCluster.getKey(serverId, actionId);
    }

    protected void closeSession(EntityManager session) {
        DBJPA.closeSession(session);
    }
}
