package monster.object;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import grep.database.DBJPA;
import grep.helper.GUtil;
import grep.helper.GsonUtil;
import grep.helper.NumberUtil;
import grep.helper.StringHelper;
import grep.log.slib_Logger;
import monster.backdoor.HttpRequestData;
import monster.config.lang.Lang;
import monster.controller.AHandler;
import monster.dao.mapping.UserHeroEntity;
import monster.dao.mapping.UserInteriorHeroEntity;
import monster.dao.mapping.UserItemEntity;
import monster.server.Constans;
import monster.service.resource.ResHero;
import monster.service.user.Actions;
import monster.service.user.Bonus;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class EventBonus {
    static final String TPL_SHELTER_MISSION = "12";
    static final String TPL_GRAY_BLESSING = "11";
    static final String TPL_XMAS1 = "22";
    static final String TPL_XMAS2 = "23";
    public int userId, times;
    public String keyLog, template;
    public BonusInfo bonus;
    //
    public List<Long> aBonus = new ArrayList<>();
    public List<UserHeroEntity> aRemoveHeroEntity = new ArrayList<>();
    public String strError;

    public static void main(String[] args) {
        List<Long> aRemove = new ArrayList<>();
        List<Long> aAdd = new ArrayList<>();
        for (int i = 0; i < 300; i++) {
            aRemove = Bonus.merge(aRemove, GsonUtil.strToListLong("[3,1,2012,2]"));
            aAdd = Bonus.merge(aAdd, GsonUtil.strToListLong("[1,5000]"));
        }
    }

    public void process(MyUser mUser) {
        if (template.equals(TPL_XMAS1)) {
            xMas1(mUser);
        } else if (template.equals(TPL_XMAS2)) {
            xMas2(mUser);
        } else if (isNoCondition()) {
            List<Long> aRemove = new ArrayList<>();
            List<Long> aAdd = new ArrayList<>();
            for (int i = 0; i < times; i++) {
                aRemove = Bonus.merge(aRemove, GsonUtil.strToListLong(bonus.remove));
                aAdd = Bonus.merge(aAdd, GsonUtil.strToListLong(bonus.add));
            }
            strError = checkRemove(mUser, new Gson().toJson(aRemove));
            if (StringHelper.isEmpty(strError)) {
                aBonus.addAll(aAdd);
            }
        } else if (template.equals(TPL_GRAY_BLESSING)) {
            strError = checkRemove(mUser, bonus.remove);
            if (StringHelper.isEmpty(strError)) {
                if (clearText(bonus.addCondition).contains(clearText(bonus.add))
                        && bonus.add.length() > 20) {
                    List<Long> aAdd = GsonUtil.strToListLong(bonus.add);
                    List<Long> aAddCondition = GsonUtil.strToListLong(bonus.addCondition);
                    if (aAddCondition.size() % aAdd.size() == 0) {
                        aBonus.addAll(aAdd);
                    } else strError = "Lỗi dữ liệu";
                } else strError = "Lỗi dữ liệu";
            }
        } else if (template.equals(TPL_SHELTER_MISSION)) {
            JsonArray removeArray = GsonUtil.parseJsonArray(bonus.removeCondition);
            if (removeArray.size() == 2) {
                strError = checkRemove(mUser, removeArray.get(1).toString());
            }
            if (StringHelper.isEmpty(strError)) {
                List<Long> removeHeroCondition = GsonUtil.strToListLong(removeArray.get(0).toString());
                // calculate number required
                int numberRequired = 0;
                for (int i = 0; i < removeHeroCondition.size(); i += 7) numberRequired += removeHeroCondition.get(i);

                // distinct list
                List<Long> removeHero = GsonUtil.strToListLong(bonus.remove);
                for (int i = 0; i < removeHero.size(); i++) removeHero.remove(i);
                removeHero = removeHero.stream().distinct().collect(Collectors.toList());
                if (numberRequired == removeHero.size()) {
                    for (int index = 0; index < removeHeroCondition.size(); index += 7) {
                        int number = removeHeroCondition.get(index).intValue();
                        int star = removeHeroCondition.get(index + 2).intValue();
                        int faction = removeHeroCondition.get(index + 4).intValue();
                        int clazz = removeHeroCondition.get(index + 6).intValue();
                        for (int i = 0; i < number; i++) {
                            UserHeroEntity uHero = mUser.getResources().getHero(removeHero.get(aRemoveHeroEntity.size()).intValue());
                            if (uHero == null || uHero.isLocked() || (star > 0 && uHero.getStar() != star)
                                    || (faction > 0 && ResHero.getHero(uHero.getHeroId()).getHeroFaction().value != faction)
                                    || (clazz > 0 && ResHero.getHero(uHero.getHeroId()).getHeroClass().value != clazz)) {
                                strError = "Lỗi dữ liệu";
                                return;
                            } else aRemoveHeroEntity.add(uHero);
                        }
                    }
                    if (aRemoveHeroEntity.isEmpty()) strError = "Lỗi dữ liệu";
                    else {
                        aBonus.addAll(GsonUtil.strToListLong(bonus.add));
                    }
                } else strError = "Lỗi dữ liệu";
            }
        } else {
            strError = "Sự kiện chưa xử lý";
        }
    }

    // {"userId":41909,"bonus":{"add":"[3,1,54,1220]","remove":"(15427398,10259973)","addCondition":"","removeCondition":""},"keyLog":"eventId:4984","template":"22","times":"1"}
    private void xMas1(MyUser mUser) {
        aBonus.addAll(GsonUtil.strToListLong(bonus.add));
        List<Integer> aHeroId = GsonUtil.strToListInt(bonus.remove.replace("(", "[").replace(")", "]"));
        for (Integer heroId : aHeroId) {
            UserHeroEntity uHero = mUser.getResources().getHero(heroId);
            if (uHero == null) {
                strError = "Lỗi dữ liệu";
                break;
            } else aRemoveHeroEntity.add(uHero);
        }
    }

    // {"userId":41909,"bonus":{"add":"(101,101,101,101)[3,1,54,4000]","remove":"(13505013)[3,1,53,4]","addCondition":"","removeCondition":""},"keyLog":"eventId:4986","template":"23","times":"1"}
    private void xMas2(MyUser mUser) {
        { // remove
            int index = bonus.remove.indexOf(")");
            List<Integer> aHeroId = GsonUtil.strToListInt(String.format("[%s]", bonus.add.substring(1, index)));
            for (Integer heroId : aHeroId) {
                UserHeroEntity uHero = mUser.getResources().getHero(heroId);
                if (uHero == null) {
                    strError = "Lỗi dữ liệu";
                    break;
                } else aRemoveHeroEntity.add(uHero);
            }
            strError = checkRemove(mUser, bonus.remove.substring(index + 1));
        }
        { // add
            int index = bonus.add.indexOf(")");
            List<Integer> aHeroKey = GsonUtil.strToListInt(String.format("[%s]", bonus.add.substring(1, index)));
            for (Integer heroKey : aHeroKey) aBonus.addAll(Bonus.viewHero(heroKey));
            aBonus.addAll(GsonUtil.strToListLong(bonus.add.substring(index + 1)));
        }
    }

    public boolean removeRequiredHero(HttpRequestData requestData, AHandler handler, MyUser mUser) {
        if (aRemoveHeroEntity.size() > 0) {
            // remove hero + add bonus
            String strHeroIds = aRemoveHeroEntity.stream().map(hero -> String.valueOf(hero.getId())).collect(Collectors.joining(","));

            //Tướng đã lắp vào thuyền tính năng nội thất ko được xóa
            aRemoveHeroEntity.forEach(hero -> {
                List<UserInteriorHeroEntity> aUIHero = mUser.getCache().getUIHero(null, mUser);
                for (UserInteriorHeroEntity uIHero : aUIHero) {
                    if (uIHero.getHeroId() != hero.getId()) continue;
                    if (requestData == null) {
                        handler.result.error(Lang.instance().isVi() ? "Anh hùng đã ở trên chiến thuyền" : "NA");
                    } else {
                        requestData.getResult().error(Lang.instance().isVi() ? "Anh hùng đã ở trên chiến thuyền" : "NA");
                    }
                    return;
                }
            });

            if (DBJPA.rawSQL("delete from user_hero where user_id=" + mUser.getUser().getId() + " and id in(" + strHeroIds + ")")) {
                List<Integer> heroKeys = new ArrayList<>();
                List<Integer> heroStars = new ArrayList<>();
                aRemoveHeroEntity.forEach(hero -> {
                    heroKeys.add(hero.getHeroId());
                    heroStars.add((hero.getStar()));
                    mUser.getResources().removeHero(hero.getId());
                });
//                aBonus.addAll(CfgHero.getSacrificeBonus(aRemoveHeroEntity));
                Actions.save(mUser.getUser(), "receive", keyLog, "heroIds", strHeroIds, "heroKeys", NumberUtil.joiningListInt(heroKeys), "heroStars", NumberUtil.joiningListInt(heroStars));
                return true;
            }
            strError = "Lỗi hệ thống";
            return false;
        }
        return true;
    }

    public List<Long> getBonus() {
        return bonus.getBonus();
    }

    public String checkRemove(MyUser mUser, String strRemove) {
        if (!StringHelper.isEmpty(strRemove)) {
            try {
                List<Long> aRemove = GsonUtil.strToListLong(strRemove);
                int index = 0;
                while (index < aRemove.size()) {
                    Long type = aRemove.get(index++);
                    switch (type.intValue()) {
                        case Bonus.BONUS_GOLD: {
                            long goldRequired = Math.abs(aRemove.get(index++));
                            if (mUser.getUser().getGold() < goldRequired) {
                                return Lang.instance().isVi() ? "Không đủ " + Constans.strGold : "Not enough gold";
                            } else aBonus.addAll(Arrays.asList(type, -goldRequired));
                            break;
                        }
                        case Bonus.BONUS_GEM: {
                            long gemRequired = Math.abs(aRemove.get(index++));
                            if (mUser.getUser().getGem() < gemRequired) {
                                return Lang.instance().isVi() ? "Không đủ " + Constans.strGem : "Not enough diamond";
                            } else aBonus.addAll(Arrays.asList(type, -gemRequired));
                            break;
                        }
                        case Bonus.BONUS_MATERIAL: {
                            Long materialType = aRemove.get(index++);
                            Long materialId = aRemove.get(index++);
                            Long materialNumber = Math.abs(aRemove.get(index++));
                            if (mUser.getResources().getMaterial(materialType.intValue(), materialId.intValue()).getNumber() < materialNumber) {
                                return Lang.instance().isVi() ? "Không đủ nguyên liệu" : "Not enough material";
                            } else aBonus.addAll(Arrays.asList(type, materialType, materialId, -materialNumber));
                            break;
                        }
                        case Bonus.BONUS_ITEM: {
                            Long itemId = aRemove.get(index++);
                            Long number = Math.abs(aRemove.get(index++));
                            UserItemEntity uItem = mUser.getResources().getItem(itemId.intValue());
                            if (uItem == null || uItem.getNumber() - uItem.getNumberUsing() < number) {
                                return Lang.instance().isVi() ? "Không đủ trang bị" : "Not enough equipment";
                            } else aBonus.addAll(Arrays.asList(type, itemId, -number));
                            break;
                        }
                        default:
                            return Lang.instance().isVi() ? "Dữ liệu không hợp lệ" : "Invalid data";
                    }
                }
            } catch (Exception ex) {
                slib_Logger.access().error(GUtil.exToString(ex));
                return ex.toString();
            }
        }
        return "";
    }

    public boolean isNoCondition() {
        return StringHelper.isEmpty(bonus.removeCondition) && StringHelper.isEmpty(bonus.addCondition);
    }

    public String clearText(String str) {
        return str.replace("[", "").replace("]", "");
    }

    public class BonusInfo {
        String add, remove, removeCondition, addCondition;

        public List<Long> getBonus() {
            List<Long> aLong = new ArrayList<>();
            if (add.length() > 0) aLong.addAll(GsonUtil.strToListLong(add));
            if (remove.length() > 0) aLong.addAll(GsonUtil.strToListLong(remove));
            return aLong;
        }
    }

}
