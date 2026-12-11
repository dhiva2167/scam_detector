package com.example.Scam_detector.dto;

import jakarta.validation.constraints.NotNull;

public record FeedbackRequest(
        @NotNull(message = "actualScam is required (true or false)")
        Boolean actualScam,
        String comment
) {}