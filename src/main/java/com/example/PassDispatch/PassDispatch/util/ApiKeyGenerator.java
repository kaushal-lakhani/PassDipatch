package com.example.PassDispatch.PassDispatch.util;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;

@Component
public class ApiKeyGenerator {

    private static final String ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
    private static final int TOKEN_LENGTH = 32;
    private final SecureRandom secureRandom = new SecureRandom();

    public String generateRawKey(String bankCode) {
        String normalizedCode = bankCode.trim().toUpperCase().replaceAll("[^A-Z0-9]", "");
        StringBuilder token = new StringBuilder(TOKEN_LENGTH);
        for (int i = 0; i < TOKEN_LENGTH; i++) {
            token.append(ALPHABET.charAt(secureRandom.nextInt(ALPHABET.length())));
        }
        return normalizedCode + "_" + token;
    }

    public String hashKey(String rawKey) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(rawKey.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashed);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", e);
        }
    }

    public String maskKey(String rawKey) {
        int sep = rawKey.indexOf('_');
        if (sep == -1 || sep + 5 >= rawKey.length()) {
            return "****";
        }
        return rawKey.substring(0, sep + 5) + "••••••••";
    }

    public boolean matches(String rawKey, String storedHash) {
        if (rawKey == null || storedHash == null) {
            return false;
        }
        byte[] computed = hashKey(rawKey).getBytes(StandardCharsets.UTF_8);
        byte[] expected = storedHash.getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(computed, expected);
    }
}
