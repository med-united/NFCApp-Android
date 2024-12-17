package health.medunited.nfcapp_android;

import android.app.Application;

public class NFCApp extends Application {

    private boolean useTestEnvironment = false;

    public boolean isUseTestEnvironment() {
        return useTestEnvironment;
    }

    public void setUseTestEnvironment(boolean useTestEnvironment) {
        this.useTestEnvironment = useTestEnvironment;
    }
}