package monster.service.user;

import com.google.gson.JsonArray;
import grep.database.DBJPA;
import grep.database.DBJPA2;
import grep.helper.GsonUtil;
import monster.task.dbcache.MaterialCache;
import monster.config.CfgChallenge;
import monster.config.CfgHero;
import monster.config.CfgUser;
import monster.config.lang.Lang;
import monster.config.penum.ChallengeType;
import monster.config.penum.EventType;
import monster.config.penum.MaterialType;
import monster.dao.mapping.*;
import monster.dao.mapping.main.ResHeroEntity;
import monster.object.MyUser;
import monster.protocol.CommonProto;
import monster.server.Constans;
import monster.server.IAction;
import monster.service.battle.common.config.HeroType;
import monster.service.monitor.EventMonitor;
import monster.service.monitor.MailNotify;
import monster.service.resource.ResHero;
import monster.util.DBHelper;

import java.util.*;

public class Bonus {

    public static final int BONUS_GOLD = 1;
    public static final int BONUS_GEM = 2;
    public static final int BONUS_MATERIAL = 3;
    public static final int BONUS_EXP = 4;
    public static final int BONUS_HERO = 5;
    public static final int BONUS_ITEM = 6;
    public static final int BONUS_ARTIFACT = 7;
    public static final int BONUS_AVATAR = 8;
    public static final int BONUS_VIP_EXP = 9;
    public static final int BONUS_HERO_NEW = 10;

    public static final Map<Integer, Integer> mTypeLength = new HashMap<Integer, Integer>() {{
        put(BONUS_GOLD, 1);
        put(BONUS_GEM, 1);
        put(BONUS_MATERIAL, 3);
        put(BONUS_EXP, 1);
        put(BONUS_HERO, 1);
        put(BONUS_ITEM, 2);
        put(BONUS_ARTIFACT, 3);
        put(BONUS_AVATAR, 2);
        put(BONUS_VIP_EXP, 1);
    }};

    public static List<Long> receiveViewArtifact(UserArtifactEntity uArtifact, int number) {
        return view(BONUS_ARTIFACT, uArtifact.getArtifactId(), uArtifact.getStar(), uArtifact.getNumber(), number);
    }

    public static List<Long> receiveViewMaterial(UserMaterialEntity uMaterial, int number) {
        return view(BONUS_MATERIAL, uMaterial.getTypeId(), uMaterial.getMaterialId(), uMaterial.getNumber(), number);
    }

    public static List<Long> viewHeroAvatar(int heroId) {
        return view(BONUS_AVATAR, 0, heroId);
    }

    public static List<Long> viewGold(long number) {
        return view(BONUS_GOLD, number);
    }

    public static List<Long> viewGem(int number) {
        return view(BONUS_GEM, number);
    }

    public static List<Long> viewHero(int heroKey) {
        return view(BONUS_HERO, heroKey);
    }

    public static List<Long> viewMaterial(MaterialType materialType, long number) {
        return view(BONUS_MATERIAL, materialType.type, materialType.id, number);
    }

    public static List<Long> viewHeroShard(int shardId, int number) {
        return view(BONUS_MATERIAL, MaterialType.TYPE_HERO_SHARD, shardId, number);
    }

    public static List<Long> view(int bonusType, long... values) {
        List<Long> aLong = new ArrayList<>();
        aLong.add((long) bonusType);
        switch (bonusType) {
            case BONUS_GOLD:
            case BONUS_GEM:
            case BONUS_MATERIAL:
            case BONUS_HERO:
            case BONUS_EXP:
            case BONUS_ITEM:
            case BONUS_VIP_EXP:
                for (int i = 0; i < values.length; i++) aLong.add((long) values[i]);
                break;
            case BONUS_ARTIFACT:
                for (int i = 0; i < values.length; i++) aLong.add((long) values[i]);
                if (values.length == 1) {
                    aLong.add(1L); // star
                    aLong.add(1L); // add number
                }
                break;
            default:
                for (int i = 0; i < values.length; i++) aLong.add((long) values[i]);
                break;
        }
        return aLong;
    }

    public static List<Long> receiveListItem(MyUser mUser, String detailAction, List<Long> aBonus) {
        return receiveListItem(mUser, GsonUtil.parseJsonArray(aBonus.toString()), detailAction);
    }

