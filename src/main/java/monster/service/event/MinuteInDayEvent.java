package monster.service.event;

public class MinuteInDayEvent implements EventCounter {

    @Override
    public int lastEventId() {
        return 0;
    }

    @Override
    public int eventId() {
        return 0;
    }

    @Override
    public int countdown() {
        return 0;
    }


}
