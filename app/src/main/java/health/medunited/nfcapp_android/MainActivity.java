package health.medunited.nfcapp_android;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

import health.medunited.nfcapp_android.activities.CanInsertionActivity;
import health.medunited.nfcapp_android.artemis.MQTTClient;
import health.medunited.nfcapp_android.exception.GlobalExceptionHandler;
import health.medunited.nfcapp_android.util.DeviceUtils;

public class MainActivity extends AppCompatActivity {
    private MQTTClient mqttClient;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Thread.setDefaultUncaughtExceptionHandler(new GlobalExceptionHandler(this));

        setContentView(R.layout.activity_main);

        mqttClient = MQTTClient.getInstance();
        mqttClient.connect(DeviceUtils.getDeviceId(this), this);

        setupNextActivityButton();

        setupPreviousButton();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Connect to MQTT broker
        mqttClient.connect(DeviceUtils.getDeviceId(this), this);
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
}





