package health.medunited.nfcapp_android.activities.task;

import static health.medunited.nfcapp_android.prescription.PrescriptionReader.readPrescriptions;

import android.annotation.SuppressLint;
import android.app.ProgressDialog;
import android.os.AsyncTask;
import android.util.Log;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

import health.medunited.nfcapp_android.BuildConfig;
import health.medunited.nfcapp_android.activities.CardInsertionActivity;
import health.medunited.nfcapp_android.activities.PrescriptionRedeemActivity;
import health.medunited.nfcapp_android.prescription.Prescription;
import health.medunited.nfcapp_android.prescription.PrescriptionReader;

public class FetchPrescriptions extends AsyncTask<Void, Void, List<Prescription>> {

    ProgressDialog pdLoading;
    private final WeakReference<CardInsertionActivity> contextRef;

    private byte[] payload;

    public FetchPrescriptions(CardInsertionActivity context, byte[] payload) {
        this.pdLoading = new ProgressDialog(context);
        this.contextRef = new WeakReference<>(context);
        this.payload = payload;
    }

    @Override
    protected void onPreExecute() {
        super.onPreExecute();
        //this method will be running on UI thread
        pdLoading.setMessage("\tLade E-Rezepte");
        pdLoading.show();
    }

    @Override
    protected List<Prescription> doInBackground(Void... voids) {
        List<Prescription> prescriptions;
        try {
            Log.d("Prescriptions", new String(payload));
            prescriptions = readPrescriptions(payload);
        } catch (PrescriptionReader.Exception e) {
            handlePrescriptionLoadingError(e);
            prescriptions = new ArrayList<Prescription>();
        }
        return prescriptions;
    }

    @Override
    protected void onPostExecute(List<Prescription> result) {
        super.onPostExecute(result);
        if (result.isEmpty()) {
            return;
        }
        PrescriptionRedeemActivity.prescriptions.clear();
        PrescriptionRedeemActivity.prescriptions.addAll(result);
        pdLoading.dismiss();
        contextRef.get().runOnUiThread(contextRef.get()::showScanningCompletedDialog);
    }

    @SuppressLint("TrulyRandom")

    private void handlePrescriptionLoadingError(Exception e) {
        Log.e("PRESCRIPTION", "Could not load prescriptions", e);
        contextRef.get().setStatusText("Es ist ein Fehler beim Abrufen der Rezepte aufgetreten.");
        pdLoading.dismiss();
    }
}
