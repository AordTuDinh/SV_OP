package monster.dao.mapping.main;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.Transient;
import java.util.Objects;

@Data
@AllArgsConstructor
public class CoordinateObject {
    public int x, y;

    public static final CoordinateObject STEP_0H00 = new CoordinateObject(0, 1);
    public static final CoordinateObject STEP_1H30 = new CoordinateObject(1, 1);
    public static final CoordinateObject STEP_3H00 = new CoordinateObject(1, 0);
    public static final CoordinateObject STEP_4H30 = new CoordinateObject(1, -1);
    public static final CoordinateObject STEP_6H00 = new CoordinateObject(0, -1);
    public static final CoordinateObject STEP_7H30 = new CoordinateObject(-1, -1);
    public static final CoordinateObject STEP_9H00 = new CoordinateObject(-1, 0);
    public static final CoordinateObject STEP_10H30 = new CoordinateObject(-1, 1);

    public CoordinateObject(CoordinateObject obj) {
        this.x = obj.x;
        this.y = obj.y;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        CoordinateObject that = (CoordinateObject) o;
        return y == that.y &&
                x == that.x;
    }

    @Override
    public int hashCode() {
        return Objects.hash(x, y);
    }

    public CoordinateObject getMove(CoordinateObject step) {
        return new CoordinateObject(this.x + step.x, this.y + step.y);
    }

    public boolean isLargeStep(){
        return x > 1 || y >1;
    }
}
