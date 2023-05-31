package health.medunited.nfcapp_android.codec;

import java.nio.ByteBuffer;
import java.util.Arrays;

import javax.xml.bind.DatatypeConverter;

public class Message {
    private byte[] raw;
    
    public Message(byte[] raw) {
        this.raw = raw;
    }

    public byte[] getRaw() {
        return this.raw;
    }

    public void setRaw(byte[] raw) {
        this.raw = raw;
    }

    /**
     * 6B C-Kommando
     * 83 R-Kommando
     * 50 Ereignisnachricht
     * @return
     */
    public byte getMessageType() {
        return raw[0];
    }

    /**
     * Falls C-Kommando (´6B´): Zieladresse in network-
     * byte-order
     *   ´0000´ Falls SICCT Kommando APDU
     *   Falls ISO-7816 APDU:
     *   ´0001´ – ´00FF´ ICC 1 – ICC 255
     *   ´1001´ – ´10FF´ RFID 1 – RFID 255
     * Falls R-Kommando (´83´):Quelladresse in network-
     * byte-order
     *   ´0000´ Falls SICCT Kommando APDU
     *   Falls ISO-7816 APDU:
     *   ´0001´ – ´00FF´ ICC 1 – ICC 255
     *   ´1001´ – ´10FF´ RFID 1 – RFID 255
     * Falls Ereignisnachricht (´50´):
     *   Quelladresse in network-byte-order
     *   ´0000´ SICCT-Terminal Ereignis
     * @return
     */
    public byte[] getSrcOrDesAddr() {
        return new byte[] {raw[1], raw[2]};
    }

    /**
     * Sequenznummer des Kommandos in network-byte-
     * order
     * ´0000´ -´FCFF´ SICCT C- und R-Kommando
     * ´FD00´ -´FFFF´ SICCT Ereignis
     * @return
     */
    public byte[] getSeq() {
        return new byte[] {raw[3], raw[4]};
    }

    public int getLength() {
        return ByteBuffer.wrap(new byte[] {raw[6], raw[7], raw[8], raw[9]}).getInt();
    }

    public byte[] getBody() {
        byte[] body = Arrays.copyOfRange(raw, 10, 10+getLength());
        return body;
    }

    public byte getCLA() {
        return getBody()[0];
    }

    public byte getIns() {
        return getBody()[1];
    }

    public byte getP1() {
        return getBody()[2];
    }
    public byte getP2() {
        return getBody()[3];
    }
    public int getAPDULength() {
        if(getBody()[4] != 0) {
            return getBody()[4];
        } else if(getBody().length > 6) {
            byte[] body = getBody();
            return ByteBuffer.wrap(new byte[] {0x00, 0x00, body[5], body[6]}).getInt();
        } else {
            return 0;
        }
    }
    public byte[] getAPDUData() {
        byte[] body = getBody();
        if(body[4] != 0) {
            return Arrays.copyOfRange(body, 5, getAPDULength()+5);
        } else if(getAPDULength() > 0) {
            return Arrays.copyOfRange(body, 7, getAPDULength()+7);
        } else {
            return new byte[0];
        }
    }

    public String toString() {
        return DatatypeConverter.printHexBinary(raw);
    }
}
