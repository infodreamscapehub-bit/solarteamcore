package ro.solarstudios.flowcity.bridge.hype;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Reguli pure pentru PIN-ul ATM: format, hash cu salt si durata blocarii. Fara Bukkit, testabil. */
public final class AtmPinRules {
    public static final int MAX_TRIES = 3;
    public static final long UNLOCK_MS = 10 * 60_000L;
    private static final int ITER = 60_000;

    private AtmPinRules() {}

    public static boolean valid(String pin) {
        if (pin == null || pin.length() != 4) return false;
        for (int i = 0; i < 4; i++) if (pin.charAt(i) < '0' || pin.charAt(i) > '9') return false;
        return true;
    }

    /** PIN-uri banale (0000, 1234, 1111...) sunt respinse. */
    public static boolean weak(String pin) {
        if (!valid(pin)) return true;
        boolean same = true;
        boolean up = true;
        boolean down = true;
        for (int i = 1; i < 4; i++) {
            int a = pin.charAt(i - 1);
            int b = pin.charAt(i);
            if (a != b) same = false;
            if (b != a + 1) up = false;
            if (b != a - 1) down = false;
        }
        return same || up || down;
    }

    public static String newSalt() {
        byte[] b = new byte[16];
        new SecureRandom().nextBytes(b);
        return Base64.getEncoder().encodeToString(b);
    }

    public static String hash(String pin, String salt) {
        try {
            PBEKeySpec spec = new PBEKeySpec(pin.toCharArray(), Base64.getDecoder().decode(salt), ITER, 256);
            byte[] h = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            return Base64.getEncoder().encodeToString(h);
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException(e);
        }
    }

    public static boolean verify(String pin, String salt, String expected) {
        if (!valid(pin) || salt == null || expected == null) return false;
        return MessageDigest.isEqual(hash(pin, salt).getBytes(), expected.getBytes());
    }

    /** Secunde de blocare dupa N serii de greseli: 60, 120, 240... maxim 600. */
    public static int lockSeconds(int rounds) {
        if (rounds <= 0) return 0;
        long s = 60L << Math.min(rounds - 1, 10);
        return (int) Math.min(600, s);
    }
}