    public static List<Long> receiveListItem(MyUser mUser, JsonArray aBonus, String detailAction) {
//        System.out.println(">>>>>>>> In received: " + aBonus.toString() + "<<<<<<<<<");
        List<Long> aLong = new ArrayList<Long>();

        Integer index = 0;
        while (index < aBonus.size()) {
            int type = aBonus.get(index++).getAsInt();
            switch (type) {
                case BONUS_GOLD:
                    aLong.addAll(addGold(mUser, aBonus, index, detailAction));
                    break;
                case BONUS_GEM:
                    aLong.addAll(addGem(mUser, aBonus, index, detailAction));
                    break;
                case BONUS_MATERIAL:
                    aLong.addAll(addMaterial(mUser, aBonus, index, detailAction));
                    break;
                case BONUS_EXP:
                    aLong.addAll(addUserExp(mUser, aBonus, index, detailAction));
                    break;
                case BONUS_VIP_EXP:
                    aLong.addAll(addVipExp(mUser, aBonus, index, detailAction));
                    break;
                case BONUS_HERO:
                    aLong.addAll(addHero(mUser, aBonus, index, detailAction));
                    break;
                case BONUS_ITEM:
                    aLong.addAll(addItem(mUser, aBonus, index, detailAction));
                    break;
                case BONUS_ARTIFACT:
                    aLong.addAll(addArtifact(mUser, aBonus, index, detailAction));
                    break;
                case BONUS_AVATAR:
                    aLong.addAll(addAvatar(mUser, aBonus, index, detailAction));
                    break;
            }
            index += mTypeLength.containsKey(type) ? mTypeLength.get(type) : 0;
        }

        return aLong;
    }

    //region Logic
    static List<Long> addAvatar(MyUser mUser, JsonArray aBonus, Integer index, String detailAction) {
        int typeId = aBonus.get(index++).getAsInt();
        int avatarId = aBonus.get(index++).getAsInt();

        if (DBJPA.saveOrUpdate(UserAvatarEntity.builder().userId(mUser.getUser().getId()).typeId(typeId).avatarId(avatarId).build())) {
            Actions.save(mUser.getUser(), Actions.GRECEIVE, detailAction, "type", "avatar", "typeId", typeId, "id", avatarId);
            return Arrays.asList((long) BONUS_AVATAR, (long) typeId, (long) avatarId);
        }
        return new ArrayList<>();
    }

    static List<Long> addArtifact(MyUser mUser, JsonArray aBonus, Integer index, String detailAction) {
        int artifactId = aBonus.get(index++).getAsInt();
        int artifactStar = aBonus.get(index++).getAsInt();
        int number = aBonus.get(index++).getAsInt();
        UserArtifactEntity uArtifact = mUser.getResources().getArtifact(artifactId, artifactStar);
        if (uArtifact == null) {
            uArtifact = new UserArtifactEntity(mUser.getUser().getId(), artifactId, artifactStar);
        }
        uArtifact.add(number);
        boolean isOk = (mUser.getResources().hasArtifact(uArtifact.getKey()) && DBJPA.update(uArtifact))
                || (!mUser.getResources().hasArtifact(uArtifact.getKey()) && DBJPA.save(uArtifact));

        if (isOk) {
            if (!mUser.getResources().hasArtifact(uArtifact.getKey()))
                mUser.getResources().addArtifact(uArtifact);
            Actions.logArtifact(mUser.getUser(), detailAction, uArtifact, number);
            return Arrays.asList((long) BONUS_ARTIFACT, (long) artifactId, (long) artifactStar, (long) uArtifact.getNumber(), (long) number);
        }
        return new ArrayList<>();
    }

    static List<Long> addHero(MyUser mUser, JsonArray aBonus, Integer index, String detailAction) {
        int heroId = aBonus.get(index++).getAsInt();
        ResHeroEntity resHero = ResHero.getHero(heroId);
        UserHeroEntity uHero = new UserHeroEntity(mUser.getUser().getId(), resHero);
        if (DBJPA.save(uHero)) {
            mUser.getResources().addHero(uHero);
            Actions.save(mUser.getUser(), Actions.GRECEIVE, detailAction, "type", "addHero", "id", uHero.getId(), "heroId", heroId);
            if (!detailAction.toLowerCase().contains("reup")) {
                checkEventHero(mUser, resHero.getStar(), resHero.getHeroFaction());
            }
            return Arrays.asList((long) BONUS_HERO, (long) uHero.getId(), (long) uHero.getHeroId());
        }
        return new ArrayList<>();
    }

