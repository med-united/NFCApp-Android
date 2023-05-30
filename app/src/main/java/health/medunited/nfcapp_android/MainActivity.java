package health.medunited.nfcapp_android;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

import health.medunited.nfcapp_android.activities.CanInsertionActivity;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Button healthCardButton = findViewById(R.id.button2);
        healthCardButton.setOnClickListener(v -> {
            // Logic to navigate to the next screen
            Intent intent = new Intent(MainActivity.this, CanInsertionActivity.class);
            startActivity(intent);
        });

        Button previousButton = findViewById(R.id.previous_button);
        previousButton.setOnClickListener(v -> {
            finishAndRemoveTask();
        });
    }
}





