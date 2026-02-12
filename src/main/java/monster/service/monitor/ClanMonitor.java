package monster.service.monitor;

import monster.dao.mapping.ClanEntity;

import java.util.HashMap;
import java.util.Map;

public class ClanMonitor {
    public static Map<Integer, ClanEntity> mClan = new HashMap<>();
    public static Map<Integer, ClanSync> mClanSync = new HashMap<>();

    public static ClanEntity getClan(int clanId) {
        return getClanSync(clanId).getClan(clanId);
    }

    private static synchronized ClanSync getClanSync(int clanId) {
        if (!mClanSync.containsKey(clanId)) {
            mClanSync.put(clanId, new ClanSync(clanId));
        }
        return mClanSync.get(clanId);
    }

    public static synchronized void destroyClan(ClanEntity clan) {
        mClan.remove(clan.getId());
        mClanSync.remove(clan.getId());
    }

    public static int getClanAvatar(int clan) {
        ClanEntity clanEntity = getClan(clan);
        return clanEntity == null ? 0 : clanEntity.getAvatar();
    }

}
