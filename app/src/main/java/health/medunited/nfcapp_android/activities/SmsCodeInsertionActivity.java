package health.medunited.nfcapp_android.activities;

import static health.medunited.nfcapp_android.activities.util.ActivityBehaviourUtils.defaultBackButtonBehaviour;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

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

public class SmsCodeInsertionActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_input_sms_code);
        Button confirmButton = findViewById(R.id.button_confirm);
        assert confirmButton != null;
        confirmButton.setEnabled(false);

        TextView sms_code = ((TextInputLayout) findViewById(R.id.sms_code)).getEditText();
        assert sms_code != null;
        sms_code.addTextChangedListener(new IgnoringTextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                confirmButton.setEnabled(s.length() == 6);
            }
        });

        confirmButton.setOnClickListener(v -> {
            String smsCode = sms_code.getText().toString();
            // TODO How is this going to be validated? It is obviously not blocking the flow.
            verifySmsCode(smsCode);

            // Start the CanInsertionActivity
            Intent intent = new Intent(SmsCodeInsertionActivity.this, CanInsertionActivity.class);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                intent.setPackage(getApplicationContext().getPackageName());
            }
            startActivity(intent);
            finishAndRemoveTask();
        });

        defaultBackButtonBehaviour(this);
    }

    private void verifySmsCode(String smsCode) {
        try {
            CardTerminalMessage smsCodeRequestMessage = new CardTerminalMessage();
            smsCodeRequestMessage.setApdu(false);
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("type", "confirmSMSCode");
            jsonObject.put("payload", Base64.getEncoder().encodeToString(("{\"smsCode\":\"" + smsCode + "\"}").getBytes()));
            JSONArray jsonArray = new JSONArray();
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