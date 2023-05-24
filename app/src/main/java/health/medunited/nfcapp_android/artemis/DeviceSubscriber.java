package health.medunited.nfcapp_android.artemis;

import android.util.Log;

import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;

import health.medunited.nfcapp_android.PaceKeyEventSubscriber;

public class DeviceSubscriber {
    //Change this for your IPv4 address to test it
    static String broker = "tcp://localhost:1883";
    static String clientId = "AndroidAppSubscriber";

    public static void subscribe(String deviceId) {

        String queue = "Device/" + deviceId;

        try {
            MqttClient client = new MqttClient(broker, clientId, new MemoryPersistence());

            client.connect();
            Log.d("ACTIVEMQ", "Connected to broker: " + broker);

            client.subscribe(queue, (q, message) -> {
                String payload = new String(message.getPayload());
                Log.d("ACTIVEMQ", "Received message: " + payload);

                //TODO: Put the payload as a parameter
                PaceKeyEventSubscriber.sendReadBinary();
            });

            Log.d("ACTIVEMQ", "Subscribed to queue: " + queue);

        } catch (MqttException me) {
            Log.e("ACTIVEMQ", "Error: " + me.getMessage());
        }
    }
}