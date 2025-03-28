package health.medunited.nfcapp_android.prescription;

import java.io.Serializable;
import java.time.LocalDate;

public class Prescription implements Serializable {

    private final String prescriptionId;
    private String accessCode = null;
    private PrescriptionType prescriptionType = PrescriptionType.UNKNOWN;
    private String medicationName = null;
    private String medicationCode = null;
    private int quantity = 1;
    private LocalDate expiryDate = null;
    private LocalDate acceptDate = null;

    public Prescription(String prescriptionId) {
        this.prescriptionId = prescriptionId;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public String getPrescriptionId() {
        return prescriptionId;
    }

    public String getAccessCode() {
        return accessCode;
    }

    public void setAccessCode(String accessCode) {
        this.accessCode = accessCode;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    public void setExpiryDate(LocalDate expiryDate) {
        this.expiryDate = expiryDate;
    }

    public LocalDate getAcceptDate() {
        return acceptDate;
    }

    public void setAcceptDate(LocalDate acceptDate) {
        this.acceptDate = acceptDate;
    }

    public PrescriptionType getPrescriptionType() {
        return prescriptionType;
    }

    public void setPrescriptionType(PrescriptionType prescriptionType) {
        this.prescriptionType = prescriptionType;
    }

    public String getMedicationCode() {
        return medicationCode;
    }

    public void setMedicationCode(String medicationCode) {
        this.medicationCode = medicationCode;
    }

    public String getMedicationName() {
        return medicationName;
    }

    public void setMedicationName(String medicationName) {
        this.medicationName = medicationName;
    }

    public String getTaskUrl() {
        return String.format("Task/%s/$accept?ac=%s", getPrescriptionId(), getAccessCode());
    }

    public enum PrescriptionType {FREETEXT, PZN, INGREDIENT, COMPOUNDING, UNKNOWN}
}