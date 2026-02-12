package monster.test;

import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

public class SampleTest {

    static int a = 0;

    public static void main(String[] args) throws Exception {
        String t = "$Y?smKzsAY;=>\"[SxYTou\"!K$>PB=Y";
        JsonObject obj = new JsonObject();
        obj.add("user", new JsonPrimitive(t));
        System.out.println(obj.toString());
    }

}
