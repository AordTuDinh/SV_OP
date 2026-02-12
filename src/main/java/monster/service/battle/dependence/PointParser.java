package monster.service.battle.dependence;

import com.google.gson.JsonArray;
import grep.helper.GsonUtil;

import java.util.HashMap;
import java.util.Map;

public class PointParser {

    Map<Integer, String> pointName = new HashMap<Integer, String>() {{
        put(Point.ATTACK, "Công");
        put(Point.ARMOR, "Giáp");
        put(Point.HP, "Máu");
        put(Point.SPEED, "Tốc độ");
        put(Point.ANGER, "Năng lượng");
        put(Point.SKILL_DAMAGE, "Sát thương kỹ năng");
        put(Point.PRECISION, "Chính xác");
        put(Point.BLOCK, "Chống chịu");
        put(Point.CRIT, "Tỉ lệ chí mạng");
        put(Point.CRIT_DAMAGE, "Sát thương chí mạng");
        put(Point.ARMOR_BREAK, "Phá giáp");
        put(Point.CONTROL_IMMUNE, "Bất tử");
        put(Point.REDUCE_DAMAGE, "Giảm sát thương");
        put(Point.HOLY_DAMAGE, "Sát thương chuẩn");
    }};


    public void parse(String value) {
        JsonArray arr = GsonUtil.parseJsonArray(value);

    }

}
