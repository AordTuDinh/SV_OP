package monster.object;

public class DebugTime {

    long time = 0;

    public DebugTime() {
        time = System.currentTimeMillis();
    }

    public void debug(String... key) {
//        System.out.println(key.length == 0 ? "" : key[0] + " -> " + (System.currentTimeMillis() - time));
        time = System.currentTimeMillis();
    }
}
