package monster.controller;

import grep.database.DBJPA;
import grep.log.Logs;
import monster.config.lang.Lang;
import monster.dao.mapping.UserHeroEntity;
import monster.dao.mapping.UserSkinEntity;
import monster.protocol.CommonProto;
import protocol.Pbmethod;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Item and material
 */
public class HeroSkinHandler extends AHandler {

    @Override
    public AHandler newInstance() {
        return new HeroSkinHandler();
    }

    @Override
    public void initAction(Map<Integer, AHandler> mHandler) {
        List<Integer> actions = Arrays.asList(HERO_SKIN_LIST, HERO_SKIN_EQUIP, HERO_SKIN_UNEQUIP);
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
                case HERO_SKIN_LIST:
                    skinList();
                    break;
                case HERO_SKIN_EQUIP:
                    equipSkin();
                    break;
                case HERO_SKIN_UNEQUIP:
                    unEquipSkin();
                    break;
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    //region Handle service
    private void skinList() {
        Map<Integer, UserSkinEntity> mSkin = mUser.getResources().getMSKin();
        if (mSkin == null) {
            addErrResponse();
            return;
        }
        Pbmethod.CommonVector.Builder builder = Pbmethod.CommonVector.newBuilder();
        mSkin.forEach((k, v) -> builder.addALong(v.getSkinId()).addALong(v.getNumber()).addALong(v.getNumberUsing()));
        addResponse(builder.build());
    }

    private void equipSkin() {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int idHero = aLong.get(0).intValue();
        int idSkin = aLong.get(1).intValue();

        UserHeroEntity uHero = mUser.getResources().getHero(idHero);
        if (uHero == null || uHero.getLevel() == 0) {
            addErrResponse(getLang(Lang.hero_not_own));
            return;
        }
        UserSkinEntity uSkin = mUser.getResources().getSkin(idSkin);
        if (uSkin == null || !uSkin.isAvailable()) {
            addErrResponse(getLang(Lang.item_is_unavailable));
            return;
        }
        if (true || DBJPA.update("user_hero", Arrays.asList("skin", idSkin), Arrays.asList("user_id", user.getId(), "id", uHero.getId()))) {
            UserSkinEntity oldSkin = mUser.getResources().getSkin(uHero.getSkin());
            if (oldSkin != null) oldSkin.release();
            uSkin.using();
            uHero.setSkin(idSkin);
            addResponse(Pbmethod.CommonVector.newBuilder().addALong(uHero.getId()).addALong(idSkin).build());
        } else addErrResponse();
    }

    private void unEquipSkin() {
        List<Long> aLong = CommonProto.parseCommonVector(requestData).getALongList();
        int idHero = aLong.get(0).intValue();

        UserHeroEntity uHero = mUser.getResources().getHero(idHero);
        if (uHero == null || uHero.getLevel() == 0) {
            addErrResponse(getLang(Lang.hero_not_own));
            return;
        }
        if (true || DBJPA.update("user_hero", Arrays.asList("skin", 0), Arrays.asList("user_id", user.getId(), "id", uHero.getId()))) {
            UserSkinEntity oldSkin = mUser.getResources().getSkin(uHero.getSkin());
            if (oldSkin != null) oldSkin.release();
            uHero.setSkin(0);
            addResponse(Pbmethod.CommonVector.newBuilder().addALong(uHero.getId()).build());
        } else addErrResponse();
    }
    //endregion

    //region Logic
    //endregion

    //region Database
    //endregion

}
