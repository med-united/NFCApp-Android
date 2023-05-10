package health.medunited.nfcapp_android;

import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;

public class CardTerminalPublisher {
    static String brokerUrl = "tcp://192.168.27.188:1883"; // Replace with your broker URL
    static String clientId = "android-app";
    static String cardTerminalQueue = "CardTerminal";

    public static void sendMessage(String deviceId) throws MqttException {
        MqttClient client = new MqttClient(brokerUrl, clientId, new MemoryPersistence());
        client.connect();
        MqttMessage message = new MqttMessage(deviceId.getBytes());
        client.publish(cardTerminalQueue, message);
        client.disconnect();
    }

}
