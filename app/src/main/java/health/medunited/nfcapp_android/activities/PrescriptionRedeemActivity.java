package health.medunited.nfcapp_android.activities;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Intent;
import android.content.res.Resources;
import android.content.res.XmlResourceParser;
import android.os.AsyncTask;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import org.xmlpull.v1.XmlPullParserFactory;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLConnection;
import java.security.SecureRandom;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.logging.Logger;

import javax.net.ssl.HostnameVerifier;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSession;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

import health.medunited.nfcapp_android.prescription.Prescription;
import health.medunited.nfcapp_android.prescription.PrescriptionAdapter;
import health.medunited.nfcapp_android.R;

public class PrescriptionRedeemActivity extends AppCompatActivity implements PrescriptionAdapter.OnItemClickListener {

    private static final Logger log = Logger.getLogger(PrescriptionRedeemActivity.class.getName());
    public static List<Prescription> prescriptions = new ArrayList<>();
    private List<Prescription> selectedPrescriptions;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_prescription_redeem);
        selectedPrescriptions = new ArrayList<>();

        setupPreviousButton();
        setupAddToBasketButton();

        showPrescriptions();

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

    private void showPrescriptions() {
        // Set up RecyclerView and adapter
        RecyclerView recyclerView = findViewById(R.id.prescriptionRecyclerView);
        PrescriptionAdapter prescriptionAdapter = new PrescriptionAdapter(prescriptions, PrescriptionRedeemActivity.this);
        recyclerView.setAdapter(prescriptionAdapter);

        // Set the layout manager for RecyclerView
        recyclerView.setLayoutManager(new LinearLayoutManager(PrescriptionRedeemActivity.this));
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
