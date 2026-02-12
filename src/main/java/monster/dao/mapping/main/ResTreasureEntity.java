package monster.dao.mapping.main;

import com.google.gson.Gson;
import grep.helper.StringHelper;
import lombok.Data;
import monster.config.penum.MaterialType;
import monster.object.PointDescArtifactEntity;
import monster.service.battle.common.config.HeroType;
import monster.service.user.Bonus;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.Transient;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Entity
@Table(name = "res_artifact")
@Data
public class ResTreasureEntity {
    @Id
    int id;
    int typeStone, star;
    String effect1, effect2, effect3;
    String oldEffect1, oldEffect2, oldEffect3;
    int upgradeCostGold, upgradeCostDust;
    int convertCostGold, convertCostDust;
    int gemRetainEffect;

    @Transient
    int totalUsedGold, totalUsedMagicDust;
    @Transient
    List<String[]> aDescEffect = new ArrayList<>();
    @Transient
    List<PointDescArtifactEntity[]> aPointDesc;

    public PointDescArtifactEntity getPointDesc(int effect, int effectIndex) {
        return aPointDesc.get(effect)[effectIndex];
    }

    public String getDescription(int effect, int effectIndex) {
        return getPointDesc(effect, effectIndex).toString();
        //return aDescEffect.get(effect)[effectIndex];
    }

    public List<Long> getConvertPrice() {
        List<Long> aLong = new ArrayList<>();
        aLong.addAll(Bonus.viewGold(convertCostGold));
        aLong.addAll(Bonus.viewMaterial(MaterialType.MAGIC_DUST, convertCostDust));
        return aLong;
    }

    public List<Long> getUpgradePrice(boolean isLock, HeroType heroFaction) {
        List<Long> aLong = new ArrayList<>();
        aLong.addAll(Bonus.viewGold(upgradeCostGold));
        aLong.addAll(Bonus.viewMaterial(MaterialType.MAGIC_DUST, upgradeCostDust));
        if (isLock) {
            aLong.addAll(Bonus.viewGem(gemRetainEffect));
        }
        if (id == 20) { // đá mới cần thêm nguyên liệu mới
            aLong.addAll(Bonus.view(Bonus.BONUS_MATERIAL, MaterialType.TYPE_USED_ITEM, Arrays.asList(72, 73, 74, 75, 76, 77).get(heroFaction.value - 1), 10));
        } else if (id == 21) {
            aLong.addAll(Bonus.view(Bonus.BONUS_MATERIAL, MaterialType.TYPE_USED_ITEM, Arrays.asList(78, 79, 80, 81, 82, 83).get(heroFaction.value - 1), 10));
        } else if (id == 22) {
            aLong.addAll(Bonus.view(Bonus.BONUS_MATERIAL, MaterialType.TYPE_USED_ITEM, Arrays.asList(84, 85, 86, 87, 88, 89).get(heroFaction.value - 1), 10));
        }
        return aLong;
    }

    public void init() {
        aDescEffect = new ArrayList<>();
        aDescEffect.add(oldEffect1.split("\n"));
        aDescEffect.add(oldEffect2.split("\n"));
        aDescEffect.add(StringHelper.isEmpty(oldEffect3) ? new String[]{} : oldEffect3.split("\n"));

        aPointDesc = new ArrayList<>();
        aPointDesc.add(new Gson().fromJson(effect1, PointDescArtifactEntity[].class));
        aPointDesc.add(new Gson().fromJson(effect2, PointDescArtifactEntity[].class));
        aPointDesc.add(new Gson().fromJson(effect3, PointDescArtifactEntity[].class));
    }

}
