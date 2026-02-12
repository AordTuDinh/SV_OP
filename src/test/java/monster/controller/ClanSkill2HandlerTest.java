
package monster.controller;

import monster.protocol.CommonProto;
import monster.server.IAction;
import org.junit.jupiter.api.Test;

class ClanSkill2HandlerTest extends AbstractTest {

    int userId = 6802;

    @Test
    void handle() {
        initUser(userId, new ClanSkill2Handler());

        ClanSkill2Handler handler = (ClanSkill2Handler) this.handler;
        handler.clan = getClan(mUser.getUser().getClan());
        handler.userClan = mUser.getCache().getUserClan(handler, mUser);

        int actionId = IAction.CLAN_SKILL2_UPGRADE;

        switch (actionId) {
            case IAction.CLAN_SKILL2_STATUS:
                testStatus(handler);
                break;
            case IAction.CLAN_SKILL2_UPGRADE:
                testUpgrade(handler);
                break;
        }
    }

    void testStatus(ClanSkill2Handler handler) {
        System.out.println("--------Status---------");
        handler.status();
    }

    void testUpgrade(ClanSkill2Handler handler) {
        System.out.println("--------Upgrade---------");
        handler.requestData = CommonProto.getCommonIntVectorProto(0, 0).toByteArray();
        handler.upgrade();
    }
}