package health.medunited.nfcapp_android;

import android.app.Application;

import org.greenrobot.eventbus.EventBus;

public class NFCApp extends Application {
    private String cardAccessNumber;
    private String phoneNumber;
    private boolean quickCheckout;
    private boolean testEnvironment;

    @Override
    public void onCreate() {
        super.onCreate();
        NFCAppEventBusIndex eventBusIndex = new NFCAppEventBusIndex();
        EventBus.builder().addIndex(eventBusIndex).installDefaultEventBus();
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