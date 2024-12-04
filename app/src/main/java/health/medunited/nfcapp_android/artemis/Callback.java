package health.medunited.nfcapp_android.artemis;

import android.util.Log;

import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;

public interface Callback {
    void connectionLost(Throwable cause);
    void messageArrived(String topic, MqttMessage message);
    void deliveryComplete(IMqttDeliveryToken token);
}
