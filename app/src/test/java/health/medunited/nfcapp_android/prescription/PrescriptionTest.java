package health.medunited.nfcapp_android.prescription;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class PrescriptionTest {

    @Test
    public void getTaskUrl() {
        Prescription prescription = new Prescription("160.100.000.000.002.36");
        prescription.setAccessCode("MOCK_CODE");
        assertEquals("Task/160.100.000.000.002.36/$accept?ac=MOCK_CODE", prescription.getTaskUrl());
    }
}