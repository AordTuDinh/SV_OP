package monster.object;

public class PointDescArtifactEntity extends PointDescAbstractEntity {
    public PointDescArtifactEntity(int clazz, int faction, Integer[] point) {
        super(clazz, faction, point);
    }

    public PointDescArtifactEntity(Integer[] point){
        super(point);
    }
}
