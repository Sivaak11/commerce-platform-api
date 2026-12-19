package com.commerce.payment;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;

public final class HmacSignatureVerifier {

    private static final String HMAC_SHA256 = "HmacSHA256";
    private static final char[] HEX_ARRAY = "0123456789abcdef".toCharArray();

    private HmacSignatureVerifier() {
    }

    public static String computeHmacSha256Hex(byte[] payload, String secret) {
        if (payload == null || secret == null) {
            throw new IllegalArgumentException("Payload and secret must not be null");
        }
        try {
            Mac mac = Mac.getInstance(HMAC_SHA256);
            SecretKeySpec keySpec = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_SHA256);
            mac.init(keySpec);
            byte[] rawHmac = mac.doFinal(payload);
            return bytesToHex(rawHmac);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Failed to compute HmacSHA256 signature", e);
        }
    }

    public static boolean verifyPaymentSignature(String razorpayOrderId,
                                                 String razorpayPaymentId,
                                                 String providedSignature,
                                                 String secret) {
        if (razorpayOrderId == null || razorpayPaymentId == null || providedSignature == null || secret == null) {
            return false;
        }
        String payload = razorpayOrderId + "|" + razorpayPaymentId;
        String expected = computeHmacSha256Hex(payload.getBytes(StandardCharsets.UTF_8), secret);
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                providedSignature.trim().toLowerCase().getBytes(StandardCharsets.UTF_8));
    }

    public static boolean verifyWebhookSignature(byte[] rawPayload,
                                                 String providedSignature,
                                                 String webhookSecret) {
        if (rawPayload == null || providedSignature == null || webhookSecret == null) {
            return false;
        }
        String expected = computeHmacSha256Hex(rawPayload, webhookSecret);
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                providedSignature.trim().toLowerCase().getBytes(StandardCharsets.UTF_8));
    }

    private static String bytesToHex(byte[] bytes) {
        char[] hexChars = new char[bytes.length * 2];
        for (int j = 0; j < bytes.length; j++) {
            int v = bytes[j] & 0xFF;
            hexChars[j * 2] = HEX_ARRAY[v >>> 4];
            hexChars[j * 2 + 1] = HEX_ARRAY[v & 0x0F];
        }
        return new String(hexChars);
    }
}
