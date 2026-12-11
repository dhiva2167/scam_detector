package com.example.Scam_detector.dto;

import com.example.Scam_detector.model.SuspiciousMessage;

public record AnalyzeResponse(
        String trackingId,
        SuspiciousMessage.Status status
) {}