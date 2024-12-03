package health.medunited.nfcapp_android.artemis;

import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttMessage;

public interface CallbackHandler {
    void onConnectionLost();

    void onMessageArrived(String topic, String type, MqttMessage message);

    void onDeliveryComplete(IMqttDeliveryToken token);
}
