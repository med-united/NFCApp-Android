package health.medunited.nfcapp_android.activities.task;

import static health.medunited.nfcapp_android.prescription.PrescriptionBundlesReader.readPrescriptionMedication;
import static health.medunited.nfcapp_android.prescription.PrescriptionTokensReader.readPrescriptionTokens;

import android.annotation.SuppressLint;
import android.app.ProgressDialog;
import android.os.AsyncTask;
import android.util.Log;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import health.medunited.nfcapp_android.activities.CardInsertionActivity;
import health.medunited.nfcapp_android.activities.PrescriptionRedeemActivity;
import health.medunited.nfcapp_android.prescription.Prescription;
import health.medunited.nfcapp_android.prescription.PrescriptionReaderException;

public class FetchPrescriptions extends AsyncTask<Void, Void, List<Prescription>> {

    private final WeakReference<CardInsertionActivity> contextRef;
    private final String type;
    private final byte[] payload;
    ProgressDialog pdLoading;

    public FetchPrescriptions(CardInsertionActivity context, String type, byte[] payload) {
        this.pdLoading = new ProgressDialog(context);
        this.contextRef = new WeakReference<>(context);
        this.type = type;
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
            if (Objects.equals(this.type, "eRezeptTokensFromAVS"))
                prescriptions = readPrescriptionTokens(payload);
            else if (Objects.equals(this.type, "eRezeptBundlesFromAVS"))
                prescriptions = readPrescriptionMedication(payload);
            else
                prescriptions = new ArrayList<>();
        } catch (PrescriptionReaderException e) {
            handlePrescriptionLoadingError(e);
            prescriptions = new ArrayList<>();
        }
        return prescriptions;
    }

    @Override
    protected void onPostExecute(List<Prescription> result) {
        super.onPostExecute(result);
        if (result.isEmpty()) {
            return;
        }
        if (Objects.equals(this.type, "eRezeptTokensFromAVS")) {
            PrescriptionRedeemActivity.prescriptionTokens.clear();
            PrescriptionRedeemActivity.prescriptionTokens.addAll(result);
        } else if (Objects.equals(this.type, "eRezeptBundlesFromAVS")) {
            PrescriptionRedeemActivity.prescriptionMedications.clear();
            PrescriptionRedeemActivity.prescriptionMedications.addAll(result);
        }

        Map<String, String> accessCodes = new HashMap<>();
        PrescriptionRedeemActivity.prescriptionTokens.forEach(
                (prescription) -> accessCodes.put(prescription.getPrescriptionId(), prescription.getAccessCode()));
        PrescriptionRedeemActivity.prescriptionMedications.forEach(
                (prescription) -> prescription.setAccessCode(accessCodes.get(prescription.getPrescriptionId())));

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
