package health.medunited.nfcapp_android;

import android.content.Intent;
import android.nfc.NfcAdapter;
import android.nfc.Tag;
import android.nfc.tech.IsoDep;
import android.os.Bundle;
import android.util.Log;

import androidx.appcompat.app.AppCompatActivity;

import de.gematik.ti.cardreader.provider.nfc.control.NfcCardChecker;
import de.gematik.ti.cardreader.provider.nfc.entities.NfcCardReader;

import org.greenrobot.eventbus.EventBus;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MyApp";
    private NfcCardReader nfcCardReader;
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

//        DeviceSubscriber.subscribe(Secure.getString(getContentResolver(),
//                Secure.ANDROID_ID));
//
//        try {
//            CardTerminalPublisher.sendMessage(Secure.getString(getContentResolver(),
//                    Secure.ANDROID_ID));
//        } catch (MqttException e) {
//            throw new RuntimeException(e);
//        }

        Log.d(TAG, "Activity created");
    }

    protected void onResume() {
        super.onResume();
        // Update the current activity for the NfcCardReader
        nfcCardReader.updateActivity(this);
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Disable NFC reader mode when the activity is paused
        NfcAdapter nfcAdapter = NfcAdapter.getDefaultAdapter(this);
        if (nfcAdapter != null) {
            nfcAdapter.disableReaderMode(this);
        }
    }

}
