package health.medunited.nfcapp_android.service;
import android.app.Service;
import android.content.Intent;
import android.os.IBinder;
import android.util.Log;

import health.medunited.nfcapp_android.artemis.ConnectionListener;
import health.medunited.nfcapp_android.artemis.MqttClientManager;
import health.medunited.nfcapp_android.util.DeviceUtils;

public class MQTTService extends Service implements ConnectionListener {
    private MqttClientManager mqttClientManager;
    public static final String MQTT_CONNECTION_STATUS_ACTION = "health.medunited.nfcapp_android.MQTT_CONNECTION_STATUS";
    public static final String MQTT_CONNECTION_STATUS_EXTRA = "connection_status";
    public MQTTService() {
    }

    @Override
    public void onCreate() {
        super.onCreate();
        mqttClientManager = MqttClientManager.getInstance();
        mqttClientManager.setConnectionListener(this);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {

        String transactionId = DeviceUtils.getTransactionId(this);
        if (transactionId != null) {
            mqttClientManager.connect(transactionId, this);
        } else {
            Log.e("MQTTService", "TransactionId is not provided!");
        }

        // Service will not be recreated if it gets terminated
        return START_NOT_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        mqttClientManager.disconnect();
    }

    @Override
    public void onConnectionSuccess() {
        // Connection success, send a broadcast to notify the MainActivity
        Intent intent = new Intent(MQTT_CONNECTION_STATUS_ACTION);
        intent.putExtra(MQTT_CONNECTION_STATUS_EXTRA, true);
        sendBroadcast(intent);
    }

    @Override
    public void onConnectionFailure() {
        // Connection failure, send a broadcast to notify the MainActivity
        Intent intent = new Intent(MQTT_CONNECTION_STATUS_ACTION);
        intent.putExtra(MQTT_CONNECTION_STATUS_EXTRA, false);
        sendBroadcast(intent);
    }
}
