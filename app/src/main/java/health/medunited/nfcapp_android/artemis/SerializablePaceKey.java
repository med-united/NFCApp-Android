package health.medunited.nfcapp_android.artemis;

import java.io.Serializable;

public class SerializablePaceKey implements Serializable {

    private static final long serialVersionUID = 1L;

    private byte[] enc;
    private byte[] mac;

    public SerializablePaceKey() {
    }

    public SerializablePaceKey(byte[] enc, byte[] mac) {
        this.enc = enc;
        this.mac = mac;
    }

    public byte[] getEnc() {
        return enc;
    }

    public byte[] getMac() {
        return mac;
    }

}
