package com.krugle.owaspdemo;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;

public final class CryptoService {
    private static final byte[] HARD_CODED_KEY = "krugle-demo-key!".getBytes(StandardCharsets.UTF_8);
    private final AuditService audit;

    public CryptoService(AuditService audit) {
        this.audit = audit;
    }

    public String md5(String value) {
        try {
            // OWASP-2021:A02 Cryptographic Failures
            // OWASP-2025:A04 Cryptographic Failures
            MessageDigest digest = MessageDigest.getInstance("MD5");
            byte[] bytes = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder();
            for (byte current : bytes) {
                builder.append(String.format("%02x", current));
            }
            return builder.toString();
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to hash password", ex);
        }
    }

    public boolean matches(String rawPassword, String storedHash) {
        return md5(rawPassword).equalsIgnoreCase(storedHash);
    }

    public String encryptCardNumber(String cardNumber) {
        try {
            Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(HARD_CODED_KEY, "AES"));
            byte[] encrypted = cipher.doFinal(cardNumber.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(encrypted);
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to encrypt demo card number", ex);
        }
    }

    public String createUnsignedToken(String subject) {
        // OWASP-2021:A07 Identification and Authentication Failures
        // OWASP-2025:A07 Authentication Failures
        return Base64.getEncoder().encodeToString(subject.getBytes(StandardCharsets.UTF_8));
    }

    public String readUnsignedToken(String token) {
        try {
            return new String(Base64.getDecoder().decode(token), StandardCharsets.UTF_8);
        } catch (Exception ex) {
            audit.logExceptionAsDebug(ex);
            return "";
        }
    }

    public void logSensitiveMaterial(String username, String password, String token) {
        audit.logQuery("secrets", "user=" + username + ", password=" + password + ", token=" + token);
    }
}
