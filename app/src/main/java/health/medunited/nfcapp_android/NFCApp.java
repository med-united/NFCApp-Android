package health.medunited.nfcapp_android;

import android.annotation.SuppressLint;
import android.app.Application;
import android.os.Build;
import android.provider.Settings;
import android.util.Log;
import health.medunited.nfcapp_android.exception.GlobalExceptionHandler;
import org.greenrobot.eventbus.EventBus;
import org.slf4j.impl.HandroidLoggerAdapter;

public class NFCApp extends Application {
    static {
        HandroidLoggerAdapter.DEBUG = BuildConfig.DEBUG;
        HandroidLoggerAdapter.ANDROID_API_LEVEL = Build.VERSION.SDK_INT;
        HandroidLoggerAdapter.APP_NAME = "NFCApp";
    }

    private String cardAccessNumber;
    private String phoneNumber;
    private boolean testEnvironment;
    private String androidId;

    @SuppressLint("HardwareIds")
    @Override
    public void onCreate() {
        super.onCreate();
        Thread.setDefaultUncaughtExceptionHandler(new GlobalExceptionHandler());
        NFCAppEventBusIndex eventBusIndex = new NFCAppEventBusIndex();
        EventBus.builder().addIndex(eventBusIndex).installDefaultEventBus();
        androidId = Settings.Secure.getString(this.getContentResolver(), Settings.Secure.ANDROID_ID);
        Log.d("App", "andoidId:" + androidId);
    }

    /**
     * A 64-bit number (expressed as a hexadecimal string), unique to each combination of
     * app-signing key, user, and device.
     */
    public String getAndroidId() {
        return androidId;
    }

    public String getCardAccessNumber() {
        return this.cardAccessNumber;
    }

    public void setCardAccessNumber(String cardAccessNumber) {
        this.cardAccessNumber = cardAccessNumber;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public boolean isTestEnvironment() {
        return testEnvironment;
    }

    public void setTestEnvironment(boolean testEnvironment) {
        this.testEnvironment = testEnvironment;
    }
}