package health.medunited.nfcapp_android.activities;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.res.Resources;
import android.content.res.XmlResourceParser;
import android.os.Bundle;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.logging.Logger;

import health.medunited.nfcapp_android.prescription.Prescription;
import health.medunited.nfcapp_android.prescription.PrescriptionAdapter;
import health.medunited.nfcapp_android.R;

public class PrescriptionRedeemActivity extends AppCompatActivity implements PrescriptionAdapter.OnItemClickListener {

    private static final Logger log = Logger.getLogger(PrescriptionRedeemActivity.class.getName());
    private final List<Prescription> prescriptions = new ArrayList<>();
    private List<Prescription> selectedPrescriptions;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_prescription_redeem);
        selectedPrescriptions = new ArrayList<>();

        setupPreviousButton();
        setupAddToBasketButton();

        try {
            getPrescriptionsFromXml(this);
        } catch (XmlPullParserException | IOException e) {
            throw new RuntimeException(e);
        }

        // Set up RecyclerView and adapter
        RecyclerView recyclerView = findViewById(R.id.prescriptionRecyclerView);
        PrescriptionAdapter prescriptionAdapter = new PrescriptionAdapter(prescriptions, this);
        recyclerView.setAdapter(prescriptionAdapter);

        // Set the layout manager for RecyclerView
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
    }

    @Override
    public void onItemClick(Prescription prescription) {
        // Toggle the selection state of the clicked prescription
        if (selectedPrescriptions.contains(prescription)) {
            selectedPrescriptions.remove(prescription);
        } else {
            selectedPrescriptions.add(prescription);
        }
    }

    private void getPrescriptionsFromXml(Activity activity)
            throws XmlPullParserException, IOException {
        Resources res = activity.getResources();
        XmlResourceParser xpp = res.getXml(R.xml.task_with_pnw);
        xpp.next();
        int eventType = xpp.getEventType();
        String prescriptionId = "";
        String accessCode = "";
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG && Objects.equals(xpp.getName(), "identifier")) {
                String systemValue = "";
                String value = "";
                while (!(eventType == XmlPullParser.END_TAG && Objects.equals(xpp.getName(), "identifier"))) {
                    if (eventType == XmlPullParser.START_TAG && Objects.equals(xpp.getName(), "system")) {
                        systemValue = xpp.getAttributeValue(null, "value");
                    } else if (eventType == XmlPullParser.START_TAG && Objects.equals(xpp.getName(), "value")) {
                        value = xpp.getAttributeValue(null, "value");
                    }
                    eventType = xpp.next();
                }
                if (Objects.equals(systemValue, "https://gematik.de/fhir/erp/NamingSystem/GEM_ERP_NS_PrescriptionId")) {
                    prescriptionId = value;
                } else if (Objects.equals(systemValue, "https://gematik.de/fhir/erp/NamingSystem/GEM_ERP_NS_AccessCode")) {
                    accessCode = value;
                }

            } else if (eventType == XmlPullParser.END_TAG && Objects.equals(xpp.getName(), "entry")) {
                // Create a new Prescription object with the extracted data
                Prescription prescription = new Prescription(prescriptionId, accessCode);
                prescriptions.add(prescription);
            }
            eventType = xpp.next();
        }
    }

    private void setupPreviousButton() {
        Button previousButton = findViewById(R.id.previous_button);
        previousButton.setOnClickListener(v -> {
            Intent intent = new Intent(PrescriptionRedeemActivity.this, PrescriptionRetrieveActivity.class);
            startActivity(intent);
        });
    }

    private void setupAddToBasketButton() {
        Button addToBasketButton = findViewById(R.id.button5);
        addToBasketButton.setOnClickListener(v -> {
            int numPrescriptions = selectedPrescriptions.size();
            String message = "Im Warenkorb sind " + numPrescriptions + " Rezepte vorhanden";

            AlertDialog.Builder builder = new AlertDialog.Builder(this);
            builder.setMessage(message)
                    .setPositiveButton("OK", (dialog, which) -> {
                        // Perform any additional actions upon dialog button click if needed
                    })
                    .setCancelable(false)
                    .create()
                    .show();
        });
    }
}
