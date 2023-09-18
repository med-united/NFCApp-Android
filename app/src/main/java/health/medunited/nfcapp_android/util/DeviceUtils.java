package health.medunited.nfcapp_android.util;

import java.util.UUID;

public class DeviceUtils {
    private static String transactionId = resetTransactionId();

    public static String getTransactionId(Context context) {
        return DeviceUtils.transactionId;
    }

    public static void setTransactionId(Context context, String newTransactionId) {
        DeviceUtils.transactionId = newTransactionId;
    }

    public static String resetTransactionId(Context context) {
        setTransactionId(UUID.randomUUID().toString());
        return getTransactionId();
    }
}
