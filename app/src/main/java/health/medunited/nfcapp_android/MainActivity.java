package health.medunited.nfcapp_android;

import static android.provider.Settings.*;

import android.app.PendingIntent;
import android.content.Intent;
import android.content.IntentFilter;
import android.nfc.NfcAdapter;
import android.nfc.Tag;
import android.os.Bundle;
import android.util.Log;

import androidx.appcompat.app.AppCompatActivity;

import org.greenrobot.eventbus.EventBus;

import java.lang.System;

import de.gematik.ti.cardreader.provider.api.card.Atr;
import de.gematik.ti.cardreader.provider.api.card.CardException;
import de.gematik.ti.cardreader.provider.api.card.ICard;
import de.gematik.ti.cardreader.provider.api.card.ICardChannel;
import de.gematik.ti.cardreader.provider.nfc.control.NfcCardChecker;
import de.gematik.ti.cardreader.provider.nfc.entities.NfcCardReader;
import de.gematik.ti.healthcard.control.common.CardDetector;

public class MainActivity extends AppCompatActivity {
    private static final String TAG = "MyApp";
    private NfcCardReader nfcCardReader;
    private NfcAdapter nfcAdapter;

    private NfcCardChecker nfcCardChecker;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Create an instance of NfcCardReader to listen for NFC tag events
        //TODO: comment out if you are using the virtual device
        NfcAdapter nfcAdapter = NfcAdapter.getDefaultAdapter(this);
        nfcCardReader = new NfcCardReader(nfcAdapter, this);

        // Create an instance of NfcCardChecker to periodically check the state of the NFC card
        //TODO: comment out if you are using the virtual device
        nfcCardChecker = new NfcCardChecker(nfcCardReader);

        EventBus eventBus = EventBus.getDefault();
        eventBus.register(new PaceKeyEventSubscriber());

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

    private void onTagDiscovered(Tag tag) {
        System.out.println(tag);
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





