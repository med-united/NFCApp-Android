package health.medunited.nfcapp_android.activities;

import static android.view.View.GONE;
import static android.view.View.VISIBLE;
import static health.medunited.nfcapp_android.activities.util.ActivityBehaviourUtils.defaultBackButtonBehaviour;

import android.content.Intent;
import android.nfc.NfcAdapter;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.greenrobot.eventbus.EventBus;

import java.util.logging.Level;
import java.util.logging.Logger;

import javax.xml.bind.DatatypeConverter;

import de.gematik.ti.cardreader.provider.api.command.IResponseApdu;
import de.gematik.ti.cardreader.provider.nfc.control.NfcCardChecker;
import de.gematik.ti.cardreader.provider.nfc.entities.NfcCardReader;
import health.medunited.nfcapp_android.NFCApp;
import health.medunited.nfcapp_android.R;
import health.medunited.nfcapp_android.activities.task.FetchPrescriptions;
import health.medunited.nfcapp_android.artemis.CallbackHandler;
import health.medunited.nfcapp_android.artemis.CardTerminalMessage;
import health.medunited.nfcapp_android.artemis.ClientManager;
import health.medunited.nfcapp_android.egk.CardAbsentEventSubscriber;
import health.medunited.nfcapp_android.egk.CardActivityListener;
import health.medunited.nfcapp_android.egk.CardCommandHandler;

public class CardInsertionActivity extends AppCompatActivity implements CallbackHandler, CardActivityListener {

    private static final Logger log = Logger.getLogger(CardInsertionActivity.class.getName());
    static int messageCount = 0;
    private NfcAdapter nfcAdapter;
    private CardCommandHandler cardCommandHandler;
    private CardAbsentEventSubscriber cardAbsentEventSubscriber;
    private String deviceId;

    private static void sendCardMessage(String deviceId, byte[] payload) {
        CardTerminalMessage cardTerminalMessage = new CardTerminalMessage();
        cardTerminalMessage.setDeviceId(deviceId);
        cardTerminalMessage.setMessage(payload);
        ClientManager.getInstance().publish(cardTerminalMessage);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_card_insert);

        messageCount = 0;

        Handler handler = new Handler(Looper.getMainLooper());
        initializeNfcAdapter();
        initializeCardReader();

        String cardAccessNumber = ((NFCApp) getApplication()).getCardAccessNumber();
        deviceId = ((NFCApp) getApplication()).getAndroidId();
        cardCommandHandler = new CardCommandHandler(cardAccessNumber, deviceId, this);
        cardAbsentEventSubscriber = new CardAbsentEventSubscriber(this, deviceId);

        defaultBackButtonBehaviour(this);

