package monster.dao.mapping.main;

import com.google.gson.Gson;
import grep.helper.GsonUtil;
import lombok.Data;
import monster.object.PointDescArtifactEntity;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.Transient;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "res_artifact")
@Data
public class ResArtifactEntity {
    @Id
    int id;
    String name, effect1, effect2, effect3, effect4, effect5, effect6;
    int quality;
    int release;
    String sellPrice;

    @Transient
    List<PointDescArtifactEntity[]> aEffect;

    public void init() {
        aEffect = new ArrayList<>();
        aEffect.add(new Gson().fromJson(effect1, PointDescArtifactEntity[].class));
        aEffect.add(new Gson().fromJson(effect2, PointDescArtifactEntity[].class));
        aEffect.add(new Gson().fromJson(effect3, PointDescArtifactEntity[].class));
        aEffect.add(new Gson().fromJson(effect4, PointDescArtifactEntity[].class));
        aEffect.add(new Gson().fromJson(effect5, PointDescArtifactEntity[].class));
        aEffect.add(new Gson().fromJson(effect6, PointDescArtifactEntity[].class));
    }

    public int getPrice(int star) {
        return GsonUtil.parseJsonArray(sellPrice).get(star - 1).getAsInt();
    }

    public PointDescArtifactEntity[] getPointEffect(int star) {
        return aEffect.get(star - 1);
    }
}
