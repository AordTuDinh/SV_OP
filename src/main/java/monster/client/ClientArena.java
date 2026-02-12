package monster.client;

import lombok.Data;
import lombok.NonNull;
import protocol.Pbmethod;

@Data
public class ClientArena {

    private int ARENA_STATUS = 1830;

    @NonNull
    private GameClient client;

    public void getStatus() {
        Pbmethod.ResponseData response = client.sendRequest(client.initRequest(ARENA_STATUS, null));
        System.out.println(response.toString());
    }

}
