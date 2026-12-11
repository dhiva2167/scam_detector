package com.example.Scam_detector.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class HashUtilTest {

    @Test
    void sha256Normalized_ignoresCaseAndExtraWhitespace() {
        String h1 = HashUtil.sha256Normalized("  URGENT:   Verify KYC NOW! ");
        String h2 = HashUtil.sha256Normalized("urgent: verify kyc now!");

        assertEquals(h1, h2);
        assertEquals(64, h1.length());
    }

    @Test
    void sha256Normalized_differsForDifferentMessages() {
        String h1 = HashUtil.sha256Normalized("Your SBI account is locked");
        String h2 = HashUtil.sha256Normalized("Your HDFC account is locked");

        assertNotEquals(h1, h2);
    }
}