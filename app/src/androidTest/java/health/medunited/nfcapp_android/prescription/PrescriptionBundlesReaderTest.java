package health.medunited.nfcapp_android.prescription;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.google.common.io.CharStreams;

import org.junit.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.List;

import health.medunited.nfcapp_android.prescription.Prescription.PrescriptionType;

public class PrescriptionBundlesReaderTest {
    private static final List<String> SAMPLE_FILES = List.of(
            "Beispiel_1.xml", "Beispiel_2.xml", "Beispiel_3_PKV.xml", "Beispiel_4.xml", "Beispiel_5.xml",
            "Beispiel_6.xml", "Beispiel_7.xml", "Beispiel_8.xml", "Beispiel_9.xml",
            "Beispiel_10_1.xml", "Beispiel_10_2.xml", "Beispiel_10_3.xml", "Beispiel_10_4.xml",
            "Beispiel_11.xml", "Beispiel_12.xml", "Beispiel_13.xml", "Beispiel_14.xml",
            "Beispiel_15.xml", "Beispiel_16.xml", "Beispiel_17.xml", "Beispiel_18.xml",
            "Beispiel_19.xml", "Beispiel_21_1.xml", "Beispiel_21_2.xml", "Beispiel_22.xml",
            "Beispiel_23.xml", "Beispiel_24.xml", "Beispiel_25.xml", "Beispiel_29.xml",
            "Beispiel_30.xml", "Beispiel_31.xml", "Beispiel_32.xml", "Beispiel_33.xml",
            "Beispiel_34.xml", "Beispiel_35.xml", "Beispiel_36.xml", "Beispiel_37.xml",
            "Beispiel_38.xml", "Beispiel_39.xml", "Beispiel_40.xml", "Beispiel_41.xml",
            "Beispiel_42.xml", "Beispiel_43.xml", "Beispiel_45.xml", "Beispiel_49.xml",
            "Beispiel_50.xml", "Beispiel_51.xml", "Beispiel_52.xml", "Beispiel_53.xml",
            "Beispiel_54.xml", "Beispiel_55.xml", "Beispiel_56.xml", "Beispiel_57.xml",
            "Beispiel_58.xml", "Beispiel_60.xml");

    @Test
    public void testXmlSample1() throws IOException, PrescriptionReaderException {
        List<Prescription> prescriptions = readTestResource("erezept/Beispiel_1.xml");

        assertNotNull(prescriptions);
        assertEquals(1, prescriptions.size());

        Prescription prescription = prescriptions.get(0);
        assertEquals("160.100.000.000.006.24", prescription.getPrescriptionId());
        assertEquals("00814665", prescription.getMedicationCode());
        assertEquals("Januvia® 50 mg 28 Filmtabletten N1", prescription.getMedicationName());
        assertEquals(PrescriptionType.PZN, prescription.getPrescriptionType());
        assertEquals(1, prescription.getQuantity());
    }

    @Test
    public void testXmlSample2() throws IOException, PrescriptionReaderException {
        List<Prescription> prescriptions = readTestResource("erezept/Beispiel_2.xml");

        assertNotNull(prescriptions);
        assertEquals(1, prescriptions.size());

        Prescription prescription = prescriptions.get(0);
        assertEquals("160.100.000.000.007.21", prescription.getPrescriptionId());
        assertEquals("08850519", prescription.getMedicationCode());
        assertEquals("Olanzapin Heumann 20mg 70 Schmelztbl. N3", prescription.getMedicationName());
        assertEquals(PrescriptionType.PZN, prescription.getPrescriptionType());
        assertEquals(1, prescription.getQuantity());
    }

    @Test
    public void testXmlSample3() throws IOException, PrescriptionReaderException {
        List<Prescription> prescriptions = readTestResource("erezept/Beispiel_3_PKV.xml");

        assertNotNull(prescriptions);
        assertEquals(1, prescriptions.size());

        Prescription prescription = prescriptions.get(0);
        assertEquals("160.100.000.000.007.22", prescription.getPrescriptionId());
        assertEquals("03879429", prescription.getMedicationCode());
        assertEquals("Beloc-Zok® mite 47,5 mg, 30 Retardtabletten N1", prescription.getMedicationName());
        assertEquals(PrescriptionType.PZN, prescription.getPrescriptionType());
        assertEquals(1, prescription.getQuantity());
    }

