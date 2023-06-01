package health.medunited.nfcapp_android.artemis;

import android.util.Log;

import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;

import health.medunited.nfcapp_android.egk.CardCommandHandler;

public class DeviceSubscriber {
    static String broker = "tcp://localhost:1883";

    static String CLIENT_ID = "DeviceSubscriber";

    public static void subscribe(String deviceId) {

        String queue = "Device/" + deviceId;

        try {
            MqttClient client = new MqttClient(broker, CLIENT_ID, new MemoryPersistence());

            MqttConnectOptions connectOptions = new MqttConnectOptions();
            connectOptions.setCleanSession(false);

            client.connect(connectOptions);
            Log.d("ACTIVEMQ", "Connected to broker: " + broker);

            client.subscribe(queue);

            client.setCallback(new MqttCallback() {
                @Override
                public void connectionLost(Throwable cause) {
                    Log.e("ACTIVEMQ", "Connection lost: " + cause.getMessage());
                    // Handle connection loss and potential reconnection logic here
                }

                @Override
                public void messageArrived(String topic, MqttMessage message) {
                    CardCommandHandler.sendCommand(message.getPayload());
                }

                @Override
                public void deliveryComplete(IMqttDeliveryToken token) {
                    // Handle delivery complete if needed
                }
            });

            Log.d("ACTIVEMQ", "Subscribed to queue: " + queue);

        } catch (MqttException me) {
            Log.e("ACTIVEMQ", "Error: " + me.getMessage());
        }
    }
}