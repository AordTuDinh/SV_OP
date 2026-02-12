package monster.dao.mapping;

import com.google.gson.JsonArray;
import com.google.gson.JsonPrimitive;
import grep.database.DBJPA;
import grep.helper.DateTime;
import grep.helper.GsonUtil;
import lombok.Data;
import monster.config.CfgDropItem;
import monster.config.penum.MaterialType;
import monster.dao.mapping.main.ResCampaignEntity;
import monster.server.Constans;
import monster.service.resource.ResCampaign;
import monster.service.user.Bonus;
import protocol.Pbmethod;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.util.*;

@Entity
@Table(name = "user_campaign")
@Data
public class UserCampaignEntity {
    @Id
    int userId;
    int serverId;
    int level, levelAuto;
    long gold, spirit, exp;
    long lastAward, lastLevelUp, lastLoots;
    String teamRequired, team;
    String lootItem, lootArtifact, lootArtifactShard, lootHeroShard;
    int lootPromotionStone, lootMonsterSoul, lootMagicDust, lootChaosStone, lootQuestScroll, lootSeniorQuestScroll;
    String eventDrops;

    public UserCampaignEntity() {
    }

    public UserCampaignEntity(UserEntity user) {
        this.userId = user.getId();
        this.serverId = user.getServer();
        this.level = 1;
        this.levelAuto = 0;
        this.lastAward = System.currentTimeMillis();
        this.lastLoots = System.currentTimeMillis();
        this.eventDrops = "[]";
        this.lootItem = "[]";
        this.lootArtifact = "[]";
        this.lootArtifactShard = "[]";
        this.lootHeroShard = "[]";
        this.teamRequired = "[0,-1,-1,-1,-1,-1,-1,-1]";
        this.team = Constans.DEFAULT_TEAM;
    }

    public void calculateReward() {
        if (levelAuto == 0) return;
        ResCampaignEntity campaign = ResCampaign.getCampaign(levelAuto);
        {
            long numberAward = (System.currentTimeMillis() - lastAward) / 5000;
            if (numberAward > 0) {
                gold += campaign.getGold() * numberAward;
                spirit += campaign.getSoul() * numberAward;
                exp += campaign.getExp() * numberAward;
                lastAward = lastAward + numberAward * 5000;
                ResCampaignEntity maxCampaign = ResCampaign.getCampaign(level);
                if (gold > maxCampaign.getMaxGold()) gold = maxCampaign.getMaxGold();
                if (spirit > maxCampaign.getMaxSoul()) spirit = maxCampaign.getMaxSoul();
                if (exp > maxCampaign.getMaxExp()) exp = maxCampaign.getMaxExp();
                updateAwards();
            }
        }
        {
            boolean hasAward = false;
            int numberAward = (int) ((System.currentTimeMillis() - lastLoots) / DateTime.MIN_MILLI_SECOND / 10);
            int numberLoop = numberAward > 60 ? 60 : numberAward; // 1h 6 lần, 60 -> max 10 tiếng

            for (int i = 0; i < numberLoop; i++) {
                if (!hasAward) hasAward = campaign.checkLoots(this);
                else campaign.checkLoots(this);
            }

            if (numberLoop > 0) {
                if (!hasAward) hasAward = CfgDropItem.checkEventLoots(this, numberLoop);
                else CfgDropItem.checkEventLoots(this, numberLoop);
            }

            if (hasAward) {
                lastLoots = lastLoots + numberAward * DateTime.MIN_MILLI_SECOND * 10;
                updateLoots();
            }
        }
    }

