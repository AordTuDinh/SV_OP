package monster.dao.mapping.main;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import monster.config.CfgAbyss;
import monster.config.CfgArenaSwap;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Entity
@Table(name = "dson_main.res_abyss_formation")
@NoArgsConstructor
@Getter
public class ResAbyssFormationEntity {
    @Id
    int id;
    int slot1, slot2, slot3, slot4, slot5, slot6, pet;
    @Setter
    int win, loose;

    public List<Integer> getAllHeroKey() {
        int heroKey1 = CfgAbyss.resAbyssHeroTypeMapByTypeId.get(slot1).getHeroKey();
        int heroKey2 = CfgAbyss.resAbyssHeroTypeMapByTypeId.get(slot2).getHeroKey();
        int heroKey3 = CfgAbyss.resAbyssHeroTypeMapByTypeId.get(slot3).getHeroKey();
        int heroKey4 = CfgAbyss.resAbyssHeroTypeMapByTypeId.get(slot4).getHeroKey();
        int heroKey5 = CfgAbyss.resAbyssHeroTypeMapByTypeId.get(slot5).getHeroKey();
        int heroKey6 = CfgAbyss.resAbyssHeroTypeMapByTypeId.get(slot6).getHeroKey();
        return new ArrayList<>(Arrays.asList(heroKey1, heroKey2, heroKey3, heroKey4, heroKey5, heroKey6));
    }
}
