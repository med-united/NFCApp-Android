package health.medunited.nfcapp_android.artemis;

import java.util.Map;

public class MessageEnvelope {
    private String deviceId;
    private Map<String, String> messages;

    public MessageEnvelope() {

    }

    public MessageEnvelope(String deviceId, Map<String, String> messages) {
        this.deviceId = deviceId;
        this.messages = messages;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public Map<String, String> getMessages() {
        return messages;
    }

}

