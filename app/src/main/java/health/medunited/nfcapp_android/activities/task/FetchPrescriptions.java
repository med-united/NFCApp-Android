package health.medunited.nfcapp_android.activities.task;

import static health.medunited.nfcapp_android.prescription.PrescriptionBundlesReader.readPrescriptionMedication;
import static health.medunited.nfcapp_android.prescription.PrescriptionTokensReader.readPrescriptionTokens;

import android.annotation.SuppressLint;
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
import health.medunited.nfcapp_android.egk.CardActivityListener;
import health.medunited.nfcapp_android.prescription.Prescription;
import health.medunited.nfcapp_android.prescription.PrescriptionReaderException;

public class FetchPrescriptions extends AsyncTask<Void, Void, List<Prescription>> {

    private final WeakReference<CardInsertionActivity> contextRef;
    private final String type;
    private final byte[] payload;

    public FetchPrescriptions(CardInsertionActivity context, String type, byte[] payload) {
        this.contextRef = new WeakReference<>(context);
        this.type = type;
        this.payload = payload;
    }

    @Override
    protected List<Prescription> doInBackground(Void... voids) {
        List<Prescription> prescriptions;
        try {
            Log.v(FetchPrescriptions.class.getName(), new String(payload));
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

        if (Objects.equals(this.type, "eRezeptTokensFromAVS")) {
            PrescriptionRedeemActivity.prescriptionTokens.clear();
            PrescriptionRedeemActivity.prescriptionTokens.addAll(result);
        } else if (Objects.equals(this.type, "eRezeptBundlesFromAVS")) {
            PrescriptionRedeemActivity.prescriptionMedications.clear();
            PrescriptionRedeemActivity.prescriptionMedications.addAll(result);
        }

        // merge token (tasks) with medication (bundles)
        Map<String, Prescription> tasks = new HashMap<>();
        PrescriptionRedeemActivity.prescriptionTokens.forEach(
                (prescription) -> tasks.put(prescription.getPrescriptionId(), prescription));
        PrescriptionRedeemActivity.prescriptionMedications.forEach(
                (prescription) -> {
                    Prescription task = tasks.get(prescription.getPrescriptionId());
                    if (task != null) {
                        prescription.setAccessCode(task.getAccessCode());
                        prescription.setExpiryDate(task.getExpiryDate());
                        prescription.setAcceptDate(task.getAcceptDate());
                    }
                });

        if (Objects.equals(this.type, "eRezeptBundlesFromAVS")) {
            // only once at the very end
            contextRef.get().runOnUiThread(contextRef.get()::navigateToNextActivity);
        }
    }

    @SuppressLint("TrulyRandom")

    private void handlePrescriptionLoadingError(Exception e) {
        Log.e("PRESCRIPTION", "Could not load prescriptions", e);
        contextRef.get().onError(CardActivityListener.ErrorMessage.READ_PRESCRIPTIONS_FAILED);
    }
}
