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
import java.util.Collections;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;

import health.medunited.nfcapp_android.R;

public class MqttClientManager {
    private static final Logger log = Logger.getLogger(MqttClientManager.class.getName());
    private static MqttClientManager instance;
    private MqttClient mqttClient;
    private MqttCallbackHandler callbackHandler;

    private ConnectionListener connectionListener;
    static ObjectMapper objectMapper = new ObjectMapper();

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

    public void connect(String transactionId, Context context) {
        // Early return if client is already connected
        if (mqttClient != null && mqttClient.isConnected()) {
            return;
        }

        try {
            mqttClient = new MqttClient(Broker.getBrokerUrl(), transactionId, new MemoryPersistence());

            // Create MQTT connection options
            MqttConnectOptions options = new MqttConnectOptions();

            // Configure SSL/TLS options
            options.setSocketFactory(createSSLSocketFactory(context));

            Map<String, String> commandResponse = Collections.singletonMap("NO-COMMAND", "500000000E000000000483020000");

            MessageEnvelope messageEnvelope = new MessageEnvelope(transactionId, commandResponse);
            String jsonPayload = objectMapper.writeValueAsString(messageEnvelope);

            options.setWill(Topics.CARD_TERMINAL, jsonPayload.getBytes(), 2, false);

            mqttClient.connect(options);
            // Connection success
            if (connectionListener != null) {
                connectionListener.onConnectionSuccess();
            }

            try {
                mqttClient.subscribe(Topics.DEVICE_SESSION + transactionId);
            } catch (MqttException e) {
                log.log(Level.SEVERE, "Error subscribing to the topic: ", e);
            }
        } catch (Exception e) {
            log.log(Level.SEVERE, "Error communicating with the server: ", e);
            // Connection failure
            if (connectionListener != null) {
                connectionListener.onConnectionFailure();
            }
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
        mqttClient.publish(topic, message);
    }

    public void sendFUMessage(String transactionId) throws MqttException {
        Map<String, String> commandResponse = Collections.singletonMap("NO-COMMAND", "500000000E000000000482020000");
        MessageEnvelope messageEnvelope = new MessageEnvelope(transactionId, commandResponse);
        try {
            String jsonPayload = objectMapper.writeValueAsString(messageEnvelope);
            MqttMessage message = new MqttMessage(jsonPayload.getBytes());
            mqttClient.publish(Topics.CARD_TERMINAL, message);
        } catch (JsonProcessingException e) {
            log.log(Level.SEVERE, "Error serializing LWT message: ", e);
        }
    }

    public void sendCardInsertedMessage(String transactionId) throws MqttException {
        Map<String, String> commandResponse = Collections.singletonMap("NO-COMMAND", "500000000E000000000484020000");
        MessageEnvelope messageEnvelope = new MessageEnvelope(transactionId, commandResponse);
        try {
            String jsonPayload = objectMapper.writeValueAsString(messageEnvelope);
            MqttMessage message = new MqttMessage(jsonPayload.getBytes());
            mqttClient.publish(Topics.CARD_TERMINAL, message);
        } catch (JsonProcessingException e) {
            log.log(Level.SEVERE, "Error serializing LWT message: ", e);
        }
    }

    public void sendCardRemovedEvent(String transactionId) throws MqttException {
        Map<String, String> commandResponse = Collections.singletonMap("NO-COMMAND", "500000000E000000000485020000");
        MessageEnvelope messageEnvelope = new MessageEnvelope(transactionId, commandResponse);
        try {
            String jsonPayload = objectMapper.writeValueAsString(messageEnvelope);
            MqttMessage message = new MqttMessage(jsonPayload.getBytes());
            mqttClient.publish(Topics.CARD_TERMINAL, message);
        } catch (JsonProcessingException e) {
            log.log(Level.SEVERE, "Error serializing LWT message: ", e);
        }
    }
}
