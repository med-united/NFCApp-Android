package health.medunited.nfcapp_android.artemis;

import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;

public class CardTerminalPublisher {
    static String brokerUrl = "tcp://localhost:1883"; // Replace with your broker URL
    static String clientId = "android-app";
    static String cardTerminalQueue = "CardTerminal";

    public static void sendMessage(String deviceId) throws MqttException {
        MqttClient client = new MqttClient(brokerUrl, clientId, new MemoryPersistence());
        client.connect();

        // Construct the SICCT message
        byte[] sicctMessage = constructSICCTMessage(deviceId);

        MqttMessage message = new MqttMessage(deviceId.getBytes());
        client.publish(cardTerminalQueue, message);
        client.disconnect();
    }

    private static byte[] constructSICCTMessage(String deviceId) {
        // Construct the SICCT message starting with '82'
        byte[] messageType = new byte[] { (byte) 0x82 };

        // Convert the device ID to bytes
        byte[] deviceIdBytes = deviceId.getBytes();

        // Combine the SICCT message parts
        byte[] sicctMessage = new byte[messageType.length + deviceIdBytes.length];
        System.arraycopy(messageType, 0, sicctMessage, 0, messageType.length);
        System.arraycopy(deviceIdBytes, 0, sicctMessage, messageType.length, deviceIdBytes.length);

        return sicctMessage;
    }

}
