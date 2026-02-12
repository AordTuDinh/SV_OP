package monster.test;

import grep.database.DBJPA;
import grep.helper.DateTime;
import grep.helper.Filer;
import grep.helper.GsonUtil;
import lombok.Data;
import monster.dao.mapping.UserEntity;
import monster.dao.mapping.UserItemEntity;
import monster.dao.mapping.UserMaterialEntity;
import monster.service.user.Bonus;

import java.util.*;
import java.util.stream.Collectors;

public class ProcessGiftCode {

    public static void main(String[] args) {
        new ProcessGiftCode().start();
    }

    static Map<String, String> mBonus = new HashMap<>();

    public void start() {
        List<String> values = Filer.realAllFile("d:/vip_bach_kim.txt");
        values = values.stream().map(value -> value.substring(0, value.indexOf("\t"))).collect(Collectors.toList());


        DBJPA.init("greptest");
//        for (int i = 3; i < values.size(); i++) {
//            processBackKim(values.get(i));
//        }
        for (int i = 4; i < values.size(); i++) {
            processVang(values.get(i));
        }
    }

    private void processBackKim(String userId) {
        // 65 71 13 36
        // 65x2, 71x2, 13x10, 36x15
        //
        UserEntity user = (UserEntity) DBJPA.getUnique("user", UserEntity.class, "id", userId);
        UserMaterialEntity gold1 = (UserMaterialEntity) DBJPA.getUnique("user_material", UserMaterialEntity.class,
                "user_id", userId, "type_id", 1, "material_id", 65);
        UserMaterialEntity gold2 = (UserMaterialEntity) DBJPA.getUnique("user_material", UserMaterialEntity.class,
                "user_id", userId, "type_id", 1, "material_id", 71);
        UserMaterialEntity chip = (UserMaterialEntity) DBJPA.getUnique("user_material", UserMaterialEntity.class,
                "user_id", userId, "type_id", 1, "material_id", 13);
        UserMaterialEntity taq = (UserMaterialEntity) DBJPA.getUnique("user_material", UserMaterialEntity.class,
                "user_id", userId, "type_id", 1, "material_id", 36);

        String debug = String.format("%s -> gem=%s, beli72h=%s, đá72h=%s, chip=%s, taq=%s", user.getId(), user.getGem(), gold1.getNumber(), gold2.getNumber(), chip.getNumber(), taq.getNumber());

        long totalTaq = 15;
        long gem = 0;

        if (gold1.getNumber() < 2) {
            totalTaq += (2 - gold1.getNumber()) * 5;
            gold1.setNumber(0);
            DBJPA.update(gold1);
        } else {
            gold1.add(-2);
            DBJPA.update(gold1);
        }

        if (gold2.getNumber() < 2) {
            totalTaq += (2 - gold2.getNumber()) * 5;
            gold2.setNumber(0);
            DBJPA.update(gold2);
        } else {
            gold2.add(-2);
            DBJPA.update(gold2);
        }
        if (chip.getNumber() < 10) {
            gem += 250 * (10 - chip.getNumber());
            chip.setNumber(0);
            DBJPA.update(chip);
        } else {
            chip.add(-10);
            DBJPA.update(chip);
        }

        String need = "";

        boolean block = false;
        if (totalTaq > taq.getNumber()) {
            need += String.format(" thiếu %s taq", totalTaq - taq.getNumber());
            taq.setNumber(0);
            DBJPA.update(taq);
            block = true;
        } else {
            taq.add((int) -totalTaq);
            DBJPA.update(taq);
        }

        if (user.getGem() < gem) {
            need += String.format(" thiếu %s gem", gem - user.getGem());
            user.setGem(0);
            DBJPA.rawSQL("update user set gem=0 where id=" + user.getId());
            if (gem - user.getGem() > 1000) {
                block = true;
            }
        } else {
            DBJPA.rawSQL("update user set gem=gem-" + gem + " where id=" + user.getId());
        }
        if (block) {
            DBJPA.rawSQL("update user set block_type=1 where id=" + user.getId());
        }
        System.out.println(debug + " -> " + need);
        if (need.length() > 0) {
            Filer.append("d:/xulyBachkim.txt", debug + " -> " + need);
        } else {
            Filer.append("d:/xulyBachkim.txt", debug + " -> ok");
        }
    }

