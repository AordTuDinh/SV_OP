package monster.config.penum;

import java.util.HashMap;
import java.util.Map;

public enum ItemType {
    WEAPON(0),
    CLOTHES(1),
    SHOES(2),
    ACCESSORY(3),
    ARTIFACT(4),

    COLOR_BLUE(1, "blue"),
    COLOR_YELLOW(2, "yellow"),
    COLOR_PURPLE(3, "purple"),
    COLOR_GREEN(4, "green"),
    COLOR_RED(5, "red"),
    COLOR_ORANGE(6, "orange");

    public int value;
    public String color;

    ItemType(int value, String color) {
        this.value = value;
        this.color = color;
    }

    ItemType(int value) {
        this.value = value;
    }

    // lookup
    static Map<Integer, ItemType> lookupByType = new HashMap<>();
    static Map<String, ItemType> lookupByColor = new HashMap<>();

    static {
        for (ItemType itemType : values()) {
            if (itemType.color == null) lookupByType.put(itemType.value, itemType);
            else lookupByColor.put(itemType.color, itemType);
        }
    }

    public static ItemType getByColor(String color) {
        return lookupByColor.get(color);
    }

    public static ItemType getByType(int type) {
        return lookupByType.get(type);
    }
}