    static List<Long> addItem(MyUser mUser, JsonArray aBonus, Integer index, String detailAction) {
        int itemId = aBonus.get(index++).getAsInt();
        int number = aBonus.get(index++).getAsInt();
        UserItemEntity uItem = mUser.getResources().getItem(itemId);
        if (uItem == null) uItem = new UserItemEntity(mUser.getUser().getId(), itemId, number);
        else uItem.add(number);

        if (uItem.getNumber() < 0) return new ArrayList<>();

        boolean isOk = (mUser.getResources().hasItem(itemId) && DBJPA.update(uItem))
                || (!mUser.getResources().hasItem(itemId) && DBJPA.save(uItem));

        if (isOk) {
            if (!mUser.getResources().hasItem(itemId)) mUser.getResources().addItem(uItem);
            Actions.save(mUser.getUser(), Actions.GRECEIVE, detailAction, "type", "item", "id", itemId, "value", uItem.getNumber(), "addValue", number);
            CfgChallenge.checkItemSet(mUser, itemId, number);
            return Arrays.asList((long) BONUS_ITEM, (long) itemId, (long) uItem.getNumber(), (long) number);
        }
        return new ArrayList<>();
    }

    static List<Long> addVipExp(MyUser mUser, JsonArray aBonus, Integer index, String detailAction) {
        int addExp = aBonus.get(index++).getAsInt();
        UserEntity user = mUser.getUser();
        int curVip = user.getVip();
        int newVip = CfgUser.getVip(user.getVipExp() + addExp);
        if (DBJPA.update("user", Arrays.asList("vip_exp", user.getVipExp() + addExp, "vip", newVip), Arrays.asList("id", user.getId()))) {
            user.setVipExp(user.getVipExp() + addExp);
            Actions.save(user, Actions.GRECEIVE, detailAction, "type", "vip_exp", "vip", user.getVip(), "exp", user.getVipExp(), "addExp", addExp);
//            CfgChallenge.updateIfBetterChallenge(mUser, ChallengeType.VIP, user.getVip());
            for (int i = curVip + 1; i <= newVip; i++) {
                DBJPA2.rawSQL(DBHelper.sqlMail(user.getId(),
                        Lang.getTitle("title_mail_system"), String.format(Lang.getTitle("content_get_vip"), i), Constans.VIP_OVERSTEP_BONUS[i]));
            }
            mUser.getMsgNotify().add(CommonProto.getPbAction(IAction.UPDATE_NUMBER_HERO_SLOT, CommonProto.getCommonIntVectorProto(CfgHero.getMaxHeroSlot(mUser))));
            EventMonitor.getInstance().addDropItem(user.getId(), EventType.VIP_EXP, addExp);
            return Arrays.asList((long) BONUS_VIP_EXP, (long) user.getVip(), (long) user.getVipExp(), (long) addExp);
        }
        return new ArrayList<>();
    }

    static List<Long> addUserExp(MyUser mUser, JsonArray aBonus, Integer index, String detailAction) {
        int addExp = aBonus.get(index++).getAsInt();

        int oldLevel = mUser.getUser().getLevel();
        long oldExp = mUser.getUser().getExp();
        mUser.getUser().addExp(addExp);

        if (DBJPA.update("user", Arrays.asList("exp", mUser.getUser().getExp(), "level", mUser.getUser().getLevel()), Arrays.asList("id", mUser.getUser().getId()))) {
            Actions.save(mUser.getUser(), Actions.GRECEIVE, detailAction, "type", "user_exp", "level", mUser.getUser().getLevel(),
                    "exp", mUser.getUser().getExp(), "addExp", addExp);
            return Arrays.asList((long) BONUS_EXP, (long) mUser.getUser().getLevel(), mUser.getUser().getExp(), (long) addExp);
        }
        mUser.getUser().setLevel(oldLevel);
        mUser.getUser().setExp(oldExp);
        return new ArrayList<>();
    }

