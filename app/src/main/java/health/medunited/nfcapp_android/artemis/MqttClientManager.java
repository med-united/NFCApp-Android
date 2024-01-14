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

import java.io.InputStream;
import java.security.KeyStore;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.xml.bind.DatatypeConverter;

import health.medunited.nfcapp_android.R;
import health.medunited.nfcapp_android.util.DeviceUtils;

public class MqttClientManager {
    private static final Logger log = Logger.getLogger(MqttClientManager.class.getName());
    private static MqttClientManager instance;
    private MqttClient mqttClient;
    private MqttCallbackHandler callbackHandler;

    private ConnectionListener connectionListener;
    static ObjectMapper objectMapper = new ObjectMapper();

    Context context;

    private MqttClientManager() {

    }

    public static MqttClientManager getInstance() {
        if (instance == null) {
            instance = new MqttClientManager();
        }
        return instance;
    }

    public void setConnectionListener(ConnectionListener listener) {
        this.connectionListener = listener;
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

    public void connect(Context context) {
        this.context = context;
        connect();
    }
    public void connect() {
        // Early return if client is already connected
        if (mqttClient != null && mqttClient.isConnected()) {
            return;
        }
        String deviceId = DeviceUtils.getDeviceId(context);

        try {
            mqttClient = new MqttClient(Broker.getBrokerUrl(), deviceId, new MemoryPersistence());

            // Create MQTT connection options
            MqttConnectOptions options = new MqttConnectOptions();

            // Configure SSL/TLS options
            options.setSocketFactory(createSSLSocketFactory(context));

            CardTerminalMessage lwtMessage = new CardTerminalMessage();
            lwtMessage.setDeviceId(deviceId);
            lwtMessage.setMessage(constructFURemovedMessage());
            byte[] lwtPayload = serializeDeviceMessage(lwtMessage);

            if (lwtPayload == null) {
                log.log(Level.SEVERE, "Error serializing LWT message");
                return;  // If we can't serialize the message, there's no point in going further
            }

            options.setWill(Topics.CARD_TERMINAL, lwtPayload, 2, false);

            mqttClient.connect(options);
            // Connection success
            if (connectionListener != null) {
                connectionListener.onConnectionSuccess();
            }

            try {
                mqttClient.subscribe(Topics.DEVICE + deviceId);
            } catch (MqttException e) {
                log.log(Level.SEVERE, "Error subscribing to the topics: ", e);
            }
        } catch (Exception e) {
            log.log(Level.SEVERE, "Error communicating with the server: ", e);
            // Connection failure
            if (connectionListener != null) {
                connectionListener.onConnectionFailure();
            }
        }
    }

    private byte[] serializeDeviceMessage(CardTerminalMessage deviceMessage) {
        try {
            return objectMapper.writeValueAsBytes(deviceMessage);
        } catch (JsonProcessingException e) {
            log.log(Level.SEVERE, "Error serializing LWT message: ", e);
            return null;
        }
    }

    //TODO: check if this is needed and where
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

    public void subscribe(MqttCallbackHandler callbackHandler) {
        this.callbackHandler = callbackHandler;
        mqttClient.setCallback(createMqttCallback());
    }

    private MqttCallback createMqttCallback() {
        return new MqttCallback() {
            @Override
            public void connectionLost(Throwable cause) {
                Log.e("ACTIVEMQ", "Connection with the broker lost. It will try to reconnect...");
                try {
                    mqttClient.reconnect();
                } catch (MqttException e) {
                    Log.e("ACTIVEMQ", "Error while reconnecting " + e.getMessage());
                }
                if (callbackHandler != null) {
                    callbackHandler.onConnectionLost();
                }
            }

            @Override
            public void messageArrived(String topic, MqttMessage message) {
                if (callbackHandler != null) {
                    callbackHandler.onMessageArrived(topic, message);
                }
            }

            @Override
            public void deliveryComplete(IMqttDeliveryToken token) {
                if (callbackHandler != null) {
                    callbackHandler.onDeliveryComplete(token);
                }
            }
        };
    }

    public void publish(String topic, MqttMessage message) throws MqttException {
        publish(topic, message, true);
    }

    public void publish(String topic, MqttMessage message, boolean retry) throws MqttException {
        try {
            mqttClient.publish(topic, message);
        } catch(MqttException e) {
            if(e.getReasonCode() == 32104 && retry) {
                connect();
                publish(topic, message, false);
            }
            throw e;
        }
    }

    public void sendFUMessage(String deviceId) throws MqttException {
        CardTerminalMessage deviceMessage = new CardTerminalMessage();
        deviceMessage.setDeviceId(deviceId);
        deviceMessage.setMessage(constructFUMessage());
        byte[] payload = serializeDeviceMessage(deviceMessage);
        MqttMessage message = new MqttMessage(payload);
        publish(Topics.CARD_TERMINAL, message);
    }

    public void sendCardInsertedMessage(String deviceId) throws MqttException {
        CardTerminalMessage deviceMessage = new CardTerminalMessage();
        deviceMessage.setDeviceId(deviceId);
        deviceMessage.setMessage(constructCardInsertedMessage());
        byte[] payload = serializeDeviceMessage(deviceMessage);
        MqttMessage message = new MqttMessage(payload);
        publish(Topics.CARD_TERMINAL, message);
    }

    public void sendCardRemovedEvent(String deviceId) throws MqttException {
        CardTerminalMessage deviceMessage = new CardTerminalMessage();
        deviceMessage.setDeviceId(deviceId);
        deviceMessage.setMessage(constructCardRemovedMessage());
        byte[] payload = serializeDeviceMessage(deviceMessage);
        MqttMessage message = new MqttMessage(payload);
        publish(Topics.CARD_TERMINAL, message);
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
}
