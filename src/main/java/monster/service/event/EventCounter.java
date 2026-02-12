package monster.service.event;

public interface EventCounter {

    int lastEventId();

    /**
     * >=0: opened event
     * -1: closed event
     */
    int eventId();

    /**
     * Time to next or end event
     */
    int countdown();

    default boolean isEndEvent() {
        return eventId() == -1;
    }
}
