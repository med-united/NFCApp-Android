package health.medunited.nfcapp_android.artemis;

import android.util.Log;

import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;

import de.gematik.ti.cardreader.provider.api.command.IResponseApdu;
import de.gematik.ti.cardreader.provider.api.command.ResponseApdu;
import health.medunited.nfcapp_android.egk.CardCommandHandler;

public class DeviceSubscriber {

    static MqttClient client;

    public static void subscribe(String deviceId) {

        String queue = "Device/" + deviceId;

        try {
            client = new MqttClient(Broker.brokerUrl, deviceId + "_DeviceSubscriber", new MemoryPersistence());

            MqttConnectOptions connectOptions = new MqttConnectOptions();
            connectOptions.setCleanSession(false);

            client.connect(connectOptions);
            Log.d("ACTIVEMQ", "Connected to broker: " + Broker.brokerUrl);

            client.subscribe(queue);

            client.setCallback(new MqttCallback() {
                @Override
                public void connectionLost(Throwable cause) {
                    Log.e("ACTIVEMQ", "Connection lost: " + cause.getMessage(), cause);
                    // Handle connection loss and potential reconnection logic here
                }

                @Override
                public void messageArrived(String topic, MqttMessage message) {
                    IResponseApdu iResponseApdu = CardCommandHandler.sendCommand(message.getPayload());
                    try {
                        if(iResponseApdu != null) {
                            CardTerminalPublisher.sendCardResponseEvent(deviceId, message.getPayload(), iResponseApdu);
                        } else {
                            Log.w("APDU", "No response given");
                        }
                    } catch (Exception e) {
                        Log.e("ACTIVEMQ", "Can't send response: " + e.getMessage());
                    }
                }

                @Override
                public void deliveryComplete(IMqttDeliveryToken token) {
                    // Handle delivery complete if needed
                }
            });

            Log.d("ACTIVEMQ", "Subscribed to queue: " + queue);

        } catch (MqttException me) {
            Log.e("ACTIVEMQ", "Error: " + me.getMessage(), me);
        }
    }

    public static void unsubscribe() {
        try {
            if (client != null && client.isConnected()) {
                client.disconnect();
                client.close();
            }
        } catch (MqttException e) {
            Log.e("ACTIVEMQ", "Error during MQTT disconnection: " + e.getMessage());
        }
    }
}