    static List<Long> addMaterial(MyUser mUser, JsonArray aBonus, Integer index, String detailAction) {
        int typeId = aBonus.get(index++).getAsInt();
        int materialId = aBonus.get(index++).getAsInt();
        long value = aBonus.get(index++).getAsLong();

        boolean isOk = false;
        UserMaterialEntity userMaterial = mUser.getResources().getMaterial(typeId, materialId);
        if (userMaterial != null) {
            isOk = MaterialCache.getInstance().addValue(userMaterial, value);
        }
//        if (userMaterial == null) {
//            userMaterial = new UserMaterialEntity(mUser.getUser().getId(), typeId, materialId, value);
//            if (DBJPA.save(userMaterial)) {
//                mUser.getResources().addMaterial(userMaterial);
//                isOk = true;
//            }
//        } else if (dbAddMaterial(mUser.getUser().getId(), typeId, materialId, value)) {
//            userMaterial.add(value);
//            isOk = true;
//        }
        if (isOk) {
            MailNotify.alertMaterial(mUser, userMaterial, value);
            Actions.logMaterial(mUser.getUser(), detailAction, userMaterial, value);
            if (MaterialType.RUONG_THAN_BI.compared(typeId, materialId) && value < 0) {
                EventMonitor.getInstance().addDropItem(mUser.getUser().getId(), EventType.RUONG_THAN_BI, Math.abs(value));
            } else if (MaterialType.VOID_STONE.compared(typeId, materialId) && value > 0) {
                if (!detailAction.equals("void_reset")) {
                    EventMonitor.getInstance().addDropItem(mUser.getUser().getId(), EventType.EVENT_VOID_STONE, Math.abs(value));
                }
            }
            return Arrays.asList((long) BONUS_MATERIAL, (long) typeId, (long) materialId, userMaterial.getNumber(), value);
        }
        return new ArrayList<>();
    }

    static List<Long> addGold(MyUser mUser, JsonArray aBonus, Integer index, String detailAction) {
        long value = aBonus.get(index++).getAsLong();
        if (dbAddGold(mUser.getUser().getId(), value)) {
            MailNotify.alertMoney(mUser, 2, value);
            mUser.getUser().addGold(value);
            Actions.logGold(mUser.getUser(), detailAction, value);
            return Arrays.asList((long) BONUS_GOLD, mUser.getUser().getGold(), value);
        }
        return new ArrayList<>();
    }

    static List<Long> addGem(MyUser mUser, JsonArray aBonus, Integer index, String detailAction) {
        long value = aBonus.get(index++).getAsLong();
        if (dbAddGem(mUser.getUser().getId(), value)) {
            MailNotify.alertMoney(mUser, 1, value);
            mUser.getUser().addGem(value);
            Actions.save(mUser.getUser(), Actions.GRECEIVE, detailAction, "type", "gem",
                    "value", mUser.getUser().getGem(), "addValue", value);
            return Arrays.asList((long) BONUS_GEM, mUser.getUser().getGem(), value);
        }
        return new ArrayList<>();
    }

    //endregion

    //region Database
    static boolean dbAddGold(int userId, long addGold) {
        return DBJPA.updateNumber("user", Arrays.asList("gold", addGold), Arrays.asList("id", userId));
    }

    static boolean dbAddGem(int userId, long addGem) {
        return DBJPA.updateNumber("user", Arrays.asList("gem", addGem), Arrays.asList("id", userId));
    }
    //endregion

    public static void checkEventHero(MyUser mUser, int star, HeroType faction) { // int star, HeroType faction
        if (star == 4) {
            CfgChallenge.addChallenge(mUser, ChallengeType.GET_HERO_4STAR);
        } else if (star == 5) {
            CfgChallenge.addChallenge(mUser, ChallengeType.GET_HERO_5STAR);
            switch (faction) {
                case FACTION_ABYSS:
                    EventMonitor.getInstance().addDropItem(mUser.getUser().getId(), EventType.GET_HERO_ABYSS);
                    break;
                case FACTION_FOREST:
                    EventMonitor.getInstance().addDropItem(mUser.getUser().getId(), EventType.GET_HERO_FOREST);
                    break;
                case FACTION_SHADOW:
                    EventMonitor.getInstance().addDropItem(mUser.getUser().getId(), EventType.GET_HERO_SHADOW);
                    break;
                case FACTION_FORTRESS:
                    EventMonitor.getInstance().addDropItem(mUser.getUser().getId(), EventType.GET_HERO_FORTRESS);
                    break;
                case FACTION_DARK:
                    EventMonitor.getInstance().addDropItem(mUser.getUser().getId(), EventType.GET_HERO_DARK);
                    break;
                case FACTION_LIGHT:
                    EventMonitor.getInstance().addDropItem(mUser.getUser().getId(), EventType.GET_HERO_LIGHT);
                    break;
            }
        } else if (star == 6) {
            CfgChallenge.addChallenge(mUser, ChallengeType.GET_HERO_6STAR);
        }
    }

