package health.medunited.nfcapp_android;

import android.annotation.SuppressLint;
import android.app.Application;
import android.content.Context;
import android.provider.Settings;
import android.util.Log;

import org.greenrobot.eventbus.EventBus;

public class NFCApp extends Application {
    private String cardAccessNumber;
    private String phoneNumber;
    private boolean quickCheckout;
    private boolean testEnvironment;

    private String androidId;

    @SuppressLint("HardwareIds")
    @Override
    public void onCreate() {
        super.onCreate();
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

    public boolean isQuickCheckout() {
        return quickCheckout;
    }

    public void setQuickCheckout(boolean quickCheckout) {
        this.quickCheckout = quickCheckout;
    }

    public boolean isTestEnvironment() {
        return testEnvironment;
    }

    public void setTestEnvironment(boolean testEnvironment) {
        this.testEnvironment = testEnvironment;
    }
}