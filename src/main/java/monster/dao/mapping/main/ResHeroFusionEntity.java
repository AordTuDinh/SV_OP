package monster.dao.mapping.main;

import lombok.Data;
import monster.dao.mapping.UserHeroEntity;
import monster.service.battle.common.config.HeroType;
import monster.service.resource.ResHero;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "res_hero_fusion")
@Data
public class ResHeroFusionEntity {
    @Id
    int id;
    int heroId;
    int materialHero1, materialHero2, materialHero3;
    int numberRequire1, numberRequire2, numberRequire3, numberRequire4;

    public boolean checkFoodHeroNew(Map<Integer, UserHeroEntity> mHero, UserHeroEntity mainHero, List<Integer> aInt) {
        if (numberRequire1 != 1) return false;
        if (materialHero1 != mainHero.getHeroId()) return false;

        if (mainHero.getStar() == 4) { // 4->5
            HeroType mainFaction = ResHero.getHero(mainHero.getHeroId()).getHeroFaction();
            if (aInt.size() + 1 != 12) return false;

            if (mainHero.getHeroId() != aInt.get(0)) return false;

            for (int i = 1; i <= 6; i++) {
                ResHeroEntity sourceHero = ResHero.getHero(mHero.get(aInt.get(i)).getHeroId());
                if (sourceHero.getStar() != 4 || mainFaction != sourceHero.getHeroFaction()) return false;
            }
            for (int i = 7; i <= 10; i++) {
                ResHeroEntity sourceHero = ResHero.getHero(mHero.get(aInt.get(i)).getHeroId());
                if (sourceHero.getStar() != 3 || mainFaction != sourceHero.getHeroFaction()) return false;
            }
        } else if (mainHero.getStar() == 5) {
            HeroType mainFaction = ResHero.getHero(mainHero.getHeroId()).getHeroFaction();
            if (aInt.size() + 1 != 7) return false;

            if (mainHero.getHeroId() != aInt.get(0)) return false;

            for (int i = 1; i <= 5; i++) {
                ResHeroEntity sourceHero = ResHero.getHero(mHero.get(aInt.get(i)).getHeroId());
                if (sourceHero.getStar() != 5 || mainFaction != sourceHero.getHeroFaction()) return false;
            }
        }

        return true;
    }

    public boolean checkFoodHero(Map<Integer, UserHeroEntity> mHero, UserHeroEntity mainHero, List<Integer> aInt) {
        if (numberRequire1 != 1) return false;
        if (materialHero1 != mainHero.getHeroId()) return false;

        int index = 0;
        for (int i = 0; i < numberRequire2; i++)
            if (mHero.get(aInt.get(index++)).getHeroId() != materialHero2) return false;

        for (int i = 0; i < numberRequire3; i++)
            if (mHero.get(aInt.get(index++)).getHeroId() != materialHero3) return false;

        int star = ResHero.getHero(heroId).getStar();
        for (int i = 0; i < numberRequire4; i++)
            if (mHero.get(aInt.get(index++)).getStar() + 1 != star) return false;
        return true;
    }
}