    public static String checkMoney(MyUser mUser, List<Long> aBonus) {
        int index = 0;
        while (index < aBonus.size()) {
            int type = aBonus.get(index++).intValue();
            switch (type) {
                case BONUS_GOLD:
                    if (mUser.getUser().getGold() + aBonus.get(index++) < 0)
                        return mUser.getLang().get(Lang.err_not_enough_gold);
                    break;
                case BONUS_GEM:
                    if (mUser.getUser().getGem() + aBonus.get(index++) < 0)
                        return mUser.getLang().get(Lang.err_not_enough_gem);
                    break;
                case BONUS_MATERIAL:
                    int materialType = aBonus.get(index++).intValue();
                    int materialId = aBonus.get(index++).intValue();
                    int number = aBonus.get(index++).intValue();
                    UserMaterialEntity uMaterial = mUser.getResources().getMaterial(materialType, materialId);
                    if (uMaterial == null || uMaterial.getNumber() + number < 0)
                        return mUser.getLang().get(Lang.err_not_enough_material);
                    break;
            }
        }
        return null;
    }

    public static void main(String[] args) {
        System.out.println(xBonus("[1,43000000,3,1,1,25000000,3,1,36,1,3,1,47,1]", 5));
    }

    public static List<Long> merge(List<Long> bonus1, List<Long> bonus2) {
        List<List<Long>> aBonus1 = parse(bonus1);
        List<List<Long>> aBonus2 = parse(bonus2);

        aBonus2.forEach(bonus -> {
            switch (bonus.get(0).intValue()) {
                case BONUS_HERO:
                case BONUS_AVATAR:
                    aBonus1.add(bonus);
                    break;
                default: {
                    boolean include = false;
                    for (List<Long> childBonus : aBonus1) {
                        if (childBonus.size() == bonus.size()) {
                            boolean isOk = true;
                            for (int index = 0; index < bonus.size() - 1; index++) {
                                if (bonus.get(index).longValue() != childBonus.get(index).longValue()) isOk = false;
                            }
                            if (isOk) {
                                childBonus.set(childBonus.size() - 1, childBonus.get(childBonus.size() - 1) + bonus.get(bonus.size() - 1));
                                include = true;
                                break;
                            }
                        }
                    }
                    if (!include) {
                        aBonus1.add(bonus);
                    }
                    break;
                }
            }
        });

        List<Long> results = new ArrayList<>();
        for (List<Long> bonus : aBonus1) results.addAll(bonus);
        return results;
    }

    public static List<List<Long>> parse(List<Long> bonus) {
        List<List<Long>> result = new ArrayList<>();
        if (bonus != null && !bonus.isEmpty()) {
            int index = 0;
            while (index < bonus.size()) {
                List<Long> tmp = new ArrayList<>();
                int type = bonus.get(index++).intValue();
                int length = mTypeLength.containsKey(type) ? mTypeLength.get(type) : 0;
                tmp.add((long) type);
                for (int i = index; i < index + length; i++) {
                    tmp.add(bonus.get(i));
                }
                result.add(tmp);
                index += length;
            }
        }
        return result;
    }

    public static String xBonus(String s, int times) {
        List<List<Long>> aBonus = parse(GsonUtil.strToListLong(s));
        List<Long> result = new ArrayList<>();
        aBonus.forEach(bonus -> {
            switch (bonus.get(0).intValue()) {
                case BONUS_HERO:
                case BONUS_AVATAR:
                    for (int i = 0; i < times; i++) {
                        result.addAll(bonus);
                    }
                    break;
                default:
                    result.addAll(bonus);
                    result.set(result.size() - 1, result.get(result.size() - 1) * times);
                    break;
            }
        });
        return result.toString();
    }

    public static List<Long> xBonusPercent(List<Long> bonus, int percent) {
        if (percent == 0) return bonus;

        List<List<Long>> aBonus = parse(bonus);
        List<Long> result = new ArrayList<>();
        for (List<Long> values : aBonus) {
            result.addAll(values);
            long number = result.get(result.size() - 1);
            result.set(result.size() - 1, number * (100 + percent) / 100);
        }
        return result;
    }
}
