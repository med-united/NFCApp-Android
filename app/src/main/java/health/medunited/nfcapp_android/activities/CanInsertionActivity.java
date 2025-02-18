package health.medunited.nfcapp_android.activities;

import static health.medunited.nfcapp_android.activities.util.ActivityBehaviourUtils.defaultBackButtonBehaviour;

import android.content.Intent;
import android.nfc.NfcAdapter;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.view.KeyEvent;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Arrays;

import health.medunited.nfcapp_android.NFCApp;
import health.medunited.nfcapp_android.R;
import health.medunited.nfcapp_android.activities.util.DigitsInput;
import health.medunited.nfcapp_android.activities.util.IgnoringTextWatcher;

public class CanInsertionActivity extends AppCompatActivity {
    private Button continueButton;
    private DigitsInput digitsInput;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_can_insert);

        digitsInput = new DigitsInput(this,
                Arrays.asList(R.id.digit1, R.id.digit2, R.id.digit3, R.id.digit4, R.id.digit5, R.id.digit6));
        continueButton = findViewById(R.id.continue_button);
        digitsInput.addTextChangedListener(new IgnoringTextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                continueButton.setEnabled(digitsInput.isComplete());
            }
        });
        continueButton.setEnabled(false);
        continueButton.setOnClickListener(v -> {
            String cardAccessNumber = digitsInput.getText();
            ((NFCApp) getApplication()).setCardAccessNumber(cardAccessNumber);
            Intent intent = new Intent(CanInsertionActivity.this, CardInsertionActivity.class);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                intent.setPackage(CardInsertionActivity.class.getPackageName());
            }
            startActivity(intent);
        });

        defaultBackButtonBehaviour(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        NfcAdapter nfcAdapter = NfcAdapter.getDefaultAdapter(this);
        nfcAdapter.disableReaderMode(this);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (digitsInput.onKeyDown(keyCode, event)) {
            return true;
        } else {
            return super.onKeyDown(keyCode, event);
        }
    }
}