package health.medunited.nfcapp_android.prescription;

public class Prescription {
    private final String prescriptionId;
    private final String accessCode;
    private boolean selected;

    public Prescription(String prescriptionId, String accessCode) {
        this.prescriptionId = prescriptionId;
        this.accessCode = accessCode;
        this.selected = true; // Initialize as selected
    }

    public String getPrescriptionId() {
        return prescriptionId;
    }

    public String getAccessCode() {
        return accessCode;
    }

    public boolean isSelected() {
        return selected;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }

    public String getTaskUrl() {
        return String.format("Task/%s/$accept?ac=%s", getPrescriptionId(), getAccessCode());
    }
}







