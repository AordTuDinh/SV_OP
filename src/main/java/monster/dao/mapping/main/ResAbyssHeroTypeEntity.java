package monster.dao.mapping.main;

import lombok.Getter;
import lombok.NoArgsConstructor;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;

@Entity
@Table(name = "dson_main.res_abyss_hero")
@NoArgsConstructor
@Getter
public class ResAbyssHeroTypeEntity {
    @Id
    int typeId;
    long heroId;
    int heroKey;
    int userId;
    String artifact;
    String skills;
    int treasure, treasureEffect, treasureIndex;
    int isPet;
    String timeGetArena;

    public ResAbyssHeroTypeEntity(long heroId, int heroKey, int userId, int isPet, String timeGetArena) {
        this.heroId = heroId;
        this.heroKey = heroKey;
        this.userId = userId;
        this.isPet = isPet;
        this.timeGetArena = timeGetArena;
    }
}
