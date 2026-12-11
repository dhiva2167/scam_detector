package com.example.Scam_detector.dto;

import jakarta.validation.constraints.NotBlank;

public record ThreatDomainRequest(
        @NotBlank(message = "Domain cannot be empty")
        String domain,
        String category
) {}