package health.medunited.nfcapp_android.artemis;

import android.util.Log;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;

import java.io.IOException;

import javax.xml.bind.DatatypeConverter;

import de.gematik.ti.cardreader.provider.api.command.IResponseApdu;
import health.medunited.nfcapp_android.egk.CardCommandHandler;

public class MQTTClient {
    private static MQTTClient instance;
    private MqttClient mqttClient;
    private final boolean isConnected;
    static String cardTerminalQueue = "CardTerminal";

    String deviceQueue = "Device";
    static ObjectMapper objectMapper = new ObjectMapper();

    private MQTTClient() {
        isConnected = false;
    }

    public static MQTTClient getInstance() {
        if (instance == null) {
            instance = new MQTTClient();
        }
        return instance;
    }

    public boolean isConnected() {
        return isConnected;
    }

    public void connect(String deviceId) {
        if (!isConnected) {
            try {
                mqttClient = new MqttClient(Broker.brokerUrl, deviceId, new MemoryPersistence());
                mqttClient.connect();
                mqttClient.subscribe(deviceQueue + "/" + deviceId);
                mqttClient.setCallback(new MqttCallback() {
                    @Override
                    public void connectionLost(Throwable cause) {
                        Log.e("ACTIVEMQ", "Connection lost: " + cause.getMessage(), cause);
                        // Handle connection loss and potential reconnection logic here
                    }

                    @Override
                    public void messageArrived(String topic, MqttMessage message) {
                        IResponseApdu iResponseApdu = CardCommandHandler.sendCommand(message.getPayload());
                        try {
                            if (iResponseApdu != null) {
                                CardTerminalPublisher.sendCardResponseEvent(deviceId, message.getPayload(), iResponseApdu);
                            } else {
                                Log.w("APDU", "No response given");
                            }
                        } catch (Exception e) {
                            Log.e("ACTIVEMQ", "Can't send response: " + e.getMessage());
                        }
                    }

                    @Override
                    public void deliveryComplete(IMqttDeliveryToken token) {
                        // Handle delivery complete if needed
                    }
                });
            } catch (MqttException e) {
                //log.log(Level.SEVERE, "Error communicating with the server: ", e);
            }
        }
    }

    public void disconnect() {
        if (isConnected) {
            try {
                mqttClient.disconnect();
            } catch (MqttException e) {

            }
        }
    }

    public void sendFUMessage(String deviceId) throws MqttException {
        // Create a CardTerminalMessage instance with the deviceId
        DeviceMessage deviceMessage = new DeviceMessage(deviceId, constructFUSICCTMessage());
        try {
            byte[] payload = serializeObject(deviceMessage);
            MqttMessage message = new MqttMessage(payload);
            mqttClient.publish(cardTerminalQueue, message);
        } catch (IOException e) {
            //log.log(Level.SEVERE, "Could not serialize the payload", e);
        }
    }

    private static byte[] serializeObject(Object object) throws IOException {
        return objectMapper.writeValueAsBytes(object);
    }

    private static byte[] constructFUSICCTMessage() {
        // 50 indicates an event in SICCT
        // 82 at the 11th position indicates FU hinzugekommen (inserted)
        return DatatypeConverter.parseHexBinary("500000000E000000000482020000");
    }
}

