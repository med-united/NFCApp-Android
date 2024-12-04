package health.medunited.nfcapp_android.artemis;

import android.content.Context;

interface Client {

    void connect(Context context, ConnectionListener connectionListener);

    void publish(CardTerminalMessage message);

    void disconnect();

    void setCallback(CallbackHandler callback);

    void sendCardRemovedEvent(String deviceId);

    void sendFUMessage(String deviceId);

    String getCardSessionId();

    void sendCardInsertedMessage(String deviceId, String json);
}
