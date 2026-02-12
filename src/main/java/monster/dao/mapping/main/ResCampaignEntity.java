package monster.dao.mapping.main;

import grep.helper.DateTime;
import grep.helper.StringHelper;
import grep.log.Logs;
import lombok.Data;
import monster.config.CfgDropItem;
import monster.config.penum.MaterialType;
import monster.config.penum.MonsterType;
import monster.dao.mapping.UserCampaignEntity;
import monster.service.resource.ResMonster;
import monster.service.user.Bonus;
import net.sf.json.JSONArray;
import net.sf.json.JSONObject;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.Transient;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@Entity
@Table(name = "res_campaign")
@Data
public class ResCampaignEntity {
    @Id
    int id;
    Integer requireLevel;
    String lootItem2, lootArtifact, outputOld, monsterId, monsterPosition;
    Integer lootArtifactFrag, lootHeroShard, lootPromoStone, lootBasicQuestScroll, lootSeniorQuestScroll;
    Integer lootMonsterSoul, lootChaosStone, lootMagicDust;
    String winReward;

    @Transient
    int gold, exp, soul;
    @Transient
    int maxGold, maxExp, maxSoul;
    @Transient
    List<Double> dropItems = new ArrayList<>();
    @Transient
    List<Double> dropArtifact = new ArrayList<>();
    @Transient
    ResMonsterEntity[] aMonster;

    public ResMonsterEntity[] getAMonster() {
        if (aMonster == null) {
            aMonster = new ResMonsterEntity[6];
            JSONArray arrMonster = JSONArray.fromObject(monsterId);
            JSONArray arrMonsterPosition = JSONArray.fromObject(monsterPosition);
            if (!arrMonster.isEmpty() && !arrMonsterPosition.isEmpty()) {
                for (int i = 0; i < arrMonster.size(); i++) {
                    aMonster[arrMonsterPosition.getInt(i) - 1] = ResMonster.getMonster(arrMonster.getInt(i)).get(MonsterType.CAMPAIGN);
                }
            }
        }
        return aMonster;
    }

    public void init() {
        try {
            if (outputOld != null) {
                JSONObject obj = JSONObject.fromObject(outputOld);
                gold = obj.getInt("aG");
                exp = obj.getInt("exp");
                soul = obj.getInt("soul");
                maxGold = gold * (int) (DateTime.HOUR_SECOND * 2f);
                maxExp = exp * (int) (DateTime.HOUR_SECOND * 2f);
                maxSoul = soul * (int) (DateTime.HOUR_SECOND * 2f);
            }
            if (lootItem2 != null) {
                JSONArray arr = JSONArray.fromObject(String.format("[%s]", lootItem2));
                for (int i = 0; i < arr.size(); i++) {
                    JSONObject obj = arr.getJSONObject(i);
                    dropItems.add(obj.getDouble("id"));
                    dropItems.add(obj.getDouble("rate"));
                }
            }
            if (lootArtifact != null) {
                JSONArray arr = JSONArray.fromObject(String.format("[%s]", lootArtifact));
                for (int i = 0; i < arr.size(); i++) {
                    JSONObject obj = arr.getJSONObject(i);
                    dropArtifact.add(obj.getDouble("id"));
                    dropArtifact.add(obj.getDouble("rate"));
                }
            }
        } catch (Exception ex) {
            Logs.error(ex);
        }
    }

    public boolean checkLoots(UserCampaignEntity uCampaign) {
        Double ran = new Random().nextDouble() * 100;
        double totalRate = 0;
        for (int i = 0; i < dropItems.size(); i += 2) {
            totalRate += dropItems.get(i + 1);
            if (ran < totalRate) {
                uCampaign.addLootItem(dropItems.get(i).intValue());
                return true;
            }
        }
        for (int i = 0; i < dropArtifact.size(); i += 2) {
            totalRate += dropArtifact.get(i + 1) * 100;
            if (ran < totalRate) {
                uCampaign.addLootArtifact(dropArtifact.get(i).intValue());
                return true;
            }
        }
        if (lootArtifactFrag != null && lootArtifactFrag != 0) {
            totalRate += MaterialType.getArtifactShard(lootArtifactFrag).rate;
            if (ran < totalRate) {
                uCampaign.addLootArtifactShard(lootArtifactFrag);
                return true;
            }
        }
        if (lootHeroShard != null && lootHeroShard != 0) {
            totalRate += MaterialType.getHeroShard(lootHeroShard).rate;
            if (ran < totalRate) {
                uCampaign.addLootHeroShard(lootHeroShard);
                return true;
            }
        }
        if (lootPromoStone != null && lootPromoStone != 0) {
            totalRate += MaterialType.PROMOTION_STONE.rate;
            if (ran < totalRate) {
                uCampaign.addLootPromotionStone();
                return true;
            }
        }
        if (lootChaosStone != null && lootChaosStone != 0) {
            totalRate += MaterialType.CHAOS_STONE.rate;
            if (ran < totalRate) {
                uCampaign.addLootChaosStone();
                return true;
            }
        }
        if (lootMagicDust != null && lootMagicDust != 0) {
            totalRate += MaterialType.MAGIC_DUST.rate;
            if (ran < totalRate) {
                uCampaign.addLootMagicDust();
                return true;
            }
        }
        if (lootBasicQuestScroll != null && lootBasicQuestScroll != 0) {
            totalRate += MaterialType.QUEST_SCROLL.rate;
            if (ran < totalRate) {
                uCampaign.addLootQuestScroll();
                return true;
            }
        }
        if (lootSeniorQuestScroll != null && lootSeniorQuestScroll != 0) {
            totalRate += MaterialType.SENIOR_QUEST_SCROLL.rate;
            if (ran < totalRate) {
                uCampaign.addLootSeniorQuestScroll();
                return true;
            }
        }
        if (lootMonsterSoul != null && lootMonsterSoul != 0) {
            totalRate += MaterialType.MONSTER_SOUL.rate;
            if (ran < totalRate) {
                uCampaign.addLootMonsterSoul();
                return true;
            }
        }

        return false;
    }

    public List<Long> getWinBonus() {
        List<Long> aLong = new ArrayList<>();
        if (!StringHelper.isEmpty(winReward)) {
            JSONObject obj = JSONObject.fromObject(winReward);
            if (obj.containsKey("exp")) aLong.addAll(Bonus.view(Bonus.BONUS_EXP, obj.getInt("exp")));
            if (obj.containsKey("gold")) aLong.addAll(Bonus.view(Bonus.BONUS_GOLD, obj.getInt("gold")));
            if (obj.containsKey("spirit")) aLong.addAll(Bonus.viewMaterial(MaterialType.SPIRIT, obj.getInt("spirit")));
            if (obj.containsKey("itemId")) aLong.addAll(Bonus.view(Bonus.BONUS_ITEM, obj.getInt("itemId"), 1));
            if (obj.containsKey("itemShardId"))
                aLong.addAll(Bonus.view(Bonus.BONUS_MATERIAL, MaterialType.TYPE_HERO_SHARD, obj.getInt("itemShardId"), 50));
        }
        return aLong;
    }

    public int getRequireLevel() {
        return requireLevel == null ? 1000 : requireLevel;
    }
}
