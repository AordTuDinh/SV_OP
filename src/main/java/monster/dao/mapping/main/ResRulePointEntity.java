package monster.dao.mapping.main;

import com.google.gson.Gson;
import grep.helper.GsonUtil;
import lombok.Getter;
import monster.object.PointDescHeroEntity;

import javax.persistence.*;

@Entity
@Table(name = "dson_main.res_rule_point")
@Getter
public class ResRulePointEntity {
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Id
    int ruleId;
    String desc;
    String quality1;
    String quality2;
    String quality3;

    public String getEffect(int quality, int heroKey, int clazz, int faction) {
        switch (quality) {
            case 1:
                PointDescHeroEntity[] aEffect = new Gson().fromJson(quality1, PointDescHeroEntity[].class);
                aEffect[0].faction = faction;
                aEffect[0].clazz = clazz;
                return GsonUtil.toJson(aEffect);
            case 2:
                aEffect = new Gson().fromJson(quality2, PointDescHeroEntity[].class);
                aEffect[0].faction = faction;
                aEffect[1].clazz = clazz;
                return GsonUtil.toJson(aEffect);
            case 3:
                aEffect = new Gson().fromJson(quality3, PointDescHeroEntity[].class);
                aEffect[0].faction = faction;
                aEffect[1].clazz = clazz;
                aEffect[2].hero = heroKey;
                return GsonUtil.toJson(aEffect);
        }

        return null;
    }
}
