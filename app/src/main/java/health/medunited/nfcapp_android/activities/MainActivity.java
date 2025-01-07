package health.medunited.nfcapp_android.activities;

import static health.medunited.nfcapp_android.artemis.ClientManager.ClientProtocol.MQTT;
import static health.medunited.nfcapp_android.artemis.ClientManager.ClientProtocol.WEBSOCKET;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.nfc.NfcAdapter;
import android.os.Build;
import android.os.Bundle;
import android.text.Html;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

import com.google.android.material.button.MaterialButton;

import org.slf4j.impl.HandroidLoggerAdapter;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

import health.medunited.nfcapp_android.BuildConfig;
import health.medunited.nfcapp_android.NFCApp;
import health.medunited.nfcapp_android.R;
import health.medunited.nfcapp_android.artemis.Broker;
import health.medunited.nfcapp_android.artemis.ClientManager;
import health.medunited.nfcapp_android.exception.GlobalExceptionHandler;
import health.medunited.nfcapp_android.service.AbstractService;
import health.medunited.nfcapp_android.service.ConnectionService;

public class MainActivity extends AppCompatActivity {

    static {
        HandroidLoggerAdapter.DEBUG = BuildConfig.DEBUG;
        HandroidLoggerAdapter.ANDROID_API_LEVEL = Build.VERSION.SDK_INT;
        HandroidLoggerAdapter.APP_NAME = "NFCApp";
    }

    private AlertDialog progressDialog;
    private final BroadcastReceiver connectionStatusReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (AbstractService.CONNECTION_STATUS_ACTION.equals(intent.getAction())) {
                boolean isConnected = intent.getBooleanExtra(AbstractService.CONNECTION_STATUS_EXTRA, false);
                if (isConnected) {
                    Toast.makeText(MainActivity.this, "Verbindung erfolgreich", Toast.LENGTH_SHORT).show();
                    // Connection success, dismiss the progress dialog
                    if (progressDialog != null && progressDialog.isShowing()) {
                        progressDialog.dismiss();
                    }
                } else {
                    Toast.makeText(MainActivity.this, "Verbindung fehlgeschlagen", Toast.LENGTH_SHORT).show();
                    if (progressDialog != null && progressDialog.isShowing()) {
                        progressDialog.dismiss();
                        initializeAndStartService();
                    }
                }
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        supportRequestWindowFeature(Window.FEATURE_NO_TITLE);
        Thread.setDefaultUncaughtExceptionHandler(new GlobalExceptionHandler());

        setContentView(R.layout.activity_main);

        ((TextView) findViewById(R.id.subtitle)).setText(
                Html.fromHtml(getString(R.string.welcome_description), 0));

        initializeAndStartService();
    }

    private void initializeAndStartService() {

        CompletableFuture<Map<String, String>> userInputFuture = new CompletableFuture<>();
        showDialogToInsertBrokerUrl(userInputFuture::complete);

        userInputFuture.thenAccept(map -> {
            String brokerUrl = map.get("broker");
            if (Objects.equals(brokerUrl, "localhost")) {
                Broker.setBrokerUrl("ssl://localhost:8883");
            } else {
                Broker.setBrokerUrl(brokerUrl);
            }

            String protocolString = map.get("protocol");

            progressDialog = showProgressDialog();

            ClientManager.init(Objects.equals(protocolString, "mqtt") ? MQTT : WEBSOCKET);
            Intent intent = new Intent(this, ConnectionService.class);
            this.startService(intent);

            setupNextActivityButton();
        }).exceptionally(e -> {
            // Handle exception if the dialog was canceled
            finish(); // Close the app
            return null;
        });
    }

    private void showDialogToInsertBrokerUrl(DialogCallback callback) {
        AlertDialog.Builder dialogBuilder = new AlertDialog.Builder(this);
        LayoutInflater inflater = this.getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.dialog_input_broker_url, null);
        dialogBuilder.setView(dialogView);

        Spinner edit_text_input = dialogView.findViewById(R.id.edit_text_input);
        EditText custom_broker_url = dialogView.findViewById(R.id.broker_url);

        edit_text_input.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String selectedUrl = parent.getItemAtPosition(position).toString();
                if (selectedUrl.equals("use-custom-url")) {
                    custom_broker_url.setVisibility(View.VISIBLE);
                } else {
                    custom_broker_url.setVisibility(View.GONE);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // Handle case where nothing is selected (if needed)
            }
        });
        SwitchCompat testEnvironment = dialogView.findViewById(R.id.testing_environment);
        SwitchCompat quickCheckout = dialogView.findViewById(R.id.quick_checkout);
        MaterialButton confirmButton = dialogView.findViewById(R.id.button_confirm);

        AlertDialog dialog = dialogBuilder.create();
        dialog.setCancelable(false);


        Spinner protocol = dialogView.findViewById(R.id.protocol);

        confirmButton.setOnClickListener(v -> {
            String brokerComboSelect = edit_text_input.getSelectedItem().toString();
            if (brokerComboSelect.equals("use-text-input")) {
                brokerComboSelect = custom_broker_url.getText().toString();
            }
            Object item = protocol.getSelectedItem();
            // possible values for protocol: websocket, mqtt
            String protocolString = item == null ? "websocket" : item.toString();

            Map<String, String> map = new HashMap<>();
            map.put("broker", brokerComboSelect);
            map.put("protocol", protocolString);

            ((NFCApp) getApplicationContext()).setTestEnvironment(testEnvironment.isChecked());

            ((NFCApp) getApplicationContext()).setQuickCheckout(quickCheckout.isChecked());

            callback.onConfirm(map);
            dialog.dismiss();
        });

        dialog.show();
    }

    private AlertDialog showProgressDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Verbinden")
                .setMessage("Bitte warten Sie, während eine Verbindung zum Server hergestellt wird...")
                .setCancelable(false);

        AlertDialog progressDialog = builder.create();
        progressDialog.show();
        return progressDialog;
    }

    @Override
    protected void onResume() {
        super.onResume();
        NfcAdapter nfcAdapter = NfcAdapter.getDefaultAdapter(this);

        if (!nfcAdapter.isEnabled()) {
            showNfcNotEnabledDialog();
        }

        nfcAdapter.disableReaderMode(this);

        IntentFilter filter = new IntentFilter(AbstractService.CONNECTION_STATUS_ACTION);
        registerReceiver(connectionStatusReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
    }


    @Override
    protected void onDestroy() {
        super.onDestroy();
    }

    private void setupNextActivityButton() {
        Button healthCardButton = findViewById(R.id.continue_button);
        healthCardButton.setOnClickListener(v -> {
            // Logic to navigate to the next screen
            Intent intent = new Intent(MainActivity.this, PhoneInsertionActivity.class);
            startActivity(intent);
        });
    }

    private void showNfcNotEnabledDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setMessage("NFC ist auf diesem Gerät nicht aktiviert. Möchten Sie es aktivieren, um die App verwenden zu können?")
                .setPositiveButton("Ja", (dialog, which) -> startActivity(new Intent(android.provider.Settings.ACTION_NFC_SETTINGS)))
                .setNegativeButton("Nein", (dialog, which) -> {
                    finish(); // Close the application
                })
                .setCancelable(false)
                .show();
    }

    public interface DialogCallback {
        void onConfirm(Map<String, String> userInput);
    }
}





