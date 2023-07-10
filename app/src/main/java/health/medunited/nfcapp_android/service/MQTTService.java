package health.medunited.nfcapp_android.service;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;
import android.util.Log;

import health.medunited.nfcapp_android.artemis.MqttClientManager;
import health.medunited.nfcapp_android.util.DeviceUtils;

public class MQTTService extends Service {
    private MqttClientManager mqttClientManager;

    public MQTTService() {}

    @Override
    public void onCreate() {
        super.onCreate();
        mqttClientManager = MqttClientManager.getInstance();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String deviceId = DeviceUtils.getDeviceId(this);
        if(deviceId != null){
            mqttClientManager.connect(deviceId, this);
        }
        else {
            Log.e("MQTTService", "DeviceId is not provided!");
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
}
