package health.medunited.nfcapp_android.prescription;

public class Prescription {
    private String prescriptionId;
    private String accessCode;

    public Prescription(String prescriptionId, String accessCode) {
        this.prescriptionId = prescriptionId;
        this.accessCode = accessCode;
    }

    public String getPrescriptionId() {
        return prescriptionId;
    }

    public String getAccessCode() {
        return accessCode;
    }

}







