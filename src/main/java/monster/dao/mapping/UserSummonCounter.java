package monster.dao.mapping;

import grep.database.DBJPA;
import lombok.*;
import monster.service.battle.common.config.HeroType;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;
import java.util.Arrays;

@Entity
@Table(name = "user_summon_counter")
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Data
public class UserSummonCounter implements Serializable {
    @Id
    int userId;
    int orbAbyss, orbShadow, orbForest, orbFortress, orbDl;
    int orbAbyssNoss, orbForestNoss, orbFortressNoss, orbShadowNoss;
    int heroicGod, ssl1, ssl2, shardGod;

    public UserSummonCounter setHeroicGod(int number) {
        heroicGod = number;
        return this;
    }

    public UserSummonCounter setSsl1(int number) {
        ssl1 = number;
        return this;
    }

    public UserSummonCounter setSsl2(int number) {
        ssl2 = number;
        return this;
    }

    public UserSummonCounter setShardGod(int number) {
        shardGod = number;
        return this;
    }

    public int getOrbNumber(HeroType faction) {
        switch (faction) {
            case FACTION_ABYSS:
                return orbAbyss;
            case FACTION_FOREST:
                return orbForest;
            case FACTION_FORTRESS:
                return orbFortress;
            case FACTION_SHADOW:
                return orbShadow;
            case FACTION_DARK:
            case FACTION_LIGHT:
                return orbDl;
        }
        return 0;
    }

    public int getOrbNumberNoss(HeroType faction) {
        faction = HeroType.FACTION_ABYSS; // đổi sang đếm chung
        switch (faction) {
            case FACTION_ABYSS:
                return orbAbyssNoss;
            case FACTION_FOREST:
                return orbForestNoss;
            case FACTION_FORTRESS:
                return orbFortressNoss;
            case FACTION_SHADOW:
                return orbShadowNoss;
        }
        return 0;
    }

    public UserSummonCounter setOrbNumber(HeroType faction, int number) {
        switch (faction) {
            case FACTION_ABYSS:
                orbAbyss = number;
                break;
            case FACTION_FOREST:
                orbForest = number;
                break;
            case FACTION_FORTRESS:
                orbFortress = number;
                break;
            case FACTION_SHADOW:
                orbShadow = number;
                break;
            case FACTION_DARK:
            case FACTION_LIGHT:
                orbDl = number;
                break;
        }
        return this;
    }

    public boolean updateNoSSCounter(HeroType faction, int numberNoSS) {
        faction = HeroType.FACTION_ABYSS; // đổi sang đếm chung
        switch (faction) {
            case FACTION_ABYSS:
                if (DBJPA.update("user_summon_counter", Arrays.asList("orb_abyss_noss", numberNoSS), Arrays.asList("user_id", userId))) {
                    orbAbyssNoss = numberNoSS;
                    return true;
                }
                break;
            case FACTION_FOREST:
                if (DBJPA.update("user_summon_counter", Arrays.asList("orb_forest_noss", numberNoSS), Arrays.asList("user_id", userId))) {
                    orbForest = numberNoSS;
                    return true;
                }
                break;
            case FACTION_FORTRESS:
                if (DBJPA.update("user_summon_counter", Arrays.asList("orb_fortress_noss", numberNoSS), Arrays.asList("user_id", userId))) {
                    orbFortressNoss = numberNoSS;
                    return true;
                }
                break;
            case FACTION_SHADOW:
                if (DBJPA.update("user_summon_counter", Arrays.asList("orb_shadow_noss", numberNoSS), Arrays.asList("user_id", userId))) {
                    orbShadowNoss = numberNoSS;
                    return true;
                }
                break;
        }
        return true;
    }

    public boolean update() {
        return DBJPA.update(this);
    }
}
