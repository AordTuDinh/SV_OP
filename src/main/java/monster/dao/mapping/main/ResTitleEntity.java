package monster.dao.mapping.main;

import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;

@Entity
@Table(name = "res_title")
@Data
@NoArgsConstructor
public class ResTitleEntity {

    @Id
    private String key;
    private String en, vi, th, zh;
}
