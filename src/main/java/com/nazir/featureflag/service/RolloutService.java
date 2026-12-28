package com.nazir.featureflag.service;

import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

@Service
public class RolloutService {

    /**
     * Stable deterministic bucket. The same flag key + user ID always maps
     * to the same bucket, and increasing the percentage preserves prior cohorts.
     */
    public boolean isEligible(String flagKey, String userId, int rolloutPercentage) {
        if (rolloutPercentage <= 0) return false;
        if (rolloutPercentage >= 100) return true;

        int bucket = bucket(flagKey, userId);
        return bucket < rolloutPercentage;
    }

    public int bucket(String flagKey, String userId) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(
                    (flagKey + ":" + userId).getBytes(StandardCharsets.UTF_8));

            long value = 0;
            for (int i = 0; i < 8; i++) {
                value = (value << 8) | (hash[i] & 0xffL);
            }
            return (int) Long.remainderUnsigned(value, 100);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }
}