        subscribeToDeviceEvents();
        publishDeviceFUMessage();
    }

    @Override
    protected void onResume() {
        super.onResume();
        initializeEventBus();
    }

    @Override
    protected void onPause() {
        super.onPause();
        unregisterEventBus();
    }

    @Override
    public void onConnectionLost() {
        onError(ErrorMessage.ERROR_SERVER_CONNECTION);
        byte[] cardRemoveMessage = DatatypeConverter.parseHexBinary("500000000E000000000485020000");
        sendCardMessage(deviceId, cardRemoveMessage);
    }

    @Override
    public void onMessageArrived(String topic, String type, MqttMessage message) {
        messageCount++;
        setMessageCount(messageCount);

        byte[] payload = message.getPayload();

        switch (type) {
            case "eRezeptTokensFromAVS":
                Log.d("Card", "Message:" + type);
                runOnUiThread(() -> new FetchPrescriptions(this, type, payload).execute());
                break;
            case "eRezeptBundlesFromAVS":
                Log.d("Card", "Message:" + type);
                runOnUiThread(() -> new FetchPrescriptions(this, type, payload).execute());
                break;
            case "receiveTasklistError":
                Log.e("Card", "Message:" + type + ", payload:" + new String(payload));
                // cases: "The certificate is not valid"
                // - using a production environment 'PU' eHC on reference environment 'RU'
                // cases: Infrastructure issues - Error on https://erp-ref.zentral.erp.splitdns.ti-dienste.de ...
                onError(ErrorMessage.RECEIVE_TASK_LIST_ERROR);
                ClientManager.getInstance().sendCardRemovedEvent(deviceId);
                break;
            case "genericErrorMessage":
                Log.e("Card", "Message:" + type + ", payload:" + new String(payload));
                // cases: 610|WARNING|Operation RegisterEGK not allowed in AnonymousState.
                // - If you
                // previously started a card session by sending a confirm SMS code request, wait for the session to time out and retry the operation by passing a different session id if you want to use the same phone number.
                onError(ErrorMessage.GENERIC_ERROR);
                ClientManager.getInstance().sendCardRemovedEvent(deviceId);
                break;
            default:
                IResponseApdu iResponseApdu = CardCommandHandler.sendCommand(payload);
                sendCardMessage(deviceId, iResponseApdu.getBytes());
        }
    }

    @Override
    public void finishAndRemoveTask() {
        ClientManager.getInstance().sendCardRemovedEvent(deviceId);
        super.finishAndRemoveTask();
    }

    @Override
    public void onDeliveryComplete(IMqttDeliveryToken token) {
        // Handle delivery complete
    }

    private void initializeNfcAdapter() {
        nfcAdapter = NfcAdapter.getDefaultAdapter(this);
    }

    private void initializeCardReader() {
        NfcCardReader nfcCardReader = new NfcCardReader(nfcAdapter, this);
        NfcCardChecker nfcCardChecker = new NfcCardChecker(nfcCardReader);
    }

    private void initializeEventBus() {
        EventBus eventBus = EventBus.getDefault();
        eventBus.register(cardCommandHandler);
        eventBus.register(cardAbsentEventSubscriber);
    }

    private void unregisterEventBus() {
        EventBus eventBus = EventBus.getDefault();
        eventBus.unregister(cardCommandHandler);
        eventBus.unregister(cardAbsentEventSubscriber);
    }

    private void subscribeToDeviceEvents() {
        ClientManager.getInstance().subscribe(this);
        onProgress(ProgressMessage.SUBSCRIBED);
    }

    private void publishDeviceFUMessage() {
        try {
            ClientManager.getInstance().sendFUMessage(deviceId);
            onProgress(ProgressMessage.DEVICE_REGISTERED);
        } catch (Exception e) {
            log.log(Level.SEVERE, "Error communicating with the server: ", e);
            onError(ErrorMessage.FAILED_TO_REGISTER_DEVICE);
        }
    }

    public void setStatusText(String text) {
        TextView textView = findViewById(R.id.statusText);
        textView.setText(text);
    }

    public void setMessageCount(int progress) {
        ProgressBar progressBar = findViewById(R.id.progressBar);
        progressBar.setVisibility(VISIBLE);
        progressBar.setProgress(progress * 100 / Math.max(5, progress + 2), true);
    }

    public void navigateToNextActivity() {
        Intent intent = new Intent(this, PrescriptionRedeemActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            intent.setPackage(getApplicationContext().getPackageName());
        }
        startActivity(intent);
        finishAndRemoveTask();
    }

    @Override
    public void onError(ErrorMessage message) {
        runOnUiThread(() -> {
            switch (message) {
                case WRONG_PIN:
                    setStatusText("Falsche Zugangsnummer. Bitte prüfen.");
                    break;
                case CARD_NOT_READABLE:
                    setStatusText("Karte nicht lesbar. Bitte andere Karte verwenden.");
                    break;
                default:
                    setStatusText("Wiederholung notwendig.");
            }
            TextView textView = findViewById(R.id.description);
            textView.setVisibility(GONE);
            Button buttonRepeat = findViewById(R.id.button_repeat);
            assert buttonRepeat != null;
            buttonRepeat.setVisibility(VISIBLE);
            buttonRepeat.setOnClickListener(v -> {
                finishAndRemoveTask();
            });
        });
    }

    @Override
    public void onProgress(ProgressMessage message) {
        runOnUiThread(() -> {
            if (message == ProgressMessage.CARD_FOUND) {
                messageCount++;
                setMessageCount(messageCount);
                setStatusText("Karte verbunden. E-Rezepte werden übertragen.");
                TextView textView = findViewById(R.id.description);
                textView.setText("Bitte halten Sie Ihre Gesundheitskarte und Ihr Handy in Position.");
            }
        });
    }
}