    private void processVang(String userId) {
        // 65 71 13 36
        // 65x2, 71x2, 13x10, 36x15
        //
        UserEntity user = (UserEntity) DBJPA.getUnique("user", UserEntity.class, "id", userId);
        UserMaterialEntity gold1 = (UserMaterialEntity) DBJPA.getUnique("user_material", UserMaterialEntity.class,
                "user_id", userId, "type_id", 1, "material_id", 65);
        UserMaterialEntity gold2 = (UserMaterialEntity) DBJPA.getUnique("user_material", UserMaterialEntity.class,
                "user_id", userId, "type_id", 1, "material_id", 71);
        UserMaterialEntity chip = (UserMaterialEntity) DBJPA.getUnique("user_material", UserMaterialEntity.class,
                "user_id", userId, "type_id", 1, "material_id", 13);
        UserMaterialEntity taq = (UserMaterialEntity) DBJPA.getUnique("user_material", UserMaterialEntity.class,
                "user_id", userId, "type_id", 1, "material_id", 36);

        String debug = String.format("%s -> gem=%s, beli72h=%s, đá72h=%s, chip=%s, taq=%s", user.getId(), user.getGem(), gold1.getNumber(), gold2.getNumber(), chip.getNumber(), taq.getNumber());

        long totalTaq = 10;
        long gem = 0;

        if (gold1.getNumber() < 1) {
            totalTaq += (1 - gold1.getNumber()) * 5;
            gold1.setNumber(0);
            DBJPA.update(gold1);
        } else {
            gold1.add(-1);
            DBJPA.update(gold1);
        }

        if (gold2.getNumber() < 1) {
            totalTaq += (1 - gold2.getNumber()) * 5;
            gold2.setNumber(0);
            DBJPA.update(gold2);
        } else {
            gold2.add(-1);
            DBJPA.update(gold2);
        }
        if (chip.getNumber() < 5) {
            gem += 250 * (5 - chip.getNumber());
            chip.setNumber(0);
            DBJPA.update(chip);
        } else {
            chip.add(-5);
            DBJPA.update(chip);
        }

        String need = "";

        boolean block = false;
        if (totalTaq > taq.getNumber()) {
            need += String.format(" thiếu %s taq", totalTaq - taq.getNumber());
            taq.setNumber(0);
            DBJPA.update(taq);
            block = true;
        } else {
            taq.add((int) -totalTaq);
            DBJPA.update(taq);
        }

        if (user.getGem() < gem) {
            need += String.format(" thiếu %s gem", gem - user.getGem());
            user.setGem(0);
            DBJPA.rawSQL("update user set gem=0 where id=" + user.getId());
            if (gem - user.getGem() > 1000) {
                block = true;
            }
        } else {
            DBJPA.rawSQL("update user set gem=gem-" + gem + " where id=" + user.getId());
        }
        if (block) {
            DBJPA.rawSQL("update user set block_type=1 where id=" + user.getId());
        }
        System.out.println(debug + " -> " + need);
        if (need.length() > 0) {
            Filer.append("d:/xulyVang.txt", debug + " -> " + need);
        } else {
            Filer.append("d:/xulyVang.txt", debug + " -> ok");
        }
    }

    @Data
    public class USummary {
        int userId, vip;
        Map<String, Integer> number = new HashMap<>();
        List<UMail> mails = new ArrayList<>();
        Date first;
        boolean bug = false;
        List<List<Long>> aBonus = new ArrayList<>();

        // ######
        int requiredItem, required15, required16, requiredss;

