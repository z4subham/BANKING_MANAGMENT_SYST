import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

// Hashes passwords and PINs
public class Security {

    private static final int ITERATIONS = 600_000;

    public static String hash(String text) {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        return "pbkdf2:" + ITERATIONS + ":" + Base64.getEncoder().encodeToString(salt)
                + ":" + Base64.getEncoder().encodeToString(pbkdf2(text, salt, ITERATIONS));
    }

    public static boolean isHashed(String stored) {
        return stored.startsWith("pbkdf2:");
    }

    public static boolean matches(String text, String stored) {
        if (!isHashed(stored)) {
            return text.equals(stored); // old plain text value
        }
        String[] parts = stored.split(":");
        byte[] salt = Base64.getDecoder().decode(parts[2]);
        byte[] expected = Base64.getDecoder().decode(parts[3]);
        return MessageDigest.isEqual(expected, pbkdf2(text, salt, Integer.parseInt(parts[1])));
    }

    private static byte[] pbkdf2(String text, byte[] salt, int iterations) {
        try {
            PBEKeySpec spec = new PBEKeySpec(text.toCharArray(), salt, iterations, 256);
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
