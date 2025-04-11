package health.medunited.nfcapp_android.websocket;

import android.content.Context;
import android.util.Log;
import health.medunited.nfcapp_android.egk.CardCommandHandler;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import javax.xml.bind.DatatypeConverter;
import java.net.URI;
import java.net.URISyntaxException;
import java.security.cert.X509Certificate;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class WebSocketClient {
    private static WebSocketClient instance;
    private static final Set<String> PROCESSABLE_TYPES_OF_MESSAGES = Set.of(
            "sendAPDU",
            "requestSMSCodeResponse", "confirmSMSCodeResponse",
            "eRezeptTokensFromAVS", "eRezeptBundlesFromAVS",
            "receiveTasklistError", "genericErrorMessage");
    private final String cardSessionId = UUID.randomUUID().toString();
    private final URI brokerUrl;
    private final Set<CallbackHandler> callbackHandlers = new HashSet<>();
    dev.gustavoavila.websocketclient.WebSocketClient webSocketClient;
    private String correlationId;

    public WebSocketClient(String brokerUrl) throws URISyntaxException {
        this.brokerUrl = new URI(brokerUrl);
    }

    public static void init(String brokerUrl) throws URISyntaxException {
        if (instance != null) {
            // to some cleanup
            instance.disconnect();
        }

        instance = new WebSocketClient(brokerUrl);
    }

    public static WebSocketClient getInstance() {
        if (instance == null) {
            throw new RuntimeException("Must be initialized first.");
        }
        return instance;
    }

    public static SSLSocketFactory getNaiveSSLSocketFactory() {
        try {
            // Erstelle einen TrustManager, der alle Zertifikate akzeptiert
            TrustManager[] trustAllCerts = new TrustManager[]{
                    new X509TrustManager() {
                        public java.security.cert.X509Certificate[] getAcceptedIssuers() {
                            return new X509Certificate[]{};
                        }

                        public void checkClientTrusted(
                                java.security.cert.X509Certificate[] certs, String authType) {
                        }

                        public void checkServerTrusted(
                                java.security.cert.X509Certificate[] certs, String authType) {
                        }
                    }
            };

            // Installiere den all-trusting TrustManager
            SSLContext sc = SSLContext.getInstance("SSL");
            sc.init(null, trustAllCerts, new java.security.SecureRandom());

            // Erstelle eine SSLSocketFactory, die alle Zertifikate akzeptiert
            return sc.getSocketFactory();
        } catch (Exception e) {
            Log.e(WebSocketClient.class.getName(), "getNaiveSSLSocketFactory", e);
            return null;
        }
    }

    public void connect(Context context, ConnectionListener connectionListener) {
        // 192.168.181.154
        webSocketClient = new dev.gustavoavila.websocketclient.WebSocketClient(brokerUrl) {
            @Override
            public void onOpen() {
                if (connectionListener != null) {
                    connectionListener.onConnectionSuccess();
                }
            }

            @Override
            public void onTextReceived(String message) {
                Log.d(WebSocketClient.class.getName(), "onTextReceived " + message);

                // [
                //  {
                //    "type": "sendAPDU",
                //    "payload": "eyJjYXJkU2Vzc2lvbklkIjoiMzUwOTU4NGEtMDRlNy00NzU2LWJhYjAtMGRhNGE4NGQwYzEyIiwiYXBkdSI6IkFJZ0FBQmlBSjJpQkdabVpsb05wRDdiRDI3RWgweTFrbVV0RDN0a0EifQ=="
                //  },
                //  "38a5fb1b-f8e4-4132-8ec6-00fcd07bc5cc"
                //]
                // payload base64 decoded:
                // {
                //  "cardSessionId": "3509584a-04e7-4756-bab0-0da4a84d0c12",
                //  "apdu": "AIgAABiAJ2iBGZmZloNpD7bD27Eh0y1kmUtD3tkA"
                //}
                try {
                    JSONObject firstMessage;
                    if (message.charAt(0) == '{') {
                        firstMessage = new JSONObject(message);
                    } else {
                        JSONArray jObject = new JSONArray(message);
                        firstMessage = jObject.getJSONObject(0);
                        if (jObject.length() == 3) {
                            correlationId = jObject.getString(2);
                        }
                    }
                    String type = firstMessage.getString("type");
                    if (!PROCESSABLE_TYPES_OF_MESSAGES.contains(type)) {
                        Log.d(WebSocketClient.class.getName(), "Ignoring message of type " + type);
                        return;
                    }

                    byte[] messagePayload;
                    String payload = firstMessage.getString("payload");
                    String payloadDecoded = new String(DatatypeConverter.parseBase64Binary(payload));
                    JSONObject payloadJson = new JSONObject(payloadDecoded);
                    messagePayload = switch (type) {
                        case "eRezeptTokensFromAVS",
                             "eRezeptBundlesFromAVS",
                             "requestSMSCodeResponse",
                             "confirmSMSCodeResponse" -> payloadJson.toString().getBytes();
                        case "receiveTasklistError" -> payloadJson.getString("errormessage").getBytes();
                        case "genericErrorMessage" -> payloadJson.getString("error").getBytes();
                        default -> {
                            String apdu = payloadJson.getString("apdu");
                            yield DatatypeConverter.parseBase64Binary(apdu);
                        }
                    };

                    for (CallbackHandler callback : WebSocketClient.this.callbackHandlers) {
                        callback.onMessageArrived(type, messagePayload);
                    }
                } catch (JSONException e) {
                    Log.e(WebSocketClient.class.getName(), "onTextReceived could not process message", e);
                }
            }

            @Override
            public void onBinaryReceived(byte[] data) {
                Log.d(WebSocketClient.class.getName(), "onBinaryReceived");
            }

            @Override
            public void onPingReceived(byte[] data) {
                Log.d(WebSocketClient.class.getName(), "onPingReceived");
            }

            @Override
            public void onPongReceived(byte[] data) {
                Log.d(WebSocketClient.class.getName(), "onPongReceived");
            }

            @Override
            public void onException(Exception e) {
                Log.e("Websocket", "Websocket Exception", e);
                if (connectionListener != null) {
                    connectionListener.onConnectionFailure();
                }
            }

            @Override
            public void onCloseReceived(int reason, String description) {

            }
        };

        webSocketClient.setSSLSocketFactory(getNaiveSSLSocketFactory());
        webSocketClient.setConnectTimeout(10000);
        webSocketClient.setReadTimeout(60000);
        // webSocketClient.addHeader("Origin", "http://developer.example.com");
        webSocketClient.enableAutomaticReconnection(5000);
        webSocketClient.connect();
    }

    public void publish(CardTerminalMessage message) {
        if (message.isApdu()) {
            // [
            //  {
            //    "type": "sendAPDUResponse",
            //    "payload": "eyJjYXJkU2Vzc2lvbklkIjoiMzUwOTU4NGEtMDRlNy00NzU2LWJhYjAtMGRhNGE4NGQwYzEyIiwicmVzcG9uc2UiOiJrYk5BSzR4djRueXZ3RU80ZndnbVptbkZud0dTYjIrV0RmdEpxMlN1czBsd3g1clFVUTl0cTBRMXFLd2x5anhwYUFMMENTSjFnV1JWUWtmVnpvWXh4WkFBIn0="
            //  },
            //  "38a5fb1b-f8e4-4132-8ec6-00fcd07bc5cc"
            //]
            // base 64 decoded payload:
            // {
            //  "cardSessionId": "3509584a-04e7-4756-bab0-0da4a84d0c12",
            //  "response": "kbNAK4xv4nyvwEO4fwgmZmnFnwGSb2+WDftJq2Sus0lwx5rQUQ9tq0Q1qKwlyjxpaAL0CSJ1gWRVQkfVzoYxxZAA"
            //}
            String response = DatatypeConverter.printBase64Binary(message.getMessage());
            String websocketMessage = "[{\"type\": \"sendAPDUResponse\", \"payload\": \"" + DatatypeConverter.printBase64Binary(("{\"response\": \"" + response + "\"}").getBytes()) + "\"}, \"" + cardSessionId + "\", \"" + correlationId + "\"]";
            Log.d(WebSocketClient.class.getName(), websocketMessage);
            webSocketClient.send(websocketMessage);
        } else {
            String websocketMessage = new String(message.getMessage());
            Log.d(WebSocketClient.class.getName(), websocketMessage);
            webSocketClient.send(websocketMessage);
        }
    }

    public void disconnect() {
        webSocketClient.close(0, 0, null);
    }

    public void subscribe(CallbackHandler callback) {
        this.callbackHandlers.add(callback);
    }

    public void unsubscribe(CallbackHandler callback) {
        this.callbackHandlers.remove(callback);
    }

    public void sendCardRemovedEvent(String deviceId) {

    }

    public void sendFUMessage(String deviceId) {

    }

    public String getCardSessionId() {
        return cardSessionId;
    }

    public void sendCardInsertedMessage(String deviceId, String json) {
        String registerEgk = "[{\n" +
                "      \"type\": \"registerEGK\",\n" +
                "      \"payload\": \"" + CardCommandHandler.printBase64Binary(json.getBytes()) + "\"\n" +
                "    }, \"" + cardSessionId + "\", \"" + UUID.randomUUID().toString() + "\"]";
        Log.d(WebSocketClient.class.getName(), registerEgk);
        webSocketClient.send(registerEgk);
    }
}
