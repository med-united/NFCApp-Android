package health.medunited.nfcapp_android.artemis;

import android.content.Context;

public class ClientManager {
    private static ClientManager instance;
    private final Client client;

    public ClientManager(Client client) {
        this.client = client;
    }

    public static void init(ClientProtocol protocol) {
        // be aware of that this is not save for multi-threading
        if (instance == null) {
            Client client = switch (protocol) {
                case MQTT -> new MqttClient();
                case WEBSOCKET -> new WebSocketClient();
            };
            instance = new ClientManager(client);
        } else {
            throw new RuntimeException("Singleton can't be initialized multiple times.");
        }
    }

    public static ClientManager getInstance() {
        if (instance == null) {
            throw new RuntimeException("Must be initialized first.");
        }
        return instance;
    }

    public void connect(Context context, ConnectionListener connectionListener) {
        client.connect(context, connectionListener);
    }

    public void publish(CardTerminalMessage cardTerminalMessage) {
        client.publish(cardTerminalMessage);
    }

    //TODO: check if this is needed and where
    public void disconnect() {
        client.disconnect();
    }

    public void subscribe(CallbackHandler callbackHandler) {
        client.setCallback(callbackHandler);
    }

    public void sendCardRemovedEvent(String deviceId) {
        client.sendCardRemovedEvent(deviceId);
    }

    public void sendFUMessage(String deviceId) {
        client.sendFUMessage(deviceId);
    }

    public void sendCardInsertedMessage(String deviceId, String json) {
        client.sendCardInsertedMessage(deviceId, json);
    }

    public String getCardSessionId() {
        return client.getCardSessionId();
    }

    public enum ClientProtocol {
        MQTT,
        WEBSOCKET
    }
}