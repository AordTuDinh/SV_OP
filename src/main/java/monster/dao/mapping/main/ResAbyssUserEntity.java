package monster.dao.mapping.main;

import lombok.Getter;
import lombok.NoArgsConstructor;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;

@Entity
@Table(name = "dson_main.res_abyss_quest")
@NoArgsConstructor
@Getter
public class ResAbyssUserEntity {
    @Id
    int userId;
}
