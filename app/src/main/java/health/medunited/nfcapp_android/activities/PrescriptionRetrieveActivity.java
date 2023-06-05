package health.medunited.nfcapp_android.activities;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import java.util.logging.Logger;

import health.medunited.nfcapp_android.R;

public class PrescriptionRetrieveActivity extends AppCompatActivity {

    private static final Logger log = Logger.getLogger(PrescriptionRetrieveActivity.class.getName());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_prescription_retrieve);
    }
}
