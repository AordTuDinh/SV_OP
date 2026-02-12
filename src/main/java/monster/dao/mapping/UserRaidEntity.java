package monster.dao.mapping;

import grep.database.DBJPA;
import grep.helper.DateTime;
import lombok.Data;
import net.sf.json.JSONArray;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.util.Date;

@Entity
@Table(name = "user_raid")
@Data
public class UserRaidEntity {
    @Id
    int userId;
    String numberAttack, numberBuyAttack;
    String curDate;

    public UserRaidEntity() {

    }

    public UserRaidEntity(int userId) {
        this.userId = userId;
        this.curDate = DateTime.getDateyyyyMMdd(new Date());
        this.numberAttack = "[2,2,2]";
        this.numberBuyAttack = "[0,0,0]";
    }

    public void checkRefresh() {
        if (!DateTime.getDateyyyyMMdd(new Date()).equals(curDate)) {
            this.curDate = DateTime.getDateyyyyMMdd(new Date());
            this.numberAttack = "[2,2,2]";
            this.numberBuyAttack = "[0,0,0]";
            DBJPA.update(this);
        }
    }

    public int getNumberAttack(int index) {
        return JSONArray.fromObject(numberAttack).getInt(index);
    }

    public int getNumberBuyAttack(int index) {
        return JSONArray.fromObject(numberBuyAttack).getInt(index);
    }
}
