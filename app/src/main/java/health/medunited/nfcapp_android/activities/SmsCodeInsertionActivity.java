package health.medunited.nfcapp_android.activities;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.textfield.TextInputLayout;
import health.medunited.nfcapp_android.R;
import health.medunited.nfcapp_android.activities.util.IgnoringTextWatcher;
import health.medunited.nfcapp_android.artemis.CallbackHandler;
import health.medunited.nfcapp_android.artemis.CardTerminalMessage;
import health.medunited.nfcapp_android.artemis.ClientManager;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static health.medunited.nfcapp_android.activities.util.ActivityBehaviourUtils.defaultBackButtonBehaviour;

public class SmsCodeInsertionActivity extends AppCompatActivity implements CallbackHandler {

    protected static void verifySmsCode(String smsCode) {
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
                sms_code.setError(null);
            }
        });

        confirmButton.setOnClickListener(v -> {
            ClientManager.getInstance().subscribe(this);
            String smsCode = sms_code.getText().toString();
            verifySmsCode(smsCode);
        });
        defaultBackButtonBehaviour(this);
    }

    @Override
    public void onMessageArrived(String topic, String type, MqttMessage message) {
        switch (type) {
            case "confirmSMSCodeResponse":
                /*
                    onTextReceived [{"type":"confirmSMSCodeResponse","payload":"eyJyZXN1bHQiOiJTVUNDRVNTIn0="},
                    payload decoded: {"result":"SUCCESS"}
                 */
                runOnUiThread(this::nextActivity);
                break;
            case "genericErrorMessage":
                String payload = new String(message.getPayload());
                if (payload.contains("613|WARNING")) {
                    // {"error":"613|WARNING|Confirmation code doesn't match for +491734839077, cardSessionId 54a0d4f7-7ee4-4c95-ac72-a52d02467170. Expected 814172, got 817143","stacktrace":null}
                    runOnUiThread(this::onError);
                } else if (payload.contains("610|WARNING")) {
                    // {"error":"610|WARNING|Operation ConfirmSMSCode not allowed in VerifiedState. If you previously started a card session by sending a confirm SMS code request, wait for the session to time out and retry the operation by passing a different session id if you want to use the same phone number.","stacktrace":null}
                    runOnUiThread(this::nextActivity);
                }
                break;
        }
    }

    private void onError() {
        TextView sms_code = ((TextInputLayout) findViewById(R.id.sms_code)).getEditText();
        assert sms_code != null;
        sms_code.setError("Falscher Code");
    }

    private void nextActivity() {
        Intent intent = new Intent(this, CanInsertionActivity.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            intent.setPackage(getApplicationContext().getPackageName());
        }
        ClientManager.getInstance().unsubscribe(this);
        startActivity(intent);
        finishAndRemoveTask();
    }

    @Override
    public void onConnectionLost() {
        // do nothing
    }

    @Override
    public void onDeliveryComplete(IMqttDeliveryToken token) {
        // do nothing
    }
}