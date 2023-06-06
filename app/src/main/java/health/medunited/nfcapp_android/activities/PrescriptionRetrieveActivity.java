package health.medunited.nfcapp_android.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

import java.util.logging.Logger;

import health.medunited.nfcapp_android.R;

public class PrescriptionRetrieveActivity extends AppCompatActivity {

    private static final Logger log = Logger.getLogger(PrescriptionRetrieveActivity.class.getName());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_prescription_retrieve);
        Button retrieveButton = findViewById(R.id.button5);

        setupPreviousButton();

        retrieveButton.setOnClickListener(v -> {
            Intent intent = new Intent(PrescriptionRetrieveActivity.this, PrescriptionRedeemActivity.class);
            startActivity(intent);
        });
    }

    private void setupPreviousButton() {
        Button previousButton = findViewById(R.id.previous_button);
        previousButton.setOnClickListener(v -> {
            //TODO: this does not work
            Intent intent = new Intent(PrescriptionRetrieveActivity.this, CardInsertionActivity.class);
            startActivity(intent);
        });
    }

}
