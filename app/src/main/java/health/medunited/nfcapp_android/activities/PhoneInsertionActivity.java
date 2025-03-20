package health.medunited.nfcapp_android.activities;

import static health.medunited.nfcapp_android.activities.util.ActivityBehaviourUtils.defaultBackButtonBehaviour;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.widget.Button;
import android.widget.EditText;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputLayout;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import health.medunited.nfcapp_android.NFCApp;
import health.medunited.nfcapp_android.R;
import health.medunited.nfcapp_android.activities.util.IgnoringTextWatcher;
import health.medunited.nfcapp_android.artemis.CardTerminalMessage;
import health.medunited.nfcapp_android.artemis.ClientManager;

public class PhoneInsertionActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_phone_insert);

        EditText phoneNumberInput = ((TextInputLayout) findViewById(R.id.phone_number)).getEditText();
        assert phoneNumberInput != null;
        String phoneNumber = ((NFCApp) getApplication()).getPhoneNumber();
        if (phoneNumber != null) {
            phoneNumberInput.setText(phoneNumber);
        }

        Button continueButton = findViewById(R.id.continue_button);
        continueButton.setEnabled(phoneNumberInput.length() > 0);
        phoneNumberInput.addTextChangedListener(new IgnoringTextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                continueButton.setEnabled(s.length() > 0);
            }
        });
        continueButton.setOnClickListener(v -> {
            // Get the entered digits
            String phoneNumberString = phoneNumberInput.getText().toString();
            requestSmsCode(phoneNumberString);
            // save valid phone number future runs
            ((NFCApp) getApplication()).setPhoneNumber(phoneNumberString);

            Intent intent = new Intent(this, SmsCodeInsertionActivity.class);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                intent.setPackage(getApplicationContext().getPackageName());
            }
            startActivity(intent);
            finishAndRemoveTask();
        });

        defaultBackButtonBehaviour(this);
    }

    private void requestSmsCode(String phone_number_string) {
        try {
            CardTerminalMessage smsCodeRequestMessage = new CardTerminalMessage();
            smsCodeRequestMessage.setApdu(false);
            JSONArray jsonArray = new JSONArray();
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("type", "requestSMSCode");
            JSONObject payload = new JSONObject();
            payload.put("senderId", "cardlink");
            payload.put("textTemplate", "Bitte geben Sie in der Apotal App folgenden Code ein: {0}");
            payload.put("phoneNumber", phone_number_string);
            payload.put("textReassignmentTemplate", "Ihre Gesundheitskarte {0} wurde der Telefonnummer {1} neu zugeordnet. Wenn Sie diese Telefonnummer kennen, ist alles in Ordnung. Wenn Ihre Karte gestohlen wurde, lassen Sie diese bitte von Ihrer Versicherung sperren.");
            jsonObject.put("payload", Base64.getEncoder().encodeToString(payload.toString().getBytes()));
            jsonArray.put(jsonObject);
            ClientManager clientManager = ClientManager.getInstance();
            jsonArray.put(clientManager.getCardSessionId());
            smsCodeRequestMessage.setMessage(jsonArray.toString().getBytes(StandardCharsets.UTF_8));
            clientManager.publish(smsCodeRequestMessage);
        } catch (JSONException ex) {
            throw new RuntimeException(ex);
        }
    }
}