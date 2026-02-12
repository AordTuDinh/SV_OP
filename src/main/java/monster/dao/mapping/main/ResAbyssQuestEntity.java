package monster.dao.mapping.main;

import lombok.Getter;
import lombok.NoArgsConstructor;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;

@Entity
@Table(name = "dson_main.res_abyss_quest")
@NoArgsConstructor
public class ResAbyssQuestEntity implements Serializable {
    @Getter
    @Id
    private int questId;
    @Getter
    private int typeId;
    @Getter
    private String nameKey;
    @Getter
    private String title;
    @Getter
    private int typeDataIndex;

    public ResAbyssQuestEntity(int typeId, String nameKey, String title) {
        this.typeId = typeId;
        this.title = title;
        this.nameKey = nameKey;
        this.typeDataIndex = -1;
    }

    public ResAbyssQuestEntity(int typeId, String nameKey, String title, int typeDataIndex) {
        this.typeId = typeId;
        this.title = title;
        this.nameKey = nameKey;
        this.typeDataIndex = typeDataIndex;
    }
}
