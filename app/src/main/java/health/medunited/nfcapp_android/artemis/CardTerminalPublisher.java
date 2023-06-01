package health.medunited.nfcapp_android.artemis;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.xml.bind.DatatypeConverter;

public class CardTerminalPublisher {
    private static final Logger log = Logger.getLogger(CardTerminalPublisher.class.getName());
    static String brokerUrl = "tcp://localhost:1883"; // Replace with your broker URL
    static String cardTerminalQueue = "CardTerminal";
    static ObjectMapper objectMapper = new ObjectMapper();

    private static final String LAST_WILL_MESSAGE = "Client unexpectedly disconnected";

    public static void sendFUMessage(String deviceId) throws MqttException {
        MqttClient client = new MqttClient(brokerUrl, deviceId + "_FU", new MemoryPersistence());

        client.connect(configureMqttOptionsWithLWT(cardTerminalQueue, LAST_WILL_MESSAGE));

        // Create a CardTerminalMessage instance with the deviceId
        DeviceMessage deviceMessage = new DeviceMessage(deviceId, constructFUSICCTMessage());
        try {
            byte[] payload = serializeObject(deviceMessage);
            MqttMessage message = new MqttMessage(payload);
            client.publish(cardTerminalQueue, message);
        } catch (IOException e) {
            log.log(Level.SEVERE, "Could not serialize the payload", e);
        }
    }

    public static void sendCardInsertedMessage(String deviceId) throws MqttException {
        MqttClient client = new MqttClient(brokerUrl, deviceId + "_CardInserted", new MemoryPersistence());

        client.connect(configureMqttOptionsWithLWT(cardTerminalQueue, LAST_WILL_MESSAGE));

        // Create a CardTerminalMessage instance with the deviceId
        DeviceMessage deviceMessage = new DeviceMessage(deviceId, constructCardInsertedMessage());
        try {
            byte[] payload = serializeObject(deviceMessage);
            MqttMessage message = new MqttMessage(payload);
            client.publish(cardTerminalQueue, message);
        } catch (IOException e) {
            log.log(Level.SEVERE, "Could not serialize the payload", e);
        }
    }

    public static void sendCardRemovedEvent(String deviceId) throws MqttException {
        MqttClient client = new MqttClient(brokerUrl, deviceId + "_CardRemoved", new MemoryPersistence());

        client.connect(configureMqttOptionsWithLWT(cardTerminalQueue, LAST_WILL_MESSAGE));

        // Create a CardTerminalMessage instance with the deviceId
        DeviceMessage deviceMessage = new DeviceMessage(deviceId, constructCardRemovedMessage());
        try {
            byte[] payload = serializeObject(deviceMessage);
            MqttMessage message = new MqttMessage(payload);
            client.publish(cardTerminalQueue, message);
        } catch (IOException e) {
            log.log(Level.SEVERE, "Could not serialize the payload", e);
        }
    }

    private static byte[] constructFUSICCTMessage() {
        // 50 indicates an event in SICCT
        // 82 at the 11th position indicates FU hinzugekommen (inserted)
        return DatatypeConverter.parseHexBinary("500000000E000000000182");
    }

    private static byte[] constructCardInsertedMessage() {
        // 50 indicates an event in SICCT
        // 84 at the 11th position indicates Karte eingesteckt
        return DatatypeConverter.parseHexBinary("500000000E000000000184");
    }

    private static byte[] constructCardRemovedMessage() {
        // 50 indicates an event in SICCT
        // 85 at the 11th position indicates Karte entfernt
        return DatatypeConverter.parseHexBinary("500000000E000000000185");
    }

    private static byte[] serializeObject(Object object) throws IOException {
        return objectMapper.writeValueAsBytes(object);
    }

    private static MqttConnectOptions configureMqttOptionsWithLWT(String topic, String payload) {
        MqttConnectOptions connectOptions = new MqttConnectOptions();
        connectOptions.setWill(topic, payload.getBytes(), 1, true);
        return connectOptions;
    }

}
