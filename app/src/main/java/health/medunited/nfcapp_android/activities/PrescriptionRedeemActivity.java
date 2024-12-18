package health.medunited.nfcapp_android.activities;

import static health.medunited.nfcapp_android.activities.util.ActivityBehaviourUtils.defaultBackButtonBehaviour;

import android.content.Intent;
import android.nfc.NfcAdapter;
import android.os.Bundle;
import android.view.Window;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import health.medunited.nfcapp_android.R;
import health.medunited.nfcapp_android.activities.webview.WebviewActivity;
import health.medunited.nfcapp_android.prescription.Prescription;
import health.medunited.nfcapp_android.prescription.PrescriptionAdapter;

public class PrescriptionRedeemActivity extends AppCompatActivity
        implements PrescriptionAdapter.OnItemClickListener {

    public static List<Prescription> prescriptionTokens = new ArrayList<>();
    public static List<Prescription> prescriptionMedications = new ArrayList<>();
    private final List<Prescription> selectedPrescriptions = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        supportRequestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.activity_prescription_redeem);
        setupAddToBasketButton();
        showPrescriptions();

        defaultBackButtonBehaviour(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        NfcAdapter nfcAdapter = NfcAdapter.getDefaultAdapter(this);
        nfcAdapter.disableReaderMode(this);
    }

    private void showPrescriptions() {
        // Set up RecyclerView and adapter
        RecyclerView recyclerView = findViewById(R.id.prescriptions);
        PrescriptionAdapter prescriptionAdapter = new PrescriptionAdapter(prescriptionMedications, PrescriptionRedeemActivity.this);
        recyclerView.setAdapter(prescriptionAdapter);

        // Set the layout manager for RecyclerView
        recyclerView.setLayoutManager(new LinearLayoutManager(PrescriptionRedeemActivity.this));
    }


    private void setupAddToBasketButton() {
        Button addToBasketButton = findViewById(R.id.add_to_basket);
        addToBasketButton.setOnClickListener(v -> {
            Intent intent = new Intent(PrescriptionRedeemActivity.this, WebviewActivity.class);
            ArrayList<String> prescriptionUrls = selectedPrescriptions.stream()
                    .map(Prescription::getTaskUrl)
                    .collect(Collectors.toCollection(ArrayList<String>::new));
            intent.putStringArrayListExtra(WebviewActivity.EXTRA_PRESCRIPTION_URLS, prescriptionUrls);
            startActivity(intent);
        });
    }

    @Override
    public void setSelect(Prescription prescription, boolean select) {
        if (select) {
            if (!selectedPrescriptions.contains(prescription)) {
                selectedPrescriptions.add(prescription);
            }
        } else {
            selectedPrescriptions.remove(prescription);
        }
    }

    @Override
    public boolean isSelected(Prescription prescription) {
        return selectedPrescriptions.contains(prescription);
    }
}
