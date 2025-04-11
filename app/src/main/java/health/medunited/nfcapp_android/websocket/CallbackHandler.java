package health.medunited.nfcapp_android.websocket;

public interface CallbackHandler {
    void onMessageArrived(String type, byte[] payload);
}
