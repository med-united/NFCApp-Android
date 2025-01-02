package health.medunited.nfcapp_android.prescription;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import com.google.common.io.CharStreams;

import org.junit.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class PrescriptionTokensReaderTest {

    @Test
    public void testLoadTaskXml() throws IOException, PrescriptionReaderException {
        ClassLoader classLoader = getClass().getClassLoader();
        assert classLoader != null;
        InputStream inputStream = classLoader.getResourceAsStream(
                "health/medunited/nfcapp_android/prescription/task_with_pnw.xml");
        String xml = CharStreams.toString(new InputStreamReader(inputStream));

        PrescriptionTokensReader r = new PrescriptionTokensReader();
        List<Prescription> prescriptions = r.readPrescriptionsFromFhirBundle(xml);

        assertNotNull(prescriptions);
        assertEquals(14, prescriptions.size());

        assertEquals("160.000.187.347.031.50", prescriptions.get(1).getPrescriptionId());
        assertEquals("5fbc8444a66fa538857e9461b77e83548e51e7e0aee9df6b61954b27b73b8ea7",
                prescriptions.get(1).getAccessCode());
        assertEquals(LocalDate.parse("2023-08-15", DateTimeFormatter.ISO_DATE),
                prescriptions.get(1).getExpiryDate());
        assertEquals(LocalDate.parse("2023-06-12", DateTimeFormatter.ISO_DATE),
                prescriptions.get(1).getAcceptDate());

        assertEquals("160.000.187.346.997.55", prescriptions.get(2).getPrescriptionId());
        assertEquals("3498eed9f2010164fbaf0e8c6532d8d31b44efd062008b29f2b77a1add178c20",
                prescriptions.get(2).getAccessCode());
        assertEquals(LocalDate.parse("2023-08-15", DateTimeFormatter.ISO_DATE),
                prescriptions.get(2).getExpiryDate());
        assertEquals(LocalDate.parse("2023-06-12", DateTimeFormatter.ISO_DATE),
                prescriptions.get(2).getAcceptDate());

        assertEquals("160.000.187.346.953.90", prescriptions.get(3).getPrescriptionId());
        assertEquals("2b59799d1970df0509b2b5a149dbf137400ca4feaca20a1b4bd89ba1e7769f0d",
                prescriptions.get(3).getAccessCode());
        assertEquals(LocalDate.parse("2023-08-15", DateTimeFormatter.ISO_DATE),
                prescriptions.get(3).getExpiryDate());
        assertEquals(LocalDate.parse("2023-06-12", DateTimeFormatter.ISO_DATE),
                prescriptions.get(3).getAcceptDate());
    }

    @Test
    public void testLoadEmptyTaskXml() throws IOException, PrescriptionReaderException {
        ClassLoader classLoader = getClass().getClassLoader();
        assert classLoader != null;
        InputStream inputStream = classLoader.getResourceAsStream(
                "health/medunited/nfcapp_android/prescription/task_empty.xml");
        String xml = CharStreams.toString(new InputStreamReader(inputStream));

        PrescriptionTokensReader r = new PrescriptionTokensReader();
        List<Prescription> prescriptions = r.readPrescriptionsFromFhirBundle(xml);

        assertNotNull(prescriptions);
        assertEquals(0, prescriptions.size());
    }

}