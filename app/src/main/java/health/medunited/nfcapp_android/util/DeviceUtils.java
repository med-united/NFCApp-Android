package health.medunited.nfcapp_android.util;

import java.util.UUID;

public class DeviceUtils {
    private static String transactionId = resetTransactionId();

    public static String getTransactionId() {
        return DeviceUtils.transactionId;
    }

    public static void setTransactionId(String newTransactionId) {
        DeviceUtils.transactionId = newTransactionId;
    }

    public static String resetTransactionId() {
        String newTransactionId = UUID.randomUUID().toString();
        transactionId = newTransactionId;
        return newTransactionId;
    }
}
