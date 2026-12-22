package com.example.PassDispatch.PassDispatch.util;

import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;

/**
 * Verifies HMAC-SHA256 webhook signatures in constant time.
 */
@Component
public class WebhookSignatureVerifier {

    private static final String HMAC_SHA256 = "HmacSHA256";

    public boolean verify(byte[] payload, String providedSignature, String secret) {
        if (payload == null || providedSignature == null || providedSignature.isBlank()
                || secret == null || secret.isBlank()) {
            return false;
        }

        String normalized = providedSignature.trim();
        if (normalized.regionMatches(true, 0, "sha256=", 0, 7)) {
            normalized = normalized.substring(7);
        }
        normalized = normalized.toLowerCase(Locale.ROOT);

        String expectedHex = computeHmacHex(payload, secret);
        return MessageDigest.isEqual(
                expectedHex.getBytes(StandardCharsets.UTF_8),
                normalized.getBytes(StandardCharsets.UTF_8)
        );
    }

    public String computeHmacHex(byte[] payload, String secret) {
        try {
            Mac mac = Mac.getInstance(HMAC_SHA256);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_SHA256));
            byte[] digest = mac.doFinal(payload);
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new IllegalStateException("Failed to compute HMAC-SHA256 signature", e);
        }
    }
}
