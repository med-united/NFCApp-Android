package health.medunited.nfcapp_android.activities;

import static health.medunited.nfcapp_android.activities.util.ActivityBehaviourUtils.defaultBackButtonBehaviour;

import android.content.Context;
import android.content.Intent;
import android.nfc.NfcAdapter;
import android.os.Bundle;
import android.text.Editable;
import android.view.KeyEvent;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;

import health.medunited.nfcapp_android.NFCApp;
import health.medunited.nfcapp_android.R;
import health.medunited.nfcapp_android.activities.util.IgnoringTextWatcher;

public class CanInsertionActivity extends AppCompatActivity {
    private final List<EditText> digits = new ArrayList<>();
    private Button continueButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_can_insert);

        digits.clear();
        digits.add(((TextInputLayout) findViewById(R.id.digit1)).getEditText());
        digits.add(((TextInputLayout) findViewById(R.id.digit2)).getEditText());
        digits.add(((TextInputLayout) findViewById(R.id.digit3)).getEditText());
        digits.add(((TextInputLayout) findViewById(R.id.digit4)).getEditText());
        digits.add(((TextInputLayout) findViewById(R.id.digit5)).getEditText());
        digits.add(((TextInputLayout) findViewById(R.id.digit6)).getEditText());

        setupTextWatchers();

        continueButton = findViewById(R.id.continue_button);
        continueButton.setEnabled(false);
        continueButton.setOnClickListener(v -> {
            String cardAccessNumber = digits.stream()
                    .map(digit -> digit.getText().toString())
                    .reduce("", String::concat);
            ((NFCApp) getApplication()).setCardAccessNumber(cardAccessNumber);
            Intent intent = new Intent(CanInsertionActivity.this, CardInsertionActivity.class);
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

    private void setupTextWatchers() {
        for (int index = 0; index < 5; index++) {
            EditText digit = digits.get(index);
            EditText nextDigit = digits.get(index + 1);
            digit.addTextChangedListener(new IgnoringTextWatcher() {
                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    if (s.length() == 1) {
                        nextDigit.requestFocus();
                    }
                }

                @Override
                public void afterTextChanged(Editable s) {
                    enableContinueButtonIfDigitsEntered();
                }
            });
        }

        digits.get(5).addTextChangedListener(new IgnoringTextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                enableContinueButtonIfDigitsEntered();

                if (s.length() == 1) {
                    // Hide the keyboard
                    InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                    imm.hideSoftInputFromWindow(digits.get(5).getWindowToken(), 0);
                }
            }
        });
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_DEL) {
            EditText focusedEditText = getFocusedEditText();
            if (focusedEditText != null) {
                int previousDigitIndex = digits.indexOf(focusedEditText) - 1;
                if (previousDigitIndex >= 0) {
                    EditText previousDigitEditText = digits.get(previousDigitIndex);
                    previousDigitEditText.requestFocus();
                    previousDigitEditText.setText("");
                }
            }
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    private EditText getFocusedEditText() {
        for (EditText editText : digits) {
            if (editText.hasFocus()) {
                return editText;
            }
        }
        return null;
    }

    private void enableContinueButtonIfDigitsEntered() {
        boolean digitsEntered = digits.stream()
                .map(digit -> !digit.getText().toString().isBlank())
                .reduce(true, (a, b) -> a && b);
        continueButton.setEnabled(digitsEntered);
    }
}