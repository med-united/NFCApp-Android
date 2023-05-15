package health.medunited.nfcapp_android.artemis;

import java.io.Serializable;

public class DeviceMessage implements Serializable {
    private String deviceId;
    private byte[] message;

    public DeviceMessage() {
        // Default constructor required for Jackson deserialization
    }

    public DeviceMessage(String deviceId, byte[] message) {
        this.deviceId = deviceId;
        this.message = message;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public byte[] getMessage() {
        return message;
    }
}
