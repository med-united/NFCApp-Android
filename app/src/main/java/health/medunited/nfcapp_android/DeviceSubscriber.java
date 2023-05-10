package health.medunited.nfcapp_android;

import android.util.Log;

import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;

public class DeviceSubscriber {
    static String topic = "Device";

    //Change this for your IPv4 address to test it
    static String broker = "tcp://192.168.1.23:1883";
    static String clientId = "AndroidAppSubscriber";

    public static void subscribe() {
        try {
            MqttClient client = new MqttClient(broker, clientId, new MemoryPersistence());

            client.connect();
            Log.d("ACTIVEMQ", "Connected to broker: " + broker);

            client.subscribe(topic, (topic, message) -> System.out.println("Received message: " + new String(message.getPayload())));

            Log.d("ACTIVEMQ", "Subscribed to topic: " + topic);

        } catch (MqttException me) {
            Log.e("ACTIVEMQ", "Error: " + me.getMessage());
        }
    }
}