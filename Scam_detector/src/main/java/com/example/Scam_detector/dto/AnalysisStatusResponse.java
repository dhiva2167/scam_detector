package com.example.Scam_detector.dto;

import com.example.Scam_detector.model.ScamVerdict;
import com.example.Scam_detector.model.SuspiciousMessage;

public record AnalysisStatusResponse(
        String messageId,
        SuspiciousMessage.Status status,
        ScamVerdict verdict
) {}