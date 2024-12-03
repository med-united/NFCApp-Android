package health.medunited.nfcapp_android.prescription;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import androidx.annotation.NonNull;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.google.common.io.CharStreams;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.List;

import health.medunited.nfcapp_android.prescription.Prescription.PrescriptionType;

@RunWith(AndroidJUnit4.class)
public class PrescriptionBundlesReaderTest {

    @Test
    public void testXmlSample1() throws IOException, PrescriptionReaderException {
        List<Prescription> prescriptions = readTestRessource("erezept/Beispiel_1.xml");

        assertNotNull(prescriptions);
        assertEquals(1, prescriptions.size());

        Prescription prescription = prescriptions.get(0);
        assertEquals("160.100.000.000.006.24", prescription.getPrescriptionId());
        assertEquals("00814665", prescription.getMedicationCode());
        assertEquals("Januvia® 50 mg 28 Filmtabletten N1", prescription.getMedicationName());
        assertEquals(PrescriptionType.PZN, prescription.getPrescriptionType());
    }

    @Test
    public void testXmlSample2() throws IOException, PrescriptionReaderException {
        List<Prescription> prescriptions = readTestRessource("erezept/Beispiel_2.xml");

        assertNotNull(prescriptions);
        assertEquals(1, prescriptions.size());

        Prescription prescription = prescriptions.get(0);
        assertEquals("160.100.000.000.007.21", prescription.getPrescriptionId());
        assertEquals("08850519", prescription.getMedicationCode());
        assertEquals("Olanzapin Heumann 20mg 70 Schmelztbl. N3", prescription.getMedicationName());
        assertEquals(PrescriptionType.PZN, prescription.getPrescriptionType());
    }

    @Test
    public void testXmlSample3() throws IOException, PrescriptionReaderException {
        List<Prescription> prescriptions = readTestRessource("erezept/Beispiel_3_PKV.xml");

        assertNotNull(prescriptions);
        assertEquals(1, prescriptions.size());

        Prescription prescription = prescriptions.get(0);
        assertEquals("160.100.000.000.007.22", prescription.getPrescriptionId());
        assertEquals("03879429", prescription.getMedicationCode());
        assertEquals("Beloc-Zok® mite 47,5 mg, 30 Retardtabletten N1", prescription.getMedicationName());
        assertEquals(PrescriptionType.PZN, prescription.getPrescriptionType());
    }

    @Test
    public void testXmlSample16() throws IOException, PrescriptionReaderException {
        List<Prescription> prescriptions = readTestRessource("erezept/Beispiel_16.xml");

        assertNotNull(prescriptions);
        assertEquals(1, prescriptions.size());

        Prescription prescription = prescriptions.get(0);
        assertEquals("160.100.000.000.018.85", prescription.getPrescriptionId());
        assertEquals("5682", prescription.getIngredientCode());
        assertEquals("Ibuprofen", prescription.getIngredientName());
        assertEquals("600mg", prescription.getIngredientStrength());
        assertEquals(PrescriptionType.INGREDIENT, prescription.getPrescriptionType());
    }

    @Test
    public void testXmlSample22() throws IOException, PrescriptionReaderException {
        List<Prescription> prescriptions = readTestRessource("erezept/Beispiel_22.xml");

        assertNotNull(prescriptions);
        assertEquals(1, prescriptions.size());

        Prescription prescription = prescriptions.get(0);
        assertEquals("160.100.000.000.023.70", prescription.getPrescriptionId());
        assertEquals("freitext", prescriptions.get(0).getMedicationCode());
        assertEquals("Metformin 850mg Tabletten N3", prescriptions.get(0).getMedicationName());
        assertEquals(PrescriptionType.FREETEXT, prescription.getPrescriptionType());
    }

    @NonNull
    private List<Prescription> readTestRessource(String testRessource)
            throws IOException, PrescriptionReaderException {
        ClassLoader classLoader = getClass().getClassLoader();
        assert classLoader != null;
        InputStream inputStream = classLoader.getResourceAsStream(
                testRessource);
        String xml = CharStreams.toString(new InputStreamReader(inputStream));

        PrescriptionBundlesReader r = new PrescriptionBundlesReader();
        return r.readPrescriptionsFromFhirBundle(xml);
    }
}