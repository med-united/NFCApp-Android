package health.medunited.nfcapp_android.activities;

import android.app.PendingIntent;
import android.content.Intent;
import android.content.IntentFilter;
import android.nfc.NfcAdapter;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Window;
import android.widget.Button;
import android.widget.TextView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomsheet.BottomSheetDialog;

import org.eclipse.paho.client.mqttv3.MqttException;
import org.greenrobot.eventbus.EventBus;

import java.util.logging.Level;
import java.util.logging.Logger;

import de.gematik.ti.cardreader.provider.nfc.control.NfcCardChecker;
import de.gematik.ti.cardreader.provider.nfc.entities.NfcCardReader;
import health.medunited.nfcapp_android.artemis.MQTTClient;
import health.medunited.nfcapp_android.egk.CardAbsentEventSubscriber;
import health.medunited.nfcapp_android.egk.CardCommandHandler;
import health.medunited.nfcapp_android.egk.CardPresentEventSubscriber;
import health.medunited.nfcapp_android.R;
import health.medunited.nfcapp_android.util.DeviceUtils;

public class CardInsertionActivity extends AppCompatActivity {

    private static final Logger log = Logger.getLogger(CardInsertionActivity.class.getName());

    private NfcCardReader nfcCardReader;
    private NfcAdapter nfcAdapter;
    private NfcCardChecker nfcCardChecker;

    private CardCommandHandler cardCommandHandler;
    private CardPresentEventSubscriber cardPresentEventSubscriber;
    private CardAbsentEventSubscriber cardAbsentEventSubscriber;
    private BottomSheetDialog bottomSheetDialog;
    private Handler handler;
    private MQTTClient mqttClient;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        supportRequestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.activity_card_insert);
        mqttClient = MQTTClient.getInstance();
        handler = new Handler(Looper.getMainLooper());
        initializeViews();
        initializeNfcAdapter();
        initializeCardReader();
        initializeEventBus(getCombinedDigits());
    }

    @Override
    protected void onResume() {
        super.onResume();
        enableForegroundDispatch();
    }

    @Override
    protected void onPause() {
        super.onPause();
        disableForegroundDispatch();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        unregisterEventBus();
    }

    private void initializeViews() {
        setupPreviousButton();
        setupConnectCardButton();
    }

    private void initializeNfcAdapter() {
        nfcAdapter = NfcAdapter.getDefaultAdapter(this);
    }

    private void initializeCardReader() {
        nfcCardReader = new NfcCardReader(nfcAdapter, this);
        nfcCardChecker = new NfcCardChecker(nfcCardReader);
    }

    private void initializeEventBus(String digits) {
        cardCommandHandler = new CardCommandHandler(digits, this);
        cardPresentEventSubscriber = new CardPresentEventSubscriber(this);
        cardAbsentEventSubscriber = new CardAbsentEventSubscriber(this);
        EventBus eventBus = EventBus.getDefault();
        eventBus.register(cardCommandHandler);
        eventBus.register(cardPresentEventSubscriber);
        eventBus.register(cardAbsentEventSubscriber);
    }

    private void unregisterEventBus() {
        EventBus eventBus = EventBus.getDefault();
        eventBus.unregister(cardCommandHandler);
        eventBus.unregister(cardPresentEventSubscriber);
        eventBus.unregister(cardAbsentEventSubscriber);
    }

    private String getCombinedDigits() {
        Bundle enteredDigits = getIntent().getExtras();
        String digit1 = enteredDigits.getString("digit1");
        String digit2 = enteredDigits.getString("digit2");
        String digit3 = enteredDigits.getString("digit3");
        String digit4 = enteredDigits.getString("digit4");
        String digit5 = enteredDigits.getString("digit5");
        String digit6 = enteredDigits.getString("digit6");
        return digit1 + digit2 + digit3 + digit4 + digit5 + digit6;
    }

    private void subscribeToDeviceEvents() {
        mqttClient.subscribe(DeviceUtils.getDeviceId(this), this);
        String text = "Für Nachrichten angemeldet";
        setStatusText(text);
    }

    private void publishDeviceFUMessage() {
        try {
            mqttClient.sendFUMessage(DeviceUtils.getDeviceId(this));
            String text = "Neues Gerät angemeldet";
            setStatusText(text);
        } catch (MqttException e) {
            log.log(Level.SEVERE, "Error communicating with the server: ", e);
            String text = "Fehler bei Gerät anmelden";
            setStatusText(text);
        }
    }

    public void setStatusText(String text) {
        if(bottomSheetDialog != null) {
            TextView textView = bottomSheetDialog.findViewById(R.id.statusText);
            assert textView != null;
            textView.setText(text);
        } else {
            Log.w("VIEW", "bottomSheetDialog not available yet");
        }
    }

    private void setupPreviousButton() {
        Button previousButton = findViewById(R.id.previous_button);
        previousButton.setOnClickListener(v -> {
            finishAndRemoveTask();
        });
    }

    private void setupConnectCardButton() {
        Button connectCardButton = findViewById(R.id.button5);
        connectCardButton.setOnClickListener(v -> {
            subscribeToDeviceEvents();
            publishDeviceFUMessage();
            showScanningDialog();
        });
    }

    private void showScanningDialog() {
        bottomSheetDialog = new BottomSheetDialog(this);
        bottomSheetDialog.setContentView(R.layout.dialog_scanning_card);
        bottomSheetDialog.setCanceledOnTouchOutside(false);
        Button buttonCancel = bottomSheetDialog.findViewById(R.id.button_cancel);
        assert buttonCancel != null;
        bottomSheetDialog.show();
        buttonCancel.setOnClickListener(v -> {
            bottomSheetDialog.dismiss();
            finishAndRemoveTask();
        });
    }

    public void setMessageCount(int progress) {
        ProgressBar progressBar = bottomSheetDialog.findViewById(R.id.progressBar);
        assert progressBar != null;
        progressBar.setProgress(progress, true);
    }

    public void showScanningCompletedDialog() {
        bottomSheetDialog.dismiss();
        bottomSheetDialog.setContentView(R.layout.dialog_card_reading_completed);
        bottomSheetDialog.show();
        // Wait for 1 second and navigate to the next screen
        handler.postDelayed(() -> {
            Intent intent = new Intent(CardInsertionActivity.this, PrescriptionRetrieveActivity.class);
            startActivity(intent);
            unregisterEventBus();
        }, 1000);
    }

    private void enableForegroundDispatch() {
        if (nfcAdapter != null) {
            Intent intent = getIntent();
            if (intent != null) {
                onNewIntent(intent);
            }
            IntentFilter tagDetected = new IntentFilter(NfcAdapter.ACTION_TAG_DISCOVERED);
            IntentFilter[] filters = new IntentFilter[]{tagDetected};
            PendingIntent pendingIntent = PendingIntent.getActivity(
                    this, 0, new Intent(this, getClass()).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE);
            nfcAdapter.enableForegroundDispatch(this, pendingIntent, filters, null);
        }
    }

    private void disableForegroundDispatch() {
        if (nfcAdapter != null) {
            nfcAdapter.disableForegroundDispatch(this);
        }
    }
}
