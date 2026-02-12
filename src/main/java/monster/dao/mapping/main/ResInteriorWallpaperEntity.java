package monster.dao.mapping.main;

import lombok.Data;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;

@Entity
@Table(name = "dson_main.res_interior_wallpaper")
@Data
public class ResInteriorWallpaperEntity {
    @Id
    int wallpaperId;
    String name;
}
