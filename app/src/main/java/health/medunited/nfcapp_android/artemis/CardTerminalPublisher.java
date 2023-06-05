package health.medunited.nfcapp_android.artemis;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.xml.bind.DatatypeConverter;

import de.gematik.ti.cardreader.provider.api.command.IResponseApdu;

public class CardTerminalPublisher {
    private static final Logger log = Logger.getLogger(CardTerminalPublisher.class.getName());
    static String cardTerminalQueue = "CardTerminal";
    static ObjectMapper objectMapper = new ObjectMapper();

    public static void sendFUMessage(String deviceId) throws MqttException {
        MqttClient client = new MqttClient(Broker.brokerUrl, deviceId + "_FU", new MemoryPersistence());

        client.connect();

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
        MqttClient client = new MqttClient(Broker.brokerUrl, deviceId + "_CardInserted", new MemoryPersistence());

        client.connect();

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
        MqttClient client = new MqttClient(Broker.brokerUrl, deviceId + "_CardRemoved", new MemoryPersistence());

        client.connect();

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

    public static void sendCardResponseEvent(String deviceId, byte[] commandBytes, IResponseApdu response) throws MqttException {
        MqttClient client = new MqttClient(Broker.brokerUrl, deviceId + "_CardResponse", new MemoryPersistence());

        client.connect();

        // byte[] newArray = Arrays.copyOfRange(oldArray, startIndex, endIndex);

        // Create a CardTerminalMessage instance with the deviceId
        DeviceMessage deviceMessage = new DeviceMessage(deviceId, response.getBytes());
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
        return DatatypeConverter.parseHexBinary("500000000E000000000182020000");
    }

    private static byte[] constructCardInsertedMessage() {
        // 50 indicates an event in SICCT
        // 84 at the 11th position indicates Karte eingesteckt
        return DatatypeConverter.parseHexBinary("500000000E000000000184020000");
    }

    private static byte[] constructCardRemovedMessage() {
        // 50 indicates an event in SICCT
        // 85 at the 11th position indicates Karte entfernt
        return DatatypeConverter.parseHexBinary("500000000E000000000185020000");
    }

    private static byte[] serializeObject(Object object) throws IOException {
        return objectMapper.writeValueAsBytes(object);
    }

}
