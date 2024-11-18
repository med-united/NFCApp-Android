package health.medunited.nfcapp_android.prescription;

import static com.google.common.base.Strings.isNullOrEmpty;
import static com.google.common.io.Closeables.closeQuietly;

import androidx.annotation.NonNull;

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

public class PrescriptionReader {

    public static class Exception extends java.lang.Exception {
        public Exception(Throwable cause) {
            super(cause);
        }
    }

    public static List<Prescription> readPrescriptions(byte[] payload) throws Exception {
        return (new PrescriptionReader()).parseFhirMessage(payload);
    }

    protected PrescriptionReader() {

    }

    @NonNull
    protected List<Prescription> parseFhirMessage(byte[] payload)
            throws Exception {
        // read JSON wrapper to extract tokens string in XML format
        String xmlString;
        try {
            JSONObject jsonObject = new JSONObject(new String(payload));
            xmlString = jsonObject.getString("tokens");
        } catch (JSONException e) {
            throw new RuntimeException(e);
        }

        // use XmlPullParser to extract prescription from XML
        return readPrescriptionsFromFhirBundle(xmlString);
    }

    @NonNull
    protected List<Prescription> readPrescriptionsFromFhirBundle(String xmlString) throws Exception {
        try (InputStream inputStream = new ByteArrayInputStream(xmlString.getBytes())){
            XmlPullParserFactory factory = XmlPullParserFactory.newInstance();
            factory.setNamespaceAware(false);
            XmlPullParser xpp = factory.newPullParser();
            xpp.setInput(inputStream, "UTF_8");
            return pullPrescriptions(xpp);
        } catch (XmlPullParserException | IOException e) {
            throw new Exception(e);
        }
    }

    private List<Prescription> pullPrescriptions(XmlPullParser xpp) throws XmlPullParserException, IOException {
        List<Prescription> loadedPrescriptions = new ArrayList<>();

        String prescriptionId = "";
        String accessCode = "";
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
                        case "/Bundle/entry/resource/Task":
                            if (!isNullOrEmpty(prescriptionId) && !isNullOrEmpty(accessCode)) {
                                Prescription prescription = new Prescription(prescriptionId, accessCode);
                                loadedPrescriptions.add(prescription);
                            }
                            break;
                    }
                    path.delete(path.length()-(xpp.getName().length()+1), path.length());
                    break;
            }
            event = xpp.next();
        }
        return loadedPrescriptions;
    }
}