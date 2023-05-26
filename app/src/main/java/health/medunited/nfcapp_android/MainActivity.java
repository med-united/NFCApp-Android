package health.medunited.nfcapp_android;

import android.app.PendingIntent;
import android.content.Intent;
import android.content.IntentFilter;
import android.nfc.NfcAdapter;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

import org.eclipse.paho.client.mqttv3.MqttException;
import org.greenrobot.eventbus.EventBus;

import de.gematik.ti.cardreader.provider.nfc.entities.NfcCardReader;
import health.medunited.nfcapp_android.artemis.CardTerminalPublisher;
import health.medunited.nfcapp_android.artemis.DeviceSubscriber;

public class MainActivity extends AppCompatActivity {
    private static final String TAG = "MyApp";
    private NfcCardReader nfcCardReader;
    private NfcAdapter nfcAdapter;

    private Button gesundheitskarteButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        gesundheitskarteButton = findViewById(R.id.button2);
        gesundheitskarteButton.setOnClickListener(v -> {
            // Logic to navigate to the next screen
            Intent intent = new Intent(MainActivity.this, CanInsertionActivity.class);
            startActivity(intent);
        });

        //nfcAdapter = NfcAdapter.getDefaultAdapter(this);
        // Create an instance of NfcCardReader to listen for NFC tag events
        nfcCardReader = new NfcCardReader(nfcAdapter, this);

        DeviceSubscriber.subscribe(Settings.Secure.getString(
                getContentResolver(), Settings.Secure.ANDROID_ID));

        try {
            CardTerminalPublisher.sendFUMessage(Settings.Secure.getString(
                    getContentResolver(), Settings.Secure.ANDROID_ID));
        } catch (MqttException e) {
            throw new RuntimeException(e);
        }

        EventBus eventBus = EventBus.getDefault();
        eventBus.register(new PaceKeyEventSubscriber(this));

        Log.d(TAG, "Activity created");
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

}