    public List<Long> getLoots() {
        List<Long> aLong = new ArrayList<>();
        if (lootItem.length() > 2) {
            Map<Integer, Integer> mItem = getMapItem(GsonUtil.parseJsonArray(lootItem));
            mItem.forEach((itemId, number) -> aLong.addAll(Bonus.view(Bonus.BONUS_ITEM, itemId, number)));
        }
        if (lootArtifact.length() > 2) {
            Map<Integer, Integer> mArtifact = getMapItem(GsonUtil.parseJsonArray(lootArtifact));
            mArtifact.forEach((artifactId, number) -> aLong.addAll(Bonus.view(Bonus.BONUS_ARTIFACT, artifactId, 1, number)));
        }
        if (lootArtifactShard.length() > 2) {
            Map<Integer, Integer> mArtifactShard = getMapItem(GsonUtil.parseJsonArray(lootArtifactShard));
            mArtifactShard.forEach((artifactShardId, number) -> aLong.addAll(Bonus.viewMaterial(MaterialType.getArtifactShard(artifactShardId), number)));
        }
        if (lootHeroShard.length() > 2) {
            Map<Integer, Integer> mHeroShard = getMapItem(GsonUtil.parseJsonArray(lootHeroShard));
            mHeroShard.forEach((heroShardId, number) -> aLong.addAll(Bonus.viewMaterial(MaterialType.getHeroShard(heroShardId), number)));
        }
        if (lootPromotionStone > 0)
            aLong.addAll(Bonus.viewMaterial(MaterialType.PROMOTION_STONE, lootPromotionStone));
        if (lootMonsterSoul > 0)
            aLong.addAll(Bonus.viewMaterial(MaterialType.MONSTER_SOUL, lootMonsterSoul));
        if (lootMagicDust > 0)
            aLong.addAll(Bonus.viewMaterial(MaterialType.MAGIC_DUST, lootMagicDust));
        if (lootChaosStone > 0)
            aLong.addAll(Bonus.viewMaterial(MaterialType.CHAOS_STONE, lootChaosStone));
        if (lootQuestScroll > 0)
            aLong.addAll(Bonus.viewMaterial(MaterialType.QUEST_SCROLL, lootQuestScroll));
        if (lootSeniorQuestScroll > 0)
            aLong.addAll(Bonus.viewMaterial(MaterialType.SENIOR_QUEST_SCROLL, lootSeniorQuestScroll));

        // Event drop
        JsonArray arrEvent = GsonUtil.parseJsonArray(eventDrops);
        for (int i = 0; i < arrEvent.size(); i += 2) {
            aLong.addAll(CfgDropItem.getEventDrop(arrEvent.get(i).getAsInt(), arrEvent.get(i + 1).getAsInt()));
        }
        return aLong;
    }

    public Map<Integer, Integer> getMapItem(JsonArray arr) {
        Map<Integer, Integer> map = new HashMap<>();
        for (int i = 0; i < arr.size(); i++) {
            if (!map.containsKey(arr.get(i).getAsInt())) map.put(arr.get(i).getAsInt(), 0);
            map.put(arr.get(i).getAsInt(), map.get(arr.get(i).getAsInt()) + 1);
        }
        return map;
    }

    public boolean addLootItem(int itemId) {
        JsonArray arr = GsonUtil.parseJsonArray(lootItem);
        if (arr.size() < 50) {
            arr.add(itemId);
            lootItem = arr.toString();
            return true;
        }
        return false;
    }

    public boolean addLootArtifact(int artifactId) {
        JsonArray arr = GsonUtil.parseJsonArray(lootArtifact);
        if (arr.size() < 50) {
            arr.add(artifactId);
            lootArtifact = arr.toString();
            return true;
        }
        return false;
    }

    public boolean addLootArtifactShard(int artifactId) {
        JsonArray arr = GsonUtil.parseJsonArray(lootArtifactShard);
        if (arr.size() < 50) {
            arr.add(artifactId);
            lootArtifactShard = arr.toString();
            return true;
        }
        return false;
    }

    public boolean addLootHeroShard(int heroShard) {
        if (heroShard >= 30001 && heroShard <= 30004) {
            heroShard = 30001 + new Random().nextInt(4);
        }
        JsonArray arr = GsonUtil.parseJsonArray(lootHeroShard);
        if (arr.size() < 50) {
            arr.add(heroShard);
            lootHeroShard = arr.toString();
            return true;
        }
        return false;
    }

    public boolean addLootQuestScroll() {
        if (lootQuestScroll < 50) {
            lootQuestScroll++;
            return true;
        }
        return false;
    }

    public boolean addLootSeniorQuestScroll() {
        if (lootSeniorQuestScroll < 50) {
            lootSeniorQuestScroll++;
            return true;
        }
        return false;
    }

    public boolean addLootPromotionStone() {
        if (lootPromotionStone < 200) {
            lootPromotionStone++;
            return true;
        }
        return false;
    }

    public boolean addLootMonsterSoul() {
        if (lootMonsterSoul < 200) {
            lootMonsterSoul += 3 + System.currentTimeMillis() % 2;
            if (lootMonsterSoul > 200) lootMonsterSoul = 200;
            return true;
        }
        return false;
    }

