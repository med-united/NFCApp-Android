package health.medunited.nfcapp_android;

import android.app.Application;

public class NFCApp extends Application {

    private String phoneNumber;
    private boolean useTestEnvironment;
    private String cardAccessNumber;

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public boolean isUseTestEnvironment() {
        return useTestEnvironment;
    }

    public void setUseTestEnvironment(boolean useTestEnvironment) {
        this.useTestEnvironment = useTestEnvironment;
    }

    public String getCardAccessNumber() {
        return this.cardAccessNumber;
    }

    public void setCardAccessNumber(String cardAccessNumber) {
        this.cardAccessNumber = cardAccessNumber;
    }
}