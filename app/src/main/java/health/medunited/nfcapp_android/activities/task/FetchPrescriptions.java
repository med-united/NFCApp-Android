package health.medunited.nfcapp_android.activities.task;

import android.annotation.SuppressLint;
import android.app.Dialog;
import android.app.ProgressDialog;
import android.content.Context;
import android.os.Handler;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ProgressBar;

import androidx.annotation.NonNull;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import org.xmlpull.v1.XmlPullParserFactory;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLConnection;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import javax.net.ssl.HostnameVerifier;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSession;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

import health.medunited.nfcapp_android.activities.CardInsertionActivity;
import health.medunited.nfcapp_android.activities.PrescriptionRedeemActivity;
import health.medunited.nfcapp_android.prescription.Prescription;

public class FetchPrescriptions {
    private final CardInsertionActivity contextRef;

    public FetchPrescriptions(CardInsertionActivity context) {
        this.contextRef = context;
    }

    public void fetchPrescriptions() {
        ProgressDialog pdLoading = new ProgressDialog(contextRef);
        pdLoading.setMessage("\tLade E-Rezepte");
        pdLoading.show();

        // Delayed task to start fetching prescriptions
        Handler handler = new Handler();
        handler.postDelayed(() -> {
            Callable<List<Prescription>> fetchTask = FetchPrescriptions::getPrescriptions;

            ExecutorService executor = Executors.newSingleThreadExecutor();
            Future<List<Prescription>> future = executor.submit(fetchTask);

            executor.shutdown();

            try {
                List<Prescription> result = future.get();
                PrescriptionRedeemActivity.prescriptions.clear();
                PrescriptionRedeemActivity.prescriptions.addAll(result);
                contextRef.runOnUiThread(contextRef::showScanningCompletedDialog);
            } catch (Exception e) {
                Log.e("FetchPrescriptions", "Error fetching prescriptions", e);
            } finally {
                pdLoading.dismiss();
            }
        }, 1000); // Delay of 1000 milliseconds (adjust the delay as needed)
    }

//
//    @Override
//    protected void onPreExecute() {
//        super.onPreExecute();
//
//        //this method will be running on UI thread
//        pdLoading.setMessage("\tLade E-Rezepte");
//        pdLoading.show();
//    }
//
//    @Override
//    protected List<Prescription> doInBackground(Void... voids) {
//        return getPrescriptions();
//    }
//
//    @Override
//    protected void onPostExecute(List<Prescription> result) {
//        super.onPostExecute(result);
//        PrescriptionRedeemActivity.prescriptions.clear();
//        //this method will be running on UI thread
//        PrescriptionRedeemActivity.prescriptions.addAll(result);
//        pdLoading.dismiss();
//        contextRef.get().runOnUiThread(contextRef.get()::showScanningCompletedDialog);
//    }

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


    @NonNull
    public static List<Prescription> getPrescriptions() {
        trustAllCerts();
        List<Prescription> loadedPrescriptions = new ArrayList<>();
        try {
            URL url = new URL("https://192.168.178.38:8443/pharmacy/Task");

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
}