    public boolean addLootChaosStone() {
        if (lootChaosStone < 200) {
            lootChaosStone++;
            return true;
        }
        return false;
    }

    public boolean addLootMagicDust() {
        if (lootMagicDust < 200) {
            lootMagicDust += 5 + System.currentTimeMillis() % 2;
            if (lootMagicDust > 200) lootMagicDust = 200;
            return true;
        }
        return false;
    }

    /**
     * Thêm số lần đồ sự kiện rơi ra
     */
    public void addEventDrop(int eventId, int numberDrop) {
        JsonArray arr = GsonUtil.parseJsonArray(eventDrops);
        for (int i = 0; i < arr.size(); i += 2) {
            if (arr.get(i).getAsInt() == eventId) {
                arr.set(i + 1, new JsonPrimitive(arr.get(i + 1).getAsInt() + numberDrop));
                eventDrops = arr.toString();
                return;
            }
        }
        arr.add(eventId);
        arr.add(numberDrop);
        eventDrops = arr.toString();
    }

    public Pbmethod.ListCommonVector toProto() {
        ResCampaignEntity resCampaignEntity = ResCampaign.getCampaign(levelAuto);
        Pbmethod.ListCommonVector.Builder builder = Pbmethod.ListCommonVector.newBuilder();
        {
            ResCampaignEntity campaignEntity = ResCampaign.getCampaign(level);
            Pbmethod.CommonVector.Builder cmm = Pbmethod.CommonVector.newBuilder();
            cmm.addALong(getLoots().isEmpty() ? 0 : 1); // loot ?
            cmm.addALong(level).addALong(campaignEntity == null ? 1000 : campaignEntity.getRequireLevel()).addALong(levelAuto);
            cmm.addALong(gold).addALong(spirit).addALong(exp);
            cmm.addALong(resCampaignEntity == null ? 0 : gold * 5 / resCampaignEntity.getGold()).addALong(DateTime.HOUR_SECOND * 10);
            builder.addAVector(cmm);
        }
        {
            JsonArray arr = GsonUtil.parseJsonArray(team);
            Pbmethod.CommonVector.Builder cmm = Pbmethod.CommonVector.newBuilder();
            for (int i = 0; i < arr.size(); i++) cmm.addALong(arr.get(i).getAsInt());
            builder.addAVector(cmm);
        }
        return builder.build();
    }

    public void updateAwards() {
        DBJPA.update("user_campaign", Arrays.asList("gold", gold, "exp", exp, "spirit", spirit, "last_award", lastAward), Arrays.asList("user_id", userId));
    }

    public void updateLoots() {
        DBJPA.update("user_campaign", Arrays.asList("loot_item", lootItem, "loot_artifact", lootArtifact, "loot_artifact_shard", lootArtifactShard, "loot_hero_shard", lootHeroShard,
                "loot_promotion_stone", lootPromotionStone, "loot_monster_soul", lootMonsterSoul, "loot_magic_dust", lootMagicDust, "loot_chaos_stone", lootChaosStone,
                "loot_quest_scroll", lootQuestScroll, "loot_senior_quest_scroll", lootSeniorQuestScroll, "last_loots", lastLoots,
                "event_drops", eventDrops), Arrays.asList("user_id", userId));
    }

    public boolean resetAwards() {
        if (DBJPA.update("user_campaign", Arrays.asList("gold", 0, "exp", 0, "spirit", 0), Arrays.asList("user_id", userId))) {
            gold = 0;
            exp = 0;
            spirit = 0;
            return true;
        }
        return false;
    }

    public boolean resetLoots() {
        if (DBJPA.update("user_campaign", Arrays.asList("loot_item", "[]", "loot_artifact", "[]", "loot_artifact_shard", "[]", "loot_hero_shard", "[]",
                "loot_promotion_stone", 0, "loot_monster_soul", 0, "loot_magic_dust", 0, "loot_chaos_stone", 0,
                "loot_quest_scroll", 0, "loot_senior_quest_scroll", 0, "event_drops", "[]"), Arrays.asList("user_id", userId))) {
            lootItem = "[]";
            lootArtifact = "[]";
            lootArtifactShard = "[]";
            lootHeroShard = "[]";
            lootPromotionStone = 0;
            lootMonsterSoul = 0;
            lootMagicDust = 0;
            lootChaosStone = 0;
            lootQuestScroll = 0;
            lootSeniorQuestScroll = 0;
            eventDrops = "[]";
            return true;
        }
        return false;
    }
}
