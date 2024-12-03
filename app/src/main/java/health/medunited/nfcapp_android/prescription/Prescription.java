package health.medunited.nfcapp_android.prescription;

public class Prescription {

    private final String prescriptionId;
    private String accessCode = null;
    private PrescriptionType prescriptionType = PrescriptionType.UNKNOWN;
    private String medicationName = null;
    private String medicationCode = null;
    private String ingredientName = null;
    private String ingredientCode = null;
    private String ingredientStrength = null;

    private boolean selected;

    public Prescription(String prescriptionId) {
        this.prescriptionId = prescriptionId;
        this.selected = true; // Initialize as selected
    }

    public String getIngredientCode() {
        return ingredientCode;
    }

    public void setIngredientCode(String ingredientCode) {
        this.ingredientCode = ingredientCode;
    }

    public String getIngredientStrength() {
        return ingredientStrength;
    }

    public void setIngredientStrength(String ingredientStrength) {
        this.ingredientStrength = ingredientStrength;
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

    public String getIngredientName() {
        return ingredientName;
    }

    public void setIngredientName(String ingredientName) {
        this.ingredientName = ingredientName;
    }

    public String getMedicationName() {
        return medicationName;
    }

    public void setMedicationName(String medicationName) {
        this.medicationName = medicationName;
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

    public enum PrescriptionType {FREETEXT, PZN, INGREDIENT, UNKNOWN}
}