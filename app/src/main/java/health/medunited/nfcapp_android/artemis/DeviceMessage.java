package health.medunited.nfcapp_android.artemis;

import java.io.Serializable;

public class DeviceMessage implements Serializable {
    private String deviceId;
    private byte[] message;
    private String canNumber;


    private static final long serialVersionUID = 1L;

    public DeviceMessage() {
        // Default constructor required for Jackson deserialization
    }

    public DeviceMessage(String deviceId, byte[] message) {
        this.deviceId = deviceId;
        this.message = message;
    }

    public DeviceMessage(String deviceId, byte[] message, String canNumber) {
        this.deviceId = deviceId;
        this.message = message;
        this.canNumber = canNumber;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public byte[] getMessage() {
        return message;
    }

    public String getCanNumber() {
        return canNumber;
    }

}
