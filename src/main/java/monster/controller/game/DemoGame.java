package monster.controller.game;

import monster.controller.AHandler;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class DemoGame extends AGame {

    public DemoGame(Map<String, AGame> mGameHandler, int serverId) {
        super(mGameHandler, serverId);
    }

    @Override
    public void initAction(Map<String, AGame> mGameHandler) {
        List<Integer> actions = Arrays.asList(0);
        actions.forEach(action -> mGameHandler.put(getKey(action), this));
    }

    @Override
    public void doAction(AHandler handler) {
    }
}
