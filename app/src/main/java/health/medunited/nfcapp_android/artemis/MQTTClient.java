package health.medunited.nfcapp_android.artemis;

import android.content.Context;
import android.util.Log;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.security.KeyStore;
import java.util.Arrays;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.xml.bind.DatatypeConverter;

import de.gematik.ti.cardreader.provider.api.command.IResponseApdu;
import health.medunited.nfcapp_android.R;
import health.medunited.nfcapp_android.activities.CardInsertionActivity;
import health.medunited.nfcapp_android.activities.task.FetchPrescriptions;
import health.medunited.nfcapp_android.codec.Message;
import health.medunited.nfcapp_android.egk.CardCommandHandler;
import health.medunited.nfcapp_android.util.DeviceUtils;

public class MQTTClient {
    private static final Logger log = Logger.getLogger(MQTTClient.class.getName());
    private static MQTTClient instance;
    private MqttClient mqttClient;
    static ObjectMapper objectMapper = new ObjectMapper();
    static boolean first = true;
    static int messageCount = 0;

    private MQTTClient() {

    }

    public static MQTTClient getInstance() {
        if (instance == null) {
            instance = new MQTTClient();
        }
        return instance;
    }

    public void connect(String deviceId, Context context) {
        try {
            mqttClient = new MqttClient(Broker.getBrokerUrl(), deviceId, new MemoryPersistence());

            // Create MQTT connection options
            MqttConnectOptions options = new MqttConnectOptions();

            // Configure SSL/TLS options
            options.setSocketFactory(createSSLSocketFactory(context));

            DeviceMessage lwtMessage = new DeviceMessage(deviceId, constructFURemovedMessage());
            byte[] lwtPayload = null;
            try {
                lwtPayload = objectMapper.writeValueAsBytes(lwtMessage);
            } catch (JsonProcessingException e) {
                log.log(Level.SEVERE, "Error serializing LWT message: ", e);
            }

            options.setWill(Topics.CARD_TERMINAL, lwtPayload, 2, false);

            mqttClient.connect(options);

            mqttClient.subscribe(Topics.DEVICE + deviceId);
            mqttClient.subscribe(Topics.PACE_KEY + deviceId);
        } catch (MqttException e) {
            log.log(Level.SEVERE, "Error communicating with the server: ", e);
        }
    }

    private SSLSocketFactory createSSLSocketFactory(Context context) {
        try {

            // Load the keystore
            KeyStore ks = KeyStore.getInstance(KeyStore.getDefaultType());
            InputStream ksFile = context.getResources().openRawResource(R.raw.client);
            ks.load(ksFile, "123456".toCharArray());

            // Create KeyManagerFactory and initialize it with the keystore
            KeyManagerFactory kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
            kmf.init(ks, "123456".toCharArray());

            // Create SSL context and configure it with the truststore
            SSLContext sslContext = SSLContext.getInstance("SSL");
            sslContext.init(kmf.getKeyManagers(), null, null);

            // Return the SSLSocketFactory from the SSL context
            return sslContext.getSocketFactory();
        } catch (Exception e) {
            log.log(Level.SEVERE, "Error creating SSL Socket Factory: ", e);
        }
        return null;
    }

    public void disconnect() {
        try {
            if (mqttClient != null && mqttClient.isConnected()) {
                mqttClient.disconnect();
                mqttClient.close();
            }
        } catch (MqttException e) {
            Log.e("ACTIVEMQ", "Error during MQTT disconnection: " + e.getMessage());
        }
    }

    public void subscribe(String deviceId, CardInsertionActivity cardInsertionActivity) {

        mqttClient.setCallback(new MqttCallback() {
            @Override
            public void connectionLost(Throwable cause) {
                Log.e("ACTIVEMQ", "Connection with the broker lost. It will try to reconnect...");
                String text = "Fehler mit Serververbindung";
                cardInsertionActivity.setStatusText(text);
                try {
                    mqttClient.reconnect();
                } catch (MqttException e) {
                    Log.e("ACTIVEMQ", "Error while reconnecting " + e.getMessage());
                }
            }

            @Override
            public void messageArrived(String topic, MqttMessage message) {
                // Handle messages received from the PaceKey queue
                if (topic.equals("PaceKey/" + deviceId)) {
                    try {
                        SerializablePaceKey paceKey = objectMapper.readValue(message.getPayload(), SerializablePaceKey.class);
                        CardCommandHandler.setPaceKey(paceKey);
                    } catch (IOException e) {
                        processPaceKeyCommand(message, cardInsertionActivity);
                    }
                } else {
                    messageCount++;
                    cardInsertionActivity.runOnUiThread(() -> {
                        cardInsertionActivity.setMessageCount(messageCount);
                    });
                    IResponseApdu iResponseApdu = CardCommandHandler.sendCommand(message.getPayload());
                    try {
                        if (iResponseApdu != null) {
                            sendCardResponseEvent(deviceId, message.getPayload(), iResponseApdu);
                        } else {
                            Log.w("APDU", "No response given");
                        }
                        Message sicct = new Message(message.getPayload());
                        // last message: 6B00020EA0000000000700B08700000000
                        if (sicct.getCLA() == 0x00 && sicct.getIns() == (byte) 0xB0 && sicct.getP1() == (byte) 0x87 && sicct.getP2() == 0x00) {
                            if (first) {
                                first = false;
                            } else {
                                cardInsertionActivity.runOnUiThread(() -> {
                                    new FetchPrescriptions(cardInsertionActivity).execute();
                                });
                                sendCardRemovedEvent(deviceId);
                            }

                        }
                    } catch (Exception e) {
                        Log.e("ACTIVEMQ", "Can't send response: " + e.getMessage());
                    }
                }

            }

            @Override
            public void deliveryComplete(IMqttDeliveryToken token) {
                // Handle delivery complete if needed
            }
        });
    }

