package health.medunited.nfcapp_android.artemis;

import java.util.Map;

public class MessageEnvelope {
    private String transactionId;
    private Map<String, String> messages;

    public MessageEnvelope() {

    }

    public MessageEnvelope(String transactionId, Map<String, String> messages) {
        this.transactionId = transactionId;
        this.messages = messages;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public Map<String, String> getMessages() {
        return messages;
    }

}

