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

import com.google.android.material.bottomsheet.BottomSheetDialog;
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
    BottomSheetDialog dialogInputSmsCode;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_phone_insert);

        EditText phoneNumberInput = ((TextInputLayout) findViewById(R.id.phone_number)).getEditText();
        assert phoneNumberInput != null;
        String phoneNumber = ((NFCApp) getApplication()).getPhoneNumber();
        if (phoneNumber != null) {
            phoneNumberInput.setText(phoneNumber);
        } else {
            /*
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.READ_SMS) != PackageManager.PERMISSION_GRANTED &&
                    ActivityCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_NUMBERS) != PackageManager.PERMISSION_GRANTED &&
                    ActivityCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{
                        Manifest.permission.READ_SMS,
                        Manifest.permission.READ_PHONE_STATE,
                        Manifest.permission.READ_PHONE_NUMBERS
                }, 10);
            } else {
                phoneNumber = getPhoneNumber();
                if (phoneNumber != null) {
                    phoneNumberInput.setText(phoneNumber);
                }
            }
            */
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
            try {
                requestSmsCode(phoneNumberString);
                showDialogInputSmsCode();
            } catch (JSONException ex) {
                throw new RuntimeException(ex);
            }
        });

        defaultBackButtonBehaviour(this);
    }

    private void requestSmsCode(String phone_number_string) throws JSONException {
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
    }

    private void showDialogInputSmsCode() {
        dialogInputSmsCode = new BottomSheetDialog(this);
        dialogInputSmsCode.setContentView(R.layout.dialog_input_sms_code);
        dialogInputSmsCode.setCanceledOnTouchOutside(false);
        Button confirmButton = dialogInputSmsCode.findViewById(R.id.button_confirm);
        assert confirmButton != null;
        dialogInputSmsCode.show();
        confirmButton.setEnabled(false);

        TextView sms_code = ((TextInputLayout) dialogInputSmsCode.findViewById(R.id.sms_code)).getEditText();
        assert sms_code != null;
        sms_code.addTextChangedListener(new IgnoringTextWatcher() {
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

                // save valid phone number future runs
                EditText phoneNumberInput = ((TextInputLayout) findViewById(R.id.phone_number)).getEditText();
                assert phoneNumberInput != null;
                String phoneNumberString = phoneNumberInput.getText().toString();
                ((NFCApp) getApplication()).setPhoneNumber(phoneNumberString);

                // Start the CanInsertionActivity
                Intent intent = new Intent(PhoneInsertionActivity.this, CanInsertionActivity.class);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    intent.setPackage(CanInsertionActivity.class.getPackageName());
                }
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
        ClientManager clientManager = ClientManager.getInstance();
        jsonArray.put(clientManager.getCardSessionId());
        smsCodeRequestMessage.setMessage(jsonArray.toString().getBytes(StandardCharsets.UTF_8));
        clientManager.publish(smsCodeRequestMessage);
    }

    /*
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
     */

    /*
    private String getPhoneNumber() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.READ_SMS) != PackageManager.PERMISSION_GRANTED
                && ActivityCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_NUMBERS) != PackageManager.PERMISSION_GRANTED
                && ActivityCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) {
            return null;
        }
        TelephonyManager tMgr = (TelephonyManager) this.getSystemService(Context.TELEPHONY_SERVICE);
        return tMgr.getLine1Number();
    }
     */
}