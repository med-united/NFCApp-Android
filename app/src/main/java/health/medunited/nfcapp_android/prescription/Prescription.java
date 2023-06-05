package health.medunited.nfcapp_android.prescription;

public class Prescription {
    private String prescriptionId;
    private String fullUrl;
    private String authoredOn;

    public Prescription(String prescriptionId, String fullUrl, String authoredOn) {
        this.prescriptionId = prescriptionId;
        this.fullUrl = fullUrl;
        this.authoredOn = authoredOn;
    }

    public String getPrescriptionId() {
        return prescriptionId;
    }

    public String getFullUrl() {
        return fullUrl;
    }

    public String getAuthoredOn() {
        return authoredOn;
    }

}







