package health.medunited.nfcapp_android.artemis;

import android.content.Context;

import java.net.URISyntaxException;

public class ClientManager {
    private static ClientManager instance;
    private final Client client;

    private ClientManager(Client client) {
        this.client = client;
    }

    public static void init(ClientProtocol protocol, String brokerUrl, String deviceId) throws URISyntaxException {
        if (instance != null) {
            // to some cleanup
            instance.disconnect();
        }
        Client client = switch (protocol) {
            case MQTT -> new MqttClient(brokerUrl, deviceId);
            case WEBSOCKET -> new WebSocketClient(brokerUrl);
        };
        instance = new ClientManager(client);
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
        client.subscribe(callbackHandler);
    }

    public void unsubscribe(CallbackHandler callbackHandler) {
        client.unsubscribe(callbackHandler);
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