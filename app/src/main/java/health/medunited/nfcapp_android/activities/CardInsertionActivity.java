package health.medunited.nfcapp_android.activities;

import android.app.Dialog;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.IntentFilter;
import android.nfc.NfcAdapter;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomsheet.BottomSheetDialog;

import org.eclipse.paho.client.mqttv3.MqttException;
import org.greenrobot.eventbus.EventBus;

import java.util.logging.Level;
import java.util.logging.Logger;

import de.gematik.ti.cardreader.provider.nfc.control.NfcCardChecker;
import de.gematik.ti.cardreader.provider.nfc.entities.NfcCardReader;
import health.medunited.nfcapp_android.egk.CardAbsentEventSubscriber;
import health.medunited.nfcapp_android.egk.CardCommandHandler;
import health.medunited.nfcapp_android.egk.CardPresentEventSubscriber;
import health.medunited.nfcapp_android.R;
import health.medunited.nfcapp_android.artemis.CardTerminalPublisher;
import health.medunited.nfcapp_android.artemis.DeviceSubscriber;

public class CardInsertionActivity extends AppCompatActivity {

    private static final Logger log = Logger.getLogger(CardInsertionActivity.class.getName());

    private NfcCardReader nfcCardReader;

    private NfcAdapter nfcAdapter;

    private NfcCardChecker nfcCardChecker;

    private CardCommandHandler cardCommandHandler;

    private CardPresentEventSubscriber cardPresentEventSubscriber;

    private CardAbsentEventSubscriber cardAbsentEventSubscriber;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_card_insert);

        // Extract the entered digits from the bundle
        Bundle enteredDigits = getIntent().getExtras();
        String digits = combineDigits(enteredDigits);

        setupPreviousButton();

        initializeNfcAdapter();
        initializeCardReader();
        initializeEventBus(digits);

        Button connectCardButton = findViewById(R.id.button5);
        connectCardButton.setOnClickListener(v -> {
            subscribeToDeviceEvents();
            publishDeviceFUMessage();
            showScanningDialog();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();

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

    @Override
    protected void onPause() {
        super.onPause();
        // Disable foreground dispatch when the activity is paused
        if (nfcAdapter != null) {
            nfcAdapter.disableForegroundDispatch(this);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Unregister the event subscribers when the activity is destroyed
        EventBus eventBus = EventBus.getDefault();
        eventBus.unregister(cardCommandHandler);
        eventBus.unregister(cardPresentEventSubscriber);
        eventBus.unregister(cardAbsentEventSubscriber);
        // Unsubscribe from Device queue
        DeviceSubscriber.unsubscribe();
    }

    private String combineDigits(Bundle digitsBundle) {
        return digitsBundle.getString("digit1") +
                digitsBundle.getString("digit2") +
                digitsBundle.getString("digit3") +
                digitsBundle.getString("digit4") +
                digitsBundle.getString("digit5") +
                digitsBundle.getString("digit6");
    }

    private void initializeNfcAdapter() {
        nfcAdapter = NfcAdapter.getDefaultAdapter(this);
    }

    private void initializeCardReader() {
        nfcCardReader = new NfcCardReader(nfcAdapter, this);
        nfcCardChecker = new NfcCardChecker(nfcCardReader);
    }

    private void initializeEventBus(String digits) {
        cardCommandHandler = new CardCommandHandler(digits);
        cardPresentEventSubscriber = new CardPresentEventSubscriber(this);
        cardAbsentEventSubscriber = new CardAbsentEventSubscriber(this);
        EventBus eventBus = EventBus.getDefault();
        eventBus.register(cardCommandHandler);
        eventBus.register(cardPresentEventSubscriber);
        eventBus.register(cardAbsentEventSubscriber);
    }

    private void subscribeToDeviceEvents() {
        DeviceSubscriber.subscribe(Settings.Secure.getString(
                getContentResolver(), Settings.Secure.ANDROID_ID));
    }

    private void publishDeviceFUMessage() {
        try {
            CardTerminalPublisher.sendFUMessage(Settings.Secure.getString(
                    getContentResolver(), Settings.Secure.ANDROID_ID));
        } catch (MqttException e) {
            log.log(Level.SEVERE, "Error communicating with the server: ", e);
        }
    }

    private void setupPreviousButton() {
        Button previousButton = findViewById(R.id.previous_button);
        previousButton.setOnClickListener(v -> {
            Intent intent = new Intent(CardInsertionActivity.this, CanInsertionActivity.class);
            startActivity(intent);
        });
    }

    private void showScanningDialog() {

        final BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(this);
        bottomSheetDialog.setContentView(R.layout.dialog_scanning_card);
        bottomSheetDialog.show();

    }
}