        public void process() {
            for (List<Long> bonus : aBonus) {
                int minusNumber = bonus.get(bonus.size() - 1).intValue();
                if (bonus.get(0).intValue() == 6) {
                    UserItemEntity uItem = (UserItemEntity) DBJPA.getUnique("user_item", UserItemEntity.class, "user_id", userId, "item_id", bonus.get(1));
                    uItem.add(-minusNumber);
                    DBJPA.update(uItem);
                } else if (bonus.get(0).intValue() == 3) {
                    UserMaterialEntity uMaterial = (UserMaterialEntity) DBJPA.getUnique("user_material", UserMaterialEntity.class,
                            "user_id", userId, "type_id", bonus.get(1), "material_id", bonus.get(2));
                    uMaterial.add(-minusNumber);
                    DBJPA.update(uMaterial);
                } else {
                    System.out.println("chưa xử lý - " + userId + " " + bonus.toString());
                }
            }
        }

        public boolean checkOk() {
            boolean isOk = true;
            for (List<Long> bonus : aBonus) {
//                System.out.println(bonus);
                int minusNumber = bonus.get(bonus.size() - 1).intValue();
                if (bonus.get(0).intValue() == 6) {
//                    UserItemEntity uItem = (UserItemEntity) DBJPA.getUnique("user_item", UserItemEntity.class, "user_id", userId, "item_id", bonus.get(1));
//                    if (minusNumber > uItem.getNumber()) {
//                        requiredItem += minusNumber - uItem.getNumber();
//                        System.out.println(String.format("select * from dson.user_item where user_id=%s and item_id in (%s); %s", userId, uItem.getItemId() + "," + (uItem.getItemId() + 1), minusNumber - uItem.getNumber()));
//                    }
                } else if (bonus.get(0).intValue() == 3 && bonus.get(1) == 2) {
                    UserMaterialEntity uMaterial = (UserMaterialEntity) DBJPA.getUnique("user_material", UserMaterialEntity.class,
                            "user_id", userId, "type_id", bonus.get(1), "material_id", bonus.get(2));
                    if (minusNumber > uMaterial.getNumber()) {
//                        if (uMaterial.getTypeId() == 2) {
//                            requiredss += minusNumber - uMaterial.getNumber();
//                        } else {
//                            if (uMaterial.getMaterialId() == 15) required15 += minusNumber - uMaterial.getNumber();
//                            if (uMaterial.getMaterialId() == 16) required16 += minusNumber - uMaterial.getNumber();
//                        }
                    }
                } else {
                }
            }
            return isOk;
        }

        public String calculateItem() {
            List<Long> totalBonus = new ArrayList<>();
            for (String s : number.keySet()) {
                if (number.get(s) > 1) {
                    for (int i = 0; i < number.get(s) - 1; i++) {
                        List<Long> aLong = GsonUtil.strToListLong(mBonus.get(s));
                        totalBonus = Bonus.merge(totalBonus, aLong);
                    }
                }
            }
//            return Bonus.parse(totalBonus).toString();
            aBonus = Bonus.parse(totalBonus);
            String s = "";
            for (int i = 0; i < aBonus.size(); i++) {
                s += "\t" + aBonus.get(i).toString();
            }
            return s;
        }

        public String toString() {
            String debug = "";
            for (String s : number.keySet()) {
                if (number.get(s) > 1) {
                    debug += String.format("%sx%s", mBonus.get(s), number.get(s) - 1) + " ";
                }
            }
            String ret = String.format("%s\t%s\t%s\t%s\t%s", userId, vip, DateTime.getFullDate(first), debug, calculateItem());
            return ret;
        }

        public USummary(int userId) {
            this.userId = userId;
        }

        public void add(UMail mail) {
            this.vip = mail.vip;
            mails.add(mail);
            if (!number.containsKey(mail.eventId)) {
                number.put(mail.eventId, 0);
            }
            number.put(mail.eventId, number.get(mail.eventId) + 1);
            if (first == null) {
                try {
                    first = DateTime.getSDFFullDate().parse(mail.dateCreated);
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
            if (number.get(mail.eventId) > 1) {
                bug = true;
            }
        }

    }

    public class UMail {
        int userId, vip;
        String bonus, eventId, dateCreated;

        public UMail(String[] data) {
            this.userId = new Integer(data[0]);
            this.bonus = data[1];
            this.eventId = data[2];
            this.dateCreated = data[3];
            this.vip = new Integer(data[4]);
            mBonus.put(this.eventId, this.bonus);
        }
    }

}
