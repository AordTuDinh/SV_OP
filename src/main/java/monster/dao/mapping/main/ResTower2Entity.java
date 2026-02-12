package monster.dao.mapping.main;

import com.google.gson.JsonArray;
import grep.helper.GsonUtil;
import lombok.Data;
import monster.config.penum.MaterialType;
import monster.config.penum.MonsterType;
import monster.service.battle.common.entity.HeroInfoEntity;
import monster.service.resource.ResMonster;
import monster.service.user.Bonus;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.Transient;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "res_tower2")
@Data
public class ResTower2Entity {
    @Id
    int id;
    int monsterLevel;
    String level1, level2, team1, team2;
    String bonus, dailyBonus;
    Integer gold, promostone, heroShardId, heroShardNum;
    Integer item, itemUse, itemUseNumber, shard, shardNumber;

//    @Transient
//    List<Long> aBonus;
    @Transient
    HeroInfoEntity[] aMonster;

    public HeroInfoEntity[] getAMonster() {
        if (aMonster == null) {
            aMonster = new HeroInfoEntity[12];
            {
                JsonArray arrLevel = GsonUtil.parseJsonArray(level1);
                JsonArray arr = GsonUtil.parseJsonArray(team1);
                for (int i = 0; i < arr.size(); i++) {
                    ResMonsterEntity monster = ResMonster.getMonster(arr.get(i).getAsInt());
                    if (monster != null) {
                        monster.setLevel(arrLevel.get(i).getAsInt());
                        monster.setLevelShow(monsterLevel);
                        monster.init();
                        aMonster[i] = monster.get(MonsterType.TOWER2).toHeroInfo();
                    }
                }
            }
            {
                JsonArray arrLevel = GsonUtil.parseJsonArray(level2);
                JsonArray arr = GsonUtil.parseJsonArray(team2);
                for (int i = 0; i < arr.size(); i++) {
                    ResMonsterEntity monster = ResMonster.getMonster(arr.get(i).getAsInt());
                    if (monster != null) {
                        monster.setLevel(arrLevel.get(i).getAsInt());
                        monster.setLevelShow(monsterLevel);
                        monster.init();
                        aMonster[6 + i] = monster.get(MonsterType.TOWER2).toHeroInfo();
                    }
                }
            }
        }
        return aMonster;
    }

//    public void init() {
//        aBonus = new ArrayList<>();
//        if (gold != null && gold > 0) aBonus.addAll(Bonus.view(Bonus.BONUS_GOLD, gold));
//        if (promostone != null && promostone > 0)
//            aBonus.addAll(Bonus.viewMaterial(MaterialType.PROMOTION_STONE, promostone));
//        if (heroShardId != null && heroShardId > 0 && heroShardNum != null && heroShardNum > 0)
//            aBonus.addAll(Bonus.viewHeroShard(heroShardId, heroShardNum));
//        if (shard != null && shard > 0 && shardNumber != null && shardNumber > 0)
//            aBonus.addAll(Bonus.viewHeroShard(shard, shardNumber));
//        if (item != null)
//            aBonus.addAll(Bonus.view(Bonus.BONUS_ITEM, item, 1));
//        if (itemUseNumber != null && itemUseNumber > 0 && itemUse != null && itemUse > 0) {
//            aBonus.addAll(Bonus.viewMaterial(MaterialType.getUsedItem(itemUse), itemUseNumber));
//        }
//    }
}
