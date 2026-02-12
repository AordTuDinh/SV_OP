package monster.service.resource;

import grep.database.DBJPA;
import monster.config.CfgServer;
import monster.dao.mapping.main.ResCampaignEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ResCampaign {
    static Map<Integer, ResCampaignEntity> mCampaign = new HashMap<>();
    static List<ResCampaignEntity> aCampaign = new ArrayList<>();

    public static ResCampaignEntity getCampaign(int id) {
        return mCampaign.get(id);
    }

    public static void init() {
        aCampaign = DBJPA.getList(CfgServer.DB_MAIN + "res_campaign", ResCampaignEntity.class);
        mCampaign.clear();
        aCampaign.forEach(campaign -> mCampaign.put(campaign.getId(), campaign));
    }

    public static void lazyInit() {
        aCampaign.forEach(campaign -> campaign.init());
    }
}
