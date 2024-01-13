package health.medunited.nfcapp_android.artemis;

import static org.junit.Assert.*;

import org.junit.Test;

public class BrokerTest {

    @Test
    public void getBrokerName() {
        Broker.setBrokerUrl("ssl://localhost:8883");
        assertEquals("localhost", Broker.getBrokerName());
    }
}