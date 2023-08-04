package health.medunited.nfcapp_android;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.nfc.NfcAdapter;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.concurrent.CompletableFuture;
import java.util.logging.Logger;

import health.medunited.nfcapp_android.activities.CanInsertionActivity;
import health.medunited.nfcapp_android.artemis.Broker;
import health.medunited.nfcapp_android.artemis.ConnectionListener;
import health.medunited.nfcapp_android.exception.GlobalExceptionHandler;
import health.medunited.nfcapp_android.service.MQTTService;

public class MainActivity extends AppCompatActivity {

    private static final Logger log = Logger.getLogger(MainActivity.class.getName());

    private final BroadcastReceiver connectionStatusReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (MQTTService.MQTT_CONNECTION_STATUS_ACTION.equals(intent.getAction())) {
                boolean isConnected = intent.getBooleanExtra(MQTTService.MQTT_CONNECTION_STATUS_EXTRA, false);
                if (isConnected) {
                    // Connection success, do something in the activity
                    // For example, show a toast or perform other actions.
                    Toast.makeText(MainActivity.this, "Connection successful", Toast.LENGTH_SHORT).show();
                } else {
                    // Connection failure, show a dialog or take appropriate action in the activity
                    // For example, show an error dialog to the user.
                    //showConnectionErrorDialog();
                    Toast.makeText(MainActivity.this, "Connection failed", Toast.LENGTH_SHORT).show();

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

        CompletableFuture<String> userInputFuture = new CompletableFuture<>();

        showDialogToInsertBrokerUrl(new DialogCallback() {
            @Override
            public void onConfirm(String userInput) {
                userInputFuture.complete(userInput);
            }

            @Override
            public void onCancel() {
                userInputFuture.completeExceptionally(new Exception("Dialog was canceled"));
            }
        });

        userInputFuture.thenAccept(brokerUrl -> {
            if (brokerUrl.equals("")) {
                Broker.setBrokerUrl("ssl://localhost:8883");
            } else {
                Broker.setBrokerUrl(brokerUrl);
            }

            Intent intent = new Intent(this, MQTTService.class);
            this.startService(intent);

            setupNextActivityButton();

            setupPreviousButton();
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

        EditText editText = dialogView.findViewById(R.id.edit_text_input);
        Button confirmButton = dialogView.findViewById(R.id.button_confirm);
        Button cancelButton = dialogView.findViewById(R.id.button_cancel);

        AlertDialog dialog = dialogBuilder.create();
        dialog.setCancelable(false);

        confirmButton.setOnClickListener(v -> {
            String userInput = editText.getText().toString();
            callback.onConfirm(userInput);
            dialog.dismiss();
        });

        cancelButton.setOnClickListener(v -> {
            callback.onCancel();
            dialog.dismiss();
        });

        dialog.show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        NfcAdapter nfcAdapter = NfcAdapter.getDefaultAdapter(this);
        nfcAdapter.disableReaderMode(this);

        IntentFilter filter = new IntentFilter(MQTTService.MQTT_CONNECTION_STATUS_ACTION);
        registerReceiver(connectionStatusReceiver, filter);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
    }

    private void setupPreviousButton() {
        Button previousButton = findViewById(R.id.previous_button);
        previousButton.setOnClickListener(v -> {
            finishAndRemoveTask();
        });
    }

    private void setupNextActivityButton() {
        Button healthCardButton = findViewById(R.id.button2);
        healthCardButton.setOnClickListener(v -> {
            // Logic to navigate to the next screen
            Intent intent = new Intent(MainActivity.this, CanInsertionActivity.class);
            startActivity(intent);
        });
    }

    public interface DialogCallback {
        void onConfirm(String userInput);
        void onCancel();
    }
}





