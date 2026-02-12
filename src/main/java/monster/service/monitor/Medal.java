package monster.service.monitor;

import grep.database.DBJPA;
import grep.helper.DateTime;
import grep.timer.ITimer;
import grep.timer.TimeCounter;
import grep.timer.TurnInfor;
import monster.dao.mapping.UserDataEntity;
import monster.dao.mapping.UserMedalEntity;
import monster.object.MyUser;
import monster.object.UserInt;
import protocol.Pbmethod.CommonVector;

import java.util.*;

public class Medal implements ITimer {
    public static final int NUMBER_MEDAL = 11;
    //
    public static final int BANG_CHU = 1;
    public static final int TOP_1_VUOT_AI = 2;
    public static final int TIEU_DIET_BOSS = 3;
    public static final int TOP_1_LOI_DAI = 4;
    public static final int VIP_15 = 5;
    public static final int TOP_1_LIEN_DAU = 6;
    public static final int TOP_2_LIEN_DAU = 7;
    public static final int TOP_3_LIEN_DAU = 8;
    public static final int TOP_1_THACH_DAU = 9;
    public static final int TOP_2_THACH_DAU = 10;
    public static final int TOP_3_THACH_DAU = 11;
    //
    public static final List<Integer> MEDAL_FOREVER = Arrays.asList(BANG_CHU, VIP_15);
    public static Map<Integer, UserMedalEntity> mMedal = new HashMap<>();

    //
    public static CommonVector myMedalProto(MyUser mUser) {
        long curTime = System.currentTimeMillis();
        List<UserMedalEntity> aMedal = Medal.getUserMedal(mUser);
        protocol.Pbmethod.CommonVector.Builder builder = CommonVector.newBuilder();
        for (int i = 0; i < NUMBER_MEDAL; i++) {
            builder.addALong(0);
            builder.addALong(0);
            for (UserMedalEntity medal : aMedal) {
                if (medal.getMedalId() == i + 1 && medal.getDateEnd().getTime() > curTime) {
                    builder.setALong(i * 2, 1);
                    builder.setALong(i * 2 + 1, MEDAL_FOREVER.contains(medal.getMedalId()) ? -1 : (medal.getDateEnd().getTime() - curTime) / 1000);
                    break;
                }
            }
        }
        return builder.build();
    }

    public static List<UserMedalEntity> getUserMedal(MyUser mUser) {
//        if (mUser.getResources().aMedal == null) {
//            mUser.getResources().aMedal = DBJPA.getList("user_medal", Arrays.asList("user_id", String.valueOf(mUser.getUser().getId())), " and now() < date_end", UserMedalEntity.class);
//        }
//        return mUser.getResources().aMedal;
        return null;
    }

    public static int getUserMedal(int userId) {
        UserMedalEntity uMedal = mMedal.get(userId);
        if (uMedal == null) {
            UserDataEntity uData = (UserDataEntity) DBJPA.getUnique("user_data", UserDataEntity.class, "user_id", userId);
            if (uData != null) {
                int medalId = uData.getUInt().getValue(UserInt.MEDAL_USED);
                if (medalId > 0) {
                    uMedal = (UserMedalEntity) DBJPA.getUnique("user_medal", UserMedalEntity.class, "user_id", userId, "medal_id", medalId);
                }
            }
        }
        if (uMedal == null) {
            uMedal = new UserMedalEntity();
            mMedal.put(userId, uMedal);
        }

        if (uMedal.getDateEnd().getTime() < System.currentTimeMillis()) return 0;
        return uMedal.getMedalId();
    }

    public static void updateUserMedal(UserMedalEntity uMedal) {
        mMedal.put(uMedal.getUserId(), uMedal);
    }

    public static void checkVipMedal(MyUser mUser) {
//        if (mUser.getVip() >= 15) {
//            addMedalForever(mUser.getUser().getId(), VIP_15);
//        }
    }

    public static void transferMedalBangchu(MyUser mUser, int transferUserId) {
//        if (DBJPA.delete("user_medal", Arrays.asList("user_id", String.valueOf(mUser.getUser().getId()), "medal_id", String.valueOf(BANG_CHU)))) {
//            UserInt uInt = mUser.getUData().getUInt();
//            if (uInt.getValue(UserInt.MEDAL_USED) == BANG_CHU) {
//                uInt.setValue(UserInt.MEDAL_USED, 0);
//                uInt.update(mUser.getUser().getId());
//                mMedal.put(mUser.getUser().getId(), new UserMedalEntity());
//            }
//            addMedalForever(transferUserId, BANG_CHU);
//        }
    }

    public static void addMedalOneDay(int userId, int medalId) {
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DATE, 1);
        addMedal(userId, medalId, DateTime.getFullDate(calendar.getTime()));
    }

    public static void addMedalForever(int userId, int medalId) {
        addMedal(userId, medalId, "2050-01-01 00:00:00");
    }

    public static void addMedal(int userId, int medalId, String dateEnd) {
//        String sql = "INSERT INTO user_medal (user_id,medal_id,date_begin,date_end) VALUES (" + userId + ", " + medalId + ", now(),'" + dateEnd + "') ON DUPLICATE KEY UPDATE date_end='" + dateEnd + "';";
//        DBJPA.rawSQL(sql);
//        //
//        if (getUserMedal(userId) == medalId) {
//            UserMedalEntity uMedal = new UserMedalEntity(userId, medalId, dateEnd);
//            mMedal.put(userId, uMedal);
//        }
    }

    //<editor-fold desc="Check top medal">
    String curDate = "";

    @Override
    public void doExpireTurn(int turnId) {
        boolean test = false;
        try {
            int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
            if (test || hour == 0) {
                String tmpDate = DateTime.getDateyyyyMMdd(new Date());
                if (!curDate.equals(tmpDate)) {
//                    topVuotAi();
//                    topThachdau();
//                    topLienDau();
                    curDate = tmpDate;
                }
            }
        } catch (Exception ex) {
        }
//        addTimer();
    }

    public void addTimer() {
        TimeCounter.getInstance().addQueue(new TurnInfor(this, 1, 60));
    }

    static Medal instance;

    public static Medal getInstance() {
        if (instance == null) instance = new Medal();
        return instance;
    }
    //</editor-fold>
}
