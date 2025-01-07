package health.medunited.nfcapp_android.service;

import android.content.Intent;

import health.medunited.nfcapp_android.artemis.ClientManager;

public class ConnectionService extends AbstractService {
    public ConnectionService() {
    }

    @Override
    public void onCreate() {
        super.onCreate();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        ClientManager.getInstance().connect(this, this);
        // Service will not be recreated if it gets terminated
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        ClientManager.getInstance().disconnect();
    }
}