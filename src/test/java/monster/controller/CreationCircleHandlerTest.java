package monster.controller;

import com.google.gson.JsonObject;
import grep.database.DBJPA;
import grep.helper.GsonUtil;
import monster.config.CfgBuffTeam;
import monster.config.CfgOblivion;
import monster.dao.mapping.UserEntity;
import monster.dao.mapping.UserMaterialEntity;
import monster.dao.mapping.main.ResHeroEntity;
import monster.protocol.CommonProto;
import monster.server.IAction;
import monster.service.battle.common.entity.HeroBattleEntity;
import monster.service.battle.common.entity.HeroInfoEntity;
import monster.service.battle.dependence.IMath;
import monster.service.resource.ResHero;
import monster.util.DBHelper;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import protocol.Pbmethod;

import javax.persistence.EntityManager;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

public class CreationCircleHandlerTest extends AbstractTest {

    @ParameterizedTest
    @MethodSource("SummonProvider")
    void summon(int userId, int action) {
//        initUser(2);
        System.out.println("------------- 1");
        EntityManager ett = DBJPA.getEntityManager();
        ett.createNativeQuery(DBHelper.sqlMail(0, "test 1", "[1,1]")).executeUpdate();
        ett.close();
        System.out.println("------------- 2");
//        ResHeroEntity resHero = ResHero.getHero(79);
//        System.out.println(resHero.getHero4Star());
//        System.out.println(resHero.getHero5Star());
//        System.out.println(resHero.getHero6Star());
//        System.out.println(resHero.getHeroId10Star());

//        String a = DBJPA.getUniqueColumn("user", Arrays.asList("id", "2"), "level");
//        System.out.println(a);
//        CreationCircleHandler handler = new CreationCircleHandler();
//        handler.setMUser(mUser);
//        handler.setUser(mUser.getUser());
//
//        List<Integer> aInt = Arrays.asList(10664713, 10664712, 2554052, 2554055, 10664634, 2553582, 10664706, 10664707, 10664696, 10664697, 10664698, 10664699);
//        handler.setRequestData(CommonProto.getCommonIntVectorProto(aInt).toByteArray());
//        handler.fuse();

//        requestData = getCommonVector(5).toByteArray();
//        handler.handle(response, session, IAction.SWAP_FINAL, requestData);
//
//        List<Pbmethod.PbAction> aAction = response.getAActionList();
//        for (Pbmethod.PbAction pbAction : aAction) {
//            if (pbAction.getActionId() == action) {
//                return;
//            }
//        }
//        Assertions.fail();
    }

    private static Stream SummonProvider() {
        return Stream.of(
                Arguments.of(7, IAction.SUMMON_CIRCLE_SUMMON)
        );
    }

}