package health.medunited.nfcapp_android.activities;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.telephony.TelephonyManager;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.google.android.material.bottomsheet.BottomSheetDialog;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import health.medunited.nfcapp_android.R;
import health.medunited.nfcapp_android.artemis.CardTerminalMessage;
import health.medunited.nfcapp_android.artemis.ClientManager;

public class PhoneInsertionActivity extends AppCompatActivity {
    BottomSheetDialog dialogInputSmsCode;
    ClientManager clientManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        supportRequestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.activity_phone_insert);

        EditText phoneNumberInput = findViewById(R.id.phone_number);
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.READ_SMS) != PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_NUMBERS) != PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) {
            // TODO: Consider calling
            //    ActivityCompat#requestPermissions
            // here to request the missing permissions, and then overriding
            //   public void onRequestPermissionsResult(int requestCode, String[] permissions,
            //                                          int[] grantResults)
            // to handle the case where the user grants the permission. See the documentation
            // for ActivityCompat#requestPermissions for more details.
            ActivityCompat.requestPermissions(this, new String[]{
                    Manifest.permission.READ_SMS,
                    Manifest.permission.READ_PHONE_STATE,
                    Manifest.permission.READ_PHONE_NUMBERS
            }, 10);
        } else {
            String phoneNumber = getPhoneNumber();
            if (phoneNumber != null) {
                phoneNumberInput.setText(phoneNumber);
            }
        }

        clientManager = ClientManager.getInstance();

        Button continueButton = findViewById(R.id.continue_button);
        continueButton.setEnabled(false);
        phoneNumberInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                continueButton.setEnabled(s.length() > 0);
            }
        });
        continueButton.setOnClickListener(v -> {
            // Get the entered digits
            String phone_number_string = phoneNumberInput.getText().toString();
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
                jsonArray.put(clientManager.getCardSessionId());
                smsCodeRequestMessage.setMessage(jsonArray.toString().getBytes(StandardCharsets.UTF_8));
                clientManager.publish(smsCodeRequestMessage);

                showDialogInputSmsCode();
            } catch (JSONException ex) {
                throw new RuntimeException(ex);
            }
        });
    }

    private void showDialogInputSmsCode() {
        dialogInputSmsCode = new BottomSheetDialog(this);
        dialogInputSmsCode.setContentView(R.layout.dialog_input_sms_code);
        dialogInputSmsCode.setCanceledOnTouchOutside(false);
        Button confirmButton = dialogInputSmsCode.findViewById(R.id.button_confirm);
        assert confirmButton != null;
        dialogInputSmsCode.show();
        confirmButton.setEnabled(false);

        TextView sms_code = dialogInputSmsCode.findViewById(R.id.sms_code);
        assert sms_code != null;
        sms_code.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                confirmButton.setEnabled(s.length() == 6);
            }
        });

        confirmButton.setOnClickListener(v -> {
            dialogInputSmsCode.dismiss();
            String smsCode = sms_code.getText().toString();
            try {
                verifySmsCode(smsCode);
                // Start the CanInsertionActivity
                Intent intent = new Intent(PhoneInsertionActivity.this, CanInsertionActivity.class);
                startActivity(intent);
            } catch (JSONException ex) {
                throw new RuntimeException(ex);
            }

            finishAndRemoveTask();
        });
    }

    private void verifySmsCode(String smsCode) throws JSONException {
        CardTerminalMessage smsCodeRequestMessage = new CardTerminalMessage();
        smsCodeRequestMessage.setApdu(false);
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("type", "confirmSMSCode");
        jsonObject.put("payload", Base64.getEncoder().encodeToString(("{\"smsCode\":\"" + smsCode + "\"}").getBytes()));
        JSONArray jsonArray = new JSONArray();
        jsonArray.put(jsonObject);
        jsonArray.put(clientManager.getCardSessionId());
        smsCodeRequestMessage.setMessage(jsonArray.toString().getBytes(StandardCharsets.UTF_8));
        clientManager.publish(smsCodeRequestMessage);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        String phoneNumber = getPhoneNumber();
        if (phoneNumber != null) {
            EditText phoneNumberInput = findViewById(R.id.phone_number);
            phoneNumberInput.setText(phoneNumber);
        }
    }

    private String getPhoneNumber() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.READ_SMS) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_NUMBERS) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) {
            return null;
        }
        TelephonyManager tMgr = (TelephonyManager) this.getSystemService(Context.TELEPHONY_SERVICE);
        return tMgr.getLine1Number();
    }

}
