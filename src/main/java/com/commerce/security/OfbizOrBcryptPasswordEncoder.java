package com.commerce.security;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Supports BCrypt (new registrations & upgraded accounts) alongside legacy Apache OFBiz
 * {SHA} hex digests and $SHA$salted$urlBase64 digests during Strangler Fig migration.
 */
@Component
public class OfbizOrBcryptPasswordEncoder implements PasswordEncoder {

    private final BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder(10);

    @Override
    public String encode(CharSequence rawPassword) {
        return bcrypt.encode(rawPassword);
    }

    @Override
    public boolean matches(CharSequence rawPassword, String encodedPassword) {
        if (rawPassword == null || encodedPassword == null || encodedPassword.isBlank()) {
            return false;
        }
        String raw = rawPassword.toString();

        if (encodedPassword.startsWith("$2a$") || encodedPassword.startsWith("$2b$") || encodedPassword.startsWith("$2y$")) {
            return bcrypt.matches(raw, encodedPassword);
        }
        if (encodedPassword.startsWith("{SHA}")) {
            String expectedHex = encodedPassword.substring(5).trim().toLowerCase();
            byte[] digest = sha1(raw.getBytes(StandardCharsets.UTF_8));
            String actualHex = HexFormat.of().formatHex(digest);
            return MessageDigest.isEqual(
                    actualHex.getBytes(StandardCharsets.UTF_8),
                    expectedHex.getBytes(StandardCharsets.UTF_8));
        }
        if (encodedPassword.startsWith("$SHA$")) {
            String[] parts = encodedPassword.split("\\$", -1);
            // Format: "", "SHA", salt, digest
            if (parts.length == 4) {
                String salt = parts[2];
                String expectedB64 = parts[3];
                byte[] saltedBytes = (salt + raw).getBytes(StandardCharsets.UTF_8);
                byte[] digest = sha1(saltedBytes);
                String urlB64 = Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
                if (MessageDigest.isEqual(urlB64.getBytes(StandardCharsets.UTF_8), expectedB64.getBytes(StandardCharsets.UTF_8))) {
                    return true;
                }
                String stdB64 = Base64.getEncoder().withoutPadding().encodeToString(digest);
                return MessageDigest.isEqual(stdB64.getBytes(StandardCharsets.UTF_8), expectedB64.getBytes(StandardCharsets.UTF_8));
            }
        }
        return false;
    }

    public boolean needsUpgrade(String encodedPassword) {
        return encodedPassword != null && !encodedPassword.startsWith("$2");
    }

    private static byte[] sha1(byte[] input) {
        try {
            return MessageDigest.getInstance("SHA-1").digest(input);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-1 algorithm unavailable", e);
        }
    }
}
