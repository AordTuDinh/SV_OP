package monster.controller;

import grep.database.DBJPA;
import grep.database.DBJPA2;
import monster.config.CfgArenaSwap;
import monster.config.lang.Lang;
import monster.config.penum.MaterialType;
import monster.controller.game.ArenaSwapHandler;
import monster.service.user.Bonus;
import monster.util.DBHelper;
import org.junit.jupiter.api.Test;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;

class ArenaSwapHandlerTest extends AbstractTest {

    private ArenaSwapHandler handler;
    private int userId = 7;

    @Test
    void doAction() {
//        CfgArenaSwap.processFinalRound(3);
        int eventId = CfgArenaSwap.getEventId();
        eventId = 5;
        System.out.println("betting -> eventId = " + eventId);
        String sql = String.format("SELECT user_id, COUNT(*) AS number FROM user_arena_swap_bet WHERE event_id=%s AND result=1 AND receive=0 GROUP BY user_id;", eventId);
        List<Object[]> results = DBJPA.getList(sql);
        if (results != null) {
            System.out.println("number winning = " + results.size());
            List<String> sqls = new ArrayList<>();
            for (Object[] result : results) {
                int userId = ((Integer) result[0]).intValue();
                int number = ((BigInteger) result[1]).intValue();

                String title = Lang.getTitle("title_arena_swap");
                String content = String.format(Lang.getTitle("content_corrida_bet"), number);
//                String title = "Phần thưởng đặt cược THVD";
//                String content = String.format("Chúc mừng bạn đã đặt đúng %s trận", number);
                String bonus = Bonus.viewMaterial(MaterialType.GUILD_COIN, 2000 * number).toString();
                sqls.add(DBHelper.sqlMail(userId, title, content, bonus));
            }
            sqls.add(String.format("update user_arena_swap_bet set receive=1 where event_id=%s and result=1 and receive=0", eventId));
            DBJPA2.rawSQL(sqls);
        }
    }
}