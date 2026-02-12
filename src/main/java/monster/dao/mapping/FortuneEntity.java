package monster.dao.mapping;

import lombok.Data;

import javax.persistence.*;

@Entity
@Table(name = "fortune")
@Data
public class FortuneEntity implements java.io.Serializable {


    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    private int userId;
    private String reward;

}
