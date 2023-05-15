package health.medunited.nfcapp_android.artemis;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

public class CardTerminalPublisher {
    private static final Logger log = Logger.getLogger(CardTerminalPublisher.class.getName());
    static String brokerUrl = "tcp://localhost3:1883"; // Replace with your broker URL
    static String clientId = "android-app";
    static String cardTerminalQueue = "CardTerminal";
    static ObjectMapper objectMapper = new ObjectMapper();

    public static void sendMessage(String deviceId) throws MqttException {
        MqttClient client = new MqttClient(brokerUrl, clientId, new MemoryPersistence());
        client.connect();

        // Create a CardTerminalMessage instance with the deviceId
        DeviceMessage deviceMessage = new DeviceMessage(deviceId, constructSICCTMessage());
        try {
            byte[] payload = serializeObject(deviceMessage);
            MqttMessage message = new MqttMessage(payload);
            client.publish(cardTerminalQueue, message);
            client.disconnect();
        } catch (IOException e) {
            log.log(Level.SEVERE, "Could not serialize the payload", e);
        }
    }

    private static byte[] constructSICCTMessage() {
        // Construct the SICCT message starting with '82'
        byte[] messageType = new byte[] { (byte) 0x82 };

        // Combine the SICCT message parts
        byte[] sicctMessage = new byte[messageType.length];
        System.arraycopy(messageType, 0, sicctMessage, 0, messageType.length);

        return sicctMessage;
    }

    private static byte[] serializeObject(Object object) throws IOException {
        return objectMapper.writeValueAsBytes(object);
    }

}
