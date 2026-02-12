package monster.dao.mapping;

import lombok.Getter;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.io.Serializable;

@Entity
@Table(name = "user_hero_Top")
@Getter
@NoArgsConstructor
public class UserHeroTopEntity implements Serializable {
    @Id
    int id;
    int userId, heroId, level, tier, star, locked, lockedCrystal, lockedTrial, lockedVodau;
    String item, skills, specialItem, heroVoid;
    int treasure, treasureEffect, treasureIndex;
    int top;

    public UserHeroTopEntity(UserHeroEntity uHero, int top) {
        this.id = uHero.getId();
        this.userId = uHero.userId;
        this.heroId = uHero.getHeroId();
        this.level = uHero.getLevel();
        this.tier = uHero.getTier();
        this.star = uHero.getStar();
        this.locked = uHero.getLocked();
        this.lockedCrystal = uHero.getLockedCrystal();
        this.lockedTrial = uHero.getLockedTrial();
        this.lockedVodau = uHero.getLockedVodau();
        this.item = uHero.getItem();
        this.skills = uHero.getSkills();
        this.specialItem = uHero.getSpecialItem();
        this.heroVoid = uHero.getHeroVoid();
        this.treasure = uHero.getTreasure();
        this.treasureEffect = uHero.getTreasureEffect();
        this.treasureIndex = uHero.getTreasureIndex();
        this.top = top;
    }

    public int[] getTreasureInfo() {
        return new int[]{treasure, treasureEffect, treasureIndex};
    }
}
