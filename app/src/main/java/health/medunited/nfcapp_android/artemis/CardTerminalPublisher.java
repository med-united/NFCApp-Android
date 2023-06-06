package health.medunited.nfcapp_android.artemis;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.Arrays;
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
            client.disconnect();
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
            client.disconnect();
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
            client.disconnect();
        } catch (IOException e) {
            log.log(Level.SEVERE, "Could not serialize the payload", e);
        }
    }

    public static void sendCardResponseEvent(String deviceId, byte[] commandBytes, IResponseApdu response) {
        try {
            MqttClient client = new MqttClient(Broker.brokerUrl, deviceId + "_CardResponse", new MemoryPersistence());

            client.connect();

            byte[] sicctEnvelope = Arrays.copyOfRange(commandBytes, 0, 10);
            // set this as response message
            sicctEnvelope[0] = (byte) 0x83;
            byte[] responseBytes = response.getBytes();
            byte[] adpuLength = ByteBuffer.allocate(4).putInt(responseBytes.length).array();
            // set the size of the adpu
            sicctEnvelope[6] = adpuLength[0];
            sicctEnvelope[7] = adpuLength[1];
            sicctEnvelope[8] = adpuLength[2];
            sicctEnvelope[9] = adpuLength[3];

            // create message by first setting the sicctEnvelope and than setting the response bytes
            byte[] sicctMessage = new byte[sicctEnvelope.length + responseBytes.length];
            System.arraycopy(sicctEnvelope, 0, sicctMessage, 0, sicctEnvelope.length);
            System.arraycopy(responseBytes, 0, sicctMessage, sicctEnvelope.length, responseBytes.length);

            // Create a CardTerminalMessage instance with the deviceId
            DeviceMessage deviceMessage = new DeviceMessage(deviceId, sicctMessage);
            byte[] payload = serializeObject(deviceMessage);
            MqttMessage message = new MqttMessage(payload);
            client.publish(cardTerminalQueue, message);
            client.disconnect();
        } catch (MqttException | IOException e) {
            log.log(Level.SEVERE, "Could not send message with payload", e);
        }
    }

    private static byte[] constructFUSICCTMessage() {
        // 50 indicates an event in SICCT
        // 82 at the 11th position indicates FU hinzugekommen (inserted)
        return DatatypeConverter.parseHexBinary("500000000E000000000482020000");
    }

    private static byte[] constructCardInsertedMessage() {
        // 50 indicates an event in SICCT
        // 84 at the 11th position indicates Karte eingesteckt
        return DatatypeConverter.parseHexBinary("500000000E000000000484020000");
    }

    private static byte[] constructCardRemovedMessage() {
        // 50 indicates an event in SICCT
        // 85 at the 11th position indicates Karte entfernt
        return DatatypeConverter.parseHexBinary("500000000E000000000485020000");
    }

    private static byte[] serializeObject(Object object) throws IOException {
        return objectMapper.writeValueAsBytes(object);
    }

}
