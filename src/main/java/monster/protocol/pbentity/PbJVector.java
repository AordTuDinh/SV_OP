package monster.protocol.pbentity;

import com.google.gson.Gson;
import grep.helper.GsonUtil;
import lombok.Builder;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class PbJVector {

    private List<Long> aLong;
    private List<String> aStr;

    public PbJVector addAllALong(List<Long> aLong) {
        analyze(true);
        this.aLong.addAll(aLong);
        return this;
    }

    public PbJVector addALong(Long numL) {
        analyze(true);
        this.aLong.add(numL);

        return this;
    }

    public PbJVector addAllAInt(List<Integer> aInt) {
        analyze(true);
        this.aLong.addAll(GsonUtil.toListLong(aInt));

        return this;
    }

    public PbJVector addAInt(Integer value) {
        analyze(true);
        this.aLong.add((long) value);

        return this;
    }

    public PbJVector addALong(Integer numInt) {
        analyze(true);
        this.aLong.add((long) numInt);
        return this;
    }

    public PbJVector addAllAString(List<String> aStr) {
        analyze(false);
        this.aStr.addAll(aStr);

        return this;
    }

    public PbJVector addAString(String str) {
        analyze(false);
        this.aStr.add(str);

        return this;
    }

    private void analyze(boolean isALong) {
        if (isALong && this.aLong == null) {
            this.aLong = new ArrayList<>();
            return;
        }
        if (!isALong && this.aStr == null) this.aStr = new ArrayList<>();
    }

//    public PbVector addAllAInteger(List<Integer> aInteger) {
//        this.aInteger.addAll(aInteger);
//
//        return this;
//    }
//
//    public PbVector addAInteger(Integer numI) {
//        this.aInteger.add(numI);
//
//        return this;
//    }

    public String toString() {
        return new Gson().toJson(this);
    }
}
