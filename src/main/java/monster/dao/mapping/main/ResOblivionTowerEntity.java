package monster.dao.mapping.main;

import com.google.gson.JsonArray;
import grep.helper.GsonUtil;
import grep.helper.StringHelper;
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
import java.util.Arrays;
import java.util.List;

@Entity
@Table(name = "res_oblivion_tower")
@Data
public class ResOblivionTowerEntity {
    @Id
    int id;
    int monsterLevel; // , power
    int slot1_id, slot2_id, slot3_id, slot4_id, slot5_id, slot6_id;
    Integer gold, promostone, heroShardId, heroShardNum;
    Integer item, itemUse, itemUseNumber, shard, shardNumber;
    String level;

    @Transient
    List<Long> aBonus;
    @Transient
    HeroInfoEntity[] aMonster;

    public HeroInfoEntity[] getAMonster() {
        if (aMonster == null) {
            aMonster = new HeroInfoEntity[6];

            List<Integer> monsterIds = Arrays.asList(slot1_id, slot2_id, slot3_id, slot4_id, slot5_id, slot6_id);
            if (StringHelper.isEmpty(level)) {
                for (int i = 0; i < monsterIds.size(); i++) {
                    ResMonsterEntity monster = ResMonster.getMonster(monsterIds.get(i));
                    if (monster != null) {
                        aMonster[i] = monster.get(MonsterType.TOWER_OBLIVION).toHeroInfo().setLevel(monsterLevel);
                    }
                }
            } else {
                int setLevel = new Integer(level);
//                JsonArray arrLevel = GsonUtil.parseJsonArray(level);
                for (int i = 0; i < monsterIds.size(); i++) {
                    ResMonsterEntity monster = ResMonster.getMonster(monsterIds.get(i));
                    if (monster != null) {
                        monster.setLevel(setLevel);
                        monster.init();
                        aMonster[i] = monster.get(MonsterType.TOWER_OBLIVION).toHeroInfo();
                    }
                }
            }

//            if (ResMonster.getMonster(slot1_id) != null)
//                aMonster[0] = ResMonster.getMonster(slot1_id).get(MonsterType.TOWER_OBLIVION).toHeroInfo().setLevel(monsterLevel);
//            if (ResMonster.getMonster(slot2_id) != null)
//                aMonster[1] = ResMonster.getMonster(slot2_id).get(MonsterType.TOWER_OBLIVION).toHeroInfo().setLevel(monsterLevel);
//            if (ResMonster.getMonster(slot3_id) != null)
//                aMonster[2] = ResMonster.getMonster(slot3_id).get(MonsterType.TOWER_OBLIVION).toHeroInfo().setLevel(monsterLevel);
//            if (ResMonster.getMonster(slot4_id) != null)
//                aMonster[3] = ResMonster.getMonster(slot4_id).get(MonsterType.TOWER_OBLIVION).toHeroInfo().setLevel(monsterLevel);
//            if (ResMonster.getMonster(slot5_id) != null)
//                aMonster[4] = ResMonster.getMonster(slot5_id).get(MonsterType.TOWER_OBLIVION).toHeroInfo().setLevel(monsterLevel);
//            if (ResMonster.getMonster(slot6_id) != null)
//                aMonster[5] = ResMonster.getMonster(slot6_id).get(MonsterType.TOWER_OBLIVION).toHeroInfo().setLevel(monsterLevel);
        }
        return aMonster;
    }

    public void init() {
        aBonus = new ArrayList<>();
        if (gold != null && gold > 0) aBonus.addAll(Bonus.view(Bonus.BONUS_GOLD, gold));
        if (promostone != null && promostone > 0)
            aBonus.addAll(Bonus.viewMaterial(MaterialType.PROMOTION_STONE, promostone));
        if (heroShardId != null && heroShardId > 0 && heroShardNum != null && heroShardNum > 0)
            aBonus.addAll(Bonus.viewHeroShard(heroShardId, heroShardNum));
        if (shard != null && shard > 0 && shardNumber != null && shardNumber > 0)
            aBonus.addAll(Bonus.viewHeroShard(shard, shardNumber));
        if (item != null)
            aBonus.addAll(Bonus.view(Bonus.BONUS_ITEM, item, 1));
        if (itemUseNumber != null && itemUseNumber > 0 && itemUse != null && itemUse > 0) {
            aBonus.addAll(Bonus.viewMaterial(MaterialType.getUsedItem(itemUse), itemUseNumber));
        }
    }
}
