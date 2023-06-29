package health.medunited.nfcapp_android.artemis;
public class Broker {
    static String brokerUrl; // Replace with your broker URL

    public static void setBrokerUrl(String brokerUrl) {
        Broker.brokerUrl = brokerUrl;
    }

    public static String getBrokerUrl() {
        return brokerUrl;
    }
}
