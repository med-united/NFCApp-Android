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
    private final List<Prescription> prescriptions = new ArrayList<>();
    private List<Prescription> selectedPrescriptions;

    @SuppressLint("TrulyRandom")
    public static void trustAllCerts() {
        try {
            TrustManager[] trustAllCerts = new TrustManager[]{new
                    X509TrustManager() {
                        public X509Certificate[] getAcceptedIssuers() {
                            return new X509Certificate[0];
                        }

                        @Override
                        public void checkClientTrusted(X509Certificate[]
                                                               certs, String authType) {
                        }

                        @Override
                        public void checkServerTrusted(X509Certificate[]
                                                               certs, String authType) {
                        }
                    }};

            SSLContext sc = SSLContext.getInstance("SSL");
            sc.init(null, trustAllCerts, new SecureRandom());


            HttpsURLConnection
                    .setDefaultSSLSocketFactory(sc.getSocketFactory());
            HttpsURLConnection.setDefaultHostnameVerifier(new HostnameVerifier() {
                @Override
                public boolean verify(String arg0, SSLSession arg1) {
                    return true;
                }
            });
        } catch (Exception ignored) {
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_prescription_redeem);
        selectedPrescriptions = new ArrayList<>();

        setupPreviousButton();
        setupAddToBasketButton();

        getPrescriptionsFromXml(this);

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

    private void getPrescriptionsFromXml(Activity activity) {

        ProgressDialog pdLoading = new ProgressDialog(this);
        new AsyncTask<Void, List<Prescription>, List<Prescription>>() {
            @Override
            protected void onPreExecute() {
                super.onPreExecute();

                //this method will be running on UI thread
                pdLoading.setMessage("\tLoading...");
                pdLoading.show();
            }

            @Override
            protected List<Prescription> doInBackground(Void... voids) {
                trustAllCerts();
                List<Prescription> loadedPrescriptions = new ArrayList<>();
                try {
                    URL url = new URL("https://192.168.178.21:8443/pharmacy/Task");

                    XmlPullParserFactory factory = XmlPullParserFactory.newInstance();
                    factory.setNamespaceAware(false);
                    XmlPullParser xpp = factory.newPullParser();

                    URLConnection connection = url.openConnection();
                    connection.setRequestProperty("Accept", "application/xml");
                    InputStream is = connection.getInputStream();
                    // We will get the XML from an input stream
                    xpp.setInput(is, "UTF_8");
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
                            loadedPrescriptions.add(prescription);
                        }
                        eventType = xpp.next();
                    }
                    is.close();
                } catch (XmlPullParserException | IOException e) {
                    Log.e("PRESCRIPTION", "Could not load prescriptions", e);
                }
                return loadedPrescriptions;
            }

            @Override
            protected void onPostExecute(List<Prescription> result) {
                super.onPostExecute(result);
                //this method will be running on UI thread
                prescriptions.addAll(result);
                // Set up RecyclerView and adapter
                RecyclerView recyclerView = findViewById(R.id.prescriptionRecyclerView);
                PrescriptionAdapter prescriptionAdapter = new PrescriptionAdapter(prescriptions, PrescriptionRedeemActivity.this);
                recyclerView.setAdapter(prescriptionAdapter);

                // Set the layout manager for RecyclerView
                recyclerView.setLayoutManager(new LinearLayoutManager(PrescriptionRedeemActivity.this));

                pdLoading.dismiss();
            }
        }.execute();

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
