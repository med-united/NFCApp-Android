package health.medunited.nfcapp_android.security;

import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;

public class PACEKeyGenerator {
    private static final String PACE_KEY_ALGORITHM = "AES";
    private static final int PACE_KEY_SIZE_BITS = 128;

    public static SecretKey[] generatePACEKeys() throws NoSuchAlgorithmException {
        // Generate the encoding key
        KeyGenerator encKeyGenerator = KeyGenerator.getInstance(PACE_KEY_ALGORITHM);
        encKeyGenerator.init(PACE_KEY_SIZE_BITS, new SecureRandom());
        SecretKey encKey = encKeyGenerator.generateKey();

        // Generate the message authentication key
        KeyGenerator macKeyGenerator = KeyGenerator.getInstance(PACE_KEY_ALGORITHM);
        macKeyGenerator.init(PACE_KEY_SIZE_BITS, new SecureRandom());
        SecretKey macKey = macKeyGenerator.generateKey();

        return new SecretKey[] { encKey, macKey };
    }
}
