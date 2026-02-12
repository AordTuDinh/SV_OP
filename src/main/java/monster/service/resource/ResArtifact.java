package monster.service.resource;

import grep.database.DBJPA;
import monster.config.CfgServer;
import monster.dao.mapping.main.ResArtifactEntity;
import monster.dao.mapping.main.ResItemEntity;
import monster.service.db.DBResource;

import java.util.*;
import java.util.stream.Collectors;

public class ResArtifact {
    public static final int SLOT_ID = 4, SLOT_STAR = 5;
    static Map<Integer, ResArtifactEntity> mArtifact = new HashMap<>();
    static List<ResArtifactEntity> aArtifact = new ArrayList<>();

    public static ResArtifactEntity getArtifactByQuality(int quality) {
        List<ResArtifactEntity> artifacts = aArtifact.stream().filter(artifact -> artifact.getQuality() == quality).collect(Collectors.toList());
        return artifacts.get(new Random().nextInt(artifacts.size()));
    }

    public static ResArtifactEntity getArtifact(int artifactId) {
        return mArtifact.get(artifactId);
    }

    public static List<ResArtifactEntity> getListArtifactByQuality(int quality) {
        List<ResArtifactEntity> lstResArtifact = new ArrayList<ResArtifactEntity>();
        for (ResArtifactEntity artifact : mArtifact.values()) {
            if (quality == artifact.getQuality()) {
                lstResArtifact.add(artifact);
            }
        }

        return lstResArtifact;
    }

    public static void init() {
        aArtifact = DBResource.getInstance().getList(CfgServer.DB_MAIN + "res_artifact", ResArtifactEntity.class);
        mArtifact.clear();
        aArtifact.forEach(artifact -> mArtifact.put(artifact.getId(), artifact));
        aArtifact.forEach(ResArtifactEntity::init);
    }
}