    private void processPaceKeyCommand(MqttMessage message, CardInsertionActivity cardInsertionActivity) {
        IResponseApdu responseApdu = CardCommandHandler.sendPaceKeyExchangeCommand(message.getPayload());
        MqttMessage mqttResponse = new MqttMessage(responseApdu.getBytes());
        try {
            mqttClient.publish(Topics.PACE_KEY_RESPONSE + DeviceUtils.getDeviceId(cardInsertionActivity), mqttResponse);
        } catch (MqttException e) {
            log.log(Level.SEVERE, e.getMessage());
        }
    }

    public void sendFUMessage(String deviceId) throws MqttException {
        // Create a CardTerminalMessage instance with the deviceId
        DeviceMessage deviceMessage = new DeviceMessage(deviceId, constructFUMessage());
        try {
            byte[] payload = serializeObject(deviceMessage);
            MqttMessage message = new MqttMessage(payload);
            mqttClient.publish(Topics.CARD_TERMINAL, message);
        } catch (IOException e) {
            log.log(Level.SEVERE, "Could not serialize the payload", e);
        }
    }

    public void sendFURemovedMessage(String deviceId) throws MqttException {
        // Create a CardTerminalMessage instance with the deviceId
        DeviceMessage deviceMessage = new DeviceMessage(deviceId, constructFURemovedMessage());
        try {
            byte[] payload = serializeObject(deviceMessage);
            MqttMessage message = new MqttMessage(payload);
            mqttClient.publish(Topics.CARD_TERMINAL, message);
        } catch (IOException e) {
            log.log(Level.SEVERE, "Could not serialize the payload", e);
        }
    }

    public void sendCardInsertedMessage(String deviceId, String canNumber) throws MqttException {

        // Create a CardTerminalMessage instance with the deviceId
        DeviceMessage deviceMessage = new DeviceMessage(deviceId, constructCardInsertedMessage(), canNumber);
        try {
            byte[] payload = serializeObject(deviceMessage);
            MqttMessage message = new MqttMessage(payload);
            mqttClient.publish(Topics.CARD_TERMINAL, message);
        } catch (IOException e) {
            log.log(Level.SEVERE, "Could not serialize the payload", e);
        }
    }

    public void sendCardRemovedEvent(String deviceId) throws MqttException {

        // Create a CardTerminalMessage instance with the deviceId
        DeviceMessage deviceMessage = new DeviceMessage(deviceId, constructCardRemovedMessage());
        try {
            byte[] payload = serializeObject(deviceMessage);
            MqttMessage message = new MqttMessage(payload);
            mqttClient.publish(Topics.CARD_TERMINAL, message);
        } catch (IOException e) {
            log.log(Level.SEVERE, "Could not serialize the payload", e);
        }
    }

    private void sendCardResponseEvent(String deviceId, byte[] commandBytes, IResponseApdu response) {
        try {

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
            mqttClient.publish(Topics.CARD_TERMINAL, message);
        } catch (MqttException | IOException e) {
            log.log(Level.SEVERE, "Could not send message with payload", e);
        }
    }

    private byte[] constructFUMessage() {
        // 50 indicates an event in SICCT
        // 82 at the 11th position indicates FU hinzugekommen (inserted)
        return DatatypeConverter.parseHexBinary("500000000E000000000482020000");
    }

    private byte[] constructFURemovedMessage() {
        // 50 indicates an event in SICCT
        // 83 at the 11th position indicates FU entfernt (removed)
        return DatatypeConverter.parseHexBinary("500000000E000000000483020000");
    }
    private byte[] constructCardInsertedMessage() {
        // 50 indicates an event in SICCT
        // 84 at the 11th position indicates Karte eingesteckt
        return DatatypeConverter.parseHexBinary("500000000E000000000484020000");
    }

    private byte[] constructCardRemovedMessage() {
        // 50 indicates an event in SICCT
        // 85 at the 11th position indicates Karte entfernt
        return DatatypeConverter.parseHexBinary("500000000E000000000485020000");
    }

    private byte[] serializeObject(Object object) throws IOException {
        return objectMapper.writeValueAsBytes(object);
    }
}