    @Test
    public void testXmlSample6() throws IOException, PrescriptionReaderException {
        List<Prescription> prescriptions = readTestResource("erezept/Beispiel_6.xml");

        assertNotNull(prescriptions);
        assertEquals(1, prescriptions.size());

        Prescription prescription = prescriptions.get(0);
        assertEquals("160.100.000.000.004.30", prescription.getPrescriptionId());
        assertEquals("00427833", prescription.getMedicationCode());
        assertEquals("Viani 50µg/250µg 1 Diskus 60 ED N1", prescription.getMedicationName());
        assertEquals(PrescriptionType.PZN, prescription.getPrescriptionType());
        assertEquals(2, prescription.getQuantity());
    }

    @Test
    public void testXmlSample16() throws IOException, PrescriptionReaderException {
        List<Prescription> prescriptions = readTestResource("erezept/Beispiel_16.xml");

        assertNotNull(prescriptions);
        assertEquals(1, prescriptions.size());

        Prescription prescription = prescriptions.get(0);
        assertEquals("160.100.000.000.018.85", prescription.getPrescriptionId());
        assertEquals("5682", prescription.getMedicationCode());
        assertEquals("Ibuprofen 600mg", prescription.getMedicationName());
        assertEquals(PrescriptionType.INGREDIENT, prescription.getPrescriptionType());
        assertEquals(1, prescription.getQuantity());
    }

    @Test
    public void testXmlSample22() throws IOException, PrescriptionReaderException {
        List<Prescription> prescriptions = readTestResource("erezept/Beispiel_22.xml");

        assertNotNull(prescriptions);
        assertEquals(1, prescriptions.size());

        Prescription prescription = prescriptions.get(0);
        assertEquals("160.100.000.000.023.70", prescription.getPrescriptionId());
        assertEquals("freitext", prescriptions.get(0).getMedicationCode());
        assertEquals("Metformin 850mg Tabletten N3", prescriptions.get(0).getMedicationName());
        assertEquals(PrescriptionType.FREETEXT, prescription.getPrescriptionType());
        assertEquals(1, prescription.getQuantity());
    }

    @Test
    public void testXmlSample51() throws IOException, PrescriptionReaderException {
        List<Prescription> prescriptions = readTestResource("erezept/Beispiel_51.xml");

        assertNotNull(prescriptions);
        assertEquals(1, prescriptions.size());

        Prescription prescription = prescriptions.get(0);
        assertEquals("160.100.000.000.051.83", prescription.getPrescriptionId());
        assertEquals("rezeptur", prescriptions.get(0).getMedicationCode());
        // TODO handling of ingredients
        assertEquals("", prescriptions.get(0).getMedicationName());
        assertEquals(PrescriptionType.COMPOUNDING, prescription.getPrescriptionType());
        assertEquals(1, prescription.getQuantity());
    }

    /**
     * Simple test that tests parsing and extraction works without error and returns something.
     * It does not check for specific values returned and may accept incorrect values.
     */
    @Test
    public void testAllXmlSamples() throws IOException, PrescriptionReaderException {
        for (String filename : SAMPLE_FILES) {
            List<Prescription> prescriptions = readTestResource("erezept/" + filename);

            assertNotNull(prescriptions);
            assertEquals(1, prescriptions.size());

            Prescription prescription = prescriptions.get(0);
            assertNotNull(prescription.getPrescriptionId());
            assertFalse(prescription.getPrescriptionId().isBlank());
            assertNotNull(prescription.getPrescriptionType());
            assertTrue(prescription.getQuantity() > 0);

            assertNotNull(prescriptions.get(0).getMedicationCode());
            assertFalse(prescription.getMedicationCode().isBlank());
            assertNotNull(prescriptions.get(0).getMedicationName());
            if (prescription.getPrescriptionType() != PrescriptionType.COMPOUNDING &&
                    prescription.getPrescriptionType() != PrescriptionType.INGREDIENT) {
                // TODO handle ingredients
                assertFalse(prescription.getMedicationName().isBlank());
            }
        }
    }

    private List<Prescription> readTestResource(String testResource)
            throws IOException, PrescriptionReaderException {
        ClassLoader classLoader = getClass().getClassLoader();
        assert classLoader != null;
        InputStream inputStream = classLoader.getResourceAsStream(
                testResource);
        String xml = CharStreams.toString(new InputStreamReader(inputStream));

        PrescriptionBundlesReader r = new PrescriptionBundlesReader();
        return r.readPrescriptionsFromFhirBundle(xml);
    }
}