package health.medunited.nfcapp_android.prescription;

import static com.google.common.base.Strings.isNullOrEmpty;

import android.util.Log;

import androidx.annotation.NonNull;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import org.xmlpull.v1.XmlPullParserFactory;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class PrescriptionBundlesReader {

    protected static Map<String, Prescription.PrescriptionType> PROFILE_TYPE_MAPPING = Map.of(
            "https://fhir.kbv.de/StructureDefinition/KBV_PR_ERP_Medication_PZN|1.1.0", Prescription.PrescriptionType.PZN,
            "https://fhir.kbv.de/StructureDefinition/KBV_PR_ERP_Medication_Ingredient|1.1.0", Prescription.PrescriptionType.INGREDIENT,
            "https://fhir.kbv.de/StructureDefinition/KBV_PR_ERP_Medication_FreeText|1.1.0", Prescription.PrescriptionType.FREETEXT,
            "https://fhir.kbv.de/StructureDefinition/KBV_PR_ERP_Medication_Compounding|1.1.0", Prescription.PrescriptionType.COMPOUNDING);

    protected PrescriptionBundlesReader() {

    }

    public static List<Prescription> readPrescriptionMedication(byte[] payload)
            throws PrescriptionReaderException {
        return (new PrescriptionBundlesReader()).parseFhirMessage(payload);
    }

    @NonNull
    protected List<Prescription> parseFhirMessage(byte[] payload)
            throws PrescriptionReaderException {
        List<Prescription> prescriptions = new ArrayList<>();
        try {
            // read JSON wrapper to extract tokens string in XML format
            JSONObject jsonObject = new JSONObject(new String(payload));
            JSONArray bundles = jsonObject.getJSONArray("bundles");
            for (int i = 0; i < bundles.length(); i += 1) {
                String xmlString = bundles.getString(i);
                Log.v(PrescriptionBundlesReader.class.getName(), "Bundles: " + xmlString);
                prescriptions.addAll(readPrescriptionsFromFhirBundle(xmlString));
            }
        } catch (JSONException e) {
            throw new RuntimeException(e);
        }
        return prescriptions;
    }

    @NonNull
    protected List<Prescription> readPrescriptionsFromFhirBundle(String xmlString)
            throws PrescriptionReaderException {
        try (InputStream inputStream = new ByteArrayInputStream(xmlString.getBytes())) {
            XmlPullParserFactory factory = XmlPullParserFactory.newInstance();
            factory.setNamespaceAware(false);
            XmlPullParser xpp = factory.newPullParser();
            xpp.setInput(inputStream, "UTF_8");
            return pullPrescriptions(xpp);
        } catch (XmlPullParserException | IOException e) {
            throw new PrescriptionReaderException(e);
        }
    }

    private List<Prescription> pullPrescriptions(XmlPullParser xpp) throws XmlPullParserException, IOException {
        List<Prescription> loadedPrescriptions = new ArrayList<>();

        String profile = "";
        String prescriptionId = "";
        String medicationCode = "";
        String medicationName = "";
        String ingredientCode = "";
        String ingredientName = "";
        String ingredientStrength = "";
        String system = "";
        String value = "";
        int quantity = 0;

        StringBuilder path = new StringBuilder();
        int event = xpp.getEventType();
        while (event != XmlPullParser.END_DOCUMENT) {
            switch (event) {
                case XmlPullParser.START_TAG:
                    path.append('/').append(xpp.getName());
                    switch (path.toString()) {
                        case "/Bundle/identifier":
                        case "/Bundle/entry/resource/MedicationRequest/dispenseRequest/quantity":
                        case "/Bundle/entry/resource/Medication/code/coding":
                            system = "";
                            value = "";
                            break;
                        case "/Bundle/identifier/system":
                        case "/Bundle/entry/resource/MedicationRequest/dispenseRequest/quantity/system":
                        case "/Bundle/entry/resource/Medication/code/coding/system":
                        case "/Bundle/entry/resource/Medication/ingredient/itemCodeableConcept/coding/system":
                            system = xpp.getAttributeValue(null, "value");
                            break;
                        case "/Bundle/identifier/value":
                        case "/Bundle/entry/resource/MedicationRequest/dispenseRequest/quantity/value":
                        case "/Bundle/entry/resource/Medication/code/coding/code":
                        case "/Bundle/entry/resource/Medication/ingredient/itemCodeableConcept/coding/code":
                            value = xpp.getAttributeValue(null, "value");
                            break;
                        case "/Bundle/entry/resource/Medication/meta/profile":
                            profile = xpp.getAttributeValue(null, "value");
                            break;
                        case "/Bundle/entry/resource/Medication/code/text":
                            // /Bundle/entry/resource/Medication/code/coding
                            medicationName = xpp.getAttributeValue(null, "value");
                            break;
                        case "/Bundle/entry/resource/Medication/ingredient/strength/numerator/value":
                            ingredientStrength = xpp.getAttributeValue(null, "value") + ingredientStrength;
                            break;
                        case "/Bundle/entry/resource/Medication/ingredient/strength/numerator/unit":
                            ingredientStrength = ingredientStrength + xpp.getAttributeValue(null, "value");
                            break;
                        case "/Bundle/entry/resource/Medication/ingredient/itemCodeableConcept/text":
                            ingredientName = xpp.getAttributeValue(null, "value");
                            break;
                    }
                    break;
                case XmlPullParser.END_TAG:
                    switch (path.toString()) {
                        case "/Bundle/identifier":
                            if (system.equals("https://gematik.de/fhir/erp/NamingSystem/GEM_ERP_NS_PrescriptionId")) {
                                prescriptionId = value;
                            }
                            break;
                        case "/Bundle/entry/resource/MedicationRequest/dispenseRequest/quantity":
                            if (system.equals("http://unitsofmeasure.org")) {
                                quantity = Integer.parseInt(value);
                            }
                            break;
                        case "/Bundle/entry/resource/Medication/code/coding":
                            medicationCode = switch (system) {
                                case "http://fhir.de/CodeSystem/ifa/pzn" -> value;
                                case "https://fhir.kbv.de/CodeSystem/KBV_CS_ERP_Medication_Type" ->
                                        value; // "freitext"
                                default -> medicationCode;
                            };
                            break;
                        case "/Bundle/entry/resource/Medication/ingredient/itemCodeableConcept":
                            if (system.equals("http://fhir.de/CodeSystem/ask")) {
                                ingredientCode = value;
                            }
                            break;
                        case "/Bundle":
                            if (!isNullOrEmpty(prescriptionId)) {
                                Prescription prescription = new Prescription(prescriptionId);
                                prescription.setQuantity(quantity);
                                if (PROFILE_TYPE_MAPPING.containsKey(profile)) {
                                    prescription.setPrescriptionType(PROFILE_TYPE_MAPPING.get(profile));
                                } else {
                                    Log.w("FHIR", "Unknown profile: " + profile);
                                }
                                switch (prescription.getPrescriptionType()) {
                                    case PZN:
                                    case FREETEXT:
                                    case COMPOUNDING:
                                        prescription.setMedicationCode(medicationCode);
                                        prescription.setMedicationName(medicationName);
                                        break;
                                    case INGREDIENT:
                                        prescription.setMedicationCode(ingredientCode);
                                        prescription.setMedicationName(
                                                ingredientName + (ingredientStrength.isBlank() ? "" : " " + ingredientStrength));
                                        break;
                                }

                                loadedPrescriptions.add(prescription);
                            }
                            break;
                    }
                    path.delete(path.length() - (xpp.getName().length() + 1), path.length());
                    break;
            }
            event = xpp.next();
        }
        return loadedPrescriptions;
    }
}