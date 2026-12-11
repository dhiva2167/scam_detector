package com.example.Scam_detector.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record BatchAnalyzeRequest(
        @NotEmpty(message = "At least one message is required")
        @Size(max = 20, message = "Maximum 20 messages allowed per batch")
        List<@Valid AnalyzeRequest> messages
) {}