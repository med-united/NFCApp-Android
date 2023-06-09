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
import health.medunited.nfcapp_android.activities.CardInsertionActivity;
import health.medunited.nfcapp_android.activities.PrescriptionRedeemActivity;
import health.medunited.nfcapp_android.activities.task.FetchPrescriptions;
import health.medunited.nfcapp_android.codec.Message;
import health.medunited.nfcapp_android.egk.CardCommandHandler;
import health.medunited.nfcapp_android.prescription.Prescription;

public class DeviceSubscriber {

    static MqttClient client;


    static boolean first = true;
    static int messageCount = 0;

    public static void subscribe(String deviceId, CardInsertionActivity cardInsertionActivity) {
        messageCount = 0;
        first = true;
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
                    String text = "Fehler mit Serververbindung";
                    cardInsertionActivity.setStatusText(text);
                }

                @Override
                public void messageArrived(String topic, MqttMessage message) {
                    messageCount++;
                    cardInsertionActivity.runOnUiThread(() -> {
                        cardInsertionActivity.setMessageCount(messageCount);
                    });
                    IResponseApdu iResponseApdu = CardCommandHandler.sendCommand(message.getPayload());
                    try {
                        if(iResponseApdu != null) {
                            CardTerminalPublisher.sendCardResponseEvent(deviceId, message.getPayload(), iResponseApdu);
                        } else {
                            Log.w("APDU", "No response given");
                        }
                        Message sicct = new Message(message.getPayload());
                        // last message: 6B00020EA0000000000700B08700000000
                        if(sicct.getCLA() == 0x00 && sicct.getIns() == (byte)0xB0 && sicct.getP1() == (byte) 0x87 && sicct.getP2() == 0x00) {
                            if(first) {
                                first = false;
                            } else {
                                cardInsertionActivity.runOnUiThread(() -> {
                                    new FetchPrescriptions(cardInsertionActivity).execute();
                                });
                            }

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
            String text = "Fehler mit 1. Serververbindung";
            cardInsertionActivity.setStatusText(text);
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