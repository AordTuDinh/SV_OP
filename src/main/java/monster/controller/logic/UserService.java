package monster.controller.logic;

import monster.config.penum.EventType;
import monster.dao.mapping.UserHeroEntity;
import monster.dao.mapping.UserPetEntity;
import monster.object.MyUser;
import monster.service.monitor.EventMonitor;

public class UserService {
//    public UserFuseSsEntity getFuseSS(MyUser mUser, AHandler... handler) {
//        UserFuseSsEntity userFuseSS = (UserFuseSsEntity) mUser.getCache().get("fuseSS");
//        if (userFuseSS == null) {
//            userFuseSS = Services.daoUser.getUserFuseSS(mUser.getUser());
//            if (userFuseSS == null) {
//                if (handler.length > 0) handler[0].addErrResponse();
//                return null;
//            }
//            mUser.getCache().set("fuseSS", userFuseSS);
//        }
//        userFuseSS.checkRefresh();
//        return userFuseSS;
//    }
//
//    public UserCampaignEntity getCampaign(MyUser mUser, AHandler... handler) {
//        UserCampaignEntity campaign = (UserCampaignEntity) mUser.getCache().get("campaign");
//        if (campaign == null) {
//            campaign = Services.daoUser.getUserCampaign(mUser.getUser());
//            if (campaign == null) {
//                if (handler.length > 0) handler[0].addErrResponse();
//                return null;
//            }
//            mUser.getCache().set("campaign", campaign);
//        }
//        campaign.calculateReward();
//        return campaign;
//    }
//
//    public UserOblivionEntity getOblivion(MyUser mUser, AHandler... handler) {
//        UserOblivionEntity oblivion = (UserOblivionEntity) mUser.getCache().get("oblivion");
//        if (oblivion == null) {
//            oblivion = Services.daoUser.dbGetUserOblivion(mUser.getUser());
//            if (oblivion == null) {
//                if (handler.length > 0) handler[0].addErrResponse();
//                return null;
//            }
//            if (oblivion.getCntLevelDaily() == null) oblivion.setCntLevelDaily(0);
//            mUser.getCache().set("oblivion", oblivion);
//        }
//        oblivion.checkCountdown();
//        return oblivion;
//    }
//
//    public UserTower2Entity getTower2(MyUser mUser, AHandler... handler) {
//        UserTower2Entity userTower = (UserTower2Entity) mUser.getCache().get("tower2");
//        if (userTower == null) {
//            userTower = Services.daoUser.getTower2Entity(mUser.getUser());
//            if (userTower == null) {
//                if (handler.length > 0) handler[0].addErrResponse();
//                return null;
//            }
//            mUser.getCache().set("tower2", userTower);
//        }
//        userTower.checkCountdown();
//        return userTower;
//    }
//
//    public boolean checkConditions(MyUser mUser, String conditions) {
//        if (StringHelper.isEmpty(conditions)) return false;
//
//        JsonArray arrData = GsonUtil.parseJsonArray(conditions);
//        switch (arrData.get(0).getAsInt()) {
//            case 0:
//                return true;
//            case 1: // sở hữu tướng e5
//                return mUser.getResources().numberHeroE5 >= arrData.get(1).getAsInt();
//            case 2: // tầng tháp 1
//                return getOblivion(mUser).getLevel() >= arrData.get(1).getAsInt();
//            case 3: // tầng tháp 2
//                return getTower2(mUser).getLevel() >= arrData.get(1).getAsInt();
//            case 4: // level ải
//                return getCampaign(mUser).getLevel() >= arrData.get(1).getAsInt();
//        }
//        return true;
//    }
//
//    public void checkTotalPower(MyUser mUser) {
//        long totalPower = 0;
//        for (UserHeroEntity hero : mUser.getResources().getHeroes()) {
//            totalPower += hero.getPower();
//        }
//        for (UserPetEntity pet : mUser.getResources().getMPet().values()) {
//            totalPower += pet.getPower();
//        }
//        if (mUser.getUser().getTotalPower() != totalPower) {
//            EventMonitor.getInstance().addDropItem(mUser.getUser().getId(), EventType.TOP_USER_POWER, totalPower);
//            UserPowerCache.getInstance().addQueuePower(mUser.getUser().getId(), totalPower);
//            mUser.getUser().setTotalPower(totalPower);
//        }
//    }

    public void checkTotalPower(MyUser mUser) {
        long totalPower = 0;
        for (UserHeroEntity hero : mUser.getResources().getHeroes()) {
            totalPower += hero.getPower();
        }
        for (UserPetEntity pet : mUser.getResources().getMPet().values()) {
            totalPower += pet.getPower();
        }
        if (mUser.getUser().getTotalPower() != totalPower) {
            EventMonitor.getInstance().addDropItem(mUser.getUser().getId(), EventType.TOP_USER_POWER, totalPower);
            mUser.getUser().setTotalPower(totalPower);
        }
    }

}
