package ro.solarstudios.updater;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

/** Semnaturi Ed25519 detasate: flowcity-modpack.json.sig = base64(semnatura peste octetii exacti ai manifestului). */
public final class Sig {
    private Sig() {}

    /** Cheia publica (X.509 DER, base64) din resursa flowcity-pubkey.txt; doar cheia privata semneaza, ea NU e in repo. */
    public static String embeddedPublicKey() {
        try (InputStream in = Sig.class.getResourceAsStream("/flowcity-pubkey.txt")) {
            if (in == null) return "";
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).trim();
        } catch (IOException e) {
            return "";
        }
    }

    public static PublicKey publicKey(String b64) throws GeneralSecurityException {
        return KeyFactory.getInstance("Ed25519").generatePublic(new X509EncodedKeySpec(Base64.getMimeDecoder().decode(b64)));
    }

    public static PrivateKey privateKey(String b64) throws GeneralSecurityException {
        return KeyFactory.getInstance("Ed25519").generatePrivate(new PKCS8EncodedKeySpec(Base64.getMimeDecoder().decode(b64)));
    }

    public static boolean verify(byte[] data, String sigB64, String pubKeyB64) {
        try {
            if (sigB64 == null || pubKeyB64 == null || pubKeyB64.isEmpty()) return false;
            Signature s = Signature.getInstance("Ed25519");
            s.initVerify(publicKey(pubKeyB64));
            s.update(data);
            return s.verify(Base64.getMimeDecoder().decode(sigB64.trim()));
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            return false;
        }
    }

    public static String sign(byte[] data, String privKeyB64) throws GeneralSecurityException {
        Signature s = Signature.getInstance("Ed25519");
        s.initSign(privateKey(privKeyB64));
        s.update(data);
        return Base64.getEncoder().encodeToString(s.sign());
    }

    /** Returneaza {publica, privata} in base64. */
    public static String[] generate() throws GeneralSecurityException {
        KeyPair kp = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
        return new String[] {
            Base64.getEncoder().encodeToString(kp.getPublic().getEncoded()),
            Base64.getEncoder().encodeToString(kp.getPrivate().getEncoded())
        };
    }
}
