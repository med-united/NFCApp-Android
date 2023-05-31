package health.medunited.nfcapp_android.artemis;

import android.util.Log;

import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;

import java.util.Arrays;

import health.medunited.nfcapp_android.CardEventSubscriber;

public class DeviceSubscriber {
    //Change this for your IPv4 address to test it
    static String broker = "tcp://localhost:1883";
    static String clientId = "AndroidAppSubscriber";

    public static void subscribe(String deviceId) {

        String queue = "Device/" + deviceId;

        try {
            MqttClient client = new MqttClient(broker, clientId, new MemoryPersistence());

            MqttConnectOptions connectOptions = new MqttConnectOptions();
            connectOptions.setCleanSession(false); // Set clean session to false

            client.connect(connectOptions);
            Log.d("ACTIVEMQ", "Connected to broker: " + broker);

            client.subscribe(queue, (q, message) -> {
                String payload = new String(message.getPayload());
                Log.d("ACTIVEMQ", "Received message: " + Arrays.toString(payload.getBytes()));

                //TODO: Put the payload as a parameter and decide which case to use
                CardEventSubscriber.sendSelectFile();
                CardEventSubscriber.sendSelectHca();
                CardEventSubscriber.sendReadBinary();
            });

            Log.d("ACTIVEMQ", "Subscribed to queue: " + queue);

        } catch (MqttException me) {
            Log.e("ACTIVEMQ", "Error: " + me.getMessage());
        }
    }
}