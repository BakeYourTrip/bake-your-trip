package com.bakeyourtrip.webhook;

import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** HMAC-SHA256 helpers shared by webhook signing and the airline event signature check. */
public final class Hmac {

    private static final String ALGORITHM = "HmacSHA256";

    private Hmac() {
    }

    /** Lower-case hex of HMAC-SHA256(secret, message). */
    public static String hex(String secret, byte[] message) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), ALGORITHM));
            return HexFormat.of().formatHex(mac.doFinal(message));
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new IllegalStateException("HMAC-SHA256 is not available", e);
        }
    }

    /** {@code hex(HMAC_SHA256(secret, "<t>." + body))}, the {@code v1} part of {@code X-BYT-Signature}. */
    public static String webhook(String secret, long timestamp, String body) {
        return hex(secret, (timestamp + "." + body).getBytes(StandardCharsets.UTF_8));
    }

    /** Constant-time comparison of two hex strings, ignoring case. */
    public static boolean sameHex(String a, String b) {
        if (a == null || b == null) {
            return false;
        }
        return MessageDigest.isEqual(a.trim().toLowerCase().getBytes(StandardCharsets.UTF_8),
                b.trim().toLowerCase().getBytes(StandardCharsets.UTF_8));
    }
}
