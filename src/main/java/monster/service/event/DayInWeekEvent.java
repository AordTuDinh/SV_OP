package monster.service.event;

import java.util.ArrayList;
import java.util.List;

public class DayInWeekEvent implements EventCounter {
    List<Integer> dayInWeeks = new ArrayList<>();

    @Override
    public int lastEventId() {
        return 0;
    }

    @Override
    public int eventId() {
        if (dayInWeeks.isEmpty()) return -1;
        return 0;
    }

    @Override
    public int countdown() {
        return 0;
    }

}
