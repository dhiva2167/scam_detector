package com.example.Scam_detector.dto;

public record FeedbackAccuracyResponse(
        long totalFeedback,
        long accurateCount,
        long falsePositives,
        long falseNegatives,
        double accuracyPercent
) {}