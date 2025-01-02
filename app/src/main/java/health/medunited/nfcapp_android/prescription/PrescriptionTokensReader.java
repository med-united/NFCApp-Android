package health.medunited.nfcapp_android.prescription;

import static com.google.common.base.Strings.isNullOrEmpty;

import android.util.Log;

import androidx.annotation.NonNull;

import org.json.JSONException;
import org.json.JSONObject;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import org.xmlpull.v1.XmlPullParserFactory;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class PrescriptionTokensReader {

    protected PrescriptionTokensReader() {

    }

    public static List<Prescription> readPrescriptionTokens(byte[] payload)
            throws PrescriptionReaderException {
        return (new PrescriptionTokensReader()).parseFhirMessage(payload);
    }

    @NonNull
    protected List<Prescription> parseFhirMessage(byte[] payload)
            throws PrescriptionReaderException {
        // read JSON wrapper to extract tokens string in XML format
        String xmlString;
        try {
            JSONObject jsonObject = new JSONObject(new String(payload));
            xmlString = jsonObject.getString("tokens");
            Log.v(PrescriptionTokensReader.class.getName(), "Tasks: " + xmlString);
        } catch (JSONException e) {
            throw new RuntimeException(e);
        }

        // use XmlPullParser to extract prescription from XML
        return readPrescriptionsFromFhirBundle(xmlString);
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

    private List<Prescription> pullPrescriptions(XmlPullParser xpp)
            throws XmlPullParserException, IOException {
        List<Prescription> loadedPrescriptions = new ArrayList<>();

        String prescriptionId = "";
        String accessCode = "";
        String expiryDate = "";
        String acceptDate = "";
        String extensionUrl = "";
        String extensionDate = "";
        String system = "";
        String value = "";

        StringBuilder path = new StringBuilder();
        int event = xpp.getEventType();
        while (event != XmlPullParser.END_DOCUMENT) {
            switch (event) {
                case XmlPullParser.START_TAG:
                    path.append('/').append(xpp.getName());
                    switch (path.toString()) {
                        case "/Bundle/entry/resource/Task":
                            prescriptionId = "";
                            accessCode = "";
                            expiryDate = "";
                            acceptDate = "";
                            break;
                        case "/Bundle/entry/resource/Task/identifier":
                            system = "";
                            value = "";
                            break;
                        case "/Bundle/entry/resource/Task/identifier/system":
                            system = xpp.getAttributeValue(null, "value");
                            break;
                        case "/Bundle/entry/resource/Task/identifier/value":
                            value = xpp.getAttributeValue(null, "value");
                            break;
                        case "/Bundle/entry/resource/Task/extension":
                            extensionUrl = xpp.getAttributeValue(null, "url");
                            extensionDate = "";
                            break;
                        case "/Bundle/entry/resource/Task/extension/valueDate":
                            extensionDate = xpp.getAttributeValue(null, "value");
                            break;
                    }
                    break;
                case XmlPullParser.END_TAG:
                    switch (path.toString()) {
                        case "/Bundle/entry/resource/Task/identifier":
                            switch (system) {
                                case "https://gematik.de/fhir/erp/NamingSystem/GEM_ERP_NS_PrescriptionId":
                                    prescriptionId = value;
                                    break;
                                case "https://gematik.de/fhir/erp/NamingSystem/GEM_ERP_NS_AccessCode":
                                    accessCode = value;
                                    break;
                            }
                            break;
                        case "/Bundle/entry/resource/Task/extension":
                            switch (extensionUrl) {
                                case "https://gematik.de/fhir/erp/StructureDefinition/GEM_ERP_EX_ExpiryDate":
                                    expiryDate = extensionDate;
                                    break;
                                case "https://gematik.de/fhir/erp/StructureDefinition/GEM_ERP_EX_AcceptDate":
                                    acceptDate = extensionDate;
                                    break;
                            }
                            break;
                        case "/Bundle/entry/resource/Task":
                            if (!isNullOrEmpty(prescriptionId) && !isNullOrEmpty(accessCode)) {
                                Prescription prescription = new Prescription(prescriptionId);
                                prescription.setAccessCode(accessCode);
                                try {
                                    prescription.setAcceptDate(LocalDate.parse(acceptDate, DateTimeFormatter.ISO_DATE));
                                } catch (DateTimeParseException e) {
                                    Log.e("FHIR", "Failed to parse date, acceptDate: " + acceptDate, e);
                                }
                                try {
                                    prescription.setExpiryDate(LocalDate.parse(expiryDate, DateTimeFormatter.ISO_DATE));
                                } catch (DateTimeParseException e) {
                                    Log.e("FHIR", "Failed to parse date, expiryDate: " + expiryDate, e);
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