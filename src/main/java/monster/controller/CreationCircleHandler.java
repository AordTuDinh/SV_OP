package monster.controller;

import grep.database.DBJPA;
import grep.helper.GUtil;
import grep.helper.NumberUtil;
import grep.log.Logs;
import monster.config.CfgHero;
import monster.config.lang.Lang;
import monster.config.penum.EventType;
import monster.dao.mapping.UserHeroEntity;
import monster.dao.mapping.UserInteriorHeroEntity;
import monster.dao.mapping.main.ResHeroEntity;
import monster.dao.mapping.main.ResHeroFusionEntity;
import monster.protocol.CommonProto;
import monster.service.monitor.EventMonitor;
import monster.service.resource.ResHero;
import monster.service.user.Actions;
import monster.service.user.Bonus;
import protocol.Pbmethod;

import javax.persistence.EntityManager;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Creation Circle
 */
public class CreationCircleHandler extends AHandler {

    @Override
    public AHandler newInstance() {
        return new CreationCircleHandler();
    }

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(CREATION_CIRCLE);
        actions.forEach(action -> mHandler.put(action, this));
    }

    @Override
    public void handle(Pbmethod.ResponseData.Builder response, String session, int actionId, byte[] requestData) {
        super.handle(response, session, actionId, requestData);
        if (!validateSession(session)) {
            addResponse(LOGIN_REQUIRE, null);
            return;
        }
        checkTimeMonitor("s");
        try {
            switch (actionId) {
                case CREATION_CIRCLE:
                    fuse();
                    break;
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    //region Handle Service
    void fuse() {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        List<Integer> heroIds = aLong.stream().distinct().map(Long::intValue).collect(Collectors.toList());
        if (aLong.size() != heroIds.size()) { // Check duplicate heroId
            addErrResponse(getLang(Lang.err_params));
            return;
        }
        List<Integer> usedIds = new ArrayList<>();
        List<Integer> usedKeys = new ArrayList<>();
        List<Integer> usedStars = new ArrayList<>();
        Map<Integer, UserHeroEntity> mHero = mUser.getResources().getMHero();
        UserHeroEntity mainHero = mHero.get(heroIds.get(0));
        heroIds.remove(0);
        if (mainHero == null) {
            addErrResponse(getLang(Lang.err_params));
        } else {
            // check data
            usedKeys.add(mainHero.getHeroId());
            usedIds.add(mainHero.getId());
            usedStars.add(mainHero.getStar());
            for (Integer heroId : heroIds) {
                UserHeroEntity uHero = mHero.get(heroId);
                if (uHero == null || uHero.isLocked()) {
                    addErrResponse(getLang(Lang.err_params));
                    return;
                }

                //Tướng lắp ở nột thất thuyền ko được đổi
                List<UserInteriorHeroEntity> aUIHero = mUser.getCache().getUIHero(this, mUser);
                for (UserInteriorHeroEntity uIHero : aUIHero) {
                    if (uIHero.getHeroId() == uHero.getId()) {
                        addErrResponse(getLang(Lang.hero_altar_err5));
                        return;
                    }
                }

                usedKeys.add(uHero.getHeroId());
                usedIds.add(uHero.getId());
                usedStars.add(uHero.getStar());
            }
            ResHeroEntity resMainHero = ResHero.getHero(mainHero.getHeroId());
            int newHeroId = 0;
            if (mainHero.getStar() == 4) newHeroId = resMainHero.getHero5Star();
            else if (mainHero.getStar() == 5) newHeroId = resMainHero.getHero6Star();
//            ResHeroFusionEntity heroFusion = ResHero.getHeroFusion(mainHero.getHeroId());
//            if (heroFusion == null) {
//                addErrResponse(getLang(Lang.err_params));
//                return;
//            }

            if (!resMainHero.checkFuseHero(mHero, mainHero, heroIds)) {
                addErrResponse(getLang(Lang.err_params));
                return;
            }
            String strHeroIds = heroIds.stream().map(value -> String.valueOf(value)).collect(Collectors.joining(","));
            if (!dbFuse(newHeroId, mainHero, strHeroIds)) {
                addErrResponse();
                return;
            }
            mainHero.setHeroId(newHeroId);
            mainHero.addStar();
            mainHero.calculatePointHero(mUser);
            List<UserHeroEntity> removeHeroes = new ArrayList<>();
            for (Integer heroId : heroIds) {
                removeHeroes.add(mUser.getResources().removeHero(heroId));
            }
            List<Long> aBonus = Bonus.receiveListItem(mUser, "fuse_return", CfgHero.getSacrificeBonus(removeHeroes));
            aBonus.addAll(Bonus.view(Bonus.BONUS_HERO, mainHero.getId(), mainHero.getHeroId()));
            if (mainHero.getStar() == 6 || mainHero.getStar() == 5) {
                Bonus.checkEventHero(mUser, mainHero.getStar(), ResHero.getHero(mainHero.getHeroId()).getHeroFaction());
                if (mainHero.getStar() == 6) EventMonitor.getInstance().addDropItem(user.getId(), EventType.FUSE_6STAR);
                if (mainHero.getStar() == 5) EventMonitor.getInstance().addDropItem(user.getId(), EventType.FUSE_5STAR);
            }
            addResponse(CommonProto.getCommonVectorProto(aBonus));
            Actions.save(user, "hero", "fuse", "heroId", mainHero.getId(), "heroKey", mainHero.getHeroId(), "star", mainHero.getStar(),
                    "usedIds", NumberUtil.joiningListInt(usedIds), "usedKeys", NumberUtil.joiningListInt(usedKeys), "usedStars", NumberUtil.joiningListInt(usedStars));
        }
    }
    //endregion

    //region Logic
    //endregion

    //region Database
    private boolean dbFuse(int fuseId, UserHeroEntity mainHero, String strHeroIds) {
        EntityManager session = null;
        try {
            session = DBJPA.getEntityManager();
            session.getTransaction().begin();
            session.createNativeQuery("delete from user_hero where user_id=" + user.getId() + " and  id in(" + strHeroIds + ")").executeUpdate();
            session.createNativeQuery("update user_hero set hero_id=" + fuseId + ", star=star+1 where id=" + mainHero.getId()).executeUpdate();
            session.getTransaction().commit();
            return true;
        } catch (Exception ex) {
            Logs.error(GUtil.exToString(ex));
        } finally {
            closeSession(session);
        }
        return false;
    }
    //endregion
}
