package monster.test;

import com.google.gson.Gson;
import grep.database.DBJPA;
import grep.helper.DateTime;
import grep.helper.Filer;
import grep.helper.GsonUtil;
import lombok.Data;
import monster.dao.mapping.UserItemEntity;
import monster.dao.mapping.UserMailEntity;
import monster.dao.mapping.UserMaterialEntity;
import monster.service.user.Bonus;

import java.util.*;
import java.util.stream.Collectors;

public class ParseMail {

    public static void main(String[] args) {
        new ParseMail().start();
    }

    static Map<String, String> mBonus = new HashMap<>();

    public void start() {
        Map<Integer, USummary> mUser = new HashMap<>();
        List<String> data = Filer.realAllFile("d:/Result_93.tsv");
        for (String s : data) {
            String[] t = s.split("\t");
            UMail mail = new UMail(t);
            if (!mUser.containsKey(mail.userId)) {
                mUser.put(mail.userId, new USummary(mail.userId));
            }
            mUser.get(mail.userId).add(mail);
        }
        List<USummary> bugs = mUser.values().stream().filter(u -> u.bug).collect(Collectors.toList());
//        System.out.println(bugs.size());
//        String ids = bugs.stream().map(u->String.valueOf(u.userId)).collect(Collectors.joining(","));
        bugs.sort(Comparator.comparing(USummary::getVip).reversed());

        for (int i = 0; i < bugs.size(); i++) {
//            System.out.println(bugs.get(i).toString());
            bugs.get(i).toString();
        }

        for (int i = 0; i < bugs.size(); i++) {
            Filer.append("d:/bugssss.txt", new Gson().toJson(bugs.get(i)));
        }

//        for (int i = 0; i < bugs.size(); i++) {
//            System.out.println("processing : " + i);
//            bugs.get(i).process();
//            break;
//        }
    }

    @Data
    public class USummary {
        int userId, vip;
        Map<String, Integer> number = new HashMap<>();
        List<UMail> mails = new ArrayList<>();
        Date first;
        boolean bug = false;
        List<List<Long>> aBonus = new ArrayList<>();

        public void process() {
            for (List<Long> bonus : aBonus) {
                System.out.println(bonus);
                int minusNumber = bonus.get(bonus.size() - 1).intValue();
                if (bonus.get(0).intValue() == 6) {
                    UserItemEntity uItem = (UserItemEntity) DBJPA.getUnique("user_item", UserItemEntity.class, "user_id", userId, "item_id", bonus.get(1));
                    System.out.println(minusNumber + " " + uItem.getNumber());
                } else if (bonus.get(0).intValue() == 3) {
                    UserMaterialEntity uMaterial = (UserMaterialEntity) DBJPA.getUnique("user_material", UserMaterialEntity.class,
                            "user_id", userId, "type_id", bonus.get(1), "material_id", bonus.get(2));
                    System.out.println(minusNumber + " " + uMaterial.getNumber());
                } else {
                    System.out.println("chưa xử lý - " + userId + " " + bonus.toString());
                }
            }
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
