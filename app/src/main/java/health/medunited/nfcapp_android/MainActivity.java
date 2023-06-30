package health.medunited.nfcapp_android;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;
import java.util.logging.Logger;

import health.medunited.nfcapp_android.activities.CanInsertionActivity;
import health.medunited.nfcapp_android.artemis.Broker;
import health.medunited.nfcapp_android.artemis.MQTTClient;
import health.medunited.nfcapp_android.exception.GlobalExceptionHandler;
import health.medunited.nfcapp_android.util.DeviceUtils;

public class MainActivity extends AppCompatActivity {

    private static final Logger log = Logger.getLogger(MainActivity.class.getName());

    private MQTTClient mqttClient;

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
            if (brokerUrl.equals("localhost")) {
                Broker.setBrokerUrl("ssl://localhost:8883");
            } else {
                Broker.setBrokerUrl(brokerUrl);
            }

            mqttClient = MQTTClient.getInstance();
            mqttClient.connect(DeviceUtils.getDeviceId(MainActivity.this), MainActivity.this);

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
        // Connect to MQTT broker
        mqttClient = MQTTClient.getInstance();

        String brokerUrl = Broker.getBrokerUrl();
        if (brokerUrl != null && !brokerUrl.isEmpty()) {
            mqttClient.connect(DeviceUtils.getDeviceId(this), this);
        } else {
            log.log(Level.SEVERE, "Invalid broker URL");
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Disconnect from MQTT broker
        mqttClient.disconnect();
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





